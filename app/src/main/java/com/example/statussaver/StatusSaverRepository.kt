package com.example.statussaver

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.example.util.AndroidCompatHelper
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Scoped-storage compliant repository for automatic discovery, live monitoring,
 * saving, and sharing of WhatsApp & WhatsApp Business status media across Android 7–17.
 */
class StatusSaverRepository(private val context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val durationCache = ConcurrentHashMap<String, Long>()

    data class StatusScanResult(
        val items: List<StatusMediaItem>,
        val savedGalleryItems: List<StatusMediaItem> = emptyList(),
        val connectedSources: Set<WhatsAppSource>,
        val revokedSources: Set<WhatsAppSource>,
        val missingFolderSources: Set<WhatsAppSource>,
        val installedSources: Set<WhatsAppSource>,
        val connectedFolderPaths: Map<WhatsAppSource, String>,
        val directAccessAvailable: Boolean,
        val observableSafUris: List<Uri>,
        val observableDirectDirs: List<File>,
        val snapshotSignature: String
    )

    fun getSelectedStatusSource(): WhatsAppSource {
        val raw = prefs.getString(KEY_SELECTED_STATUS_SOURCE, WhatsAppSource.WHATSAPP.name)
        return when (raw) {
            WhatsAppSource.WHATSAPP_BUSINESS.name -> WhatsAppSource.WHATSAPP_BUSINESS
            else -> WhatsAppSource.WHATSAPP
        }
    }

    fun setSelectedStatusSource(source: WhatsAppSource) {
        val normalized = if (source == WhatsAppSource.WHATSAPP_BUSINESS) {
            WhatsAppSource.WHATSAPP_BUSINESS
        } else {
            WhatsAppSource.WHATSAPP
        }
        prefs.edit().putString(KEY_SELECTED_STATUS_SOURCE, normalized.name).apply()
    }

    fun detectInstalledSources(): Set<WhatsAppSource> {
        val installed = linkedSetOf<WhatsAppSource>()
        if (isPackageInstalled(WhatsAppSource.WHATSAPP.packageName)) {
            installed.add(WhatsAppSource.WHATSAPP)
        }
        if (isPackageInstalled(WhatsAppSource.WHATSAPP_BUSINESS.packageName)) {
            installed.add(WhatsAppSource.WHATSAPP_BUSINESS)
        }
        return installed
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        if (packageName.isBlank()) return false
        return try {
            val pm = appContext.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun isAutoScanEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_SCAN_ENABLED, true)

    fun setAutoScanEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SCAN_ENABLED, enabled).apply()
    }

    fun isDisclaimerAccepted(): Boolean = prefs.getBoolean(KEY_DISCLAIMER_ACCEPTED, false)

    fun setDisclaimerAccepted(accepted: Boolean) {
        prefs.edit().putBoolean(KEY_DISCLAIMER_ACCEPTED, accepted).apply()
    }

    /**
     * Builds an official ACTION_OPEN_DOCUMENT_TREE intent pre-navigated to the
     * requested WhatsApp / WhatsApp Business .Statuses directory when supported by Android.
     */
    fun buildFolderPickerIntent(source: WhatsAppSource): Intent {
        return Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                buildInitialTreeUri(source)?.let { initialUri ->
                    putExtra(DocumentsContract.EXTRA_INITIAL_URI, initialUri)
                }
            }
        }
    }

    private fun buildInitialTreeUri(source: WhatsAppSource): Uri? {
        val relativePath = when (source) {
            WhatsAppSource.WHATSAPP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    "Android/media/com.whatsapp/WhatsApp/Media/.Statuses"
                } else {
                    "WhatsApp/Media/.Statuses"
                }
            }
            WhatsAppSource.WHATSAPP_BUSINESS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses"
                } else {
                    "WhatsApp Business/Media/.Statuses"
                }
            }
            WhatsAppSource.CUSTOM -> return null
        }
        return runCatching {
            DocumentsContract.buildDocumentUri(
                EXTERNAL_STORAGE_PROVIDER_AUTHORITY,
                "primary:$relativePath"
            )
        }.getOrNull()
    }

    fun persistGrantedFolder(uri: Uri, requestedSource: WhatsAppSource): WhatsAppSource {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val detectedSource = when (requestedSource) {
            WhatsAppSource.WHATSAPP,
            WhatsAppSource.WHATSAPP_BUSINESS -> inferSourceFromUri(uri, requestedSource)
            WhatsAppSource.CUSTOM -> inferSourceFromUri(uri, WhatsAppSource.CUSTOM)
        }
        val existing = getPersistedFolderMap().toMutableMap()
        existing[detectedSource] = uri.toString()
        savePersistedFolderMap(existing)
        return detectedSource
    }

    fun removePersistedFolder(source: WhatsAppSource) {
        val existing = getPersistedFolderMap().toMutableMap()
        val removed = existing.remove(source)
        savePersistedFolderMap(existing)
        if (!removed.isNullOrBlank()) {
            runCatching {
                appContext.contentResolver.releasePersistableUriPermission(
                    Uri.parse(removed),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    private data class PersistedFolderValidation(
        val valid: Map<WhatsAppSource, Uri>,
        val revoked: Set<WhatsAppSource>
    )

    private fun validatePersistedFolders(): PersistedFolderValidation {
        val persistedSet = runCatching {
            appContext.contentResolver.persistedUriPermissions
                .filter { it.isReadPermission }
                .map { it.uri.toString() }
                .toSet()
        }.getOrDefault(emptySet())

        val stored = getPersistedFolderMap()
        val valid = linkedMapOf<WhatsAppSource, Uri>()
        val revoked = linkedSetOf<WhatsAppSource>()
        var changed = false

        for ((source, uriStr) in stored) {
            if (uriStr in persistedSet) {
                valid[source] = Uri.parse(uriStr)
            } else {
                revoked.add(source)
                changed = true
            }
        }
        if (changed) {
            savePersistedFolderMap(valid.mapValues { it.value.toString() })
        }
        return PersistedFolderValidation(valid = valid, revoked = revoked)
    }

    /**
     * Lightweight, battery-friendly change signature over accessible status folders.
     * Avoids opening video files or invoking MediaMetadataRetriever when nothing changed.
     */
    suspend fun computeQuickSignature(): String = withContext(Dispatchers.IO) {
        val parts = mutableListOf<String>()
        val validation = validatePersistedFolders()
        if (validation.revoked.isNotEmpty()) {
            parts.add("revoked:${validation.revoked.joinToString(",") { it.name }}")
        }

        for ((source, treeUri) in validation.valid) {
            val rootDoc = runCatching { DocumentFile.fromTreeUri(appContext, treeUri) }.getOrNull()
            if (rootDoc == null || !rootDoc.exists() || !rootDoc.canRead()) {
                parts.add("unreadable:${source.name}")
                continue
            }
            val targetDirs = resolveStatusDirectories(rootDoc, source)
            for ((dirSource, dirDoc) in targetDirs) {
                val files = runCatching { dirDoc.listFiles() }.getOrNull() ?: continue
                for (doc in files) {
                    if (!doc.isFile) continue
                    val name = doc.name ?: continue
                    val size = doc.length()
                    if (size <= 0L) continue
                    if (classifyStatusMediaType(name, doc.type) == null) continue
                    parts.add("saf:${dirSource.name}:${name.lowercase()}:$size:${doc.lastModified()}")
                }
            }
        }

        for ((source, dir) in directCandidateDirectories()) {
            val files = runCatching {
                if (dir.exists() && dir.isDirectory && dir.canRead()) dir.listFiles() else null
            }.getOrNull() ?: continue
            for (file in files) {
                if (!file.isFile || file.length() <= 0L) continue
                val name = file.name
                if (classifyStatusMediaType(name, null) == null) continue
                parts.add("fs:${source.name}:${name.lowercase()}:${file.length()}:${file.lastModified()}")
            }
        }

        parts.sort()
        parts.joinToString("|").hashCode().toString() + "_${parts.size}"
    }

    suspend fun scanStatuses(): StatusScanResult = withContext(Dispatchers.IO) {
        val savedIndex = queryAlreadySavedNames()
        val installedSources = detectInstalledSources()
        val validation = validatePersistedFolders()
        val persistedFolders = validation.valid
        val revoked = validation.revoked.toMutableSet()
        val missingFolders = linkedSetOf<WhatsAppSource>()
        val connectedPaths = linkedMapOf<WhatsAppSource, String>()
        val collected = LinkedHashMap<String, StatusMediaItem>()
        val connected = linkedSetOf<WhatsAppSource>()
        val observableSafUris = linkedSetOf<Uri>()
        val observableDirectDirs = linkedSetOf<File>()
        val sigParts = mutableListOf<String>()
        var directAccessible = false

        // 1. Scan persisted SAF folders (primary official mechanism for Android 11–17)
        for ((source, treeUri) in persistedFolders) {
            val rootDoc = runCatching { DocumentFile.fromTreeUri(appContext, treeUri) }.getOrNull()
            when {
                rootDoc != null && rootDoc.exists() && rootDoc.canRead() -> {
                    connected.add(source)
                    connectedPaths[source] = formatReadableTreePath(treeUri, source)
                    buildSafChildUri(treeUri, rootDoc)?.let { observableSafUris.add(it) }
                    val targetDirs = resolveStatusDirectories(rootDoc, source)
                    for ((dirSource, dirDoc) in targetDirs) {
                        connected.add(dirSource)
                        connectedPaths.putIfAbsent(dirSource, formatReadableTreePath(dirDoc.uri, dirSource))
                        buildSafChildUri(treeUri, dirDoc)?.let { observableSafUris.add(it) }
                        collectFromDocumentDir(dirDoc, dirSource, savedIndex, collected, sigParts)
                    }
                }
                rootDoc != null && !rootDoc.exists() -> {
                    missingFolders.add(source)
                }
                else -> {
                    // Folder was deleted or access revoked by the user
                    revoked.add(source)
                }
            }
        }

        // 2. Scan directly accessible .Statuses directories (Android 7–10 & readable Android/media)
        val existingDirectSources = linkedSetOf<WhatsAppSource>()
        for ((source, dir) in directCandidateDirectories()) {
            val dirExists = runCatching { dir.exists() && dir.isDirectory }.getOrDefault(false)
            if (dirExists) existingDirectSources.add(source)
            val files = runCatching {
                if (dirExists && dir.canRead()) dir.listFiles() else null
            }.getOrNull()
            if (files != null) {
                directAccessible = true
                connected.add(source)
                connectedPaths.putIfAbsent(source, source.displayFolderPath)
                observableDirectDirs.add(dir)
                for (file in files) {
                    if (!file.isFile) continue
                    val size = file.length()
                    if (size <= 0L) continue
                    val name = file.name
                    val mime = resolveMimeType(name, null)
                    val mediaType = classifyStatusMediaType(name, mime) ?: continue
                    val fileUri = Uri.fromFile(file)
                    val modified = file.lastModified()
                    sigParts.add("fs:${source.name}:${name.lowercase()}:$size:$modified")
                    val candidateKey = "${source.name}_${name.lowercase()}_${size}_${mediaType.name}"
                    val existingDuration = collected[candidateKey]?.durationMs ?: 0L
                    val durationMs = if (mediaType == StatusMediaType.VIDEO && existingDuration <= 0L) {
                        extractVideoDuration(fileUri, modified, size)
                    } else {
                        existingDuration
                    }
                    val item = StatusMediaItem(
                        id = "${source.name}_${file.absolutePath.hashCode()}",
                        uriString = fileUri.toString(),
                        displayName = name,
                        mimeType = mime,
                        mediaType = mediaType,
                        source = source,
                        sizeBytes = size,
                        lastModifiedMs = modified,
                        durationMs = durationMs,
                        isSaved = isNameInSavedIndex(name, mediaType, savedIndex)
                    )
                    mergeStatusItem(collected, item)
                }
            }
        }

        // Flag missing default folders only when installed, not connected, and no direct folder exists
        listOf(WhatsAppSource.WHATSAPP, WhatsAppSource.WHATSAPP_BUSINESS).forEach { source ->
            if (source !in connected && source !in revoked && source in installedSources && source !in existingDirectSources) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                    missingFolders.add(source)
                }
            }
        }

        // 3. Opportunistic MediaStore discovery (if any OEM indexes .Statuses in MediaStore)
        if (AndroidCompatHelper.hasPhotoLibraryAccess(appContext)) {
            collectFromMediaStore(
                contentUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                mediaType = StatusMediaType.IMAGE,
                savedIndex = savedIndex,
                collected = collected
            )
        }
        if (AndroidCompatHelper.hasVideoLibraryAccess(appContext)) {
            collectFromMediaStore(
                contentUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                mediaType = StatusMediaType.VIDEO,
                savedIndex = savedIndex,
                collected = collected
            )
        }

        sigParts.sort()
        val signature = sigParts.joinToString("|").hashCode().toString() + "_${sigParts.size}"
        val sorted = collected.values.sortedWith(
            compareByDescending<StatusMediaItem> { it.lastModifiedMs }
                .thenBy { it.displayName.lowercase() }
        )
        val savedItems = querySavedGalleryItemsInternal()
        StatusScanResult(
            items = sorted,
            savedGalleryItems = savedItems,
            connectedSources = connected,
            revokedSources = revoked,
            missingFolderSources = missingFolders,
            installedSources = installedSources,
            connectedFolderPaths = connectedPaths,
            directAccessAvailable = directAccessible,
            observableSafUris = observableSafUris.toList(),
            observableDirectDirs = observableDirectDirs.toList(),
            snapshotSignature = signature
        )
    }

    private fun formatReadableTreePath(uri: Uri, fallbackSource: WhatsAppSource): String {
        val decoded = runCatching { Uri.decode(uri.toString()) }.getOrDefault("")
        val primaryIdx = decoded.lastIndexOf("primary:")
        return if (primaryIdx >= 0) {
            val rel = decoded.substring(primaryIdx + "primary:".length).trimEnd('/')
            if (rel.isNotBlank()) "Internal Storage/$rel/" else fallbackSource.displayFolderPath
        } else {
            fallbackSource.displayFolderPath
        }
    }

    private fun directCandidateDirectories(): List<Pair<WhatsAppSource, File>> {
        val externalRoot = runCatching { Environment.getExternalStorageDirectory() }.getOrNull()
            ?: return emptyList()
        return listOf(
            WhatsAppSource.WHATSAPP to File(externalRoot, "Android/media/com.whatsapp/WhatsApp/Media/.Statuses"),
            WhatsAppSource.WHATSAPP to File(externalRoot, "WhatsApp/Media/.Statuses"),
            WhatsAppSource.WHATSAPP_BUSINESS to File(externalRoot, "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses"),
            WhatsAppSource.WHATSAPP_BUSINESS to File(externalRoot, "WhatsApp Business/Media/.Statuses")
        )
    }

    private fun buildSafChildUri(treeUri: Uri, doc: DocumentFile): Uri? {
        return runCatching {
            val docId = DocumentsContract.getDocumentId(doc.uri)
            DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        }.getOrNull() ?: runCatching {
            val rootId = DocumentsContract.getTreeDocumentId(treeUri)
            DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootId)
        }.getOrNull()
    }

    /**
     * Prevents duplicate entries while keeping the richest metadata (specific WhatsApp source,
     * saved flag, and valid video duration) when the same status is seen via multiple paths.
     */
    private fun mergeStatusItem(
        collected: LinkedHashMap<String, StatusMediaItem>,
        incoming: StatusMediaItem
    ) {
        val key = incoming.dedupeKey
        val existing = collected[key]
        if (existing == null) {
            collected[key] = incoming
            return
        }
        val preferredSource = when {
            existing.source != WhatsAppSource.CUSTOM -> existing.source
            incoming.source != WhatsAppSource.CUSTOM -> incoming.source
            else -> existing.source
        }
        val bestDuration = maxOf(existing.durationMs, incoming.durationMs)
        val bestModified = maxOf(existing.lastModifiedMs, incoming.lastModifiedMs)
        collected[key] = existing.copy(
            source = preferredSource,
            durationMs = bestDuration,
            lastModifiedMs = bestModified,
            isSaved = existing.isSaved || incoming.isSaved
        )
    }

    /**
     * Saves the status item at original resolution and quality into:
     * - Pictures/FAZA Status Saver/ (images)
     * - Movies/FAZA Status Saver/ (videos)
     * Automatically prevents duplicate downloads.
     */
    suspend fun saveStatusItem(item: StatusMediaItem): StatusSaveResult = withContext(Dispatchers.IO) {
        val folderLabel = if (item.mediaType == StatusMediaType.IMAGE) {
            PICTURES_SAVE_DISPLAY_PATH
        } else {
            MOVIES_SAVE_DISPLAY_PATH
        }
        val safeName = sanitizeFileName(item.displayName, item.mediaType)
        val savedIndex = queryAlreadySavedNames()
        if (isNameInSavedIndex(safeName, item.mediaType, savedIndex)) {
            return@withContext StatusSaveResult.AlreadySaved(folderLabel, safeName)
        }

        return@withContext try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveViaMediaStore(item, safeName, folderLabel)
            } else {
                saveViaLegacyPublicStorage(item, safeName, folderLabel)
            }
        } catch (e: SecurityException) {
            StatusSaveResult.Error("Permission denied while saving. Please reconnect the folder or grant storage access.")
        } catch (e: Exception) {
            StatusSaveResult.Error(e.localizedMessage ?: "Failed to save status media.")
        }
    }

    /**
     * Prepares a shareable FileProvider URI so any external app can receive the
     * status cleanly, even when the source is an SAF .Statuses URI.
     */
    suspend fun prepareShareUri(item: StatusMediaItem): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val shareDir = File(appContext.cacheDir, SHARE_CACHE_DIR).apply { mkdirs() }
            cleanupOldShareCache(shareDir)
            val safeName = sanitizeFileName(item.displayName, item.mediaType)
            val destFile = File(shareDir, safeName)
            appContext.contentResolver.openInputStream(item.uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = COPY_BUFFER_SIZE)
                }
            } ?: return@runCatching null

            if (destFile.length() <= 0L) return@runCatching null
            FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                destFile
            )
        }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveViaMediaStore(
        item: StatusMediaItem,
        safeName: String,
        folderLabel: String
    ): StatusSaveResult {
        val resolver = appContext.contentResolver
        val isImage = item.mediaType == StatusMediaType.IMAGE
        val collection = if (isImage) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        val relativePath = if (isImage) {
            "${Environment.DIRECTORY_PICTURES}/$SAVE_FOLDER_NAME"
        } else {
            "${Environment.DIRECTORY_MOVIES}/$SAVE_FOLDER_NAME"
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
            put(MediaStore.MediaColumns.MIME_TYPE, resolveMimeType(safeName, item.mimeType))
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val targetUri = resolver.insert(collection, values)
            ?: return StatusSaveResult.Error("Unable to create gallery entry for $safeName.")

        return try {
            val copiedBytes = resolver.openInputStream(item.uri)?.use { input ->
                resolver.openOutputStream(targetUri)?.use { output ->
                    input.copyTo(output, bufferSize = COPY_BUFFER_SIZE)
                }
            } ?: -1L

            if (copiedBytes <= 0L) {
                resolver.delete(targetUri, null, null)
                return StatusSaveResult.Error("Could not read original status file.")
            }

            val finalizeValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(targetUri, finalizeValues, null, null)
            StatusSaveResult.Saved(folderLabel, safeName)
        } catch (e: Exception) {
            runCatching { resolver.delete(targetUri, null, null) }
            StatusSaveResult.Error(e.localizedMessage ?: "Failed while writing file to gallery.")
        }
    }

    @Suppress("DEPRECATION")
    private fun saveViaLegacyPublicStorage(
        item: StatusMediaItem,
        safeName: String,
        folderLabel: String
    ): StatusSaveResult {
        val baseDir = Environment.getExternalStoragePublicDirectory(
            if (item.mediaType == StatusMediaType.IMAGE) {
                Environment.DIRECTORY_PICTURES
            } else {
                Environment.DIRECTORY_MOVIES
            }
        )
        val targetDir = File(baseDir, SAVE_FOLDER_NAME).apply { mkdirs() }
        val targetFile = File(targetDir, safeName)
        if (targetFile.exists() && targetFile.length() > 0L) {
            return StatusSaveResult.AlreadySaved(folderLabel, safeName)
        }

        val copiedBytes = appContext.contentResolver.openInputStream(item.uri)?.use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output, bufferSize = COPY_BUFFER_SIZE)
            }
        } ?: -1L

        if (copiedBytes <= 0L) {
            runCatching { targetFile.delete() }
            return StatusSaveResult.Error("Could not copy status file.")
        }

        MediaScannerConnection.scanFile(
            appContext,
            arrayOf(targetFile.absolutePath),
            arrayOf(resolveMimeType(safeName, item.mimeType)),
            null
        )
        return StatusSaveResult.Saved(folderLabel, safeName)
    }

    /**
     * Resolves `.Statuses` folders from a granted SAF tree.
     * Supports granting `.Statuses` directly OR a parent directory (`Media`, `WhatsApp`, `com.whatsapp`, `Android/media`).
     */
    private fun resolveStatusDirectories(
        rootDoc: DocumentFile,
        fallbackSource: WhatsAppSource
    ): List<Pair<WhatsAppSource, DocumentFile>> {
        val name = rootDoc.name.orEmpty()
        if (name.equals(".Statuses", ignoreCase = true)) {
            return listOf(fallbackSource to rootDoc)
        }

        val found = mutableListOf<Pair<WhatsAppSource, DocumentFile>>()
        findNestedStatusesDirs(rootDoc, fallbackSource, depth = 0, out = found)
        if (found.isNotEmpty()) return found

        // Custom folder directly containing status photos/videos
        return listOf(fallbackSource to rootDoc)
    }

    private fun findNestedStatusesDirs(
        dir: DocumentFile,
        currentSource: WhatsAppSource,
        depth: Int,
        out: MutableList<Pair<WhatsAppSource, DocumentFile>>
    ) {
        if (depth > 5) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (child in children) {
            if (!child.isDirectory) continue
            val childName = child.name.orEmpty()
            val nextSource = when {
                childName.equals("com.whatsapp.w4b", ignoreCase = true) ||
                    childName.equals("WhatsApp Business", ignoreCase = true) -> WhatsAppSource.WHATSAPP_BUSINESS
                childName.equals("com.whatsapp", ignoreCase = true) ||
                    childName.equals("WhatsApp", ignoreCase = true) -> WhatsAppSource.WHATSAPP
                else -> currentSource
            }
            if (childName.equals(".Statuses", ignoreCase = true)) {
                out.add(nextSource to child)
            } else if (
                childName.equals("Android", ignoreCase = true) ||
                childName.equals("media", ignoreCase = true) ||
                childName.equals("com.whatsapp", ignoreCase = true) ||
                childName.equals("com.whatsapp.w4b", ignoreCase = true) ||
                childName.equals("WhatsApp", ignoreCase = true) ||
                childName.equals("WhatsApp Business", ignoreCase = true) ||
                childName.equals("Media", ignoreCase = true)
            ) {
                findNestedStatusesDirs(child, nextSource, depth + 1, out)
            }
        }
    }

    private fun collectFromDocumentDir(
        dirDoc: DocumentFile,
        source: WhatsAppSource,
        savedIndex: SavedMediaIndex,
        collected: LinkedHashMap<String, StatusMediaItem>,
        sigParts: MutableList<String>
    ) {
        val files = runCatching { dirDoc.listFiles() }.getOrNull() ?: return
        for (doc in files) {
            if (!doc.isFile) continue
            val name = doc.name ?: continue
            val size = doc.length()
            if (size <= 0L) continue
            val mime = resolveMimeType(name, doc.type)
            val mediaType = classifyStatusMediaType(name, mime) ?: continue
            val docUri = doc.uri
            val modified = doc.lastModified()
            sigParts.add("saf:${source.name}:${name.lowercase()}:$size:$modified")
            val candidateKey = "${source.name}_${name.lowercase()}_${size}_${mediaType.name}"
            val existingDuration = collected[candidateKey]?.durationMs ?: 0L
            val durationMs = if (mediaType == StatusMediaType.VIDEO && existingDuration <= 0L) {
                extractVideoDuration(docUri, modified, size)
            } else {
                existingDuration
            }
            val item = StatusMediaItem(
                id = "${source.name}_${docUri.toString().hashCode()}",
                uriString = docUri.toString(),
                displayName = name,
                mimeType = mime,
                mediaType = mediaType,
                source = source,
                sizeBytes = size,
                lastModifiedMs = modified,
                durationMs = durationMs,
                isSaved = isNameInSavedIndex(name, mediaType, savedIndex)
            )
            mergeStatusItem(collected, item)
        }
    }

    private fun collectFromMediaStore(
        contentUri: Uri,
        mediaType: StatusMediaType,
        savedIndex: SavedMediaIndex,
        collected: LinkedHashMap<String, StatusMediaItem>
    ) {
        val isVideo = mediaType == StatusMediaType.VIDEO
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.MediaColumns.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.MediaColumns.DATA)
            }
            if (isVideo) {
                add(MediaStore.Video.Media.DURATION)
            }
        }.toTypedArray()

        val pathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.MediaColumns.RELATIVE_PATH
        } else {
            @Suppress("DEPRECATION")
            MediaStore.MediaColumns.DATA
        }
        val selection = "$pathColumn LIKE ?"
        val selectionArgs = arrayOf("%.Statuses%")

        runCatching {
            appContext.contentResolver.query(
                contentUri,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val pathColIdx = cursor.getColumnIndex(pathColumn)
                val durCol = if (isVideo) cursor.getColumnIndex(MediaStore.Video.Media.DURATION) else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: continue
                    val size = cursor.getLong(sizeCol)
                    if (size <= 0L) continue
                    val mime = resolveMimeType(name, cursor.getString(mimeCol))
                    if (classifyStatusMediaType(name, mime) != mediaType) continue
                    val path = if (pathColIdx >= 0) cursor.getString(pathColIdx).orEmpty() else ""
                    val source = when {
                        path.contains("w4b", ignoreCase = true) ||
                            path.contains("WhatsApp Business", ignoreCase = true) -> WhatsAppSource.WHATSAPP_BUSINESS
                        else -> WhatsAppSource.WHATSAPP
                    }
                    val itemUri = Uri.withAppendedPath(contentUri, id.toString())
                    val modifiedMs = cursor.getLong(modCol) * 1000L
                    val durationMs = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    val item = StatusMediaItem(
                        id = "ms_${mediaType.name}_$id",
                        uriString = itemUri.toString(),
                        displayName = name,
                        mimeType = mime,
                        mediaType = mediaType,
                        source = source,
                        sizeBytes = size,
                        lastModifiedMs = modifiedMs,
                        durationMs = durationMs,
                        isSaved = isNameInSavedIndex(name, mediaType, savedIndex)
                    )
                    mergeStatusItem(collected, item)
                }
            }
        }
    }

    private data class SavedMediaIndex(
        val imageNames: Set<String>,
        val videoNames: Set<String>
    )

    private fun queryAlreadySavedNames(): SavedMediaIndex {
        val imageNames = mutableSetOf<String>()
        val videoNames = mutableSetOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            querySavedFromMediaStore(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                "${Environment.DIRECTORY_PICTURES}/$SAVE_FOLDER_NAME",
                imageNames
            )
            querySavedFromMediaStore(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                "${Environment.DIRECTORY_MOVIES}/$SAVE_FOLDER_NAME",
                videoNames
            )
        } else {
            @Suppress("DEPRECATION")
            val picDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                SAVE_FOLDER_NAME
            )
            @Suppress("DEPRECATION")
            val movDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                SAVE_FOLDER_NAME
            )
            runCatching {
                picDir.listFiles()?.forEach { if (it.isFile && it.length() > 0L) imageNames.add(it.name.lowercase()) }
                movDir.listFiles()?.forEach { if (it.isFile && it.length() > 0L) videoNames.add(it.name.lowercase()) }
            }
        }
        return SavedMediaIndex(imageNames = imageNames, videoNames = videoNames)
    }

    private fun querySavedFromMediaStore(
        contentUri: Uri,
        relativeFolder: String,
        target: MutableSet<String>
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val projection = arrayOf(MediaStore.MediaColumns.DISPLAY_NAME)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("$relativeFolder%")
        runCatching {
            appContext.contentResolver.query(contentUri, projection, selection, args, null)?.use { cursor ->
                val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                if (nameCol < 0) return
                while (cursor.moveToNext()) {
                    cursor.getString(nameCol)?.takeIf { it.isNotBlank() }?.let {
                        target.add(it.lowercase())
                    }
                }
            }
        }
    }

    private fun isNameInSavedIndex(
        fileName: String,
        mediaType: StatusMediaType,
        savedIndex: SavedMediaIndex
    ): Boolean {
        val normalized = sanitizeFileName(fileName, mediaType).lowercase()
        return when (mediaType) {
            StatusMediaType.IMAGE -> normalized in savedIndex.imageNames
            StatusMediaType.VIDEO -> normalized in savedIndex.videoNames
        }
    }

    suspend fun loadSavedGalleryItems(): List<StatusMediaItem> = withContext(Dispatchers.IO) {
        querySavedGalleryItemsInternal()
    }

    private fun querySavedGalleryItemsInternal(): List<StatusMediaItem> {
        val collected = mutableListOf<StatusMediaItem>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            querySavedItemsFromMediaStore(
                contentUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                relativeFolder = "${Environment.DIRECTORY_PICTURES}/$SAVE_FOLDER_NAME",
                mediaType = StatusMediaType.IMAGE,
                target = collected
            )
            querySavedItemsFromMediaStore(
                contentUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                relativeFolder = "${Environment.DIRECTORY_MOVIES}/$SAVE_FOLDER_NAME",
                mediaType = StatusMediaType.VIDEO,
                target = collected
            )
        } else {
            @Suppress("DEPRECATION")
            val picDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                SAVE_FOLDER_NAME
            )
            @Suppress("DEPRECATION")
            val movDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                SAVE_FOLDER_NAME
            )
            runCatching {
                picDir.listFiles()?.forEach { file ->
                    if (file.isFile && file.length() > 0L) {
                        val mime = resolveMimeType(file.name, null)
                        if (classifyStatusMediaType(file.name, mime) == StatusMediaType.IMAGE) {
                            collected.add(
                                StatusMediaItem(
                                    id = "saved_img_${file.absolutePath.hashCode()}",
                                    uriString = Uri.fromFile(file).toString(),
                                    displayName = file.name,
                                    mimeType = mime,
                                    mediaType = StatusMediaType.IMAGE,
                                    source = WhatsAppSource.CUSTOM,
                                    sizeBytes = file.length(),
                                    lastModifiedMs = file.lastModified(),
                                    isSaved = true
                                )
                            )
                        }
                    }
                }
                movDir.listFiles()?.forEach { file ->
                    if (file.isFile && file.length() > 0L) {
                        val mime = resolveMimeType(file.name, null)
                        if (classifyStatusMediaType(file.name, mime) == StatusMediaType.VIDEO) {
                            val fileUri = Uri.fromFile(file)
                            collected.add(
                                StatusMediaItem(
                                    id = "saved_vid_${file.absolutePath.hashCode()}",
                                    uriString = fileUri.toString(),
                                    displayName = file.name,
                                    mimeType = mime,
                                    mediaType = StatusMediaType.VIDEO,
                                    source = WhatsAppSource.CUSTOM,
                                    sizeBytes = file.length(),
                                    lastModifiedMs = file.lastModified(),
                                    durationMs = extractVideoDuration(fileUri, file.lastModified(), file.length()),
                                    isSaved = true
                                )
                            )
                        }
                    }
                }
            }
        }
        return collected.sortedWith(
            compareByDescending<StatusMediaItem> { it.lastModifiedMs }
                .thenBy { it.displayName.lowercase() }
        )
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun querySavedItemsFromMediaStore(
        contentUri: Uri,
        relativeFolder: String,
        mediaType: StatusMediaType,
        target: MutableList<StatusMediaItem>
    ) {
        val isVideo = mediaType == StatusMediaType.VIDEO
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            if (isVideo) {
                add(MediaStore.Video.Media.DURATION)
            }
        }.toTypedArray()
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("$relativeFolder%")
        runCatching {
            appContext.contentResolver.query(
                contentUri,
                projection,
                selection,
                args,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val durCol = if (isVideo) cursor.getColumnIndex(MediaStore.Video.Media.DURATION) else -1
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: continue
                    val size = cursor.getLong(sizeCol)
                    if (size <= 0L) continue
                    val mime = resolveMimeType(name, cursor.getString(mimeCol))
                    val itemUri = Uri.withAppendedPath(contentUri, id.toString())
                    val modifiedMs = cursor.getLong(modCol) * 1000L
                    val durationMs = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    target.add(
                        StatusMediaItem(
                            id = "saved_${mediaType.name}_$id",
                            uriString = itemUri.toString(),
                            displayName = name,
                            mimeType = mime,
                            mediaType = mediaType,
                            source = WhatsAppSource.CUSTOM,
                            sizeBytes = size,
                            lastModifiedMs = modifiedMs,
                            durationMs = durationMs,
                            isSaved = true
                        )
                    )
                }
            }
        }
    }

    private fun extractVideoDuration(uri: Uri, modifiedMs: Long, sizeBytes: Long): Long {
        val cacheKey = "${uri}_${modifiedMs}_$sizeBytes"
        durationCache[cacheKey]?.let { return it }

        val retriever = MediaMetadataRetriever()
        val duration = try {
            retriever.setDataSource(appContext, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L)
                ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
        durationCache[cacheKey] = duration
        return duration
    }

    private fun inferSourceFromUri(uri: Uri, requested: WhatsAppSource): WhatsAppSource {
        val decoded = Uri.decode(uri.toString())
        return when {
            decoded.contains("com.whatsapp.w4b", ignoreCase = true) ||
                decoded.contains("WhatsApp Business", ignoreCase = true) -> WhatsAppSource.WHATSAPP_BUSINESS
            decoded.contains("com.whatsapp", ignoreCase = true) ||
                decoded.contains("WhatsApp/Media", ignoreCase = true) -> WhatsAppSource.WHATSAPP
            else -> requested
        }
    }

    private fun getPersistedFolderMap(): Map<WhatsAppSource, String> {
        val map = linkedMapOf<WhatsAppSource, String>()
        WhatsAppSource.entries.forEach { source ->
            val value = prefs.getString("tree_${source.name}", null)
            if (!value.isNullOrBlank()) {
                map[source] = value
            }
        }
        return map
    }

    private fun savePersistedFolderMap(map: Map<WhatsAppSource, String>) {
        prefs.edit().apply {
            WhatsAppSource.entries.forEach { source ->
                val value = map[source]
                if (value.isNullOrBlank()) remove("tree_${source.name}")
                else putString("tree_${source.name}", value)
            }
        }.apply()
    }

    private fun cleanupOldShareCache(shareDir: File) {
        val files = shareDir.listFiles() ?: return
        if (files.size <= MAX_SHARE_CACHE_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_SHARE_CACHE_FILES)
            .forEach { runCatching { it.delete() } }
    }

    companion object {
        const val SAVE_FOLDER_NAME = "FAZA Status Saver"
        const val PICTURES_SAVE_DISPLAY_PATH = "Pictures/FAZA Status Saver/"
        const val MOVIES_SAVE_DISPLAY_PATH = "Movies/FAZA Status Saver/"
        private const val PREFS_NAME = "faza_status_saver_prefs"
        private const val KEY_AUTO_SCAN_ENABLED = "auto_scan_enabled"
        private const val KEY_SELECTED_STATUS_SOURCE = "selected_status_source"
        private const val KEY_DISCLAIMER_ACCEPTED = "disclaimer_accepted"
        private const val SHARE_CACHE_DIR = "status_share"
        private const val EXTERNAL_STORAGE_PROVIDER_AUTHORITY = "com.android.externalstorage.documents"
        private const val COPY_BUFFER_SIZE = 16 * 1024
        private const val MAX_SHARE_CACHE_FILES = 12

        fun sanitizeFileName(rawName: String, mediaType: StatusMediaType): String {
            val cleaned = rawName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
            val defaultExt = if (mediaType == StatusMediaType.VIDEO) "mp4" else "jpg"
            return if (cleaned.isBlank()) {
                "faza_status_${System.currentTimeMillis()}.$defaultExt"
            } else if (!cleaned.contains('.')) {
                "$cleaned.$defaultExt"
            } else {
                cleaned
            }
        }

        fun resolveMimeType(fileName: String, existingMime: String?): String {
            if (!existingMime.isNullOrBlank() && existingMime != "application/octet-stream") {
                return existingMime
            }
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: when (ext) {
                    "jpg", "jpeg" -> "image/jpeg"
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    "gif" -> "image/gif"
                    "heic", "heif" -> "image/heic"
                    "mp4", "m4v" -> "video/mp4"
                    "3gp" -> "video/3gpp"
                    "mkv" -> "video/x-matroska"
                    "webm" -> "video/webm"
                    "mov" -> "video/quicktime"
                    else -> "application/octet-stream"
                }
        }
    }
}
