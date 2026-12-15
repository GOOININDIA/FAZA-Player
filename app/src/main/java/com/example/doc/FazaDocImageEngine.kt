package com.example.doc

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Android hardware-accelerated Bitmap engine for FAZA Doc:
 * perspective border cropping (4-point poly warp), rotation, document filters
 * (Original, Auto, Vivid Light, Contrast B&W, Vibrant, Magic Color, Grayscale),
 * Enhancement / Darkness / Shadow Removal sliders, compression, and long-image stitching.
 */
object FazaDocImageEngine {

    fun decodeSampledBitmap(path: String, maxEdgePx: Int = 2200): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var inSampleSize = 1
        val longest = max(bounds.outWidth, bounds.outHeight)
        while (longest / inSampleSize > maxEdgePx * 2) {
            inSampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(path, opts) ?: return null
        val curLongest = max(decoded.width, decoded.height)
        if (curLongest <= maxEdgePx) return decoded

        val scale = maxEdgePx.toFloat() / curLongest.toFloat()
        val resized = Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).roundToInt().coerceAtLeast(1),
            (decoded.height * scale).roundToInt().coerceAtLeast(1),
            true
        )
        if (resized != decoded) decoded.recycle()
        return resized
    }

    fun rotateBitmap(source: Bitmap, degrees: Int): Bitmap {
        val normalized = ((degrees % 360) + 360) % 360
        if (normalized == 0) return source
        val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    /**
     * Applies a real 4-point perspective warp (Matrix.setPolyToPoly) from the normalized crop quad.
     */
    fun applyPerspectiveCrop(source: Bitmap, quad: DocCropQuad): Bitmap {
        if (quad.isFullFrame()) return source
        val w = source.width.toFloat()
        val h = source.height.toFloat()

        val tlX = quad.topLeft.x.coerceIn(0f, 1f) * w
        val tlY = quad.topLeft.y.coerceIn(0f, 1f) * h
        val trX = quad.topRight.x.coerceIn(0f, 1f) * w
        val trY = quad.topRight.y.coerceIn(0f, 1f) * h
        val brX = quad.bottomRight.x.coerceIn(0f, 1f) * w
        val brY = quad.bottomRight.y.coerceIn(0f, 1f) * h
        val blX = quad.bottomLeft.x.coerceIn(0f, 1f) * w
        val blY = quad.bottomLeft.y.coerceIn(0f, 1f) * h

        val topWidth = hypot(trX - tlX, trY - tlY)
        val bottomWidth = hypot(brX - blX, brY - blY)
        val leftHeight = hypot(blX - tlX, blY - tlY)
        val rightHeight = hypot(brX - trX, brY - trY)

        val outW = max(topWidth, bottomWidth).roundToInt().coerceIn(64, 2400)
        val outH = max(leftHeight, rightHeight).roundToInt().coerceIn(64, 3200)

        val srcPoly = floatArrayOf(tlX, tlY, trX, trY, brX, brY, blX, blY)
        val dstPoly = floatArrayOf(0f, 0f, outW.toFloat(), 0f, outW.toFloat(), outH.toFloat(), 0f, outH.toFloat())

        val matrix = Matrix()
        val ok = matrix.setPolyToPoly(srcPoly, 0, dstPoly, 0, 4)
        if (!ok) {
            val left = min(tlX, blX).roundToInt().coerceIn(0, source.width - 1)
            val top = min(tlY, trY).roundToInt().coerceIn(0, source.height - 1)
            val right = max(trX, brX).roundToInt().coerceIn(left + 1, source.width)
            val bottom = max(blY, brY).roundToInt().coerceIn(top + 1, source.height)
            return Bitmap.createBitmap(source, left, top, right - left, bottom - top)
        }

        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)
        return out
    }

    /**
     * Renders filter + Enhancement + Darkness + Shadow Removal onto a bitmap.
     */
    fun applyDocumentFilter(
        source: Bitmap,
        filter: DocFilterPreset,
        enhancement: Float = 0.5f,
        darkness: Float = 0.5f,
        shadowRemoval: Float = 0f
    ): Bitmap {
        if (filter == DocFilterPreset.ORIGINAL &&
            kotlin.math.abs(enhancement - 0.5f) < 0.02f &&
            kotlin.math.abs(darkness - 0.5f) < 0.02f &&
            shadowRemoval < 0.02f
        ) {
            return source.copy(Bitmap.Config.ARGB_8888, false)
        }

        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Base ColorMatrix from preset
        val cm = ColorMatrix()
        when (filter) {
            DocFilterPreset.ORIGINAL -> Unit
            DocFilterPreset.AUTO -> {
                cm.postConcat(contrastBrightnessMatrix(contrast = 1.22f, brightness = 16f))
            }
            DocFilterPreset.VIVID_LIGHT -> {
                val sat = ColorMatrix().apply { setSaturation(1.38f) }
                cm.postConcat(sat)
                cm.postConcat(contrastBrightnessMatrix(contrast = 1.48f, brightness = 24f))
            }
            DocFilterPreset.CONTRAST_BW -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                cm.postConcat(gray)
                cm.postConcat(contrastBrightnessMatrix(contrast = 2.15f, brightness = 26f))
            }
            DocFilterPreset.VIBRANT -> {
                val sat = ColorMatrix().apply { setSaturation(1.42f) }
                cm.postConcat(sat)
                cm.postConcat(contrastBrightnessMatrix(contrast = 1.24f, brightness = 10f))
            }
            DocFilterPreset.MAGIC_COLOR -> {
                val sat = ColorMatrix().apply { setSaturation(1.22f) }
                cm.postConcat(sat)
                cm.postConcat(contrastBrightnessMatrix(contrast = 1.62f, brightness = 32f))
            }
            DocFilterPreset.GRAYSCALE -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                cm.postConcat(gray)
                cm.postConcat(contrastBrightnessMatrix(contrast = 1.28f, brightness = 14f))
            }
        }

        // User sliders: enhancement (0..1, 0.5=auto), darkness (0..1, 0.5=auto), shadowRemoval (0..1)
        val enhDelta = (enhancement - 0.5f) * 2f // -1..+1
        val darkDelta = (darkness - 0.5f) * 2f   // -1..+1
        val extraContrast = (1f + enhDelta * 0.48f + shadowRemoval * 0.35f).coerceIn(0.55f, 2.2f)
        val extraBrightness = (-darkDelta * 48f + shadowRemoval * 42f).coerceIn(-80f, 90f)
        cm.postConcat(contrastBrightnessMatrix(contrast = extraContrast, brightness = extraBrightness))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        // Optional crisp white-paper shadow lifting when shadowRemoval > 0.15f
        if (shadowRemoval > 0.15f) {
            applyPaperShadowLift(out, shadowRemoval.coerceIn(0f, 1f))
        }
        return out
    }

    private fun contrastBrightnessMatrix(contrast: Float, brightness: Float): ColorMatrix {
        val translate = (-0.5f * contrast + 0.5f) * 255f + brightness
        return ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    private fun applyPaperShadowLift(bitmap: Bitmap, strength: Float) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val threshold = (178 - (strength * 52f)).roundToInt().coerceIn(115, 185)
        val blend = (strength * 0.72f).coerceIn(0f, 0.85f)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val lum = (r * 77 + g * 150 + b * 29) ushr 8
            if (lum > threshold) {
                val nr = (r + ((255 - r) * blend)).roundToInt().coerceAtMost(255)
                val ng = (g + ((255 - g) * blend)).roundToInt().coerceAtMost(255)
                val nb = (b + ((255 - b) * blend)).roundToInt().coerceAtMost(255)
                pixels[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    /**
     * Full pipeline: decode original -> rotate -> perspective crop -> filter -> save JPEG.
     */
    fun processPageToFile(
        originalPath: String,
        outputFile: File,
        rotationDegrees: Int,
        cropQuad: DocCropQuad,
        filter: DocFilterPreset,
        enhancement: Float,
        darkness: Float,
        shadowRemoval: Float,
        jpegQuality: Int = 88,
        maxEdgePx: Int = 2000
    ): Long {
        val decoded = decodeSampledBitmap(originalPath, maxEdgePx = maxEdgePx) ?: return 0L
        val rotated = rotateBitmap(decoded, rotationDegrees)
        if (rotated != decoded) decoded.recycle()

        val cropped = applyPerspectiveCrop(rotated, cropQuad)
        if (cropped != rotated) rotated.recycle()

        val filtered = applyDocumentFilter(
            source = cropped,
            filter = filter,
            enhancement = enhancement,
            darkness = darkness,
            shadowRemoval = shadowRemoval
        )
        if (filtered != cropped) cropped.recycle()

        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { fos ->
            filtered.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(25, 98), fos)
        }
        filtered.recycle()
        return outputFile.length()
    }

    /**
     * Re-compresses an existing processed page image according to quality / high-compression settings.
     */
    fun recompressImageBytes(
        imagePath: String,
        qualityLevel: DocQualityLevel,
        highCompression: Boolean
    ): ByteArray? {
        val targetMaxEdge = if (highCompression) {
            (qualityLevel.maxEdgePx * 0.65f).roundToInt().coerceAtLeast(720)
        } else {
            qualityLevel.maxEdgePx
        }
        val targetQuality = if (highCompression) {
            (qualityLevel.jpegQuality - 22).coerceIn(24, 72)
        } else {
            qualityLevel.jpegQuality
        }
        val bmp = decodeSampledBitmap(imagePath, maxEdgePx = targetMaxEdge) ?: return null
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, targetQuality, out)
        bmp.recycle()
        return out.toByteArray()
    }

    /**
     * Estimates compressed total byte size across all pages without writing to disk.
     */
    fun estimateCompressedSize(
        pages: List<FazaDocPage>,
        qualityLevel: DocQualityLevel,
        highCompression: Boolean
    ): Long {
        val baseBytes = pages.sumOf { it.sizeBytes }.coerceAtLeast(1024L)
        val qualityFactor = when (qualityLevel) {
            DocQualityLevel.HIGH -> 1.0
            DocQualityLevel.MEDIUM -> 0.62
            DocQualityLevel.LOW -> 0.34
        }
        val compFactor = if (highCompression) 0.54 else 1.0
        return (baseBytes * qualityFactor * compFactor).toLong().coerceAtLeast(8L * 1024L)
    }

    /**
     * Stitches multiple document pages vertically into a single Long JPG image.
     */
    fun stitchLongImage(
        pagePaths: List<String>,
        outputFile: File,
        qualityLevel: DocQualityLevel,
        highCompression: Boolean
    ): File? {
        if (pagePaths.isEmpty()) return null
        val targetWidth = if (highCompression) 960 else min(qualityLevel.maxEdgePx, 1440)
        val bitmaps = mutableListOf<Bitmap>()
        var totalHeight = 0
        val gapPx = 18

        for (path in pagePaths) {
            val src = decodeSampledBitmap(path, maxEdgePx = targetWidth) ?: continue
            val scaledH = ((src.height.toFloat() / src.width.toFloat()) * targetWidth).roundToInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(src, targetWidth, scaledH, true)
            if (scaled != src) src.recycle()
            bitmaps.add(scaled)
            totalHeight += scaledH
        }
        if (bitmaps.isEmpty()) return null
        totalHeight += gapPx * (bitmaps.size - 1)
        // Guard bitmap memory ceiling
        val clampedHeight = totalHeight.coerceAtMost(12_000)

        val longBmp = Bitmap.createBitmap(targetWidth, clampedHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(longBmp)
        canvas.drawColor(Color.WHITE)
        var yOffset = 0
        for (bmp in bitmaps) {
            if (yOffset >= clampedHeight) break
            val drawH = min(bmp.height, clampedHeight - yOffset)
            canvas.drawBitmap(
                bmp,
                Rect(0, 0, bmp.width, drawH),
                Rect(0, yOffset, targetWidth, yOffset + drawH),
                null
            )
            yOffset += bmp.height + gapPx
            bmp.recycle()
        }

        val jpegQ = if (highCompression) (qualityLevel.jpegQuality - 20).coerceIn(28, 72) else qualityLevel.jpegQuality
        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { fos ->
            longBmp.compress(Bitmap.CompressFormat.JPEG, jpegQ, fos)
        }
        longBmp.recycle()
        return outputFile
    }
}
