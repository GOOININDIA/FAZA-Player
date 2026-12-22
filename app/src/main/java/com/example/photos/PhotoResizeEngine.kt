package com.example.photos

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

enum class PhotoOutputFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val supportsQuality: Boolean
) {
    JPG("JPG", "jpg", "image/jpeg", true),
    PNG("PNG", "png", "image/png", false),
    WEBP("WebP", "webp", "image/webp", true);

    companion object {
        fun fromMimeOrName(mimeType: String, displayName: String): PhotoOutputFormat {
            val lowerMime = mimeType.lowercase(Locale.US)
            val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
            return when {
                lowerMime.contains("png") || ext == "png" -> PNG
                lowerMime.contains("webp") || ext == "webp" -> WEBP
                else -> JPG
            }
        }
    }
}

enum class ResolutionPreset(
    val label: String,
    val longEdgePx: Int
) {
    P480("480p", 854),
    P720("720p", 1280),
    P1080("1080p", 1920),
    K2("2K", 2560),
    K4("4K", 3840)
}

val PHOTO_SCALE_PERCENTAGES: List<Int> = listOf(25, 50, 75, 100, 150, 200)

enum class TargetFileSizeUnit(
    val label: String,
    val bytesPerUnit: Long
) {
    KB("KB", 1024L),
    MB("MB", 1024L * 1024L)
}

data class FileSizePreset(
    val label: String,
    val valueText: String,
    val unit: TargetFileSizeUnit
)

val PHOTO_TARGET_SIZE_PRESETS: List<FileSizePreset> = listOf(
    FileSizePreset("50 KB", "50", TargetFileSizeUnit.KB),
    FileSizePreset("100 KB", "100", TargetFileSizeUnit.KB),
    FileSizePreset("200 KB", "200", TargetFileSizeUnit.KB),
    FileSizePreset("500 KB", "500", TargetFileSizeUnit.KB),
    FileSizePreset("1 MB", "1", TargetFileSizeUnit.MB),
    FileSizePreset("2 MB", "2", TargetFileSizeUnit.MB),
    FileSizePreset("5 MB", "5", TargetFileSizeUnit.MB)
)

data class PhotoSourceInfo(
    val uri: Uri,
    val displayName: String,
    val originalWidth: Int,
    val originalHeight: Int,
    val originalSizeBytes: Long,
    val mimeType: String,
    val detectedFormat: PhotoOutputFormat,
    val exifOrientation: Int
)

data class ResizedPreviewResult(
    val previewFile: File,
    val width: Int,
    val height: Int,
    val estimatedSizeBytes: Long,
    val format: PhotoOutputFormat,
    val quality: Int,
    val targetFileSizeBytes: Long? = null,
    val reachedTargetFileSize: Boolean = true
)

data class SavedResizedPhotoResult(
    val savedUri: Uri,
    val shareFile: File,
    val displayName: String,
    val folderDisplayPath: String,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val mimeType: String
)

enum class ResizeSizingMode {
    ORIGINAL,
    PRESET,
    PERCENT,
    CUSTOM
}

object PhotoResizeEngine {

    const val MIN_DIMENSION_PX = 16
    const val MAX_DIMENSION_PX = 7680
    const val MAX_TOTAL_PIXELS = 34_000_000L // ~34MP ceiling prevents OOM across Android 7+ devices
    const val MIN_TARGET_FILE_SIZE_BYTES = 5L * 1024L // 5 KB minimum target
    const val MAX_TARGET_FILE_SIZE_BYTES = 50L * 1024L * 1024L // 50 MB maximum target
    const val RESIZED_RELATIVE_PATH = "Pictures/FAZA Player/Resized Photos"
    private const val SHARE_CACHE_DIR_NAME = "photo_resize_share"
    private const val NOTIFICATION_CHANNEL_ID = "faza_photo_resize_channel"

    /**
     * Sanitizes decimal file-size input (digits and at most one decimal point, max 2 decimal places).
     */
    fun sanitizeFileSizeInput(raw: String): String {
        val normalized = raw.replace(',', '.')
        val sb = StringBuilder()
        var hasDot = false
        var decimals = 0
        for (ch in normalized) {
            when {
                ch.isDigit() -> {
                    if (hasDot) {
                        if (decimals < 2) {
                            sb.append(ch)
                            decimals++
                        }
                    } else if (sb.length < 5) {
                        sb.append(ch)
                    }
                }
                ch == '.' && !hasDot -> {
                    if (sb.isEmpty()) sb.append('0')
                    sb.append('.')
                    hasDot = true
                }
            }
        }
        return sb.toString()
    }

    /**
     * Parses a user-entered KB or MB string into a safely clamped target byte budget.
     * Returns null when blank, non-numeric, or <= 0.
     */
    fun parseTargetFileSizeBytes(rawInput: String, unit: TargetFileSizeUnit): Long? {
        val cleaned = rawInput.trim().replace(',', '.')
        val value = cleaned.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value <= 0.0) return null
        val rawBytes = (value * unit.bytesPerUnit.toDouble()).roundToLong()
        return rawBytes.coerceIn(MIN_TARGET_FILE_SIZE_BYTES, MAX_TARGET_FILE_SIZE_BYTES)
    }

    /**
     * Formats a byte count cleanly back into an editable numeric string for the selected unit.
     */
    fun formatValueForUnit(bytes: Long, unit: TargetFileSizeUnit): String {
        val clamped = bytes.coerceIn(MIN_TARGET_FILE_SIZE_BYTES, MAX_TARGET_FILE_SIZE_BYTES)
        val value = clamped.toDouble() / unit.bytesPerUnit.toDouble()
        return if (unit == TargetFileSizeUnit.KB) {
            if (value >= 10.0) value.roundToInt().toString()
            else String.format(Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    /**
     * Scales (width, height) proportionally by a factor in (0.0, 1.0], keeping safe pixel bounds.
     */
    fun computeScaledDimensionsForFactor(
        baseWidth: Int,
        baseHeight: Int,
        scaleFactor: Double
    ): Pair<Int, Int> {
        val factor = scaleFactor.coerceIn(0.05, 1.0)
        val w = (baseWidth.coerceAtLeast(1) * factor).roundToInt().coerceAtLeast(MIN_DIMENSION_PX)
        val h = (baseHeight.coerceAtLeast(1) * factor).roundToInt().coerceAtLeast(MIN_DIMENSION_PX)
        return clampDimensionsSafely(w, h)
    }

    /**
     * Resolves target (width, height) for a specific photo under the active single/batch sizing rule.
     * Preserves each photo's own aspect ratio and orientation for ORIGINAL, PRESET, PERCENT, and locked CUSTOM.
     */
    fun resolveTargetDimensionsForPhoto(
        source: PhotoSourceInfo,
        sizingMode: ResizeSizingMode,
        preset: ResolutionPreset?,
        scalePercent: Int?,
        customWidth: Int,
        customHeight: Int,
        maintainAspectRatio: Boolean
    ): Pair<Int, Int> {
        return when (sizingMode) {
            ResizeSizingMode.ORIGINAL -> source.originalWidth to source.originalHeight
            ResizeSizingMode.PRESET -> {
                if (preset != null) {
                    dimensionsForPreset(source.originalWidth, source.originalHeight, preset)
                } else {
                    source.originalWidth to source.originalHeight
                }
            }
            ResizeSizingMode.PERCENT -> {
                if (scalePercent != null) {
                    dimensionsForPercentage(source.originalWidth, source.originalHeight, scalePercent)
                } else {
                    source.originalWidth to source.originalHeight
                }
            }
            ResizeSizingMode.CUSTOM -> {
                val safeCustomW = customWidth.coerceAtLeast(MIN_DIMENSION_PX)
                val safeCustomH = customHeight.coerceAtLeast(MIN_DIMENSION_PX)
                if (maintainAspectRatio) {
                    val linkedH = heightForLockedWidth(safeCustomW, source.originalWidth, source.originalHeight)
                    clampDimensionsSafely(safeCustomW, linkedH)
                } else {
                    clampDimensionsSafely(safeCustomW, safeCustomH)
                }
            }
        }
    }

    /**
     * Pure calculation helper: computes target (width, height) for a resolution preset
     * while preserving exact aspect ratio and orientation (landscape vs portrait).
     */
    fun dimensionsForPreset(
        originalWidth: Int,
        originalHeight: Int,
        preset: ResolutionPreset
    ): Pair<Int, Int> {
        val safeW = originalWidth.coerceAtLeast(1)
        val safeH = originalHeight.coerceAtLeast(1)
        val aspect = safeW.toDouble() / safeH.toDouble()
        val rawPair = if (safeW >= safeH) {
            val w = preset.longEdgePx
            val h = (w / aspect).roundToInt().coerceAtLeast(MIN_DIMENSION_PX)
            w to h
        } else {
            val h = preset.longEdgePx
            val w = (h * aspect).roundToInt().coerceAtLeast(MIN_DIMENSION_PX)
            w to h
        }
        return clampDimensionsSafely(rawPair.first, rawPair.second)
    }

    /**
     * Pure calculation helper: computes target (width, height) for a percentage scale (25%..200%).
     */
    fun dimensionsForPercentage(
        originalWidth: Int,
        originalHeight: Int,
        percent: Int
    ): Pair<Int, Int> {
        val factor = percent.coerceIn(10, 400) / 100.0
        val w = (originalWidth.coerceAtLeast(1) * factor).roundToInt()
        val h = (originalHeight.coerceAtLeast(1) * factor).roundToInt()
        return clampDimensionsSafely(w, h)
    }

    /**
     * Computes matching height when width changes with aspect ratio locked.
     */
    fun heightForLockedWidth(
        newWidth: Int,
        originalWidth: Int,
        originalHeight: Int
    ): Int {
        if (originalWidth <= 0 || originalHeight <= 0) return newWidth.coerceIn(MIN_DIMENSION_PX, MAX_DIMENSION_PX)
        val ratio = originalHeight.toDouble() / originalWidth.toDouble()
        return (newWidth.coerceAtLeast(1) * ratio).roundToInt().coerceIn(MIN_DIMENSION_PX, MAX_DIMENSION_PX)
    }

    /**
     * Computes matching width when height changes with aspect ratio locked.
     */
    fun widthForLockedHeight(
        newHeight: Int,
        originalWidth: Int,
        originalHeight: Int
    ): Int {
        if (originalWidth <= 0 || originalHeight <= 0) return newHeight.coerceIn(MIN_DIMENSION_PX, MAX_DIMENSION_PX)
        val ratio = originalWidth.toDouble() / originalHeight.toDouble()
        return (newHeight.coerceAtLeast(1) * ratio).roundToInt().coerceIn(MIN_DIMENSION_PX, MAX_DIMENSION_PX)
    }

    /**
     * Clamps width & height to safe bounds and caps total pixel count to prevent OutOfMemoryError.
     */
    fun clampDimensionsSafely(width: Int, height: Int): Pair<Int, Int> {
        var w = width.coerceIn(MIN_DIMENSION_PX, MAX_DIMENSION_PX)
        var h = height.coerceIn(MIN_DIMENSION_PX, MAX_DIMENSION_PX)
        val totalPixels = w.toLong() * h.toLong()
        if (totalPixels > MAX_TOTAL_PIXELS) {
            val scale = sqrt(MAX_TOTAL_PIXELS.toDouble() / totalPixels.toDouble())
            w = (w * scale).toInt().coerceAtLeast(MIN_DIMENSION_PX)
            h = (h * scale).toInt().coerceAtLeast(MIN_DIMENSION_PX)
        }
        return w to h
    }

    /**
     * Generates a clean, collision-resistant filename that never overwrites originals.
     */
    fun buildUniqueOutputFileName(
        originalDisplayName: String,
        targetWidth: Int,
        targetHeight: Int,
        format: PhotoOutputFormat,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val rawBase = originalDisplayName.substringBeforeLast('.', originalDisplayName)
        val sanitizedBase = rawBase
            .replace(Regex("[^A-Za-z0-9_-]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "photo" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(nowMillis))
        return "FAZA_${sanitizedBase}_${targetWidth}x${targetHeight}_$stamp.${format.extension}"
    }

    /**
     * Computes an optimal power-of-two BitmapFactory inSampleSize to decode efficiently
     * without exhausting heap memory while retaining enough detail for target dimensions.
     */
    fun calculateSafeInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        targetWidth: Int,
        targetHeight: Int
    ): Int {
        var sampleSize = 1
        if (rawWidth <= 0 || rawHeight <= 0) return 1
        // Never decode more than ~24MP into intermediate source RAM
        val maxDecodePixels = 24_000_000L
        while (
            ((rawWidth / (sampleSize * 2)) >= targetWidth &&
                (rawHeight / (sampleSize * 2)) >= targetHeight) ||
            ((rawWidth.toLong() / sampleSize) * (rawHeight.toLong() / sampleSize) > maxDecodePixels)
        ) {
            sampleSize *= 2
            if (sampleSize >= 32) break
        }
        return sampleSize.coerceAtLeast(1)
    }

    suspend fun inspectPhoto(context: Context, uri: Uri): PhotoSourceInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var displayName = "photo.jpg"
            var sizeBytes = 0L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
            }
            if (sizeBytes <= 0L) {
                runCatching {
                    resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                        if (afd.length > 0L) sizeBytes = afd.length
                    }
                }
            }

            val mimeType = resolver.getType(uri).orEmpty().ifBlank { "image/jpeg" }
            val exifOrientation = runCatching {
                resolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }
            }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val rotated90or270 = exifOrientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                exifOrientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                exifOrientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                exifOrientation == ExifInterface.ORIENTATION_TRANSVERSE

            val uprightWidth = if (rotated90or270) bounds.outHeight else bounds.outWidth
            val uprightHeight = if (rotated90or270) bounds.outWidth else bounds.outHeight

            PhotoSourceInfo(
                uri = uri,
                displayName = displayName,
                originalWidth = uprightWidth,
                originalHeight = uprightHeight,
                originalSizeBytes = sizeBytes,
                mimeType = mimeType,
                detectedFormat = PhotoOutputFormat.fromMimeOrName(mimeType, displayName),
                exifOrientation = exifOrientation
            )
        }.getOrNull()
    }

    /**
     * Generates a resized image in the private share cache directory so both live preview
     * and exact output file size are 100% accurate before the user taps Save or Share.
     */
    suspend fun generatePreview(
        context: Context,
        source: PhotoSourceInfo,
        targetWidth: Int,
        targetHeight: Int,
        format: PhotoOutputFormat,
        quality: Int
    ): ResizedPreviewResult? = withContext(Dispatchers.IO) {
        val (safeW, safeH) = clampDimensionsSafely(targetWidth, targetHeight)
        val safeQuality = if (format.supportsQuality) quality.coerceIn(10, 100) else 100
        val cacheDir = ensureShareCacheDir(context)
        cleanupOldPreviewFiles(cacheDir)
        val previewFile = File(
            cacheDir,
            "preview_${System.currentTimeMillis()}_${safeW}x${safeH}_${safeQuality}.${format.extension}"
        )
        val writtenBytes = renderResizedToFile(
            context = context,
            source = source,
            targetWidth = safeW,
            targetHeight = safeH,
            format = format,
            quality = safeQuality,
            destFile = previewFile
        )
        if (writtenBytes <= 0L || !previewFile.exists()) {
            previewFile.delete()
            return@withContext null
        }
        ResizedPreviewResult(
            previewFile = previewFile,
            width = safeW,
            height = safeH,
            estimatedSizeBytes = writtenBytes,
            format = format,
            quality = safeQuality
        )
    }

    /**
     * Generates a resized preview optimized to fit at or below [targetFileSizeBytes] (KB / MB).
     * For JPG/WebP: binary-searches quality first to retain full resolution, then progressively
     * scales dimensions while preserving aspect ratio if required to reach tiny KB targets.
     * For PNG (lossless): binary-searches aspect-preserving dimensions to fit within the byte budget.
     */
    suspend fun generatePreviewForTargetSize(
        context: Context,
        source: PhotoSourceInfo,
        maxWidth: Int,
        maxHeight: Int,
        format: PhotoOutputFormat,
        targetFileSizeBytes: Long
    ): ResizedPreviewResult? = withContext(Dispatchers.IO) {
        val (safeMaxW, safeMaxH) = clampDimensionsSafely(maxWidth, maxHeight)
        val targetBytes = targetFileSizeBytes.coerceIn(MIN_TARGET_FILE_SIZE_BYTES, MAX_TARGET_FILE_SIZE_BYTES)
        val cacheDir = ensureShareCacheDir(context)
        cleanupOldPreviewFiles(cacheDir)

        val solved = renderOptimizedForTargetBytes(
            context = context,
            source = source,
            maxWidth = safeMaxW,
            maxHeight = safeMaxH,
            format = format,
            targetBytes = targetBytes
        ) ?: return@withContext null

        val previewFile = File(
            cacheDir,
            "preview_${System.currentTimeMillis()}_${solved.width}x${solved.height}_${solved.quality}.${format.extension}"
        )
        val ok = runCatching {
            FileOutputStream(previewFile).use { fos ->
                fos.write(solved.bytes)
                fos.flush()
            }
            previewFile.exists() && previewFile.length() > 0L
        }.getOrDefault(false)

        if (!ok) {
            previewFile.delete()
            return@withContext null
        }

        ResizedPreviewResult(
            previewFile = previewFile,
            width = solved.width,
            height = solved.height,
            estimatedSizeBytes = previewFile.length(),
            format = format,
            quality = solved.quality,
            targetFileSizeBytes = targetBytes,
            reachedTargetFileSize = previewFile.length() <= targetBytes
        )
    }

    /**
     * Saves the resized photo to "Pictures/FAZA Player/Resized Photos" with a unique filename,
     * never modifying the original image, and stages a FileProvider-ready copy for instant sharing.
     */
    suspend fun saveResizedPhoto(
        context: Context,
        source: PhotoSourceInfo,
        targetWidth: Int,
        targetHeight: Int,
        format: PhotoOutputFormat,
        quality: Int,
        cachedPreview: ResizedPreviewResult? = null,
        targetFileSizeBytes: Long? = null,
        showNotification: Boolean = true
    ): Result<SavedResizedPhotoResult> = withContext(Dispatchers.IO) {
        runCatching {
            val (safeW, safeH) = clampDimensionsSafely(targetWidth, targetHeight)
            val safeQuality = if (format.supportsQuality) quality.coerceIn(10, 100) else 100
            val clampedTargetBytes = targetFileSizeBytes?.coerceIn(
                MIN_TARGET_FILE_SIZE_BYTES,
                MAX_TARGET_FILE_SIZE_BYTES
            )

            val shareDir = ensureShareCacheDir(context)

            val canReusePreview = cachedPreview != null &&
                cachedPreview.format == format &&
                cachedPreview.targetFileSizeBytes == clampedTargetBytes &&
                cachedPreview.previewFile.exists() &&
                cachedPreview.previewFile.length() > 0L &&
                (clampedTargetBytes != null ||
                    (cachedPreview.width == safeW &&
                        cachedPreview.height == safeH &&
                        cachedPreview.quality == safeQuality))

            val finalWidth: Int
            val finalHeight: Int
            val fileName: String
            val stagedShareFile: File

            if (canReusePreview && cachedPreview != null) {
                val preview = cachedPreview
                finalWidth = preview.width
                finalHeight = preview.height
                fileName = buildUniqueOutputFileName(
                    originalDisplayName = source.displayName,
                    targetWidth = finalWidth,
                    targetHeight = finalHeight,
                    format = format
                )
                stagedShareFile = File(shareDir, fileName)
                preview.previewFile.copyTo(stagedShareFile, overwrite = true)
            } else if (clampedTargetBytes != null) {
                val solved = renderOptimizedForTargetBytes(
                    context = context,
                    source = source,
                    maxWidth = safeW,
                    maxHeight = safeH,
                    format = format,
                    targetBytes = clampedTargetBytes
                ) ?: error("Failed to optimize photo for target file size")
                finalWidth = solved.width
                finalHeight = solved.height
                fileName = buildUniqueOutputFileName(
                    originalDisplayName = source.displayName,
                    targetWidth = finalWidth,
                    targetHeight = finalHeight,
                    format = format
                )
                stagedShareFile = File(shareDir, fileName)
                FileOutputStream(stagedShareFile).use { fos ->
                    fos.write(solved.bytes)
                    fos.flush()
                }
            } else {
                finalWidth = safeW
                finalHeight = safeH
                fileName = buildUniqueOutputFileName(
                    originalDisplayName = source.displayName,
                    targetWidth = finalWidth,
                    targetHeight = finalHeight,
                    format = format
                )
                stagedShareFile = File(shareDir, fileName)
                val bytes = renderResizedToFile(
                    context = context,
                    source = source,
                    targetWidth = finalWidth,
                    targetHeight = finalHeight,
                    format = format,
                    quality = safeQuality,
                    destFile = stagedShareFile
                )
                if (bytes <= 0L) error("Failed to render resized image")
            }

            val finalSizeBytes = stagedShareFile.length()
            val savedUri = persistToPicturesFolder(
                context = context,
                sourceFile = stagedShareFile,
                fileName = fileName,
                mimeType = format.mimeType
            )

            if (showNotification) {
                showSavedNotification(
                    context = context,
                    fileName = fileName,
                    width = finalWidth,
                    height = finalHeight,
                    fileSizeBytes = finalSizeBytes
                )
            }

            SavedResizedPhotoResult(
                savedUri = savedUri,
                shareFile = stagedShareFile,
                displayName = fileName,
                folderDisplayPath = RESIZED_RELATIVE_PATH,
                width = finalWidth,
                height = finalHeight,
                fileSizeBytes = finalSizeBytes,
                mimeType = format.mimeType
            )
        }
    }

    /**
     * Stages the original photo into the FileProvider cache directory so users can share
     * the untouched original image reliably across all Android share targets.
     */
    suspend fun stageOriginalForShare(
        context: Context,
        source: PhotoSourceInfo
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val shareDir = ensureShareCacheDir(context)
            val ext = source.displayName.substringAfterLast('.', source.detectedFormat.extension)
                .lowercase(Locale.US)
                .takeIf { it in setOf("jpg", "jpeg", "png", "webp") }
                ?: source.detectedFormat.extension
            val cleanBase = source.displayName.substringBeforeLast('.', "original")
                .replace(Regex("[^A-Za-z0-9_-]+"), "_")
                .trim('_')
                .take(28)
                .ifBlank { "original" }
            val outFile = File(shareDir, "ORIG_${cleanBase}_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(source.uri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            outFile.takeIf { it.exists() && it.length() > 0L }
        }.getOrNull()
    }

    /**
     * Launches Android's native Sharesheet using FileProvider content:// URI, ClipData preview,
     * temporary read permission grants, and optional user text caption.
     */
    fun shareFileViaAndroidSharesheet(
        context: Context,
        file: File,
        mimeType: String,
        caption: String,
        chooserTitle: String
    ): Result<Unit> = runCatching {
        require(file.exists() && file.length() > 0L) { "Image file is unavailable for sharing" }
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, file)

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "image/*" }
            putExtra(Intent.EXTRA_STREAM, contentUri)
            if (caption.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, caption.trim())
            }
            clipData = ClipData.newUri(context.contentResolver, file.name, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooserIntent = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        // Explicitly grant temporary read permission for compatibility across Android 7–16+ apps
        val resolvedTargets = context.packageManager.queryIntentActivities(
            sendIntent,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        for (resolveInfo in resolvedTargets) {
            runCatching {
                context.grantUriPermission(
                    resolveInfo.activityInfo.packageName,
                    contentUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }

        context.startActivity(chooserIntent)
    }

    /**
     * Launches Android's native Sharesheet for multiple resized/original images using
     * ACTION_SEND_MULTIPLE with FileProvider content:// URIs, ClipData preview, and grants.
     */
    fun shareMultipleFilesViaAndroidSharesheet(
        context: Context,
        files: List<File>,
        mimeType: String,
        caption: String,
        chooserTitle: String
    ): Result<Unit> = runCatching {
        val validFiles = files.filter { it.exists() && it.length() > 0L }
        require(validFiles.isNotEmpty()) { "No image files are available for sharing" }
        if (validFiles.size == 1) {
            return shareFileViaAndroidSharesheet(
                context = context,
                file = validFiles.first(),
                mimeType = mimeType,
                caption = caption,
                chooserTitle = chooserTitle
            )
        }
        val authority = "${context.packageName}.fileprovider"
        val uris = ArrayList<Uri>(validFiles.size)
        for (file in validFiles) {
            uris.add(FileProvider.getUriForFile(context, authority, file))
        }

        val sendIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType.ifBlank { "image/*" }
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            if (caption.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, caption.trim())
            }
            val clip = ClipData.newUri(context.contentResolver, validFiles.first().name, uris.first())
            for (i in 1 until uris.size) {
                clip.addItem(ClipData.Item(uris[i]))
            }
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooserIntent = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        val resolvedTargets = context.packageManager.queryIntentActivities(
            sendIntent,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        for (resolveInfo in resolvedTargets) {
            for (uri in uris) {
                runCatching {
                    context.grantUriPermission(
                        resolveInfo.activityInfo.packageName,
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
        }

        context.startActivity(chooserIntent)
    }

    /**
     * Posts a single summary notification after saving a batch of resized photos.
     */
    fun showBatchSavedNotification(
        context: Context,
        savedCount: Int,
        totalSizeBytes: Long
    ) {
        if (savedCount <= 0) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val channel = NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    context.getString(R.string.photo_resize_notif_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.photo_resize_notif_channel_desc)
                }
                manager?.createNotificationChannel(channel)
            }

            val sizeText = formatReadableBytes(totalSizeBytes)
            val body = context.getString(
                R.string.photo_resize_batch_notif_body,
                savedCount,
                sizeText
            )
            val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(context.getString(R.string.photo_resize_batch_notif_title, savedCount))
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(context).notify(
                (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
                notification
            )
        }
    }

    private fun renderResizedToFile(
        context: Context,
        source: PhotoSourceInfo,
        targetWidth: Int,
        targetHeight: Int,
        format: PhotoOutputFormat,
        quality: Int,
        destFile: File
    ): Long {
        var decodedBitmap: Bitmap? = null
        var orientedBitmap: Bitmap? = null
        var outputBitmap: Bitmap? = null
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(source.uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return 0L

            val sampleSize = calculateSafeInSampleSize(
                rawWidth = bounds.outWidth,
                rawHeight = bounds.outHeight,
                targetWidth = max(targetWidth, targetHeight),
                targetHeight = max(targetWidth, targetHeight)
            )
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            decodedBitmap = resolver.openInputStream(source.uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return 0L

            orientedBitmap = applyExifOrientation(decodedBitmap, source.exifOrientation)
            if (orientedBitmap !== decodedBitmap) {
                decodedBitmap.recycle()
                decodedBitmap = null
            }

            outputBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outputBitmap)
            if (format == PhotoOutputFormat.JPG && orientedBitmap.hasAlpha()) {
                canvas.drawColor(Color.WHITE)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            val srcRect = android.graphics.Rect(0, 0, orientedBitmap.width, orientedBitmap.height)
            val dstRect = android.graphics.Rect(0, 0, targetWidth, targetHeight)
            canvas.drawBitmap(orientedBitmap, srcRect, dstRect, paint)

            orientedBitmap.recycle()
            orientedBitmap = null

            FileOutputStream(destFile).use { fos ->
                val ok = outputBitmap.compress(compressFormatFor(format, quality), quality.coerceIn(10, 100), fos)
                fos.flush()
                if (!ok) return 0L
            }
            destFile.length()
        } catch (_: OutOfMemoryError) {
            System.gc()
            0L
        } catch (_: Throwable) {
            0L
        } finally {
            decodedBitmap?.takeIf { !it.isRecycled }?.recycle()
            orientedBitmap?.takeIf { !it.isRecycled }?.recycle()
            outputBitmap?.takeIf { !it.isRecycled }?.recycle()
        }
    }

    private data class EncodedCandidate(
        val width: Int,
        val height: Int,
        val quality: Int,
        val bytes: ByteArray
    )

    private fun compressFormatFor(format: PhotoOutputFormat, quality: Int): Bitmap.CompressFormat {
        return when (format) {
            PhotoOutputFormat.JPG -> Bitmap.CompressFormat.JPEG
            PhotoOutputFormat.PNG -> Bitmap.CompressFormat.PNG
            PhotoOutputFormat.WEBP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    if (quality >= 100) Bitmap.CompressFormat.WEBP_LOSSLESS
                    else Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }
        }
    }

    private fun scaleBitmapCleanly(
        sourceBitmap: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        flattenAlphaForJpg: Boolean
    ): Bitmap {
        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        if (flattenAlphaForJpg && sourceBitmap.hasAlpha()) {
            canvas.drawColor(Color.WHITE)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        val srcRect = android.graphics.Rect(0, 0, sourceBitmap.width, sourceBitmap.height)
        val dstRect = android.graphics.Rect(0, 0, targetWidth, targetHeight)
        canvas.drawBitmap(sourceBitmap, srcRect, dstRect, paint)
        return output
    }

    private fun encodeBitmapToBytes(
        bitmap: Bitmap,
        format: PhotoOutputFormat,
        quality: Int
    ): ByteArray? {
        val safeQuality = if (format.supportsQuality) quality.coerceIn(10, 100) else 100
        val baos = ByteArrayOutputStream(32 * 1024)
        val ok = bitmap.compress(compressFormatFor(format, safeQuality), safeQuality, baos)
        return if (ok) baos.toByteArray() else null
    }

    private fun renderOptimizedForTargetBytes(
        context: Context,
        source: PhotoSourceInfo,
        maxWidth: Int,
        maxHeight: Int,
        format: PhotoOutputFormat,
        targetBytes: Long
    ): EncodedCandidate? {
        var decodedBitmap: Bitmap? = null
        var orientedBitmap: Bitmap? = null
        var baseBitmap: Bitmap? = null
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(source.uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val sampleSize = calculateSafeInSampleSize(
                rawWidth = bounds.outWidth,
                rawHeight = bounds.outHeight,
                targetWidth = max(maxWidth, maxHeight),
                targetHeight = max(maxWidth, maxHeight)
            )
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            decodedBitmap = resolver.openInputStream(source.uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            orientedBitmap = applyExifOrientation(decodedBitmap, source.exifOrientation)
            if (orientedBitmap !== decodedBitmap) {
                decodedBitmap.recycle()
                decodedBitmap = null
            }

            baseBitmap = scaleBitmapCleanly(
                sourceBitmap = orientedBitmap,
                targetWidth = maxWidth,
                targetHeight = maxHeight,
                flattenAlphaForJpg = format == PhotoOutputFormat.JPG
            )
            orientedBitmap.recycle()
            orientedBitmap = null

            if (!format.supportsQuality) {
                solveLosslessPngTarget(baseBitmap, targetBytes)
            } else {
                solveLossyTarget(baseBitmap, format, targetBytes)
            }
        } catch (_: OutOfMemoryError) {
            System.gc()
            null
        } catch (_: Throwable) {
            null
        } finally {
            decodedBitmap?.takeIf { !it.isRecycled }?.recycle()
            orientedBitmap?.takeIf { !it.isRecycled }?.recycle()
            baseBitmap?.takeIf { !it.isRecycled }?.recycle()
        }
    }

    private fun solveLossyTarget(
        baseBitmap: Bitmap,
        format: PhotoOutputFormat,
        targetBytes: Long
    ): EncodedCandidate? {
        var smallestOverall: EncodedCandidate? = null

        fun consider(cand: EncodedCandidate?) {
            if (cand == null) return
            val cur = smallestOverall
            if (cur == null || cand.bytes.size < cur.bytes.size) {
                smallestOverall = cand
            }
        }

        fun encodeAt(bmp: Bitmap, q: Int): EncodedCandidate? {
            val bytes = encodeBitmapToBytes(bmp, format, q) ?: return null
            return EncodedCandidate(bmp.width, bmp.height, q, bytes).also { consider(it) }
        }

        fun binarySearchQuality(bmp: Bitmap, minQ: Int, maxQ: Int): EncodedCandidate? {
            var low = minQ
            var high = maxQ
            var bestFit: EncodedCandidate? = null
            while (low <= high) {
                val mid = (low + high) ushr 1
                val cand = encodeAt(bmp, mid) ?: break
                if (cand.bytes.size.toLong() <= targetBytes) {
                    bestFit = cand
                    low = mid + 1
                } else {
                    high = mid - 1
                }
            }
            return bestFit
        }

        // Phase 1: Try full resolution at max quality first (zero loss when already under budget)
        val at100 = encodeAt(baseBitmap, 100)
        if (at100 != null && at100.bytes.size.toLong() <= targetBytes) {
            return at100
        }
        val lossyCeiling = if (format == PhotoOutputFormat.WEBP) 99 else 98
        val atCeiling = encodeAt(baseBitmap, lossyCeiling)
        if (atCeiling != null && atCeiling.bytes.size.toLong() <= targetBytes) {
            return atCeiling
        }

        // Try crisp quality floor at full resolution before shrinking dimensions
        val crispFloor = 35
        val atCrispFloor = encodeAt(baseBitmap, crispFloor)
        if (atCrispFloor != null && atCrispFloor.bytes.size.toLong() <= targetBytes) {
            return binarySearchQuality(baseBitmap, crispFloor, lossyCeiling) ?: atCrispFloor
        }

        // Phase 2: Progressively downscale dimensions (keeping aspect ratio) and tune quality
        var currentScale = 1.0
        var lastReferenceBytes = (atCrispFloor ?: atCeiling ?: at100)?.bytes?.size?.toLong() ?: (targetBytes * 2L)
        var workingBitmap: Bitmap? = null

        try {
            for (step in 0 until 6) {
                val ratioEstimate = if (lastReferenceBytes > 0L) {
                    sqrt(targetBytes.toDouble() / lastReferenceBytes.toDouble()) * 0.90
                } else {
                    0.72
                }
                val stepFactor = ratioEstimate.coerceIn(0.35, 0.80)
                val nextScale = (currentScale * stepFactor).coerceAtLeast(0.05)
                val (candW, candH) = computeScaledDimensionsForFactor(
                    baseWidth = baseBitmap.width,
                    baseHeight = baseBitmap.height,
                    scaleFactor = nextScale
                )
                val prevW = workingBitmap?.width ?: baseBitmap.width
                val prevH = workingBitmap?.height ?: baseBitmap.height
                if (candW >= prevW && candH >= prevH) break

                currentScale = nextScale
                workingBitmap?.takeIf { !it.isRecycled }?.recycle()
                val bmp = scaleBitmapCleanly(
                    sourceBitmap = baseBitmap,
                    targetWidth = candW,
                    targetHeight = candH,
                    flattenAlphaForJpg = format == PhotoOutputFormat.JPG
                )
                workingBitmap = bmp

                val atHigh = encodeAt(bmp, 90)
                if (atHigh != null && atHigh.bytes.size.toLong() <= targetBytes) {
                    return binarySearchQuality(bmp, 90, lossyCeiling) ?: atHigh
                }
                val atFloor = encodeAt(bmp, crispFloor)
                if (atFloor != null && atFloor.bytes.size.toLong() <= targetBytes) {
                    return binarySearchQuality(bmp, crispFloor, 90) ?: atFloor
                }

                lastReferenceBytes = (atFloor ?: atHigh)?.bytes?.size?.toLong() ?: lastReferenceBytes
                if (candW <= MIN_DIMENSION_PX || candH <= MIN_DIMENSION_PX) {
                    val atMinQ = encodeAt(bmp, 10)
                    if (atMinQ != null && atMinQ.bytes.size.toLong() <= targetBytes) {
                        return binarySearchQuality(bmp, 10, crispFloor) ?: atMinQ
                    }
                    break
                }
            }

            // Last-chance check at lower quality [10..34] on the smallest scaled bitmap
            val finalBmp = workingBitmap ?: baseBitmap
            val atMinQ = encodeAt(finalBmp, 10)
            if (atMinQ != null && atMinQ.bytes.size.toLong() <= targetBytes) {
                return binarySearchQuality(finalBmp, 10, crispFloor) ?: atMinQ
            }
        } finally {
            workingBitmap?.takeIf { !it.isRecycled }?.recycle()
        }

        return smallestOverall
    }

    private fun solveLosslessPngTarget(
        baseBitmap: Bitmap,
        targetBytes: Long
    ): EncodedCandidate? {
        val fullBytes = encodeBitmapToBytes(baseBitmap, PhotoOutputFormat.PNG, 100) ?: return null
        val fullCand = EncodedCandidate(baseBitmap.width, baseBitmap.height, 100, fullBytes)
        if (fullBytes.size.toLong() <= targetBytes) {
            return fullCand
        }

        var bestFit: EncodedCandidate? = null
        var smallestOverall: EncodedCandidate = fullCand
        val minScale = max(
            MIN_DIMENSION_PX.toDouble() / baseBitmap.width.coerceAtLeast(1).toDouble(),
            MIN_DIMENSION_PX.toDouble() / baseBitmap.height.coerceAtLeast(1).toDouble()
        ).coerceIn(0.05, 1.0)

        var low = minScale
        var high = 1.0
        for (iter in 0 until 7) {
            val mid = (low + high) / 2.0
            val (w, h) = computeScaledDimensionsForFactor(baseBitmap.width, baseBitmap.height, mid)
            val scaled = scaleBitmapCleanly(
                sourceBitmap = baseBitmap,
                targetWidth = w,
                targetHeight = h,
                flattenAlphaForJpg = false
            )
            val bytes = try {
                encodeBitmapToBytes(scaled, PhotoOutputFormat.PNG, 100)
            } finally {
                if (!scaled.isRecycled) scaled.recycle()
            } ?: break

            val cand = EncodedCandidate(w, h, 100, bytes)
            if (bytes.size < smallestOverall.bytes.size) {
                smallestOverall = cand
            }
            if (bytes.size.toLong() <= targetBytes) {
                bestFit = cand
                low = mid
            } else {
                high = mid
            }
            if (high - low < 0.02) break
        }
        return bestFit ?: smallestOverall
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun persistToPicturesFolder(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String
    ): Uri {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, RESIZED_RELATIVE_PATH)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore entry")
            try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Could not open MediaStore output stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                return itemUri
            } catch (t: Throwable) {
                runCatching { resolver.delete(itemUri, null, null) }
                throw t
            }
        } else {
            @Suppress("DEPRECATION")
            val publicPictures = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val targetDir = File(publicPictures, "FAZA Player/Resized Photos").let { dir ->
                if (dir.exists() || dir.mkdirs()) dir
                else {
                    val fallbackBase = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
                    File(fallbackBase, "FAZA Player/Resized Photos").apply { mkdirs() }
                }
            }
            val destFile = File(targetDir, fileName)
            sourceFile.copyTo(destFile, overwrite = false)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(destFile.absolutePath),
                arrayOf(mimeType),
                null
            )
            return Uri.fromFile(destFile)
        }
    }

    private fun showSavedNotification(
        context: Context,
        fileName: String,
        width: Int,
        height: Int,
        fileSizeBytes: Long
    ) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val channel = NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    context.getString(R.string.photo_resize_notif_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.photo_resize_notif_channel_desc)
                }
                manager?.createNotificationChannel(channel)
            }

            val sizeText = formatReadableBytes(fileSizeBytes)
            val body = context.getString(
                R.string.photo_resize_notif_body,
                fileName,
                width,
                height,
                sizeText
            )
            val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(context.getString(R.string.photo_resize_notif_title))
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(context).notify(
                (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
                notification
            )
        }
    }

    private fun ensureShareCacheDir(context: Context): File {
        return File(context.cacheDir, SHARE_CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    private fun cleanupOldPreviewFiles(dir: File) {
        runCatching {
            val previews = dir.listFiles { file -> file.name.startsWith("preview_") }
                ?.sortedByDescending { it.lastModified() }
                ?: return
            previews.drop(2).forEach { it.delete() }
        }
    }

    fun formatReadableBytes(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = 1024.0
        val mb = kb * 1024.0
        return when {
            bytes >= mb -> String.format(Locale.US, "%.2f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.1f KB", bytes / kb)
            else -> "$bytes B"
        }
    }
}
