package com.example.statussaver

import android.net.Uri

enum class StatusMediaType(val label: String) {
    IMAGE("Photo"),
    VIDEO("Video")
}

enum class WhatsAppSource(
    val displayName: String,
    val shortBadge: String,
    val packageName: String,
    val displayFolderPath: String,
    val relativeStatusesPath: String
) {
    WHATSAPP(
        displayName = "WhatsApp",
        shortBadge = "WA",
        packageName = "com.whatsapp",
        displayFolderPath = "Internal Storage/Android/media/com.whatsapp/WhatsApp/Media/.Statuses/",
        relativeStatusesPath = "Android/media/com.whatsapp/WhatsApp/Media/.Statuses"
    ),
    WHATSAPP_BUSINESS(
        displayName = "WhatsApp Business",
        shortBadge = "WA Business",
        packageName = "com.whatsapp.w4b",
        displayFolderPath = "Internal Storage/Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses/",
        relativeStatusesPath = "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses"
    ),
    CUSTOM(
        displayName = "Custom Folder",
        shortBadge = "Folder",
        packageName = "",
        displayFolderPath = "Selected folder",
        relativeStatusesPath = ""
    )
}

enum class StatusSourcePermissionState {
    GRANTED,
    NOT_GRANTED,
    REVOKED,
    FOLDER_MISSING,
    APP_NOT_INSTALLED
}

enum class StatusSourceTab(val label: String) {
    ALL("All Statuses"),
    WHATSAPP("WhatsApp"),
    WHATSAPP_BUSINESS("WhatsApp Business");

    fun toWhatsAppSourceOrNull(): WhatsAppSource? = when (this) {
        WHATSAPP -> WhatsAppSource.WHATSAPP
        WHATSAPP_BUSINESS -> WhatsAppSource.WHATSAPP_BUSINESS
        ALL -> null
    }
}

enum class StatusMediaFilter(val label: String) {
    ALL("All Media"),
    IMAGES("Photos"),
    VIDEOS("Videos")
}

enum class StatusMainTab {
    RECENT,
    SAVED
}

data class StatusMediaItem(
    val id: String,
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val mediaType: StatusMediaType,
    val source: WhatsAppSource,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val durationMs: Long = 0L,
    val isSaved: Boolean = false
) {
    val uri: Uri get() = Uri.parse(uriString)

    val extensionLabel: String
        get() = displayName.substringAfterLast('.', "")
            .uppercase()
            .take(5)
            .ifBlank { if (mediaType == StatusMediaType.VIDEO) "MP4" else "JPG" }

    val dedupeKey: String
        get() = "${source.name}_${displayName.lowercase()}_${sizeBytes}_${mediaType.name}"
}

sealed class StatusSaveResult {
    data class Saved(val destinationFolder: String, val displayName: String) : StatusSaveResult()
    data class AlreadySaved(val destinationFolder: String, val displayName: String) : StatusSaveResult()
    data class Error(val message: String) : StatusSaveResult()
}

data class StatusSaverUiState(
    val items: List<StatusMediaItem> = emptyList(),
    val isScanning: Boolean = false,
    val hasScannedOnce: Boolean = false,
    val selectedSource: WhatsAppSource = WhatsAppSource.WHATSAPP,
    val selectedSourceTab: StatusSourceTab = StatusSourceTab.ALL,
    val selectedMediaFilter: StatusMediaFilter = StatusMediaFilter.ALL,
    val selectedMainTab: StatusMainTab = StatusMainTab.RECENT,
    val savedGalleryItems: List<StatusMediaItem> = emptyList(),
    val isDisclaimerAccepted: Boolean = false,
    val connectedSources: Set<WhatsAppSource> = emptySet(),
    val revokedSources: Set<WhatsAppSource> = emptySet(),
    val missingFolderSources: Set<WhatsAppSource> = emptySet(),
    val installedSources: Set<WhatsAppSource> = setOf(WhatsAppSource.WHATSAPP, WhatsAppSource.WHATSAPP_BUSINESS),
    val connectedFolderPaths: Map<WhatsAppSource, String> = emptyMap(),
    val directAccessAvailable: Boolean = false,
    val autoScanEnabled: Boolean = true,
    val isAutoScanWatching: Boolean = false,
    val lastScannedAtMs: Long = 0L,
    val newlyDetectedKeys: Set<String> = emptySet(),
    val savingItemIds: Set<String> = emptySet(),
    val statusMessage: String? = null
) {
    val allStatusCount: Int get() = items.size

    val whatsAppCount: Int
        get() = items.count { it.source == WhatsAppSource.WHATSAPP }

    val whatsAppBusinessCount: Int
        get() = items.count { it.source == WhatsAppSource.WHATSAPP_BUSINESS }

    fun countForSource(source: WhatsAppSource): Int = when (source) {
        WhatsAppSource.WHATSAPP -> whatsAppCount
        WhatsAppSource.WHATSAPP_BUSINESS -> whatsAppBusinessCount
        WhatsAppSource.CUSTOM -> items.count { it.source == WhatsAppSource.CUSTOM }
    }

    fun permissionStateFor(source: WhatsAppSource): StatusSourcePermissionState = when {
        source in connectedSources -> StatusSourcePermissionState.GRANTED
        source in revokedSources -> StatusSourcePermissionState.REVOKED
        source in missingFolderSources -> StatusSourcePermissionState.FOLDER_MISSING
        source != WhatsAppSource.CUSTOM && source !in installedSources -> StatusSourcePermissionState.APP_NOT_INSTALLED
        else -> StatusSourcePermissionState.NOT_GRANTED
    }

    val activeSourcePermissionState: StatusSourcePermissionState
        get() = permissionStateFor(selectedSource)

    val itemsForSelectedSource: List<StatusMediaItem>
        get() = when (selectedSourceTab) {
            StatusSourceTab.ALL -> items
            StatusSourceTab.WHATSAPP -> items.filter { it.source == WhatsAppSource.WHATSAPP }
            StatusSourceTab.WHATSAPP_BUSINESS -> items.filter { it.source == WhatsAppSource.WHATSAPP_BUSINESS }
        }

    val imageCountForSource: Int
        get() = itemsForSelectedSource.count { it.mediaType == StatusMediaType.IMAGE }

    val videoCountForSource: Int
        get() = itemsForSelectedSource.count { it.mediaType == StatusMediaType.VIDEO }

    val totalImageCount: Int
        get() = items.count { it.mediaType == StatusMediaType.IMAGE }

    val totalVideoCount: Int
        get() = items.count { it.mediaType == StatusMediaType.VIDEO }

    val displayedItems: List<StatusMediaItem>
        get() = when (selectedMediaFilter) {
            StatusMediaFilter.ALL -> itemsForSelectedSource
            StatusMediaFilter.IMAGES -> itemsForSelectedSource.filter { it.mediaType == StatusMediaType.IMAGE }
            StatusMediaFilter.VIDEOS -> itemsForSelectedSource.filter { it.mediaType == StatusMediaType.VIDEO }
        }

    val allSavedItems: List<StatusMediaItem>
        get() = (savedGalleryItems + items.filter { it.isSaved })
            .distinctBy { "${it.displayName.lowercase()}_${it.mediaType.name}" }
            .sortedWith(
                compareByDescending<StatusMediaItem> { it.lastModifiedMs }
                    .thenBy { it.displayName.lowercase() }
            )

    val displayedSavedItems: List<StatusMediaItem>
        get() = when (selectedMediaFilter) {
            StatusMediaFilter.ALL -> allSavedItems
            StatusMediaFilter.IMAGES -> allSavedItems.filter { it.mediaType == StatusMediaType.IMAGE }
            StatusMediaFilter.VIDEOS -> allSavedItems.filter { it.mediaType == StatusMediaType.VIDEO }
        }

    val activeFilterAllCount: Int
        get() = if (selectedMainTab == StatusMainTab.SAVED) allSavedItems.size else itemsForSelectedSource.size

    val activeFilterImageCount: Int
        get() = if (selectedMainTab == StatusMainTab.SAVED) {
            allSavedItems.count { it.mediaType == StatusMediaType.IMAGE }
        } else {
            imageCountForSource
        }

    val activeFilterVideoCount: Int
        get() = if (selectedMainTab == StatusMainTab.SAVED) {
            allSavedItems.count { it.mediaType == StatusMediaType.VIDEO }
        } else {
            videoCountForSource
        }

    val hasAnyAccess: Boolean
        get() = connectedSources.isNotEmpty() || directAccessAvailable || items.isNotEmpty()

    val hasAccessForSelectedSource: Boolean
        get() = when (selectedSourceTab) {
            StatusSourceTab.ALL -> hasAnyAccess
            StatusSourceTab.WHATSAPP ->
                WhatsAppSource.WHATSAPP in connectedSources || whatsAppCount > 0
            StatusSourceTab.WHATSAPP_BUSINESS ->
                WhatsAppSource.WHATSAPP_BUSINESS in connectedSources || whatsAppBusinessCount > 0
        }
}

fun formatStatusDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "0:00"
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(1L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

fun classifyStatusMediaType(fileName: String, mimeType: String?): StatusMediaType? {
    val cleanName = fileName.trim()
    if (cleanName.isEmpty() || cleanName.startsWith(".")) return null
    val ext = cleanName.substringAfterLast('.', "").lowercase()
    val mime = mimeType?.lowercase().orEmpty()
    return when {
        ext in IMAGE_EXTENSIONS || mime.startsWith("image/") -> StatusMediaType.IMAGE
        ext in VIDEO_EXTENSIONS || mime.startsWith("video/") -> StatusMediaType.VIDEO
        else -> null
    }
}

private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp")
private val VIDEO_EXTENSIONS = setOf("mp4", "3gp", "mkv", "webm", "mov", "m4v", "avi")
