package com.example.doc

import androidx.compose.runtime.Immutable

enum class DocScanMode(val label: String) {
    PHOTO("Photo"),
    ID_CARD("ID Card"),
    DOCUMENT("Document"),
    BOOK("Book"),
    SIGNATURE("Signature")
}

enum class DocFilterPreset(val label: String, val isEnhancedBadge: Boolean = false) {
    ORIGINAL("Original"),
    AUTO("Auto"),
    VIVID_LIGHT("Vivid Light", isEnhancedBadge = true),
    CONTRAST_BW("Contrast B&W", isEnhancedBadge = true),
    VIBRANT("Vibrant"),
    MAGIC_COLOR("Magic Color"),
    GRAYSCALE("Grayscale")
}

enum class DocSortOption(val label: String) {
    DATE_NEWEST("Date (Newest)"),
    DATE_OLDEST("Date (Oldest)"),
    NAME_ASC("Name (A–Z)"),
    SIZE_DESC("Size (Largest)")
}

enum class DocViewMode(val label: String) {
    LIST("List View"),
    GRID("Grid View"),
    COMPACT("Compact View")
}

enum class DocExportFormat(val label: String) {
    PDF("PDF"),
    IMAGE_JPG("IMAGE (JPG)")
}

enum class DocQualityLevel(val label: String, val jpegQuality: Int, val maxEdgePx: Int) {
    LOW("Low", 46, 1100),
    MEDIUM("Medium", 72, 1650),
    HIGH("High", 92, 2400)
}

@Immutable
data class DocPointF(
    val x: Float,
    val y: Float
)

/**
 * Normalized 4-corner quadrilateral (0f..1f in image coordinates) for perspective border cropping.
 */
@Immutable
data class DocCropQuad(
    val topLeft: DocPointF = DocPointF(0.04f, 0.04f),
    val topRight: DocPointF = DocPointF(0.96f, 0.04f),
    val bottomRight: DocPointF = DocPointF(0.96f, 0.96f),
    val bottomLeft: DocPointF = DocPointF(0.04f, 0.96f)
) {
    companion object {
        val FULL = DocCropQuad(
            topLeft = DocPointF(0f, 0f),
            topRight = DocPointF(1f, 0f),
            bottomRight = DocPointF(1f, 1f),
            bottomLeft = DocPointF(0f, 1f)
        )

        val DEFAULT_MARGIN = DocCropQuad(
            topLeft = DocPointF(0.05f, 0.05f),
            topRight = DocPointF(0.95f, 0.05f),
            bottomRight = DocPointF(0.95f, 0.95f),
            bottomLeft = DocPointF(0.05f, 0.95f)
        )
    }

    fun isFullFrame(): Boolean {
        return topLeft.x <= 0.005f && topLeft.y <= 0.005f &&
            topRight.x >= 0.995f && topRight.y <= 0.005f &&
            bottomRight.x >= 0.995f && bottomRight.y >= 0.995f &&
            bottomLeft.x <= 0.005f && bottomLeft.y >= 0.995f
    }
}

@Immutable
data class FazaDocPage(
    val id: String,
    val originalPath: String,
    val processedPath: String,
    val filter: DocFilterPreset = DocFilterPreset.VIVID_LIGHT,
    val enhancement: Float = 0.5f,      // 0f..1f (0.5f = Auto)
    val darkness: Float = 0.5f,         // 0f..1f (0.5f = Auto)
    val shadowRemoval: Float = 0f,      // 0f..1f (0f = None)
    val rotationDegrees: Int = 0,
    val cropQuad: DocCropQuad = DocCropQuad.FULL,
    val sizeBytes: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Immutable
data class FazaDocItem(
    val id: String,
    val title: String,
    val folderName: String = "All Documents",
    val pages: List<FazaDocPage> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val isNew: Boolean = true,
    val scanMode: DocScanMode = DocScanMode.DOCUMENT
) {
    val pageCount: Int get() = pages.size
    val totalSizeBytes: Long get() = pages.sumOf { it.sizeBytes }
    val coverPath: String? get() = pages.firstOrNull()?.processedPath ?: pages.firstOrNull()?.originalPath
}

@Immutable
data class DocShareOptions(
    val format: DocExportFormat = DocExportFormat.PDF,
    val passwordProtected: Boolean = false,
    val password: String = "",
    val searchableOcr: Boolean = false,
    val createLongImage: Boolean = false,
    val createZip: Boolean = false,
    val highCompression: Boolean = false,
    val qualityLevel: DocQualityLevel = DocQualityLevel.HIGH
)

enum class FazaDocRoute {
    LIBRARY,
    DOC_DETAIL,
    CAMERA_SCAN,
    CROP_ADJUST,
    PAGE_EDITOR,
    PAGE_VIEWER
}

@Immutable
data class FazaDocUiState(
    val documents: List<FazaDocItem> = emptyList(),
    val folders: List<String> = listOf("All Documents", "Invoices", "ID Cards", "Personal"),
    val selectedFolder: String = "All Documents",
    val searchQuery: String = "",
    val sortOption: DocSortOption = DocSortOption.DATE_NEWEST,
    val viewMode: DocViewMode = DocViewMode.LIST,
    val showCropAfterCapture: Boolean = true,
    val defaultFilter: DocFilterPreset = DocFilterPreset.VIVID_LIGHT,
    val scanMode: DocScanMode = DocScanMode.DOCUMENT,
    val activeRoute: FazaDocRoute = FazaDocRoute.LIBRARY,
    val activeDocId: String? = null,
    val activePageIndex: Int = 0,
    val pendingCapturePath: String? = null,
    val pendingCaptureDocName: String = "",
    val pendingCropQuad: DocCropQuad = DocCropQuad.DEFAULT_MARGIN,
    val pendingFilter: DocFilterPreset = DocFilterPreset.VIVID_LIGHT,
    val pendingRotation: Int = 0,
    val isBusy: Boolean = false,
    val busyMessage: String? = null,
    val statusToast: String? = null
) {
    val activeDocument: FazaDocItem?
        get() = documents.firstOrNull { it.id == activeDocId }
}

fun formatDocSize(bytes: Long): String {
    if (bytes <= 0L) return "0 kB"
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) {
        String.format(java.util.Locale.US, "%.2f MB", kb / 1024.0)
    } else {
        String.format(java.util.Locale.US, "%.0f kB", kb.coerceAtLeast(1.0))
    }
}

fun formatRelativeDocTime(timestampMillis: Long): String {
    val diff = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
    val mins = diff / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    val weeks = days / 7L
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> "$mins min ago"
        hours < 24L -> if (hours == 1L) "1 hour ago" else "$hours hours ago"
        days < 7L -> if (days == 1L) "1 day ago" else "$days days ago"
        weeks < 5L -> if (weeks == 1L) "1 week ago" else "$weeks weeks ago"
        else -> {
            val fmt = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US)
            fmt.format(java.util.Date(timestampMillis))
        }
    }
}
