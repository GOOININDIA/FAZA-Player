package com.example.music

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class LocalMusicRepository(private val context: Context) {

    private val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

    private val supportedExtensions = setOf(
        "mp3", "m4a", "aac", "flac", "wav", "ogg", "opus",
        "wma", "alac", "aa3", "oma", "amr", "3gp", "aiff", "mka"
    )

    suspend fun scanDeviceMusic(): List<MusicTrack> = withContext(Dispatchers.IO) {
        val uniqueByUri = LinkedHashMap<String, MusicTrack>()
        val seenFingerprints = HashSet<String>()

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.IS_MUSIC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val displayNameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val isMusicCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_MUSIC)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    -1
                }
                @Suppress("DEPRECATION")
                val dataCol = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                } else {
                    -1
                }

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(displayNameCol).orEmpty()
                    val mimeType = cursor.getString(mimeCol).orEmpty()
                    val isMusic = cursor.getInt(isMusicCol) != 0
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
                    val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)

                    val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
                    val isSupportedAudio = isMusic ||
                        mimeType.startsWith("audio/", ignoreCase = true) ||
                        ext in supportedExtensions

                    // Skip non-audio items or tiny UI click/notification sounds
                    if (!isSupportedAudio || sizeBytes <= 0L) continue
                    if (durationMs in 1L..999L) continue

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val uriString = contentUri.toString()
                    if (uniqueByUri.containsKey(uriString)) continue

                    val rawTitle = cursor.getString(titleCol)?.trim().orEmpty()
                    val cleanTitle = rawTitle
                        .takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                        ?: displayName.substringBeforeLast('.').ifBlank { "Untitled Track" }

                    val rawArtist = cursor.getString(artistCol)?.trim().orEmpty()
                    val cleanArtist = rawArtist
                        .takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                        ?: "Unknown Artist"

                    val rawAlbum = cursor.getString(albumCol)?.trim().orEmpty()
                    val cleanAlbum = rawAlbum
                        .takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                        ?: "Unknown Album"

                    val fingerprint = "${cleanTitle.lowercase(Locale.US)}|${cleanArtist.lowercase(Locale.US)}|$durationMs|$sizeBytes"
                    if (!seenFingerprints.add(fingerprint)) continue

                    val albumId = cursor.getLong(albumIdCol)
                    val artworkUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBaseUri, albumId).toString()
                    } else {
                        null
                    }

                    val (folderName, folderPath) = resolveFolderInfo(
                        relativePath = if (relPathCol >= 0) cursor.getString(relPathCol) else null,
                        legacyDataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    )

                    uniqueByUri[uriString] = MusicTrack(
                        id = "audio_$id",
                        uriString = uriString,
                        title = cleanTitle,
                        artist = cleanArtist,
                        album = cleanAlbum,
                        durationMs = durationMs,
                        dateAddedSeconds = cursor.getLong(dateCol).coerceAtLeast(0L),
                        sizeBytes = sizeBytes,
                        mimeType = mimeType.ifBlank { "audio/*" },
                        artworkUriString = artworkUri,
                        folderName = folderName,
                        folderPath = folderPath
                    )
                }
            }
        }

        uniqueByUri.values.toList()
    }

    private fun resolveFolderInfo(
        relativePath: String?,
        legacyDataPath: String?
    ): Pair<String, String> {
        val cleanRel = relativePath?.trim()?.trim('/')?.takeIf { it.isNotEmpty() }
        if (cleanRel != null) {
            val leaf = cleanRel.substringAfterLast('/').ifBlank { cleanRel }
            return leaf to cleanRel
        }
        val cleanData = legacyDataPath?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanData != null) {
            val parent = cleanData.substringBeforeLast('/', "").trimEnd('/')
            if (parent.isNotEmpty()) {
                val leaf = parent.substringAfterLast('/').ifBlank { "Internal Storage" }
                val shortPath = parent.substringAfter("/storage/emulated/0/", parent)
                    .trim('/').ifBlank { leaf }
                return leaf to shortPath
            }
        }
        return "Internal Storage" to "Internal Storage"
    }

    suspend fun resolveSingleAudioUri(uri: Uri): MusicTrack = withContext(Dispatchers.IO) {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Audio Track"
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }

        var title = displayName.substringBeforeLast('.').ifBlank { displayName }
        var artist = "Unknown Artist"
        var album = "Device Storage"
        var durationMs = 0L

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.trim()?.takeIf { it.isNotBlank() }?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.let { durationMs = it.coerceAtLeast(0L) }
        }
        runCatching { retriever.release() }

        MusicTrack(
            id = "picked_${uri.toString().hashCode()}",
            uriString = uri.toString(),
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            dateAddedSeconds = System.currentTimeMillis() / 1000L,
            sizeBytes = sizeBytes,
            mimeType = context.contentResolver.getType(uri) ?: "audio/*",
            artworkUriString = null
        )
    }
}
