package com.example.vault

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed class VaultImportOutcome {
    data class MovedCleanly(val item: VaultItem) : VaultImportOutcome()
    data class DuplicateSkipped(val existingItem: VaultItem, val removal: PendingOriginalRemoval?) : VaultImportOutcome()
    data class NeedsDeleteConsent(val item: VaultItem, val pendingRemoval: PendingOriginalRemoval) : VaultImportOutcome()
    data class OriginalCouldNotBeDeleted(val item: VaultItem, val pendingRemoval: PendingOriginalRemoval) : VaultImportOutcome()
    data class Failed(val reason: String) : VaultImportOutcome()
}

class VaultRepository(
    private val context: Context,
    val vaultRootDir: File = File(context.filesDir, "private_vault"),
    val securityManager: VaultSecurityManager = VaultSecurityManager(vaultRootDir),
    initOnConstruct: Boolean = true
) {
    val blobsDir: File = File(vaultRootDir, "blobs")
    val thumbsDir: File = File(vaultRootDir, "thumbs")
    val sessionTempDir: File = File(vaultRootDir, "session")
    private val indexFile: File = File(vaultRootDir, ".vault_index.enc")
    private val noMediaFile: File = File(vaultRootDir, ".nomedia")

    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "webm", "m4v", "3gp", "flv", "wmv", "ts", "mpg", "mpeg")
    private val audioExtensions = setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "wma", "amr", "mid")
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif")

    init {
        if (initOnConstruct) {
            ensureVaultStructure()
            cleanupIncompleteAndTempFiles()
        }
    }

    fun ensureVaultStructure() {
        vaultRootDir.mkdirs()
        blobsDir.mkdirs()
        thumbsDir.mkdirs()
        sessionTempDir.mkdirs()
        if (!noMediaFile.exists()) {
            runCatching { noMediaFile.createNewFile() }
        }
    }

    /**
     * Crash-safe cleanup of any interrupted `.part` transfers and temporary viewer files.
     */
    fun cleanupIncompleteAndTempFiles() {
        runCatching {
            blobsDir.listFiles()?.forEach { file ->
                if (file.name.endsWith(".part") || file.name.endsWith(".tmp")) {
                    securityManager.secureDeleteFile(file)
                }
            }
            thumbsDir.listFiles()?.forEach { file ->
                if (file.name.endsWith(".part") || file.name.endsWith(".tmp")) {
                    securityManager.secureDeleteFile(file)
                }
            }
            clearTemporarySessionFiles()
        }
    }

    fun clearTemporarySessionFiles() {
        runCatching {
            sessionTempDir.listFiles()?.forEach { file ->
                securityManager.secureDeleteFile(file)
            }
        }
    }

    suspend fun loadItems(): List<VaultItem> = withContext(Dispatchers.IO) {
        ensureVaultStructure()
        if (!indexFile.exists()) return@withContext emptyList()
        runCatching {
            val decrypted = securityManager.decryptBytes(indexFile.readBytes())
            val arr = JSONArray(String(decrypted, Charsets.UTF_8))
            val validItems = mutableListOf<VaultItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id")
                if (id.isBlank()) continue
                val blob = blobFileFor(id)
                if (!blob.exists()) continue
                val categoryName = obj.optString("category", VaultFileCategory.OTHER.name)
                val category = VaultFileCategory.entries.firstOrNull { it.name == categoryName }
                    ?: VaultFileCategory.OTHER
                validItems.add(
                    VaultItem(
                        id = id,
                        displayName = obj.optString("displayName", "Private File"),
                        extension = obj.optString("extension", ""),
                        mimeType = obj.optString("mimeType", "application/octet-stream"),
                        category = category,
                        sizeBytes = obj.optLong("sizeBytes", 0L),
                        durationMs = obj.optLong("durationMs", 0L),
                        width = obj.optInt("width", 0),
                        height = obj.optInt("height", 0),
                        addedAtMs = obj.optLong("addedAtMs", 0L),
                        sha256 = obj.optString("sha256", ""),
                        hasThumbnail = thumbFileFor(id).exists(),
                        originalRelativePath = obj.optString("originalRelativePath", "")
                    )
                )
            }
            validItems
        }.getOrElse { emptyList() }
    }

    suspend fun saveItems(items: List<VaultItem>) = withContext(Dispatchers.IO) {
        ensureVaultStructure()
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("displayName", item.displayName)
                    put("extension", item.extension)
                    put("mimeType", item.mimeType)
                    put("category", item.category.name)
                    put("sizeBytes", item.sizeBytes)
                    put("durationMs", item.durationMs)
                    put("width", item.width)
                    put("height", item.height)
                    put("addedAtMs", item.addedAtMs)
                    put("sha256", item.sha256)
                    put("originalRelativePath", item.originalRelativePath)
                }
            )
        }
        val plainBytes = arr.toString().toByteArray(Charsets.UTF_8)
        val encrypted = securityManager.encryptBytes(plainBytes)
        val tmp = File(vaultRootDir, ".vault_index.enc.tmp")
        FileOutputStream(tmp).use { fos ->
            fos.write(encrypted)
            fos.fd.sync()
        }
        if (!tmp.renameTo(indexFile)) {
            FileOutputStream(indexFile).use { fos ->
                fos.write(encrypted)
                fos.fd.sync()
            }
            securityManager.secureDeleteFile(tmp)
        }
    }

    /**
     * Securely imports a user-selected file:
     * 1. Extracts metadata & thumbnail.
     * 2. Streams & encrypts into `.part` file inside app-private storage, then verifies SHA-256 + GCM integrity.
     * 3. Checks for duplicate SHA-256 to prevent duplicate entries.
     * 4. Atomically commits encrypted file & encrypted index.
     * 5. Removes original file from public storage & MediaStore (or returns a system consent IntentSender on API 29+).
     */
    suspend fun importUriToVault(sourceUri: Uri): VaultImportOutcome = withContext(Dispatchers.IO) {
        ensureVaultStructure()
        val meta = querySourceMetadata(sourceUri)
        val mediaStoreUri = resolveMediaStoreUri(sourceUri, meta.displayName, meta.sizeBytes, meta.category)

        val itemId = UUID.randomUUID().toString()
        val tempBlob = File(blobsDir, "$itemId.fvlt.part")
        val finalBlob = blobFileFor(itemId)

        val encResult = try {
            val stream = context.contentResolver.openInputStream(sourceUri)
                ?: return@withContext VaultImportOutcome.Failed("Unable to open selected file")
            stream.use { input ->
                securityManager.encryptStreamAndVerify(
                    source = input,
                    tempTarget = tempBlob,
                    expectedSizeHint = meta.sizeBytes
                )
            }
        } catch (t: Throwable) {
            securityManager.secureDeleteFile(tempBlob)
            return@withContext VaultImportOutcome.Failed("Secure transfer failed")
        }

        // Prevent duplicate files using verified content SHA-256
        val existingItems = loadItems()
        val duplicate = existingItems.firstOrNull { it.sha256.isNotBlank() && it.sha256 == encResult.sha256Hex }
        if (duplicate != null) {
            securityManager.secureDeleteFile(tempBlob)
            val removalOutcome = attemptDeleteOriginal(
                vaultItemId = duplicate.id,
                displayName = duplicate.displayName,
                sourceUri = sourceUri,
                mediaStoreUri = mediaStoreUri
            )
            return@withContext VaultImportOutcome.DuplicateSkipped(duplicate, removalOutcome)
        }

        // Extract optional encrypted thumbnail & media duration/dimensions BEFORE deleting original
        val mediaDetails = extractMediaDetailsAndThumbnail(sourceUri, meta.category, itemId)

        // Commit encrypted file atomically
        if (!tempBlob.renameTo(finalBlob)) {
            securityManager.secureDeleteFile(tempBlob)
            securityManager.secureDeleteFile(thumbFileFor(itemId))
            return@withContext VaultImportOutcome.Failed("Failed to finalize encrypted file")
        }

        val vaultItem = VaultItem(
            id = itemId,
            displayName = meta.displayName,
            extension = meta.extension,
            mimeType = meta.mimeType,
            category = meta.category,
            sizeBytes = encResult.plaintextSizeBytes,
            durationMs = mediaDetails.durationMs,
            width = mediaDetails.width,
            height = mediaDetails.height,
            addedAtMs = System.currentTimeMillis(),
            sha256 = encResult.sha256Hex,
            hasThumbnail = mediaDetails.hasThumbnail,
            originalRelativePath = meta.relativePath
        )

        val updatedList = listOf(vaultItem) + existingItems
        saveItems(updatedList)

        // Now remove the original file from public storage & MediaStore
        val pendingRemoval = attemptDeleteOriginal(
            vaultItemId = vaultItem.id,
            displayName = vaultItem.displayName,
            sourceUri = sourceUri,
            mediaStoreUri = mediaStoreUri
        )

        when {
            pendingRemoval == null -> VaultImportOutcome.MovedCleanly(vaultItem)
            pendingRemoval.intentSender != null -> VaultImportOutcome.NeedsDeleteConsent(vaultItem, pendingRemoval)
            else -> VaultImportOutcome.OriginalCouldNotBeDeleted(vaultItem, pendingRemoval)
        }
    }

    /**
     * Builds a batch MediaStore delete request on Android 11+ (API 30+) when multiple originals require consent.
     */
    fun buildBatchDeleteIntentSender(removals: List<PendingOriginalRemoval>): IntentSender? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val mediaUris = removals.mapNotNull { it.mediaStoreUri }.distinct()
        if (mediaUris.isEmpty()) return null
        return runCatching {
            MediaStore.createDeleteRequest(context.contentResolver, mediaUris).intentSender
        }.getOrNull()
    }

    /**
     * Retries deletion directly (used after Android 10 RecoverableSecurityException consent is granted).
     */
    suspend fun retryDeleteOriginal(removal: PendingOriginalRemoval): Boolean = withContext(Dispatchers.IO) {
        val deletedMedia = removal.mediaStoreUri?.let { uri ->
            runCatching { context.contentResolver.delete(uri, null, null) > 0 }.getOrDefault(false)
        } ?: false
        val deletedDoc = runCatching {
            DocumentsContract.deleteDocument(context.contentResolver, removal.sourceUri)
        }.getOrDefault(false)
        deletedMedia || deletedDoc || !uriStillExists(removal.sourceUri, removal.mediaStoreUri)
    }

    suspend fun renameItem(itemId: String, newNameRaw: String): VaultItem? = withContext(Dispatchers.IO) {
        val sanitizedBase = sanitizeDisplayName(newNameRaw)
        if (sanitizedBase.isBlank()) return@withContext null
        val items = loadItems()
        val target = items.firstOrNull { it.id == itemId } ?: return@withContext null
        val finalName = if (target.extension.isNotBlank() && !sanitizedBase.endsWith(".${target.extension}", ignoreCase = true)) {
            "$sanitizedBase.${target.extension}"
        } else {
            sanitizedBase
        }
        val updated = target.copy(displayName = finalName)
        saveItems(items.map { if (it.id == itemId) updated else it })
        updated
    }

    suspend fun deleteItem(itemId: String): Boolean = withContext(Dispatchers.IO) {
        val items = loadItems()
        val target = items.firstOrNull { it.id == itemId } ?: return@withContext false
        securityManager.secureDeleteFile(blobFileFor(target.id))
        securityManager.secureDeleteFile(thumbFileFor(target.id))
        saveItems(items.filterNot { it.id == itemId })
        true
    }

    /**
     * Restores an encrypted vault file back to normal device storage (via MediaStore so galleries & FAZA Home index it),
     * verifies the restored file size matches 100%, and then removes the encrypted copy from Private Vault.
     */
    suspend fun restoreItemToDeviceStorage(item: VaultItem): Boolean = withContext(Dispatchers.IO) {
        val encryptedBlob = blobFileFor(item.id)
        if (!encryptedBlob.exists()) return@withContext false

        val safeName = sanitizeDisplayName(item.displayName).ifBlank {
            "restored_${item.id.take(8)}${if (item.extension.isNotBlank()) ".${item.extension}" else ""}"
        }

        val restoredOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            restoreViaMediaStoreQPlus(encryptedBlob, item, safeName)
        } else {
            restoreViaLegacyPublicDir(encryptedBlob, item, safeName)
        }

        if (restoredOk) {
            deleteItem(item.id)
        }
        restoredOk
    }

    suspend fun loadDecryptedThumbnailBytes(itemId: String): ByteArray? = withContext(Dispatchers.IO) {
        val thumb = thumbFileFor(itemId)
        if (!thumb.exists()) return@withContext null
        runCatching {
            securityManager.decryptBytes(thumb.readBytes())
        }.getOrNull()
    }

    suspend fun loadDecryptedImageBitmap(item: VaultItem, maxDimPx: Int = 2048): Bitmap? = withContext(Dispatchers.IO) {
        val blob = blobFileFor(item.id)
        if (!blob.exists()) return@withContext null
        runCatching {
            val rawBytes = securityManager.decryptFileToBytes(blob, maxBytes = 32 * 1024 * 1024)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) > maxDimPx || (boundsOpts.outHeight / sampleSize) > maxDimPx) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            java.util.Arrays.fill(rawBytes, 0.toByte())
            bmp
        }.getOrNull()
    }

    suspend fun loadDecryptedTextPreview(item: VaultItem, maxBytes: Int = 512 * 1024): String? = withContext(Dispatchers.IO) {
        val blob = blobFileFor(item.id)
        if (!blob.exists()) return@withContext null
        runCatching {
            val bytes = securityManager.decryptFileToBytes(blob, maxBytes = maxBytes)
            val text = String(bytes, Charsets.UTF_8)
            java.util.Arrays.fill(bytes, 0.toByte())
            text
        }.getOrNull()
    }

    /**
     * Decrypts a PDF into a short-lived private session file inside `private_vault/session/`
     * strictly for in-app PdfRenderer display. Caller MUST call [clearTemporarySessionFiles] on close/lock.
     */
    suspend fun prepareTemporarySessionFile(item: VaultItem): File? = withContext(Dispatchers.IO) {
        val blob = blobFileFor(item.id)
        if (!blob.exists()) return@withContext null
        ensureVaultStructure()
        clearTemporarySessionFiles()
        val tempFile = File(sessionTempDir, "${UUID.randomUUID()}.tmp")
        return@withContext runCatching {
            FileOutputStream(tempFile).use { fos ->
                securityManager.decryptFileToStream(blob, fos)
            }
            tempFile
        }.onFailure {
            securityManager.secureDeleteFile(tempFile)
        }.getOrNull()
    }

    /**
     * Permanently erases all encrypted vault files, thumbnails, temp session files, index,
     * PIN hashes, and rotates the Android Keystore master key (used for secure PIN Reset / Wipe).
     */
    suspend fun wipeEntireVault() = withContext(Dispatchers.IO) {
        runCatching {
            blobsDir.listFiles()?.forEach { securityManager.secureDeleteFile(it) }
            thumbsDir.listFiles()?.forEach { securityManager.secureDeleteFile(it) }
            sessionTempDir.listFiles()?.forEach { securityManager.secureDeleteFile(it) }
            securityManager.secureDeleteFile(indexFile)
            securityManager.clearAuthAndRotateMasterKey()
            ensureVaultStructure()
        }
    }

    fun blobFileFor(itemId: String): File = File(blobsDir, "$itemId.fvlt")
    private fun thumbFileFor(itemId: String): File = File(thumbsDir, "$itemId.fthm")

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun restoreViaMediaStoreQPlus(
        encryptedBlob: File,
        item: VaultItem,
        safeName: String
    ): Boolean {
        val (collection, relativeDir) = when (item.category) {
            VaultFileCategory.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                "${Environment.DIRECTORY_MOVIES}/FAZA Restored"
            VaultFileCategory.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                "${Environment.DIRECTORY_MUSIC}/FAZA Restored"
            VaultFileCategory.IMAGE -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                "${Environment.DIRECTORY_PICTURES}/FAZA Restored"
            VaultFileCategory.OTHER -> MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                "${Environment.DIRECTORY_DOWNLOADS}/FAZA Restored"
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
            put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType.ifBlank { "application/octet-stream" })
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        val destUri = resolver.insert(collection, values) ?: return false
        return try {
            val writtenBytes = resolver.openOutputStream(destUri)?.use { out ->
                securityManager.decryptFileToStream(encryptedBlob, out)
            } ?: -1L

            if (writtenBytes != item.sizeBytes) {
                resolver.delete(destUri, null, null)
                false
            } else {
                val publishValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(destUri, publishValues, null, null)
                true
            }
        } catch (_: Throwable) {
            runCatching { resolver.delete(destUri, null, null) }
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun restoreViaLegacyPublicDir(
        encryptedBlob: File,
        item: VaultItem,
        safeName: String
    ): Boolean {
        val parentType = when (item.category) {
            VaultFileCategory.VIDEO -> Environment.DIRECTORY_MOVIES
            VaultFileCategory.AUDIO -> Environment.DIRECTORY_MUSIC
            VaultFileCategory.IMAGE -> Environment.DIRECTORY_PICTURES
            VaultFileCategory.OTHER -> Environment.DIRECTORY_DOWNLOADS
        }
        val targetDir = File(Environment.getExternalStoragePublicDirectory(parentType), "FAZA Restored")
        targetDir.mkdirs()
        var outFile = File(targetDir, safeName)
        var suffix = 1
        val baseName = safeName.substringBeforeLast('.')
        val ext = safeName.substringAfterLast('.', "")
        while (outFile.exists()) {
            val candidate = if (ext.isNotBlank()) "${baseName}_$suffix.$ext" else "${baseName}_$suffix"
            outFile = File(targetDir, candidate)
            suffix++
        }

        return try {
            val writtenBytes = FileOutputStream(outFile).use { fos ->
                securityManager.decryptFileToStream(encryptedBlob, fos)
            }
            if (writtenBytes != item.sizeBytes) {
                outFile.delete()
                false
            } else {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(outFile.absolutePath),
                    arrayOf(item.mimeType),
                    null
                )
                true
            }
        } catch (_: Throwable) {
            outFile.delete()
            false
        }
    }

    /**
     * Attempts to permanently remove the original file from public storage and MediaStore.
     * Returns null if cleanly deleted, or a [PendingOriginalRemoval] if OS user consent is required.
     */
    private fun attemptDeleteOriginal(
        vaultItemId: String,
        displayName: String,
        sourceUri: Uri,
        mediaStoreUri: Uri?
    ): PendingOriginalRemoval? {
        val resolver = context.contentResolver

        // 1. Try SAF DocumentsContract deletion first (works silently for local document tree/file URIs)
        val deletedByDoc = runCatching {
            DocumentsContract.deleteDocument(resolver, sourceUri)
        }.getOrDefault(false)

        if (deletedByDoc) {
            // Also prune any stale MediaStore row if present
            if (mediaStoreUri != null) {
                runCatching { resolver.delete(mediaStoreUri, null, null) }
            }
            if (!uriStillExists(sourceUri, mediaStoreUri)) {
                return null
            }
        }

        // 2. Try direct MediaStore deletion (works on API <= 28 or app-owned files)
        if (mediaStoreUri != null) {
            try {
                val rows = resolver.delete(mediaStoreUri, null, null)
                if (rows > 0 && !uriStillExists(sourceUri, mediaStoreUri)) {
                    return null
                }
            } catch (securityException: SecurityException) {
                // Android 10 (API 29) RecoverableSecurityException
                if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q && securityException is RecoverableSecurityException) {
                    return PendingOriginalRemoval(
                        vaultItemId = vaultItemId,
                        displayName = displayName,
                        sourceUri = sourceUri,
                        mediaStoreUri = mediaStoreUri,
                        intentSender = securityException.userAction.actionIntent.intentSender,
                        isApi29Recoverable = true
                    )
                }
            } catch (_: Throwable) {
                // Fall through to API 30+ createDeleteRequest
            }
        }

        // 3. Android 11+ (API 30+): Official MediaStore.createDeleteRequest user consent dialog
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && mediaStoreUri != null) {
            val sender = runCatching {
                MediaStore.createDeleteRequest(resolver, listOf(mediaStoreUri)).intentSender
            }.getOrNull()
            if (sender != null) {
                return PendingOriginalRemoval(
                    vaultItemId = vaultItemId,
                    displayName = displayName,
                    sourceUri = sourceUri,
                    mediaStoreUri = mediaStoreUri,
                    intentSender = sender,
                    isApi29Recoverable = false
                )
            }
        }

        // 4. Final existence check
        if (!uriStillExists(sourceUri, mediaStoreUri)) {
            return null
        }

        return PendingOriginalRemoval(
            vaultItemId = vaultItemId,
            displayName = displayName,
            sourceUri = sourceUri,
            mediaStoreUri = mediaStoreUri,
            intentSender = null
        )
    }

    private fun uriStillExists(sourceUri: Uri, mediaStoreUri: Uri?): Boolean {
        val sourceExists = runCatching {
            context.contentResolver.openAssetFileDescriptor(sourceUri, "r")?.use { true } ?: false
        }.getOrDefault(false)
        if (sourceExists) return true

        if (mediaStoreUri != null) {
            val mediaExists = runCatching {
                context.contentResolver.query(
                    mediaStoreUri,
                    arrayOf(MediaStore.MediaColumns._ID),
                    null,
                    null,
                    null
                )?.use { it.moveToFirst() } ?: false
            }.getOrDefault(false)
            if (mediaExists) return true
        }
        return false
    }

    private fun resolveMediaStoreUri(
        sourceUri: Uri,
        displayName: String,
        sizeBytes: Long,
        category: VaultFileCategory
    ): Uri? {
        if (sourceUri.authority == MediaStore.AUTHORITY) return sourceUri

        // 1. Official API 29+ Document -> MediaStore bridge
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val direct = runCatching { MediaStore.getMediaUri(context, sourceUri) }.getOrNull()
            if (direct != null) return direct
        }

        // 2. Direct document ID parsing for Android MediaDocumentsProvider (works even without READ_MEDIA_IMAGES)
        if (DocumentsContract.isDocumentUri(context, sourceUri)) {
            val docId = runCatching { DocumentsContract.getDocumentId(sourceUri) }.getOrNull().orEmpty()
            when (sourceUri.authority) {
                "com.android.providers.media.documents" -> {
                    val parts = docId.split(":")
                    val id = parts.getOrNull(1)?.toLongOrNull()
                    if (id != null) {
                        val contentUri = when (parts.getOrNull(0)?.lowercase()) {
                            "video" -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                            "audio" -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                            "image" -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                            "document" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                MediaStore.Downloads.EXTERNAL_CONTENT_URI
                            } else {
                                MediaStore.Files.getContentUri("external")
                            }
                            else -> null
                        }
                        if (contentUri != null) {
                            return ContentUris.withAppendedId(contentUri, id)
                        }
                    }
                }

                "com.android.providers.downloads.documents" -> {
                    if (docId.startsWith("msf:")) {
                        val id = docId.removePrefix("msf:").toLongOrNull()
                        if (id != null) {
                            val collection = when {
                                category == VaultFileCategory.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                                category == VaultFileCategory.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                                category == VaultFileCategory.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
                                else -> MediaStore.Files.getContentUri("external")
                            }
                            return ContentUris.withAppendedId(collection, id)
                        }
                    }
                }
            }
        }

        // 3. Fallback MediaStore query by display name + size across matching collection(s)
        val candidateCollections = buildList {
            when (category) {
                VaultFileCategory.VIDEO -> add(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
                VaultFileCategory.AUDIO -> add(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
                VaultFileCategory.IMAGE -> add(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                VaultFileCategory.OTHER -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        add(MediaStore.Downloads.EXTERNAL_CONTENT_URI)
                    }
                    add(MediaStore.Files.getContentUri("external"))
                }
            }
        }

        val selection = if (sizeBytes > 0L) {
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.SIZE} = ?"
        } else {
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
        }
        val args = if (sizeBytes > 0L) arrayOf(displayName, sizeBytes.toString()) else arrayOf(displayName)

        for (collection in candidateCollections) {
            val found = runCatching {
                context.contentResolver.query(
                    collection,
                    arrayOf(MediaStore.MediaColumns._ID),
                    selection,
                    args,
                    "${MediaStore.MediaColumns.DATE_ADDED} DESC"
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(0)
                        ContentUris.withAppendedId(collection, id)
                    } else {
                        null
                    }
                }
            }.getOrNull()
            if (found != null) return found
        }
        return null
    }

    private data class SourceMeta(
        val displayName: String,
        val extension: String,
        val mimeType: String,
        val category: VaultFileCategory,
        val sizeBytes: Long,
        val relativePath: String
    )

    private fun querySourceMetadata(uri: Uri): SourceMeta {
        var displayName = ""
        var sizeBytes = 0L
        var relativePath = ""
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
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty()
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }
        if (displayName.isBlank()) {
            displayName = DocumentFile.fromSingleUri(context, uri)?.name
                ?: uri.lastPathSegment?.substringAfterLast('/')
                ?: "Private_File"
        }
        displayName = sanitizeDisplayName(displayName).ifBlank { "Private_File" }

        val ext = displayName.substringAfterLast('.', "").lowercase()
        val resolvedMime = context.contentResolver.getType(uri)
            ?.takeIf { it.isNotBlank() && it != "*/*" }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "application/octet-stream"

        val category = when {
            resolvedMime.startsWith("video/", ignoreCase = true) || ext in videoExtensions -> VaultFileCategory.VIDEO
            resolvedMime.startsWith("audio/", ignoreCase = true) || ext in audioExtensions -> VaultFileCategory.AUDIO
            resolvedMime.startsWith("image/", ignoreCase = true) || ext in imageExtensions -> VaultFileCategory.IMAGE
            else -> VaultFileCategory.OTHER
        }

        return SourceMeta(
            displayName = displayName,
            extension = ext,
            mimeType = resolvedMime,
            category = category,
            sizeBytes = sizeBytes,
            relativePath = relativePath
        )
    }

    private data class ExtractedMediaDetails(
        val durationMs: Long = 0L,
        val width: Int = 0,
        val height: Int = 0,
        val hasThumbnail: Boolean = false
    )

    private fun extractMediaDetailsAndThumbnail(
        sourceUri: Uri,
        category: VaultFileCategory,
        itemId: String
    ): ExtractedMediaDetails {
        return when (category) {
            VaultFileCategory.VIDEO -> {
                var duration = 0L
                var width = 0
                var height = 0
                var savedThumb = false
                val retriever = MediaMetadataRetriever()
                runCatching {
                    retriever.setDataSource(context, sourceUri)
                    duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                    height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    val frameTimeUs = if (duration > 1500L) 1_000_000L else 0L
                    val rawFrame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        retriever.getScaledFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 360, 360)
                    } else {
                        retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
                    if (rawFrame != null) {
                        savedThumb = saveEncryptedThumbnail(itemId, rawFrame)
                        rawFrame.recycle()
                    }
                }
                runCatching { retriever.release() }
                ExtractedMediaDetails(duration, width, height, savedThumb)
            }

            VaultFileCategory.AUDIO -> {
                var duration = 0L
                var savedThumb = false
                val retriever = MediaMetadataRetriever()
                runCatching {
                    retriever.setDataSource(context, sourceUri)
                    duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    val art = retriever.embeddedPicture
                    if (art != null && art.isNotEmpty()) {
                        val bmp = BitmapFactory.decodeByteArray(art, 0, art.size)
                        if (bmp != null) {
                            savedThumb = saveEncryptedThumbnail(itemId, bmp)
                            bmp.recycle()
                        }
                    }
                }
                runCatching { retriever.release() }
                ExtractedMediaDetails(durationMs = duration, hasThumbnail = savedThumb)
            }

            VaultFileCategory.IMAGE -> {
                var width = 0
                var height = 0
                var savedThumb = false
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(sourceUri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                    width = bounds.outWidth.coerceAtLeast(0)
                    height = bounds.outHeight.coerceAtLeast(0)
                    var sample = 1
                    while ((width / sample) > 400 || (height / sample) > 400) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    context.contentResolver.openInputStream(sourceUri)?.use {
                        val bmp = BitmapFactory.decodeStream(it, null, opts)
                        if (bmp != null) {
                            savedThumb = saveEncryptedThumbnail(itemId, bmp)
                            bmp.recycle()
                        }
                    }
                }
                ExtractedMediaDetails(width = width, height = height, hasThumbnail = savedThumb)
            }

            VaultFileCategory.OTHER -> ExtractedMediaDetails()
        }
    }

    private fun saveEncryptedThumbnail(itemId: String, bitmap: Bitmap): Boolean {
        return runCatching {
            val maxSide = 360
            val scaled = if (bitmap.width > maxSide || bitmap.height > maxSide) {
                val ratio = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat()
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
            val jpegOut = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, jpegOut)
            if (scaled !== bitmap) scaled.recycle()
            val enc = securityManager.encryptBytes(jpegOut.toByteArray())
            val thumbFile = thumbFileFor(itemId)
            val tmp = File(thumbsDir, "$itemId.fthm.tmp")
            FileOutputStream(tmp).use { it.write(enc) }
            if (!tmp.renameTo(thumbFile)) {
                FileOutputStream(thumbFile).use { it.write(enc) }
                securityManager.secureDeleteFile(tmp)
            }
            true
        }.getOrDefault(false)
    }

    private fun sanitizeDisplayName(name: String): String {
        return name
            .replace('/', '_')
            .replace('\\', '_')
            .replace("..", "_")
            .replace(Regex("[\\p{Cntrl}]"), "")
            .trim()
            .take(160)
    }
}
