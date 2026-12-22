package com.example.editz.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.editz.model.EditzAdjustments
import com.example.editz.model.EditzLayer
import com.example.editz.model.EditzProject
import com.example.editz.model.EditzTextAlign
import com.example.editz.model.LayerBlendMode
import com.example.editz.model.ShapeKind
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * RenderScript-free image processing engine built on Android Canvas, ColorMatrix,
 * RadialGradient, PorterDuff blend modes, and CPU unsharp-mask/film-grain passes.
 */
class EditzImageProcessor(
    private val context: Context
) {
    /**
     * Renders the full edited project (base photo + crop/rotate/flip + filter stack +
     * adjustments + visible layers).
     *
     * For interactive preview, pass [maxLongEdgePx] = 2048 (or smaller during fast scrubs).
     * For export, pass [maxLongEdgePx] = desired max long edge or null for original resolution.
     */
    suspend fun renderProject(
        project: EditzProject,
        maxLongEdgePx: Int? = DEFAULT_PREVIEW_MAX_LONG_EDGE
    ): Bitmap = withContext(Dispatchers.Default) {
        val baseOriented = decodeAndOrientBase(project, maxLongEdgePx)
        val cropped = applyNormalizedCrop(baseOriented, project.cropTransform)
        if (cropped !== baseOriented) {
            baseOriented.recycle()
        }

        // Ensure canvas dimensions fit target maxLongEdgePx after crop
        val scaledCanvas = if (maxLongEdgePx != null) {
            val (tw, th) = AdjustmentMath.computeDownscaledSize(
                cropped.width,
                cropped.height,
                maxLongEdgePx
            )
            if (tw != cropped.width || th != cropped.height) {
                Bitmap.createScaledBitmap(cropped, tw, th, true).also {
                    if (it !== cropped) cropped.recycle()
                }
            } else {
                cropped
            }
        } else {
            cropped
        }

        val working = if (scaledCanvas.isMutable && scaledCanvas.config == Bitmap.Config.ARGB_8888) {
            scaledCanvas
        } else {
            scaledCanvas.copy(Bitmap.Config.ARGB_8888, true).also {
                scaledCanvas.recycle()
            }
        }

        // Apply non-destructive filters + adjustments to base canvas
        applyFiltersAndAdjustmentsInPlace(
            target = working,
            project = project
        )

        // Composite layers bottom-to-top
        val canvas = Canvas(working)
        val cw = working.width.toFloat()
        val ch = working.height.toFloat()
        project.layers.forEach { layer ->
            if (layer.isVisible) {
                drawLayer(canvas, layer, cw, ch, maxLongEdgePx)
            }
        }

        working
    }

    /**
     * Renders only the oriented & cropped base photo (no adjustments/layers) for Crop mode UI.
     */
    suspend fun renderOrientedSourceForCrop(
        project: EditzProject,
        maxLongEdgePx: Int = 1440
    ): Bitmap = withContext(Dispatchers.Default) {
        decodeAndOrientBase(project, maxLongEdgePx)
    }

    /**
     * Generates a lightweight thumbnail preview for a single built-in filter swatch.
     */
    suspend fun renderFilterThumbnail(
        basePath: String?,
        filterMatrix: FloatArray,
        thumbEdgePx: Int = 160
    ): Bitmap = withContext(Dispatchers.Default) {
        val base = if (basePath != null) {
            decodeSampledBitmap(basePath, thumbEdgePx)
        } else {
            null
        } ?: createGradientPlaceholder(thumbEdgePx, thumbEdgePx)

        val out = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(filterMatrix))
        }
        canvas.drawBitmap(base, 0f, 0f, paint)
        if (base !== out) base.recycle()
        out
    }

    private fun decodeAndOrientBase(project: EditzProject, maxLongEdgePx: Int?): Bitmap {
        val basePath = project.baseImagePath
        val raw = if (basePath != null) {
            decodeSampledBitmap(basePath, maxLongEdgePx)
        } else {
            null
        } ?: run {
            val (w, h) = if (maxLongEdgePx != null) {
                AdjustmentMath.computeDownscaledSize(
                    project.sourceWidth.coerceAtLeast(512),
                    project.sourceHeight.coerceAtLeast(512),
                    maxLongEdgePx
                )
            } else {
                project.sourceWidth.coerceAtLeast(512) to project.sourceHeight.coerceAtLeast(512)
            }
            createNeutralBlankCanvas(w, h)
        }

        val ct = project.cropTransform
        val normalizedRot = ((ct.rotationDegrees % 360) + 360) % 360
        if (normalizedRot == 0 && !ct.flipHorizontal && !ct.flipVertical) {
            return raw
        }

        val matrix = Matrix().apply {
            if (ct.flipHorizontal) postScale(-1f, 1f)
            if (ct.flipVertical) postScale(1f, -1f)
            if (normalizedRot != 0) postRotate(normalizedRot.toFloat())
        }
        return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
            if (it !== raw) raw.recycle()
        }
    }

    private fun applyNormalizedCrop(
        source: Bitmap,
        crop: com.example.editz.model.CropTransformState
    ): Bitmap {
        val l = (crop.left.coerceIn(0f, 0.95f) * source.width).roundToInt()
        val t = (crop.top.coerceIn(0f, 0.95f) * source.height).roundToInt()
        val r = (crop.right.coerceIn(crop.left + 0.05f, 1f) * source.width).roundToInt()
        val b = (crop.bottom.coerceIn(crop.top + 0.05f, 1f) * source.height).roundToInt()
        val cropW = (r - l).coerceIn(1, source.width - l)
        val cropH = (b - t).coerceIn(1, source.height - t)
        if (l == 0 && t == 0 && cropW == source.width && cropH == source.height) {
            return source
        }
        return Bitmap.createBitmap(source, l, t, cropW, cropH)
    }

    private fun applyFiltersAndAdjustmentsInPlace(
        target: Bitmap,
        project: EditzProject
    ) {
        val adj: EditzAdjustments = project.adjustments
        val filters = project.filterStack

        // 1. Combined ColorMatrix pass (filters in stack order -> adjustments)
        var combined = AdjustmentMath.identityMatrix()
        var totalGrain = 0f
        filters.forEach { applied ->
            val stepped = AdjustmentMath.interpolateColorMatrix(applied.type.matrix, applied.intensity)
            combined = AdjustmentMath.multiplyMatrices(stepped, combined)
            totalGrain += applied.type.grainStrength * applied.intensity
        }
        if (!adj.isDefault) {
            val adjMatrix = AdjustmentMath.buildAdjustmentMatrix(
                brightness = adj.brightness,
                contrast = adj.contrast,
                saturation = adj.saturation,
                warmth = adj.warmth
            )
            combined = AdjustmentMath.multiplyMatrices(adjMatrix, combined)
        }

        val hasMatrixChange = !combined.contentEquals(AdjustmentMath.identityMatrix())
        if (hasMatrixChange) {
            val copy = target.copy(Bitmap.Config.ARGB_8888, false)
            if (copy != null) {
                val canvas = Canvas(target)
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(ColorMatrix(combined))
                }
                canvas.drawBitmap(copy, 0f, 0f, paint)
                copy.recycle()
            }
        }

        // 2. Sharpness (3x3 unsharp mask convolution)
        if (adj.sharpness > 0.01f) {
            applyUnsharpMaskInPlace(target, adj.sharpness)
        }

        // 3. Deterministic Film Grain (if filter stack includes grain)
        if (totalGrain > 0.01f) {
            applyFilmGrainInPlace(target, totalGrain.coerceIn(0f, 0.45f))
        }

        // 4. Radial Vignette overlay
        if (adj.vignette > 0.01f) {
            drawVignetteOverlay(target, adj.vignette)
        }
    }

    private fun applyUnsharpMaskInPlace(bitmap: Bitmap, sharpness: Float) {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 3 || h < 3) return
        val src = IntArray(w * h)
        val dst = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)
        System.arraycopy(src, 0, dst, 0, src.size)

        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = src[idx]
                val n1 = src[idx - w]
                val n2 = src[idx + w]
                val n3 = src[idx - 1]
                val n4 = src[idx + 1]

                val a = (c ushr 24) and 0xFF
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF

                val avgR = (((n1 ushr 16) and 0xFF) + ((n2 ushr 16) and 0xFF) +
                    ((n3 ushr 16) and 0xFF) + ((n4 ushr 16) and 0xFF)) ushr 2
                val avgG = (((n1 ushr 8) and 0xFF) + ((n2 ushr 8) and 0xFF) +
                    ((n3 ushr 8) and 0xFF) + ((n4 ushr 8) and 0xFF)) ushr 2
                val avgB = ((n1 and 0xFF) + (n2 and 0xFF) + (n3 and 0xFF) + (n4 and 0xFF)) ushr 2

                val nr = AdjustmentMath.applyUnsharpChannel(r, avgR, sharpness)
                val ng = AdjustmentMath.applyUnsharpChannel(g, avgG, sharpness)
                val nb = AdjustmentMath.applyUnsharpChannel(b, avgB, sharpness)
                dst[idx] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        bitmap.setPixels(dst, 0, w, 0, 0, w, h)
    }

    private fun applyFilmGrainInPlace(bitmap: Bitmap, strength: Float) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val amplitude = (strength * 54f).roundToInt().coerceAtLeast(1)
        var seed = 0x5F3759DF
        for (i in pixels.indices) {
            seed = seed xor (seed shl 13)
            seed = seed xor (seed ushr 17)
            seed = seed xor (seed shl 5)
            val noise = ((seed and 0xFF) - 128) * amplitude / 128
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            val r = (((px ushr 16) and 0xFF) + noise).coerceIn(0, 255)
            val g = (((px ushr 8) and 0xFF) + noise).coerceIn(0, 255)
            val b = ((px and 0xFF) + noise).coerceIn(0, 255)
            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun drawVignetteOverlay(bitmap: Bitmap, strength: Float) {
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val cx = w * 0.5f
        val cy = h * 0.5f
        val radius = max(w, h) * 0.72f
        val edgeAlpha = (AdjustmentMath.computeVignetteAlpha(strength, 1f) * 255f).roundToInt().coerceIn(0, 230)
        val midAlpha = (edgeAlpha * 0.35f).roundToInt()

        val shader = RadialGradient(
            cx,
            cy,
            radius.coerceAtLeast(1f),
            intArrayOf(
                Color.TRANSPARENT,
                Color.argb(midAlpha, 0, 0, 0),
                Color.argb(edgeAlpha, 0, 0, 0)
            ),
            floatArrayOf(0.42f, 0.76f, 1f),
            Shader.TileMode.CLAMP
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.shader = shader
        }
        val canvas = Canvas(bitmap)
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    private fun drawLayer(
        canvas: Canvas,
        layer: EditzLayer,
        canvasW: Float,
        canvasH: Float,
        maxLongEdgePx: Int?
    ) {
        val cx = layer.normalizedX * canvasW
        val cy = layer.normalizedY * canvasH
        val alphaInt = (layer.opacity.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        if (alphaInt == 0) return

        val porterDuff = layer.blendMode.toPorterDuffMode()
        val needsLayerSave = porterDuff != PorterDuff.Mode.SRC_OVER || alphaInt < 255

        val layerPaint = if (needsLayerSave) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = alphaInt
                if (porterDuff != PorterDuff.Mode.SRC_OVER) {
                    xfermode = PorterDuffXfermode(porterDuff)
                }
            }
        } else {
            null
        }

        val saveCount = if (layerPaint != null) {
            canvas.saveLayer(0f, 0f, canvasW, canvasH, layerPaint)
        } else {
            canvas.save()
        }

        canvas.translate(cx, cy)
        canvas.rotate(layer.rotationDegrees)
        canvas.scale(layer.scale, layer.scale)

        when (layer) {
            is EditzLayer.ImageLayer -> {
                val layerMaxEdge = ((maxLongEdgePx ?: 2048) * 0.75f).roundToInt().coerceAtLeast(256)
                val img = decodeSampledBitmap(layer.imagePath, layerMaxEdge)
                if (img != null) {
                    val targetLong = min(canvasW, canvasH) * 0.55f
                    val imgLong = max(img.width, img.height).toFloat().coerceAtLeast(1f)
                    val fitScale = targetLong / imgLong
                    val drawW = img.width * fitScale
                    val drawH = img.height * fitScale
                    val dstRect = RectF(-drawW * 0.5f, -drawH * 0.5f, drawW * 0.5f, drawH * 0.5f)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(img, null, dstRect, paint)
                    img.recycle()
                }
            }

            is EditzLayer.TextLayer -> {
                val scaleRef = min(canvasW, canvasH) / 400f
                val pxSize = (layer.textSizeSp * scaleRef).coerceAtLeast(10f)
                val typeface = runCatching {
                    ResourcesCompat.getFont(context, layer.fontFamily.fontRes)
                }.getOrNull() ?: Typeface.DEFAULT_BOLD

                val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = pxSize
                    this.typeface = typeface
                    color = layer.colorArgb.toInt()
                    if (layer.hasShadow) {
                        setShadowLayer(
                            (4f * scaleRef).coerceAtLeast(1f),
                            0f,
                            (2f * scaleRef).coerceAtLeast(1f),
                            layer.shadowColorArgb.toInt()
                        )
                    }
                }
                val maxTextWidth = (canvasW * 0.85f).roundToInt().coerceAtLeast(60)
                val alignment = when (layer.textAlign) {
                    EditzTextAlign.LEFT -> Layout.Alignment.ALIGN_NORMAL
                    EditzTextAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
                    EditzTextAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                }

                val content = layer.text.ifBlank { " " }
                val fillLayout = StaticLayout.Builder
                    .obtain(content, 0, content.length, textPaint, maxTextWidth)
                    .setAlignment(alignment)
                    .setIncludePad(false)
                    .build()

                val totalW = fillLayout.width.toFloat()
                val totalH = fillLayout.height.toFloat()
                canvas.save()
                canvas.translate(-totalW * 0.5f, -totalH * 0.5f)

                if (layer.strokeWidthDp > 0.2f) {
                    val strokePaint = TextPaint(textPaint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = layer.strokeWidthDp * scaleRef * 1.4f
                        strokeJoin = Paint.Join.ROUND
                        color = layer.strokeColorArgb.toInt()
                        clearShadowLayer()
                    }
                    val strokeLayout = StaticLayout.Builder
                        .obtain(content, 0, content.length, strokePaint, maxTextWidth)
                        .setAlignment(alignment)
                        .setIncludePad(false)
                        .build()
                    strokeLayout.draw(canvas)
                }

                fillLayout.draw(canvas)
                canvas.restore()
            }

            is EditzLayer.StickerLayer -> {
                val drawable = ContextCompat.getDrawable(context, layer.sticker.drawableRes)?.mutate()
                if (drawable != null) {
                    val halfSize = (min(canvasW, canvasH) * 0.14f).roundToInt().coerceAtLeast(24)
                    drawable.setBounds(-halfSize, -halfSize, halfSize, halfSize)
                    layer.tintArgb?.let { tint ->
                        drawable.colorFilter = PorterDuffColorFilter(tint.toInt(), PorterDuff.Mode.SRC_IN)
                    }
                    drawable.draw(canvas)
                }
            }

            is EditzLayer.ShapeLayer -> {
                val w = (layer.widthFraction * canvasW).coerceAtLeast(16f)
                val h = (layer.heightFraction * canvasH).coerceAtLeast(16f)
                val halfW = w * 0.5f
                val halfH = h * 0.5f
                val scaleRef = min(canvasW, canvasH) / 400f
                val strokePx = layer.strokeWidthDp * scaleRef

                val fillAlpha = (layer.fillColorArgb ushr 24) and 0xFF
                val fillPaint = if (fillAlpha > 0) {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        color = layer.fillColorArgb.toInt()
                    }
                } else null

                val strokeAlpha = (layer.strokeColorArgb ushr 24) and 0xFF
                val strokePaint = if (strokePx > 0.2f && strokeAlpha > 0) {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = strokePx
                        strokeCap = Paint.Cap.ROUND
                        color = layer.strokeColorArgb.toInt()
                    }
                } else null

                when (layer.shapeKind) {
                    ShapeKind.RECTANGLE -> {
                        val rect = RectF(-halfW, -halfH, halfW, halfH)
                        val radius = min(w, h) * 0.08f
                        fillPaint?.let { canvas.drawRoundRect(rect, radius, radius, it) }
                        strokePaint?.let { canvas.drawRoundRect(rect, radius, radius, it) }
                    }
                    ShapeKind.CIRCLE -> {
                        val rect = RectF(-halfW, -halfH, halfW, halfH)
                        fillPaint?.let { canvas.drawOval(rect, it) }
                        strokePaint?.let { canvas.drawOval(rect, it) }
                    }
                    ShapeKind.LINE -> {
                        val linePaint = strokePaint ?: fillPaint?.apply {
                            style = Paint.Style.STROKE
                            strokeWidth = max(4f * scaleRef, 4f)
                            strokeCap = Paint.Cap.ROUND
                        }
                        linePaint?.let {
                            canvas.drawLine(-halfW, 0f, halfW, 0f, it)
                        }
                    }
                }
            }
        }

        canvas.restoreToCount(saveCount)
    }

    private fun decodeSampledBitmap(path: String, maxLongEdgePx: Int?): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        if (maxLongEdgePx != null) {
            while ((bounds.outWidth / sampleSize) > maxLongEdgePx * 2 ||
                (bounds.outHeight / sampleSize) > maxLongEdgePx * 2
            ) {
                sampleSize *= 2
            }
        }

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(path, opts) ?: return null
        if (maxLongEdgePx == null) return decoded
        val (tw, th) = AdjustmentMath.computeDownscaledSize(decoded.width, decoded.height, maxLongEdgePx)
        return if (tw != decoded.width || th != decoded.height) {
            Bitmap.createScaledBitmap(decoded, tw, th, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }
    }

    private fun createNeutralBlankCanvas(width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(Color.rgb(26, 26, 36))
        return bmp
    }

    private fun createGradientPlaceholder(width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.35f,
                height * 0.35f,
                max(width, height).toFloat(),
                intArrayOf(Color.rgb(225, 112, 138), Color.rgb(66, 84, 208), Color.rgb(24, 24, 38)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        return bmp
    }

    private fun LayerBlendMode.toPorterDuffMode(): PorterDuff.Mode = when (this) {
        LayerBlendMode.NORMAL -> PorterDuff.Mode.SRC_OVER
        LayerBlendMode.MULTIPLY -> PorterDuff.Mode.MULTIPLY
        LayerBlendMode.SCREEN -> PorterDuff.Mode.SCREEN
        LayerBlendMode.OVERLAY -> PorterDuff.Mode.OVERLAY
        LayerBlendMode.DARKEN -> PorterDuff.Mode.DARKEN
        LayerBlendMode.LIGHTEN -> PorterDuff.Mode.LIGHTEN
        LayerBlendMode.ADD -> PorterDuff.Mode.ADD
    }

    companion object {
        const val DEFAULT_PREVIEW_MAX_LONG_EDGE = 2048
    }
}
