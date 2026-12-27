package com.example.music.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.example.music.model.MusicDownloadProgress
import com.example.music.model.MusicTrack
import com.example.music.model.MusicTrackDownloadStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed interface MusicDownloadResult {
    data class Success(val displayName: String, val savedLocation: String) : MusicDownloadResult
    data class AlreadyExists(val displayName: String) : MusicDownloadResult
    data class Failure(val message: String) : MusicDownloadResult
}

/**
 * Streaming downloader for authorized, open-catalog audio tracks (`track.isDownloadable == true`).
 *
 * Features:
 * - Refuses non-downloadable or non-HTTPS URLs.
 * - Streams directly with a 64 KB buffer (never buffers entire audio files into RAM).
 * - Reports live byte progress and transfer speed roughly every 500 ms.
 * - Prevents duplicate files in both SAF music folders and `Music/FAZA Music`.
 * - Saves to the user's writable SAF music folder when configured, otherwise saves to
 *   `Music/FAZA Music` via [MediaStore.Audio.Media] (Android 10+) or app external music directory.
 */
class MusicTrackDownloader(
    private val context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20L, TimeUnit.SECONDS)
        .readTimeout(45L, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
) {
    suspend fun downloadTrack(
        track: MusicTrack,
        safFolderUris: Set<String>,
        onProgress: (MusicDownloadProgress) -> Unit
    ): MusicDownloadResult = withContext(Dispatchers.IO) {
        if (!track.isDownloadable) {
            return@withContext MusicDownloadResult.Failure("This track does not permit authorized downloads.")
        }
        val url = track.uriString.trim()
        if (!url.startsWith("https://", ignoreCase = true)) {
            return@withContext MusicDownloadResult.Failure("Only secure HTTPS downloads are supported.")
        }

        val extension = detectExtension(url)
        val mimeType = mimeTypeForExtension(extension)
        val fileName = buildSafeFilename(track.artist, track.title, extension)

        val writableSafTree = findWritableSafTree(safFolderUris)
        if (writableSafTree != null && writableSafTree.findFile(fileName) != null) {
            return@withContext MusicDownloadResult.AlreadyExists(fileName)
        }
        if (writableSafTree == null && existsInMusicFolder(fileName)) {
            return@withContext MusicDownloadResult.AlreadyExists(fileName)
        }

        var mediaStoreUri: Uri? = null
        var safFile: DocumentFile? = null
        var legacyFile: File? = null

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        return@withContext try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = "Download failed (HTTP ${response.code})."
                    onProgress(
                        MusicDownloadProgress(
                            trackId = track.id,
                            status = MusicTrackDownloadStatus.FAILED,
                            errorMessage = err
                        )
                    )
                    return@withContext MusicDownloadResult.Failure(err)
                }

                val body = response.body
                    ?: return@withContext MusicDownloadResult.Failure("Empty response from server.")
                val totalBytes = body.contentLength()

                val outputStream: OutputStream
                val savedLocationLabel: String

                if (writableSafTree != null) {
                    val created = writableSafTree.createFile(mimeType, fileName)
                        ?: return@withContext MusicDownloadResult.Failure("Could not create file in selected music folder.")
                    safFile = created
                    outputStream = context.contentResolver.openOutputStream(created.uri)
                        ?: return@withContext MusicDownloadResult.Failure("Could not open selected music folder for writing.")
                    savedLocationLabel = writableSafTree.name ?: "Selected Music Folder"
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Audio.Media.TITLE, track.title)
                        put(MediaStore.Audio.Media.ARTIST, track.artist)
                        put(MediaStore.Audio.Media.ALBUM, track.album.ifBlank { "FAZA Music" })
                        put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                        put(MediaStore.Audio.Media.RELATIVE_PATH, RELATIVE_MUSIC_PATH)
                        put(MediaStore.Audio.Media.IS_MUSIC, 1)
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                    val uri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext MusicDownloadResult.Failure("Could not create entry in Music library.")
                    mediaStoreUri = uri
                    outputStream = context.contentResolver.openOutputStream(uri)
                        ?: return@withContext MusicDownloadResult.Failure("Could not open output stream for Music library.")
                    savedLocationLabel = "Music/FAZA Music"
                } else {
                    val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
                        ?: context.filesDir
                    val targetDir = File(baseDir, "FAZA Music").apply { mkdirs() }
                    val file = File(targetDir, fileName)
                    if (file.exists() && file.length() > 0L) {
                        return@withContext MusicDownloadResult.AlreadyExists(fileName)
                    }
                    legacyFile = file
                    outputStream = file.outputStream()
                    savedLocationLabel = "FAZA Music"
                }

                onProgress(
                    MusicDownloadProgress(
                        trackId = track.id,
                        downloadedBytes = 0L,
                        totalBytes = totalBytes,
                        speedBytesPerSec = 0L,
                        status = MusicTrackDownloadStatus.DOWNLOADING
                    )
                )

                val buffer = ByteArray(BUFFER_SIZE_BYTES)
                var downloaded = 0L
                var lastTickTimeMs = SystemClock.elapsedRealtime()
                var lastTickBytes = 0L

                outputStream.use { out ->
                    body.byteStream().use { input ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            downloaded += read

                            val now = SystemClock.elapsedRealtime()
                            val elapsed = now - lastTickTimeMs
                            if (elapsed >= SPEED_SAMPLE_INTERVAL_MS) {
                                val deltaBytes = downloaded - lastTickBytes
                                val speed = ((deltaBytes * 1000L) / elapsed.coerceAtLeast(1L)).coerceAtLeast(0L)
                                lastTickTimeMs = now
                                lastTickBytes = downloaded
                                onProgress(
                                    MusicDownloadProgress(
                                        trackId = track.id,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        speedBytesPerSec = speed,
                                        status = MusicTrackDownloadStatus.DOWNLOADING
                                    )
                                )
                            }
                        }
                        out.flush()
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && mediaStoreUri != null) {
                    val finalize = ContentValues().apply {
                        put(MediaStore.Audio.Media.IS_PENDING, 0)
                    }
                    context.contentResolver.update(mediaStoreUri!!, finalize, null, null)
                }

                onProgress(
                    MusicDownloadProgress(
                        trackId = track.id,
                        downloadedBytes = downloaded,
                        totalBytes = if (totalBytes > 0L) totalBytes else downloaded,
                        speedBytesPerSec = 0L,
                        status = MusicTrackDownloadStatus.COMPLETED
                    )
                )
                MusicDownloadResult.Success(fileName, savedLocationLabel)
            }
        } catch (e: IOException) {
            cleanupPartialFile(mediaStoreUri, safFile, legacyFile)
            val err = "Network interrupted during download."
            onProgress(
                MusicDownloadProgress(
                    trackId = track.id,
                    status = MusicTrackDownloadStatus.FAILED,
                    errorMessage = err
                )
            )
            MusicDownloadResult.Failure(err)
        } catch (e: Exception) {
            cleanupPartialFile(mediaStoreUri, safFile, legacyFile)
            val err = e.localizedMessage ?: "Download failed."
            onProgress(
                MusicDownloadProgress(
                    trackId = track.id,
                    status = MusicTrackDownloadStatus.FAILED,
                    errorMessage = err
                )
            )
            MusicDownloadResult.Failure(err)
        }
    }

    private fun findWritableSafTree(safFolderUris: Set<String>): DocumentFile? {
        for (uriStr in safFolderUris) {
            val treeUri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: continue
            val doc = runCatching { DocumentFile.fromTreeUri(context, treeUri) }.getOrNull() ?: continue
            if (doc.isDirectory && doc.canWrite()) {
                return doc
            }
        }
        return null
    }

    private fun existsInMusicFolder(fileName: String): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val projection = arrayOf(MediaStore.Audio.Media._ID)
                val selection = "${MediaStore.Audio.Media.DISPLAY_NAME} = ? AND ${MediaStore.Audio.Media.RELATIVE_PATH} = ?"
                val args = arrayOf(fileName, RELATIVE_MUSIC_PATH)
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    args,
                    null
                )?.use { cursor -> cursor.moveToFirst() } ?: false
            }.getOrDefault(false)
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
            val file = File(File(baseDir, "FAZA Music"), fileName)
            file.exists() && file.length() > 0L
        }
    }

    private fun cleanupPartialFile(
        mediaStoreUri: Uri?,
        safFile: DocumentFile?,
        legacyFile: File?
    ) {
        if (mediaStoreUri != null) {
            runCatching { context.contentResolver.delete(mediaStoreUri, null, null) }
        }
        if (safFile != null) {
            runCatching { safFile.delete() }
        }
        if (legacyFile != null && legacyFile.exists()) {
            runCatching { legacyFile.delete() }
        }
    }

    private fun detectExtension(url: String): String {
        val path = url.substringBefore('?').lowercase(Locale.ROOT)
        return when {
            path.endsWith(".m4a") -> ".m4a"
            path.endsWith(".ogg") -> ".ogg"
            path.endsWith(".flac") -> ".flac"
            else -> ".mp3"
        }
    }

    private fun mimeTypeForExtension(ext: String): String = when (ext) {
        ".m4a" -> "audio/mp4"
        ".ogg" -> "audio/ogg"
        ".flac" -> "audio/flac"
        else -> "audio/mpeg"
    }

    private fun buildSafeFilename(artist: String, title: String, extension: String): String {
        val combined = listOf(artist, title)
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) }
            .joinToString(" - ")
            .ifBlank { "faza_track" }
        val sanitized = combined
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(80)
            .trimEnd('.', ' ')
            .ifBlank { "faza_track" }
        return "$sanitized$extension"
    }

    companion object {
        private const val BUFFER_SIZE_BYTES = 64 * 1024
        private const val SPEED_SAMPLE_INTERVAL_MS = 500L
        private const val RELATIVE_MUSIC_PATH = "Music/FAZA Music/"
        private const val USER_AGENT = "FazaMusic/1.9 (Android; Authorized Audio Downloader)"
    }
}

fun formatMusicDownloadSpeed(bytesPerSec: Long): String {
    if (bytesPerSec <= 0L) return "…"
    val kb = bytesPerSec / 1024.0
    return if (kb >= 1024.0) {
        String.format(Locale.US, "%.1f MB/s", kb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f KB/s", kb)
    }
}
