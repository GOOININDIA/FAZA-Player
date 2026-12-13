package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.example.data.model.VideoFolder
import com.example.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaLibraryRepository(private val context: Context) {

    private val videoExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "webm", "m4v", "3gp", "flv", "wmv", "ts", "mpg", "mpeg"
    )

    suspend fun scanAllFolders(
        includeMediaStore: Boolean,
        safTreeUris: Set<String>
    ): List<VideoFolder> = withContext(Dispatchers.IO) {
        val seenUris = LinkedHashSet<String>()
        val seenSignature = LinkedHashSet<String>()
        val folderMap = LinkedHashMap<String, MutableList<VideoItem>>()
        val folderNames = HashMap<String, String>()
        val safFolderFlags = HashMap<String, String?>()

        if (includeMediaStore) {
            queryMediaStoreVideos().forEach { video ->
                val signature = "${video.displayName.lowercase()}_${video.sizeBytes}_${video.durationMs}"
                if (seenUris.add(video.uriString) && seenSignature.add(signature)) {
                    folderMap.getOrPut(video.folderId) { mutableListOf() }.add(video)
                    folderNames[video.folderId] = video.folderName
                }
            }
        }

        safTreeUris.forEach { treeUriStr ->
            runCatching {
                val treeUri = Uri.parse(treeUriStr)
                val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@runCatching
                if (!rootDoc.exists() || !rootDoc.canRead()) return@runCatching
                val rootName = rootDoc.name ?: "Added Folder"
                val folderId = "saf_${treeUriStr.hashCode()}"
                folderNames[folderId] = rootName
                safFolderFlags[folderId] = treeUriStr
                val collected = mutableListOf<VideoItem>()
                collectVideosFromDocumentTree(
                    dir = rootDoc,
                    folderId = folderId,
                    folderName = rootName,
                    out = collected,
                    depth = 0
                )
                collected.forEach { video ->
                    val signature = "${video.displayName.lowercase()}_${video.sizeBytes}_${video.durationMs}"
                    if (seenUris.add(video.uriString) && seenSignature.add(signature)) {
                        folderMap.getOrPut(folderId) { mutableListOf() }.add(video)
                    }
                }
                // Keep empty SAF folder visible so user knows it was added
                folderMap.putIfAbsent(folderId, mutableListOf())
            }
        }

        folderMap.entries.map { (folderId, videos) ->
            VideoFolder(
                id = folderId,
                name = folderNames[folderId] ?: "Videos",
                videos = videos.sortedByDescending { it.dateAddedSeconds },
                isSafFolder = safFolderFlags.containsKey(folderId),
                safTreeUri = safFolderFlags[folderId]
            )
        }.sortedWith(compareByDescending<VideoFolder> { it.videoCount }.thenBy { it.name.lowercase() })
    }

    private fun queryMediaStoreVideos(): List<VideoItem> {
        val result = mutableListOf<VideoItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.MIME_TYPE
        )

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Video.Media._ID)
                if (idCol < 0) return@use
                val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val durationCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val dateModifiedCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol) ?: "Video_$id.mp4" else "Video_$id.mp4"
                    val title = if (titleCol >= 0) {
                        cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: displayName.substringBeforeLast('.')
                    } else {
                        displayName.substringBeforeLast('.')
                    }
                    val bucketId = if (bucketIdCol >= 0) cursor.getString(bucketIdCol) ?: "device_root" else "device_root"
                    val bucketName = if (bucketNameCol >= 0) {
                        cursor.getString(bucketNameCol)?.takeIf { it.isNotBlank() } ?: "Internal Storage"
                    } else {
                        "Internal Storage"
                    }
                    val durationMs = if (durationCol >= 0) cursor.getLong(durationCol).coerceAtLeast(0L) else 0L
                    val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol).coerceAtLeast(0L) else 0L
                    val dateModifiedRaw = if (dateModifiedCol >= 0) cursor.getLong(dateModifiedCol).coerceAtLeast(0L) else 0L
                    val dateModified = if (dateModifiedRaw > 0L) dateModifiedRaw else dateAdded
                    val width = if (widthCol >= 0) cursor.getInt(widthCol).coerceAtLeast(0) else 0
                    val height = if (heightCol >= 0) cursor.getInt(heightCol).coerceAtLeast(0) else 0
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "video/mp4" else "video/mp4"

                    if (sizeBytes > 0L) {
                        result.add(
                            VideoItem(
                                id = "ms_$id",
                                uriString = uri.toString(),
                                title = title,
                                displayName = displayName,
                                folderId = "bucket_$bucketId",
                                folderName = bucketName,
                                durationMs = durationMs,
                                sizeBytes = sizeBytes,
                                dateAddedSeconds = dateAdded,
                                dateModifiedSeconds = dateModified,
                                width = width,
                                height = height,
                                mimeType = mime,
                                isSaf = false
                            )
                        )
                    }
                }
            }
        }
        return result
    }

    private fun collectVideosFromDocumentTree(
        dir: DocumentFile,
        folderId: String,
        folderName: String,
        out: MutableList<VideoItem>,
        depth: Int
    ) {
        if (depth > 4) return
        val children = runCatching { dir.listFiles() }.getOrDefault(emptyArray())
        for (doc in children) {
            if (doc.isDirectory) {
                collectVideosFromDocumentTree(doc, folderId, folderName, out, depth + 1)
            } else if (doc.isFile && isVideoDocument(doc)) {
                val displayName = doc.name ?: "Video"
                val uri = doc.uri
                val durationMs = extractDurationQuick(uri)
                out.add(
                    VideoItem(
                        id = "saf_${uri.toString().hashCode()}",
                        uriString = uri.toString(),
                        title = displayName.substringBeforeLast('.'),
                        displayName = displayName,
                        folderId = folderId,
                        folderName = folderName,
                        durationMs = durationMs,
                        sizeBytes = doc.length().coerceAtLeast(0L),
                        dateAddedSeconds = (doc.lastModified() / 1000L).coerceAtLeast(0L),
                        dateModifiedSeconds = (doc.lastModified() / 1000L).coerceAtLeast(0L),
                        mimeType = doc.type ?: "video/*",
                        isSaf = true
                    )
                )
            }
        }
    }

    private fun isVideoDocument(doc: DocumentFile): Boolean {
        val type = doc.type
        if (type != null && type.startsWith("video/")) return true
        val ext = doc.name?.substringAfterLast('.', "")?.lowercase().orEmpty()
        return ext in videoExtensions
    }

    suspend fun resolveSingleVideo(uri: Uri): VideoItem = withContext(Dispatchers.IO) {
        var displayName = "Video"
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                }
            }
        }
        val durationMs = extractDurationQuick(uri)
        VideoItem(
            id = "picked_${uri.toString().hashCode()}",
            uriString = uri.toString(),
            title = displayName.substringBeforeLast('.'),
            displayName = displayName,
            folderId = "picked_external",
            folderName = "Opened Files",
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            dateAddedSeconds = System.currentTimeMillis() / 1000L,
            mimeType = context.contentResolver.getType(uri) ?: "video/*",
            isSaf = true
        )
    }

    private fun extractDurationQuick(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }
}
