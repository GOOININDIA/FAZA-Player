package com.example.photos

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class PhotoLibraryRepository(private val context: Context) {

    private val imageExtensions = setOf(
        "jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp", "avif"
    )

    private val pickedPhotosDir: File
        get() = File(context.filesDir, "faza_photos").apply { if (!exists()) mkdirs() }

    suspend fun scanPhotoAlbums(
        includeMediaStore: Boolean,
        savedFolderUris: Set<String>,
        savedPickedUris: Set<String>
    ): List<PhotoAlbum> = withContext(Dispatchers.IO) {
        val seenUris = LinkedHashSet<String>()
        val seenSignatures = LinkedHashSet<String>()
        val folderMap = LinkedHashMap<String, MutableList<PhotoItem>>()
        val folderNames = HashMap<String, String>()
        val safFolderFlags = HashMap<String, String?>()

        // 1. Auto-scan all device photo folders from MediaStore when permission is granted
        if (includeMediaStore) {
            queryMediaStorePhotos().forEach { photo ->
                val signature = "${photo.displayName.lowercase()}_${photo.sizeBytes}_${photo.width}x${photo.height}"
                if (seenUris.add(photo.uriString) && seenSignatures.add(signature)) {
                    folderMap.getOrPut(photo.albumId) { mutableListOf() }.add(photo)
                    folderNames[photo.albumId] = photo.albumName
                }
            }
        }

        // 2. Picked Photos (via Android Photo Picker)
        val pickedItems = mutableListOf<PhotoItem>()
        savedPickedUris.forEach { rawUri ->
            resolvePickedPhoto(rawUri)?.let { photo ->
                if (seenUris.add(photo.uriString)) {
                    pickedItems.add(photo)
                }
            }
        }
        if (pickedItems.isNotEmpty()) {
            folderMap[PICKED_ALBUM_ID] = pickedItems
            folderNames[PICKED_ALBUM_ID] = "Picked Photos"
        }

        // 3. User-Selected SAF Photo Folders
        savedFolderUris.forEach { treeUriStr ->
            runCatching {
                val treeUri = Uri.parse(treeUriStr)
                val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@runCatching
                if (!rootDoc.exists() || !rootDoc.canRead()) return@runCatching
                val folderName = rootDoc.name?.takeIf { it.isNotBlank() } ?: "Photo Folder"
                val albumId = "photo_saf_${treeUriStr.hashCode()}"
                folderNames[albumId] = folderName
                safFolderFlags[albumId] = treeUriStr
                val collected = mutableListOf<PhotoItem>()
                collectImagesFromDocumentTree(
                    dir = rootDoc,
                    albumId = albumId,
                    albumName = folderName,
                    out = collected,
                    depth = 0
                )
                collected.forEach { photo ->
                    val signature = "${photo.displayName.lowercase()}_${photo.sizeBytes}_0x0"
                    if (seenUris.add(photo.uriString) && seenSignatures.add(signature)) {
                        folderMap.getOrPut(albumId) { mutableListOf() }.add(photo)
                    }
                }
                folderMap.putIfAbsent(albumId, mutableListOf())
            }
        }

        folderMap.entries.map { (albumId, photos) ->
            PhotoAlbum(
                id = albumId,
                name = folderNames[albumId] ?: "Photos",
                photos = photos.sortedByDescending { it.dateModifiedSeconds },
                isSafFolder = safFolderFlags.containsKey(albumId),
                safTreeUri = safFolderFlags[albumId]
            )
        }.sortedWith(
            compareByDescending<PhotoAlbum> { it.photoCount }
                .thenBy { it.name.lowercase() }
        )
    }

    private fun queryMediaStorePhotos(): List<PhotoItem> {
        val result = mutableListOf<PhotoItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DATE_MODIFIED,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.MIME_TYPE
        )

        val sortOrder = "${MediaStore.Images.Media.DATE_MODIFIED} DESC, ${MediaStore.Images.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Images.Media._ID)
                if (idCol < 0) return@use
                val nameCol = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val bucketIdCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
                val dateAddedCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                val dateModifiedCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)
                val widthCol = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT)
                val mimeCol = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    val displayName = if (nameCol >= 0) {
                        cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: "Photo_$id.jpg"
                    } else {
                        "Photo_$id.jpg"
                    }
                    val bucketId = if (bucketIdCol >= 0) {
                        cursor.getString(bucketIdCol) ?: "device_photos_root"
                    } else {
                        "device_photos_root"
                    }
                    val bucketName = if (bucketNameCol >= 0) {
                        cursor.getString(bucketNameCol)?.takeIf { it.isNotBlank() } ?: "Internal Storage"
                    } else {
                        "Internal Storage"
                    }
                    val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val dateAdded = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol).coerceAtLeast(0L) else 0L
                    val dateModifiedRaw = if (dateModifiedCol >= 0) cursor.getLong(dateModifiedCol).coerceAtLeast(0L) else 0L
                    val dateModified = if (dateModifiedRaw > 0L) dateModifiedRaw else dateAdded
                    val width = if (widthCol >= 0) cursor.getInt(widthCol).coerceAtLeast(0) else 0
                    val height = if (heightCol >= 0) cursor.getInt(heightCol).coerceAtLeast(0) else 0
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "image/jpeg" else "image/jpeg"

                    if (sizeBytes > 0L) {
                        result.add(
                            PhotoItem(
                                id = "ms_img_$id",
                                uriString = uri.toString(),
                                displayName = displayName,
                                albumId = "photo_bucket_$bucketId",
                                albumName = bucketName,
                                sizeBytes = sizeBytes,
                                dateModifiedSeconds = dateModified,
                                width = width,
                                height = height,
                                mimeType = mime,
                                isPickedPhoto = false
                            )
                        )
                    }
                }
            }
        }
        return result
    }

    suspend fun importPickedPhotos(uris: List<Uri>): List<String> = withContext(Dispatchers.IO) {
        val imported = mutableListOf<String>()
        val targetDir = pickedPhotosDir
        uris.forEachIndexed { index, uri ->
            runCatching {
                val tookPersistable = runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                    true
                }.getOrDefault(false)

                if (tookPersistable && isContentUriReadable(uri)) {
                    imported.add(uri.toString())
                } else {
                    val copiedFile = copyUriToLocalPhotosDir(uri, targetDir, index)
                    if (copiedFile != null && copiedFile.exists() && copiedFile.length() > 0L) {
                        imported.add(Uri.fromFile(copiedFile).toString())
                    }
                }
            }
        }
        imported
    }

    suspend fun removePickedPhoto(uriString: String) = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                val path = uri.path ?: return@runCatching
                val file = File(path)
                if (file.canonicalPath.startsWith(pickedPhotosDir.canonicalPath)) {
                    file.delete()
                }
            }
        }
    }

    private fun resolvePickedPhoto(uriString: String): PhotoItem? {
        return runCatching {
            val uri = Uri.parse(uriString)
            when (uri.scheme) {
                "file" -> {
                    val file = uri.path?.let { File(it) } ?: return null
                    if (!file.exists() || !file.isFile || file.length() <= 0L) return null
                    val ext = file.extension.lowercase()
                    PhotoItem(
                        id = "picked_${uriString.hashCode()}",
                        uriString = uriString,
                        displayName = cleanPickedDisplayName(file.name),
                        albumId = PICKED_ALBUM_ID,
                        albumName = "Picked Photos",
                        sizeBytes = file.length(),
                        dateModifiedSeconds = file.lastModified() / 1000L,
                        mimeType = extensionToMimeType(ext),
                        isPickedPhoto = true
                    )
                }
                else -> {
                    var displayName = "Photo"
                    var sizeBytes = 0L
                    val mime = context.contentResolver.getType(uri) ?: "image/*"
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
                            if (nameIdx >= 0) {
                                displayName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: displayName
                            }
                            if (sizeIdx >= 0) {
                                sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                            }
                        }
                    } ?: return null
                    PhotoItem(
                        id = "picked_${uriString.hashCode()}",
                        uriString = uriString,
                        displayName = displayName,
                        albumId = PICKED_ALBUM_ID,
                        albumName = "Picked Photos",
                        sizeBytes = sizeBytes,
                        dateModifiedSeconds = System.currentTimeMillis() / 1000L,
                        mimeType = mime,
                        isPickedPhoto = true
                    )
                }
            }
        }.getOrNull()
    }

    private fun collectImagesFromDocumentTree(
        dir: DocumentFile,
        albumId: String,
        albumName: String,
        out: MutableList<PhotoItem>,
        depth: Int
    ) {
        if (depth > 2) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (doc in children) {
            if (doc.isDirectory) {
                collectImagesFromDocumentTree(doc, albumId, albumName, out, depth + 1)
            } else if (doc.isFile) {
                val name = doc.name ?: continue
                val mime = doc.type ?: ""
                val ext = name.substringAfterLast('.', "").lowercase()
                val isImage = mime.startsWith("image/") || ext in imageExtensions
                if (isImage && doc.length() > 0L) {
                    out.add(
                        PhotoItem(
                            id = "photo_saf_${doc.uri.toString().hashCode()}",
                            uriString = doc.uri.toString(),
                            displayName = name,
                            albumId = albumId,
                            albumName = albumName,
                            sizeBytes = doc.length(),
                            dateModifiedSeconds = doc.lastModified() / 1000L,
                            mimeType = mime.ifBlank { extensionToMimeType(ext) },
                            isPickedPhoto = false
                        )
                    )
                }
            }
        }
    }

    private fun copyUriToLocalPhotosDir(uri: Uri, targetDir: File, index: Int): File? {
        var originalName = "photo"
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0) {
                    originalName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: originalName
                }
            }
        }
        val mime = context.contentResolver.getType(uri)
        val extFromName = originalName.substringAfterLast('.', "").lowercase()
        val ext = when {
            extFromName in imageExtensions -> extFromName
            mime == "image/png" -> "png"
            mime == "image/webp" -> "webp"
            mime == "image/gif" -> "gif"
            mime == "image/heic" -> "heic"
            else -> "jpg"
        }
        val safeBase = originalName
            .substringBeforeLast('.')
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .take(40)
            .ifBlank { "photo" }
        val fileName = "${System.currentTimeMillis()}_${index}__${safeBase}.$ext"
        val destFile = File(targetDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        return destFile
    }

    private fun cleanPickedDisplayName(fileName: String): String {
        val marker = "__"
        val idx = fileName.indexOf(marker)
        return if (idx >= 0 && idx + marker.length < fileName.length) {
            fileName.substring(idx + marker.length)
        } else {
            fileName
        }
    }

    private fun isContentUriReadable(uri: Uri): Boolean {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { true } ?: false
        }.getOrDefault(false)
    }

    private fun extensionToMimeType(ext: String): String = when (ext.lowercase()) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "heic", "heif" -> "image/heic"
        "bmp" -> "image/bmp"
        "avif" -> "image/avif"
        else -> "image/jpeg"
    }

    companion object {
        const val PICKED_ALBUM_ID = "picked_photos_album"
    }
}
