package com.example.editor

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
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.photos.PhotoOutputFormat
import com.example.photos.PhotoResizeEngine
import com.example.photos.PhotoSourceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class EditorExportResult(
    val savedUri: Uri,
    val shareFile: File,
    val displayName: String,
    val folderPath: String,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val mimeType: String,
    val overwroteOriginal: Boolean = false
)

object EditorImageEngine {

    const val EXPORT_RELATIVE_PATH = "Pictures/FAZA Player/FAZA Editor"
    private const val SHARE_CACHE_DIR = "faza_editor_share"
    private const val PREVIEW_MAX_LONG_EDGE = 1080
    private const val MAX_EXPORT_PIXELS = 34_000_000L

    /**
     * Decodes a memory-safe upright preview bitmap (long edge <= 1080px).
     */
    suspend fun decodeWorkingBitmap(
        context: Context,
        sourceUri: Uri,
        maxLongEdge: Int = PREVIEW_MAX_LONG_EDGE
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(sourceUri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val exif = runCatching {
                resolver.openInputStream(sourceUri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }
            }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

            val sample = PhotoResizeEngine.calculateSafeInSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                maxLongEdge,
                maxLongEdge
            )
            val decOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = resolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, decOpts)
            } ?: return@runCatching null

            val upright = applyExifOrientation(raw, exif)
            if (upright !== raw && !raw.isRecycled) raw.recycle()
            scaleDownIfNeeded(upright, maxLongEdge)
        }.getOrNull()
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxLongEdge: Int): Bitmap {
        val longEdge = max(bitmap.width, bitmap.height)
        if (longEdge <= maxLongEdge) return bitmap
        val scale = maxLongEdge.toFloat() / longEdge.toFloat()
        val w = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
        if (scaled !== bitmap && !bitmap.isRecycled) bitmap.recycle()
        return scaled
    }

    /**
     * Builds a lightweight draft copy for low-latency interactive slider scrubbing without mutating [source].
     */
    fun createInteractiveDraftBitmap(source: Bitmap, maxLongEdge: Int = 420): Bitmap {
        val longEdge = max(source.width, source.height)
        if (longEdge <= maxLongEdge) return source
        val scale = maxLongEdge.toFloat() / longEdge.toFloat()
        val w = (source.width * scale).roundToInt().coerceAtLeast(1)
        val h = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    /**
     * Analyzes the image luminance histogram & RGB channels to suggest balanced Auto Adjustments.
     */
    fun computeAutoAdjustments(source: Bitmap, current: EditorEditState): EditorEditState {
        val w = source.width
        val h = source.height
        if (w <= 0 || h <= 0) return current
        val stepX = max(1, w / 96)
        val stepY = max(1, h / 96)
        val hist = IntArray(256)
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0L

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val p = source.getPixel(x, y)
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val luma = ((299 * r + 587 * g + 114 * b) / 1000).coerceIn(0, 255)
                hist[luma]++
                sumR += r
                sumG += g
                sumB += b
                count++
                x += stepX
            }
            y += stepY
        }
        if (count == 0L) return current

        var acc = 0L
        var p05 = 0
        var p50 = 128
        var p95 = 255
        var found05 = false
        var found50 = false
        for (i in 0..255) {
            acc += hist[i]
            val ratio = acc.toDouble() / count.toDouble()
            if (!found05 && ratio >= 0.05) {
                p05 = i
                found05 = true
            }
            if (!found50 && ratio >= 0.50) {
                p50 = i
                found50 = true
            }
            if (ratio >= 0.95) {
                p95 = i
                break
            }
        }

        val targetExp = ((126f - p50) / 110f).coerceIn(-0.85f, 0.85f)
        val spread = (p95 - p05).coerceAtLeast(16)
        val targetContrast = (((195f - spread) / 195f) * 42f).coerceIn(-12f, 34f)
        val targetHighlights = if (p95 > 230) -((p95 - 220) * 1.4f).coerceIn(10f, 38f) else 0f
        val targetShadows = if (p05 < 32) ((36 - p05) * 1.2f).coerceIn(10f, 38f) else 10f
        val targetBlacks = if (p05 > 24) -((p05 - 18) * 0.9f).coerceIn(0f, 24f) else 0f
        val targetWhites = if (p95 < 218) ((228 - p95) * 0.7f).coerceIn(0f, 24f) else 0f

        val avgR = sumR.toFloat() / count
        val avgG = sumG.toFloat() / count
        val avgB = sumB.toFloat() / count
        val targetTemp = (((avgB - avgR) / 255f) * 65f).coerceIn(-25f, 25f)
        val targetTint = (((avgG - (avgR + avgB) * 0.5f) / 255f) * -45f).coerceIn(-18f, 18f)

        return current.copy(
            exposure = (targetExp * 100f).roundToInt() / 100f,
            contrast = targetContrast.roundToInt().toFloat(),
            highlights = targetHighlights.roundToInt().toFloat(),
            shadows = targetShadows.roundToInt().toFloat(),
            whites = targetWhites.roundToInt().toFloat(),
            blacks = targetBlacks.roundToInt().toFloat(),
            temperature = targetTemp.roundToInt().toFloat(),
            tint = targetTint.roundToInt().toFloat(),
            vibrance = 16f
        )
    }

    fun sampleWhiteBalanceAt(bitmap: Bitmap, xNorm: Float, yNorm: Float): Pair<Float, Float> =
        EditorImageEffects.sampleWhiteBalanceFromNormalizedPoint(bitmap, xNorm, yNorm)

    fun computeAutoWhiteBalance(bitmap: Bitmap): Pair<Float, Float> =
        EditorImageEffects.computeAutoWhiteBalance(bitmap)

    fun sampleHsvAt(bitmap: Bitmap, xNorm: Float, yNorm: Float): Triple<Float, Float, Float> =
        EditorImageEffects.sampleHsvFromNormalizedPoint(bitmap, xNorm, yNorm)

    fun bandForHue(hueDeg: Float): HslColorBand =
        EditorImageEffects.bandForHue(hueDeg)

    fun computeGeometryAutoPreset(source: Bitmap?, mode: String, current: EditorEditState): EditorEditState {
        return when (mode) {
            "Level" -> {
                // Estimate horizon tilt lightly from upper vs lower horizontal gradient or reset cleanly
                val deg = if (source != null) estimateHorizonTiltDeg(source) else 0f
                current.copy(straightenDeg = deg)
            }
            "Vertical" -> {
                current.copy(perspectiveY = if (kotlin.math.abs(current.perspectiveY) < 0.5f) -6f else 0f)
            }
            "Full", "Auto" -> {
                val deg = if (source != null) estimateHorizonTiltDeg(source) else 0f
                current.copy(
                    straightenDeg = deg,
                    perspectiveY = if (mode == "Full") -4f else 0f,
                    perspectiveX = 0f,
                    constrainCrop = true
                )
            }
            else -> current
        }
    }

    private fun estimateHorizonTiltDeg(bitmap: Bitmap): Float {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 32 || h < 32) return 0f
        // Compare average vertical brightness gradient center-of-mass on left half vs right half
        var leftY = 0f
        var leftW = 0f
        var rightY = 0f
        var rightW = 0f
        val step = max(2, min(w, h) / 48)
        for (y in step until (h - step) step step) {
            for (x in step until (w - step) step step) {
                val p1 = bitmap.getPixel(x, y - 1)
                val p2 = bitmap.getPixel(x, y + 1)
                val l1 = ((p1 shr 16) and 0xFF) + ((p1 shr 8) and 0xFF) + (p1 and 0xFF)
                val l2 = ((p2 shr 16) and 0xFF) + ((p2 shr 8) and 0xFF) + (p2 and 0xFF)
                val edge = abs(l2 - l1).toFloat()
                if (edge > 45f) {
                    if (x < w / 2) {
                        leftY += y * edge
                        leftW += edge
                    } else {
                        rightY += y * edge
                        rightW += edge
                    }
                }
            }
        }
        if (leftW <= 1f || rightW <= 1f) return 0f
        val dy = (rightY / rightW) - (leftY / leftW)
        val dx = w * 0.5f
        val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        return if (abs(deg) > 12f || abs(deg) < 0.35f) 0f else (-deg).coerceIn(-8f, 8f)
    }

    /**
     * Full non-destructive render pipeline executed on a working or export bitmap.
     * Input [source] is never mutated.
     */
    fun renderEditedBitmap(
        source: Bitmap,
        state: EditorEditState,
        customPresets: List<EditorPreset>,
        applyCropGeometry: Boolean = true,
        applyCropBounds: Boolean = applyCropGeometry,
        blurRadiusScale: Float = 1f,
        overlayMaskId: String? = null
    ): Bitmap {
        // Step 1: Resolve Geometry (Rotate, Flip, Straighten, Perspective, Crop)
        var working = if (applyCropGeometry) {
            applyGeometryAndCrop(source, state, applyCropBounds = applyCropBounds)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        val w = working.width
        val h = working.height
        val count = w * h
        val pixels = IntArray(count)
        working.getPixels(pixels, 0, w, 0, 0, w, h)

        // Step 2: Optional Lens Correction (Barrel / Pincushion) & Manual Geometry Warp
        val effLensFix = state.lensCorrection + if (state.enableLensCorrections) 12f else 0f
        if (abs(effLensFix) > 0.5f) {
            applyLensDistortion(pixels, w, h, effLensFix)
        }
        val hasGeomWarp = abs(state.geometryDistortion) > 0.5f ||
            abs(state.geometryAspect) > 0.5f ||
            abs(state.geometryScale - 100f) > 0.5f ||
            abs(state.geometryOffsetX) > 0.5f ||
            abs(state.geometryOffsetY) > 0.5f
        if (hasGeomWarp) {
            EditorImageEffects.applyGeometryWarp(
                pixels = pixels,
                w = w,
                h = h,
                distortion = state.geometryDistortion,
                aspectStretch = state.geometryAspect,
                scalePct = state.geometryScale,
                offsetXPct = state.geometryOffsetX,
                offsetYPct = state.geometryOffsetY,
                expandMirrored = state.expandCropEnabled
            )
        }

        // Step 3: Spot Edits (Content Remove, Blemish Heal, Clone Stamp, Red-Eye Removal)
        if (state.spotEdits.isNotEmpty()) {
            applySpotEdits(pixels, w, h, state.spotEdits)
        }

        // Step 4: Resolve Profile + Preset + Intensity blended parameters
        val activeProfile = EditorColorProfile.fromId(state.activeProfileId)
        val profScale = (state.profileAmount / 100f).coerceIn(0f, 2f)
        val preset = BuiltInEditorPresets.findById(state.activePresetId, customPresets)
        val pFactor = (state.presetIntensity / 100f).coerceIn(0f, 1f)

        val effExposure = state.exposure + (preset?.exposure ?: 0f) * pFactor
        val effBrightness = state.brightness
        val effContrast = state.contrast + (preset?.contrast ?: 0f) * pFactor +
            activeProfile.contrastBoost * profScale + (if (state.hdrMode) 10f else 0f)
        val effHighlights = state.highlights + (preset?.highlights ?: 0f) * pFactor +
            (if (state.hdrMode) -20f else 0f)
        val effShadows = state.shadows + (preset?.shadows ?: 0f) * pFactor +
            (if (state.hdrMode) 24f else 0f)
        val effWhites = state.whites + (preset?.whites ?: 0f) * pFactor
        val effBlacks = state.blacks + (preset?.blacks ?: 0f) * pFactor
        val effTemperature = state.temperature + state.wbPreset.temperature +
            (preset?.temperature ?: 0f) * pFactor + activeProfile.warmShift * profScale
        val effTint = state.tint + state.wbPreset.tint + (preset?.tint ?: 0f) * pFactor
        val effVibrance = state.vibrance + (preset?.vibrance ?: 0f) * pFactor +
            activeProfile.vibranceBoost * profScale
        val effSaturation = state.saturation + (preset?.saturation ?: 0f) * pFactor +
            activeProfile.saturationBoost * profScale
        val effClarity = state.clarity + (preset?.clarity ?: 0f) * pFactor +
            (if (state.hdrMode) 12f else 0f)
        val effDehaze = state.dehaze + (preset?.dehaze ?: 0f) * pFactor
        val effGrain = state.grain + (preset?.grain ?: 0f) * pFactor
        val effVignette = state.vignette + (preset?.vignette ?: 0f) * pFactor
        val matteLift = (preset?.matteLift ?: 0f) * pFactor + activeProfile.shadowLift * profScale

        val effectiveWheels = if (preset != null && pFactor > 0f && (preset.splitShadowsSat > 0f || preset.splitHighlightsSat > 0f)) {
            ColorWheelsState(
                shadowsHue = if (state.colorWheels.shadowsSat > 1f) state.colorWheels.shadowsHue else preset.splitShadowsHue,
                shadowsSat = (state.colorWheels.shadowsSat + preset.splitShadowsSat * pFactor).coerceIn(0f, 100f),
                shadowsLum = state.colorWheels.shadowsLum,
                midtonesHue = state.colorWheels.midtonesHue,
                midtonesSat = state.colorWheels.midtonesSat,
                midtonesLum = state.colorWheels.midtonesLum,
                highlightsHue = if (state.colorWheels.highlightsSat > 1f) state.colorWheels.highlightsHue else preset.splitHighlightsHue,
                highlightsSat = (state.colorWheels.highlightsSat + preset.splitHighlightsSat * pFactor).coerceIn(0f, 100f),
                highlightsLum = state.colorWheels.highlightsLum,
                splitBalance = state.colorWheels.splitBalance
            )
        } else {
            state.colorWheels
        }

        // Step 5: Chromatic Aberration Correction & Color Noise Reduction
        val effCa = if (state.removeChromaticAberration) max(state.chromaticAberration, 65f) else state.chromaticAberration
        if (effCa > 0.5f) {
            applyChromaticAberrationCorrection(pixels, w, h, effCa)
        }
        if (state.colorNoiseReduction > 0.5f) {
            EditorImageEffects.applyColorNoiseReduction(
                pixels = pixels,
                w = w,
                h = h,
                amount = state.colorNoiseReduction,
                detail = state.colorNoiseDetail,
                smoothness = state.colorNoiseSmoothness,
                boxBlurFn = ::boxBlurArgb
            )
        }

        // Step 6: Spatial Convolution Passes (Noise Reduction, Skin Smooth, Clarity, Texture, Sharpening, Blur, Lens Blur)
        val needDetailPass = abs(effClarity) > 0.5f ||
            abs(state.texture) > 0.5f ||
            state.sharpening > 0.5f ||
            state.noiseReduction > 0.5f ||
            state.smoothSkin > 0.5f ||
            state.faceEnhancement > 0.5f ||
            state.detailEnhancement > 0.5f ||
            state.naturalBeauty > 0.5f ||
            state.blur > 0.5f ||
            state.backgroundBlur > 0.5f ||
            state.bgRemovalMode != BackgroundRemovalMode.OFF

        val enabledMasks = state.masks.filter { it.enabled }
        val detailMasks = enabledMasks.filter {
            abs(it.clarity) > 0.5f || it.sharpness > 0.5f || it.blur > 0.5f
        }
        val needMaskBlur = detailMasks.isNotEmpty()

        val subjectMask: FloatArray? = if (
            state.backgroundBlur > 0.5f ||
            state.bgRemovalMode != BackgroundRemovalMode.OFF ||
            enabledMasks.any { it.type == MaskType.SUBJECT || it.type == MaskType.BACKGROUND }
        ) {
            computeSubjectSaliencyMask(pixels, w, h)
        } else {
            null
        }
        val skyMask: FloatArray? = if (enabledMasks.any { it.type == MaskType.SKY }) {
            EditorImageEffects.computeSkySaliencyMask(pixels, w, h)
        } else {
            null
        }

        if (needDetailPass || needMaskBlur) {
            val maxMaskBlur = detailMasks.maxOfOrNull { it.blur } ?: 0f
            val hasMaskClarity = detailMasks.any { abs(it.clarity) > 0.5f }
            val hasMaskSharpness = detailMasks.any { it.sharpness > 0.5f }
            val rawBlurRadius = when {
                state.blur > 0.5f || state.backgroundBlur > 0.5f || maxMaskBlur > 0.5f || state.bgRemovalMode == BackgroundRemovalMode.SOFT_BOKEH ->
                    (max(max(state.blur, maxMaskBlur), max(state.backgroundBlur, 45f)) / 100f * 14f)
                abs(effClarity) > 0.5f || hasMaskClarity -> 6f
                state.smoothSkin > 0.5f || state.naturalBeauty > 0.5f -> 4f
                else -> 2f
            }
            val blurRadius = (rawBlurRadius * blurRadiusScale.coerceIn(0.2f, 2f))
                .roundToInt()
                .coerceIn(1, 16)
            val blurred = boxBlurArgb(pixels, w, h, blurRadius)
            val sharpRadius = if (state.sharpening > 0.5f) {
                (state.sharpeningRadius * blurRadiusScale.coerceIn(0.4f, 1.5f)).roundToInt().coerceIn(1, 3)
            } else 1
            val fineBlurred = if (abs(state.texture) > 0.5f || state.sharpening > 0.5f || state.detailEnhancement > 0.5f || hasMaskSharpness) {
                boxBlurArgb(pixels, w, h, sharpRadius)
            } else {
                blurred
            }

            val nrWeight = (state.noiseReduction / 100f * 0.68f).coerceIn(0f, 0.78f)
            val nrEdgeSlope = (3.5f + (state.noiseDetail / 100f) * 4.5f)
            val nrContrastRecover = 1f + (state.noiseContrast / 100f) * 0.16f
            val skinSmoothWeight = ((state.smoothSkin + state.naturalBeauty * 0.6f) / 100f * 0.72f).coerceIn(0f, 0.8f)
            val clarityGain = effClarity / 100f * 0.68f
            val textureGain = state.texture / 100f * 0.65f
            val sharpBaseGain = ((state.sharpening / 100f) * (0.85f + (state.sharpeningDetail / 100f) * 0.55f)) +
                (state.detailEnhancement / 100f * 0.7f)
            val sharpMaskThreshold = (state.sharpeningMasking / 100f) * 0.24f
            val fullBlurWeight = (state.blur / 100f).coerceIn(0f, 1f)
            val bgBlurWeight = max(
                state.backgroundBlur / 100f,
                if (state.bgRemovalMode == BackgroundRemovalMode.SOFT_BOKEH) 0.85f else 0f
            ).coerceIn(0f, 1f)
            val invWDetail = 1f / max(1, w).toFloat()
            val invHDetail = 1f / max(1, h).toFloat()
            val detailHsvTmp = FloatArray(3)

            for (i in 0 until count) {
                val p = pixels[i]
                val a = (p ushr 24) and 0xFF
                var r = ((p shr 16) and 0xFF).toFloat()
                var g = ((p shr 8) and 0xFF).toFloat()
                var b = (p and 0xFF).toFloat()

                val bp = blurred[i]
                val br = ((bp shr 16) and 0xFF).toFloat()
                val bg = ((bp shr 8) and 0xFF).toFloat()
                val bb = (bp and 0xFF).toFloat()

                val fp = fineBlurred[i]
                val fr = ((fp shr 16) and 0xFF).toFloat()
                val fg = ((fp shr 8) and 0xFF).toFloat()
                val fb = (fp and 0xFF).toFloat()

                // Noise reduction (detail & contrast aware)
                if (nrWeight > 0.01f) {
                    val diff = (abs(r - fr) + abs(g - fg) + abs(b - fb)) / 765f
                    val preserve = (1f - diff * nrEdgeSlope).coerceIn(0f, 1f)
                    val wNr = nrWeight * preserve
                    r += (fr - r) * wNr
                    g += (fg - g) * wNr
                    b += (fb - b) * wNr
                    if (nrContrastRecover > 1.005f) {
                        r = (r - 128f) * nrContrastRecover + 128f
                        g = (g - 128f) * nrContrastRecover + 128f
                        b = (b - 128f) * nrContrastRecover + 128f
                    }
                }

                // Portrait skin smoothing (skin-chroma & edge-preserving)
                if (skinSmoothWeight > 0.01f && isLikelySkinRgb(r, g, b)) {
                    val edgeDiff = (abs(r - br) + abs(g - bg) + abs(b - bb)) / 765f
                    val skinPreserve = (1f - edgeDiff * 4.5f).coerceIn(0f, 1f) * skinSmoothWeight
                    r += (br - r) * skinPreserve
                    g += (bg - g) * skinPreserve
                    b += (bb - b) * skinPreserve
                }

                // Clarity (midtone local contrast)
                if (abs(clarityGain) > 0.01f) {
                    val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                    val midWeight = 1f - abs(luma - 0.5f) * 1.6f
                    val cW = clarityGain * midWeight.coerceIn(0.25f, 1f)
                    r += (r - br) * cW
                    g += (g - bg) * cW
                    b += (b - bb) * cW
                }

                // Texture + Masking-aware Sharpening
                if (abs(textureGain) > 0.01f || sharpBaseGain > 0.01f) {
                    val sharpGate = if (sharpMaskThreshold > 0.005f && sharpBaseGain > 0.01f) {
                        val edgeMag = (abs(r - fr) + abs(g - fg) + abs(b - fb)) / 765f
                        smoothstep(sharpMaskThreshold * 0.5f, sharpMaskThreshold * 1.8f + 0.015f, edgeMag)
                    } else 1f
                    val detailGain = textureGain + sharpBaseGain * sharpGate
                    r += (r - fr) * detailGain
                    g += (g - fg) * detailGain
                    b += (b - fb) * detailGain
                }

                val px = i % w
                val py = i / w
                val xNorm = (px + 0.5f) * invWDetail
                val yNorm = (py + 0.5f) * invHDetail

                // Selective Mask Clarity, Sharpness & Blur
                if (detailMasks.isNotEmpty()) {
                    val subj = subjectMask?.get(i) ?: 0.5f
                    val sky = skyMask?.get(i) ?: 0f
                    for (mask in detailMasks) {
                        val mWeight = evaluateMaskWeight(mask, xNorm, yNorm, subj, sky, r, g, b, detailHsvTmp)
                        if (mWeight > 0.01f) {
                            if (abs(mask.clarity) > 0.5f) {
                                val mcW = (mask.clarity / 100f * 0.68f) * mWeight
                                r += (r - br) * mcW
                                g += (g - bg) * mcW
                                b += (b - bb) * mcW
                            }
                            if (mask.sharpness > 0.5f) {
                                val msW = (mask.sharpness / 100f * 1.15f) * mWeight
                                r += (r - fr) * msW
                                g += (g - fg) * msW
                                b += (b - fb) * msW
                            }
                            if (mask.blur > 0.5f) {
                                val mbW = (mask.blur / 100f * mWeight).coerceIn(0f, 1f)
                                r += (br - r) * mbW
                                g += (bg - g) * mbW
                                b += (bb - b) * mbW
                            }
                        }
                    }
                }

                // Full Blur + Lens Blur (Focus target & Bokeh Shape)
                val bgFactor = if (bgBlurWeight > 0.01f) {
                    EditorImageEffects.computeLensBlurFocusWeight(
                        xNorm = xNorm,
                        yNorm = yNorm,
                        subjectScore = subjectMask?.get(i),
                        state = state
                    ) * bgBlurWeight
                } else 0f
                val totalBlur = max(fullBlurWeight, bgFactor)
                if (totalBlur > 0.01f) {
                    if (bgFactor >= fullBlurWeight && state.bokehStyle != BokehStyle.CIRCLE) {
                        val (nr, ng, nb) = EditorImageEffects.applyBokehHighlightShape(
                            r = r, g = g, b = b, br = br, bg = bg, bb = bb,
                            blurWeight = totalBlur, style = state.bokehStyle
                        )
                        r = nr
                        g = ng
                        b = nb
                    } else {
                        r += (br - r) * totalBlur
                        g += (bg - g) * totalBlur
                        b += (bb - b) * totalBlur
                    }
                }

                pixels[i] = (a shl 24) or
                    (r.roundToInt().coerceIn(0, 255) shl 16) or
                    (g.roundToInt().coerceIn(0, 255) shl 8) or
                    b.roundToInt().coerceIn(0, 255)
            }
        }

        // Step 7: Precompute 1D Tone LUTs (Master Curve + RGB Curves + Exposure/Contrast/Highlights/Shadows/Whites/Blacks/Matte)
        val masterLut = buildToneCurveLut(state.toneCurves.master)
        val redCurveLut = buildToneCurveLut(state.toneCurves.red)
        val greenCurveLut = buildToneCurveLut(state.toneCurves.green)
        val blueCurveLut = buildToneCurveLut(state.toneCurves.blue)

        val expMult = 2f.pow(effExposure)
        val contrastFactor = ((100f + effContrast) / 100f).coerceIn(0.15f, 2.5f)
        val dehazeContrast = 1f + (effDehaze / 100f) * 0.35f
        val dehazeBlackLift = -(effDehaze / 100f) * 18f
        val totalContrast = contrastFactor * dehazeContrast
        val briOffset = (effBrightness / 100f) * 58f + dehazeBlackLift

        val rBal = 1f + (state.colorBalanceR / 100f) * 0.35f + (effTemperature / 100f) * 0.28f - (effTint / 100f) * 0.10f
        val gBal = 1f + (state.colorBalanceG / 100f) * 0.35f - (effTint / 100f) * 0.24f
        val bBal = 1f + (state.colorBalanceB / 100f) * 0.35f - (effTemperature / 100f) * 0.28f + (effTint / 100f) * 0.12f

        val hasHsl = state.hslBands.values.any { !it.isZero() }
        val hasHueShift = abs(state.hueShift) > 0.5f
        val hasColorWheels = !effectiveWheels.isNeutral()
        val hasPortraitColor = state.faceEnhancement > 0.5f ||
            state.eyeEnhancement > 0.5f ||
            state.teethWhitening > 0.5f ||
            state.portraitLighting > 0.5f ||
            state.naturalBeauty > 0.5f

        val vigNorm = effVignette / 100f
        val portraitLightNorm = state.portraitLighting / 100f
        val grainStrength = effGrain / 100f * 34f
        val activeHslList = if (hasHsl) {
            state.hslBands.entries.filter { !it.value.isZero() }.map { it.key to it.value }
        } else emptyList()

        // Precompute split-toning RGB tint vectors
        val shTint = hueToRgbUnit(effectiveWheels.shadowsHue)
        val midTint = hueToRgbUnit(effectiveWheels.midtonesHue)
        val hiTint = hueToRgbUnit(effectiveWheels.highlightsHue)
        val shSat = (effectiveWheels.shadowsSat / 100f) * 0.45f
        val midSat = (effectiveWheels.midtonesSat / 100f) * 0.40f
        val hiSat = (effectiveWheels.highlightsSat / 100f) * 0.45f
        val splitBalanceNorm = (effectiveWheels.splitBalance / 100f) * 0.35f

        val hsvTmp = FloatArray(3)
        val invW = 1f / max(1, w).toFloat()
        val invH = 1f / max(1, h).toFloat()

        val previewMask = if (overlayMaskId != null) {
            state.masks.firstOrNull { it.id == overlayMaskId && it.enabled }
        } else null
        val bwBlend = when {
            state.bwEnabled -> 1f
            activeProfile.isMonochrome -> profScale.coerceIn(0f, 1f)
            else -> 0f
        }

        // Step 8: Single high-speed per-pixel color & grading & mask loop
        for (y in 0 until h) {
            val yNorm = (y + 0.5f) * invH
            val dyCenter = (yNorm - 0.5f) * 2f
            val rowOffset = y * w

            for (x in 0 until w) {
                val idx = rowOffset + x
                val xNorm = (x + 0.5f) * invW
                val p = pixels[idx]

                var a = (p ushr 24) and 0xFF
                var r = ((p shr 16) and 0xFF).toFloat()
                var g = ((p shr 8) and 0xFF).toFloat()
                var b = (p and 0xFF).toFloat()

                // Apply Background Removal modes using subjectMask
                if (subjectMask != null && state.bgRemovalMode != BackgroundRemovalMode.OFF) {
                    val fgAlpha = smoothstep(0.28f, 0.62f, subjectMask[idx])
                    when (state.bgRemovalMode) {
                        BackgroundRemovalMode.TRANSPARENT -> {
                            a = (a * fgAlpha).roundToInt().coerceIn(0, 255)
                        }
                        BackgroundRemovalMode.STUDIO_DARK -> {
                            r = r * fgAlpha + 20f * (1f - fgAlpha)
                            g = g * fgAlpha + 22f * (1f - fgAlpha)
                            b = b * fgAlpha + 29f * (1f - fgAlpha)
                        }
                        BackgroundRemovalMode.PURE_WHITE -> {
                            r = r * fgAlpha + 250f * (1f - fgAlpha)
                            g = g * fgAlpha + 250f * (1f - fgAlpha)
                            b = b * fgAlpha + 252f * (1f - fgAlpha)
                        }
                        else -> Unit
                    }
                }

                // Selective Masks local adjustments (exposure, contrast, highlights, shadows, sat, temp)
                if (enabledMasks.isNotEmpty()) {
                    val subjVal = subjectMask?.get(idx) ?: 0.5f
                    val skyVal = skyMask?.get(idx) ?: 0f
                    for (mask in enabledMasks) {
                        val mWeight = evaluateMaskWeight(mask, xNorm, yNorm, subjVal, skyVal, r, g, b, hsvTmp)
                        if (mWeight > 0.01f) {
                            if (abs(mask.exposure) > 0.01f) {
                                val mExp = 2f.pow(mask.exposure * mWeight)
                                r *= mExp
                                g *= mExp
                                b *= mExp
                            }
                            if (abs(mask.highlights) > 0.5f || abs(mask.shadows) > 0.5f) {
                                val ml = ((0.299f * r + 0.587f * g + 0.114f * b) / 255f).coerceIn(0f, 1f)
                                val mDelta = (mask.highlights / 100f * 68f * ml.pow(2f) +
                                    mask.shadows / 100f * 68f * (1f - ml).pow(2f)) * mWeight
                                r += mDelta
                                g += mDelta
                                b += mDelta
                            }
                            if (abs(mask.contrast) > 0.5f) {
                                val mCon = 1f + (mask.contrast / 100f) * 0.75f * mWeight
                                r = (r - 128f) * mCon + 128f
                                g = (g - 128f) * mCon + 128f
                                b = (b - 128f) * mCon + 128f
                            }
                            if (abs(mask.temperature) > 0.5f) {
                                val mTemp = (mask.temperature / 100f) * 28f * mWeight
                                r += mTemp
                                b -= mTemp
                            }
                            if (abs(mask.saturation) > 0.5f) {
                                val l = 0.299f * r + 0.587f * g + 0.114f * b
                                val sF = (1f + (mask.saturation / 100f) * mWeight).coerceAtLeast(0f)
                                r = l + (r - l) * sF
                                g = l + (g - l) * sF
                                b = l + (b - l) * sF
                            }
                        }
                    }
                }

                // Exposure, WB & Color Balance
                r *= expMult * rBal
                g *= expMult * gBal
                b *= expMult * bBal

                // Tone & Dynamic Range (Highlights, Shadows, Whites, Blacks)
                val lumaNorm = ((0.299f * r + 0.587f * g + 0.114f * b) / 255f).coerceIn(0f, 1f)
                var toneDelta = 0f
                if (abs(effShadows) > 0.5f) {
                    val shadowMask = (1f - lumaNorm).pow(2.1f)
                    toneDelta += (effShadows / 100f) * 78f * shadowMask
                }
                if (abs(effHighlights) > 0.5f) {
                    val hiMask = lumaNorm.pow(2.1f)
                    toneDelta += (effHighlights / 100f) * 78f * hiMask
                }
                if (abs(effWhites) > 0.5f) {
                    val whMask = ((lumaNorm - 0.62f) / 0.38f).coerceIn(0f, 1f)
                    toneDelta += (effWhites / 100f) * 56f * whMask
                }
                if (abs(effBlacks) > 0.5f) {
                    val blMask = ((0.35f - lumaNorm) / 0.35f).coerceIn(0f, 1f)
                    toneDelta += (effBlacks / 100f) * 56f * blMask
                }
                r += toneDelta
                g += toneDelta
                b += toneDelta

                // Brightness, Contrast & Matte Black Lift
                r = (r - 128f) * totalContrast + 128f + briOffset
                g = (g - 128f) * totalContrast + 128f + briOffset
                b = (b - 128f) * totalContrast + 128f + briOffset

                if (matteLift > 0.5f) {
                    val lift = matteLift * (1f - lumaNorm * 0.8f)
                    r += lift
                    g += lift
                    b += lift
                }

                // RGB + Master Tone Curves LUT
                val ri = r.roundToInt().coerceIn(0, 255)
                val gi = g.roundToInt().coerceIn(0, 255)
                val bi = b.roundToInt().coerceIn(0, 255)
                r = masterLut[redCurveLut[ri]].toFloat()
                g = masterLut[greenCurveLut[gi]].toFloat()
                b = masterLut[blueCurveLut[bi]].toFloat()

                // Vibrance & Saturation
                val curSatTotal = effSaturation + (effDehaze / 100f) * 18f
                if (abs(effVibrance) > 0.5f || abs(curSatTotal) > 0.5f) {
                    val maxC = max(r, max(g, b))
                    val minC = min(r, min(g, b))
                    val curSat = if (maxC > 1f) (maxC - minC) / maxC else 0f
                    val vibScale = (effVibrance / 100f) * (1f - curSat * 0.85f)
                    val satMult = (1f + (curSatTotal / 100f) + vibScale).coerceIn(0f, 2.5f)
                    val l = 0.299f * r + 0.587f * g + 0.114f * b
                    r = l + (r - l) * satMult
                    g = l + (g - l) * satMult
                    b = l + (b - l) * satMult
                }

                // Hue Shift & 8-Band HSL Color Mixer
                if (hasHueShift || activeHslList.isNotEmpty()) {
                    val rgbInt = (r.roundToInt().coerceIn(0, 255) shl 16) or
                        (g.roundToInt().coerceIn(0, 255) shl 8) or
                        b.roundToInt().coerceIn(0, 255)
                    Color.colorToHSV(rgbInt, hsvTmp)
                    var hDeg = (hsvTmp[0] + state.hueShift + 360f) % 360f
                    var sVal = hsvTmp[1]
                    var vVal = hsvTmp[2]

                    if (activeHslList.isNotEmpty() && sVal > 0.03f) {
                        for ((band, adj) in activeHslList) {
                            val dist = minHueDistance(hDeg, band.centerHueDeg)
                            if (dist < 42f) {
                                val weight = (1f - dist / 42f).pow(1.4f) * min(1f, sVal * 3f)
                                hDeg = (hDeg + (adj.hue / 100f) * 32f * weight + 360f) % 360f
                                sVal = (sVal * (1f + (adj.saturation / 100f) * 0.85f * weight)).coerceIn(0f, 1f)
                                vVal = (vVal + (adj.luminance / 100f) * 0.25f * weight).coerceIn(0f, 1f)
                            }
                        }
                    }
                    hsvTmp[0] = hDeg
                    hsvTmp[1] = sVal
                    hsvTmp[2] = vVal
                    val converted = Color.HSVToColor(hsvTmp)
                    r = ((converted shr 16) and 0xFF).toFloat()
                    g = ((converted shr 8) and 0xFF).toFloat()
                    b = (converted and 0xFF).toFloat()
                }

                // Split Toning & Color Wheels
                if (hasColorWheels) {
                    val lum = ((0.299f * r + 0.587f * g + 0.114f * b) / 255f + splitBalanceNorm).coerceIn(0f, 1f)
                    val shW = (1f - lum).pow(1.8f)
                    val hiW = lum.pow(1.8f)
                    val midW = (1f - abs(lum - 0.5f) * 2f).coerceIn(0f, 1f)

                    if (shSat > 0.005f) {
                        r += (shTint[0] - 0.5f) * 140f * shSat * shW
                        g += (shTint[1] - 0.5f) * 140f * shSat * shW
                        b += (shTint[2] - 0.5f) * 140f * shSat * shW
                    }
                    if (midSat > 0.005f) {
                        r += (midTint[0] - 0.5f) * 120f * midSat * midW
                        g += (midTint[1] - 0.5f) * 120f * midSat * midW
                        b += (midTint[2] - 0.5f) * 120f * midSat * midW
                    }
                    if (hiSat > 0.005f) {
                        r += (hiTint[0] - 0.5f) * 140f * hiSat * hiW
                        g += (hiTint[1] - 0.5f) * 140f * hiSat * hiW
                        b += (hiTint[2] - 0.5f) * 140f * hiSat * hiW
                    }
                    val wheelLumShift = (effectiveWheels.shadowsLum * shW +
                        effectiveWheels.midtonesLum * midW +
                        effectiveWheels.highlightsLum * hiW) * 0.4f
                    r += wheelLumShift
                    g += wheelLumShift
                    b += wheelLumShift
                }

                // Portrait Tools (Face Enhance, Eye Enhance, Teeth Whitening, Portrait Light)
                if (hasPortraitColor) {
                    val distCenter = hypot((xNorm - 0.5f) * 1.6f, (yNorm - 0.45f) * 1.6f)
                    val centerPortraitWeight = (1f - distCenter).coerceIn(0f, 1f)

                    if (state.faceEnhancement > 0.5f || state.naturalBeauty > 0.5f) {
                        val beautyGlow = ((state.faceEnhancement * 0.6f + state.naturalBeauty) / 100f) *
                            centerPortraitWeight * (if (isLikelySkinRgb(r, g, b)) 18f else 6f)
                        r += beautyGlow * 1.05f
                        g += beautyGlow * 0.96f
                        b += beautyGlow * 0.88f
                    }
                    if (state.teethWhitening > 0.5f && r > 130f && g > 120f && b > 90f && (r - b) in 8f..68f && centerPortraitWeight > 0.1f) {
                        val tW = (state.teethWhitening / 100f) * centerPortraitWeight
                        val avg = (r + g + b) / 3f
                        val lifted = min(255f, avg + 22f * tW)
                        r += (lifted - r) * (0.55f * tW)
                        g += (lifted - g) * (0.55f * tW)
                        b += (lifted + 4f - b) * (0.72f * tW)
                    }
                    if (state.eyeEnhancement > 0.5f && centerPortraitWeight > 0.25f) {
                        val eW = (state.eyeEnhancement / 100f) * centerPortraitWeight * 0.24f
                        val luma = 0.299f * r + 0.587f * g + 0.114f * b
                        if (luma < 145f) {
                            r = (r - 90f) * (1f + eW) + 90f
                            g = (g - 90f) * (1f + eW) + 90f
                            b = (b - 90f) * (1f + eW) + 90f
                        }
                    }
                    if (portraitLightNorm > 0.01f) {
                        val keyBoost = (centerPortraitWeight - 0.35f) * portraitLightNorm * 36f
                        r += keyBoost
                        g += keyBoost
                        b += keyBoost
                    }
                }

                // Vignette & Grain
                if (abs(vigNorm) > 0.01f) {
                    val dxCenter = (xNorm - 0.5f) * 2f
                    val distSq = (dxCenter * dxCenter + dyCenter * dyCenter) * 0.5f
                    val vigFactor = (1f + vigNorm * distSq * 0.85f).coerceIn(0.15f, 1.85f)
                    r *= vigFactor
                    g *= vigFactor
                    b *= vigFactor
                }
                if (grainStrength > 0.2f) {
                    // Deterministic fast spatial hash grain so preview doesn't flicker awkwardly
                    var hash = (x * 374761393 + y * 668265263) xor 0x5BF03635
                    hash = (hash xor (hash ushr 13)) * 1274126177
                    val noise = (((hash ushr 24) and 0xFF) / 255f - 0.5f) * 2f * grainStrength
                    r += noise
                    g += noise
                    b += noise
                }

                // Black & White / Monochrome Profile pass
                if (bwBlend > 0.01f) {
                    val mono = 0.299f * r + 0.587f * g + 0.114f * b
                    r += (mono - r) * bwBlend
                    g += (mono - g) * bwBlend
                    b += (mono - b) * bwBlend
                }

                // Red mask overlay preview (Lightroom-style mask visualization)
                if (previewMask != null) {
                    val mWeight = evaluateMaskWeight(
                        previewMask,
                        xNorm,
                        yNorm,
                        subjectMask?.get(idx) ?: 0.5f,
                        skyMask?.get(idx) ?: 0f,
                        r,
                        g,
                        b,
                        hsvTmp
                    )
                    if (mWeight > 0.02f) {
                        val tintAlpha = (mWeight * 0.48f).coerceIn(0f, 0.55f)
                        r += (235f - r) * tintAlpha
                        g += (42f - g) * tintAlpha
                        b += (68f - b) * tintAlpha
                    }
                }

                pixels[idx] = (a shl 24) or
                    (r.roundToInt().coerceIn(0, 255) shl 16) or
                    (g.roundToInt().coerceIn(0, 255) shl 8) or
                    b.roundToInt().coerceIn(0, 255)
            }
        }

        // Step 8.5: Optical Glow (Bloom, Diffusion, Halation, Motion, Streak)
        if (state.glowAmount > 0.5f) {
            EditorImageEffects.applyGlowEffect(
                pixels = pixels,
                w = w,
                h = h,
                style = state.glowStyle,
                amount = state.glowAmount,
                blurRadiusScale = blurRadiusScale,
                boxBlurFn = ::boxBlurArgb
            )
        }

        working.setPixels(pixels, 0, w, 0, 0, w, h)

        // Step 9: Overlays (Text, Stickers) & Frames/Borders rendered via hardware/native Canvas
        if (state.textOverlays.isNotEmpty() || state.stickerOverlays.isNotEmpty() || state.frameStyle != FrameBorderStyle.NONE) {
            val composited = renderOverlaysAndFrame(working, state)
            if (composited !== working && !working.isRecycled) {
                working.recycle()
            }
            working = composited
        }

        return working
    }

    private fun applyGeometryAndCrop(
        source: Bitmap,
        state: EditorEditState,
        applyCropBounds: Boolean = true
    ): Bitmap {
        var current = source.copy(Bitmap.Config.ARGB_8888, true)

        // Rotation & Flips
        val rotSteps = ((state.rotationSteps90 % 4) + 4) % 4
        val rotDeg = rotSteps * 90f
        if (rotSteps != 0 || state.flipHorizontal || state.flipVertical) {
            val outW = if (rotSteps % 2 != 0) current.height else current.width
            val outH = if (rotSteps % 2 != 0) current.width else current.height
            val m = Matrix().apply {
                postTranslate(-current.width * 0.5f, -current.height * 0.5f)
                postScale(if (state.flipHorizontal) -1f else 1f, if (state.flipVertical) -1f else 1f)
                if (rotDeg != 0f) postRotate(rotDeg)
                postTranslate(outW * 0.5f, outH * 0.5f)
            }
            val rotated = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            Canvas(rotated).drawBitmap(current, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            if (rotated !== current && !current.isRecycled) current.recycle()
            current = rotated
        }

        // Straighten & Perspective Keystone (honors constrainCrop & expandCropEnabled)
        if (abs(state.straightenDeg) > 0.1f || abs(state.perspectiveX) > 0.1f || abs(state.perspectiveY) > 0.1f) {
            val cw = current.width.toFloat()
            val ch = current.height.toFloat()
            val out = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val matrix = Matrix()

            if (abs(state.perspectiveX) > 0.1f || abs(state.perspectiveY) > 0.1f) {
                val pxShift = (state.perspectiveX / 45f) * (ch * 0.16f)
                val pyShift = (state.perspectiveY / 45f) * (cw * 0.16f)
                val src = floatArrayOf(0f, 0f, cw, 0f, cw, ch, 0f, ch)
                val dst = floatArrayOf(
                    max(0f, pyShift), max(0f, pxShift),
                    cw - max(0f, pyShift), max(0f, -pxShift),
                    cw - max(0f, -pyShift), ch - max(0f, -pxShift),
                    max(0f, -pyShift), ch - max(0f, pxShift)
                )
                matrix.setPolyToPoly(src, 0, dst, 0, 4)
            }
            val perspZoom = if (state.constrainCrop) {
                1f + (abs(state.perspectiveX) + abs(state.perspectiveY)) / 90f * 0.36f
            } else 1f
            val rotZoom = if (abs(state.straightenDeg) > 0.1f && state.constrainCrop) {
                val rad = Math.toRadians(abs(state.straightenDeg).toDouble())
                (cos(rad) + sin(rad) * max(cw / ch, ch / cw)).toFloat().coerceIn(1f, 2.2f)
            } else 1f
            val totalZoom = max(perspZoom, rotZoom)
            if (abs(state.straightenDeg) > 0.1f || totalZoom > 1.005f) {
                matrix.postTranslate(-cw / 2f, -ch / 2f)
                if (abs(state.straightenDeg) > 0.1f) matrix.postRotate(state.straightenDeg)
                if (totalZoom > 1.005f) matrix.postScale(totalZoom, totalZoom)
                matrix.postTranslate(cw / 2f, ch / 2f)
            }
            if (state.expandCropEnabled) {
                val tilePaint = Paint(paint).apply {
                    shader = android.graphics.BitmapShader(
                        current,
                        android.graphics.Shader.TileMode.MIRROR,
                        android.graphics.Shader.TileMode.MIRROR
                    ).apply { setLocalMatrix(matrix) }
                }
                canvas.drawRect(0f, 0f, cw, ch, tilePaint)
            } else {
                canvas.drawBitmap(current, matrix, paint)
            }
            if (!current.isRecycled) current.recycle()
            current = out
        }

        // Normalized Free / Preset Crop
        if (applyCropBounds) {
            val l = (state.cropLeft.coerceIn(0f, 0.92f) * current.width).roundToInt().coerceIn(0, current.width - 2)
            val t = (state.cropTop.coerceIn(0f, 0.92f) * current.height).roundToInt().coerceIn(0, current.height - 2)
            val r = (state.cropRight.coerceIn(state.cropLeft + 0.05f, 1f) * current.width).roundToInt().coerceIn(l + 2, current.width)
            val b = (state.cropBottom.coerceIn(state.cropTop + 0.05f, 1f) * current.height).roundToInt().coerceIn(t + 2, current.height)
            if (l > 0 || t > 0 || r < current.width || b < current.height) {
                val cropW = (r - l).coerceAtLeast(2)
                val cropH = (b - t).coerceAtLeast(2)
                val cropped = Bitmap.createBitmap(cropW, cropH, Bitmap.Config.ARGB_8888)
                Canvas(cropped).drawBitmap(
                    current,
                    Rect(l, t, l + cropW, t + cropH),
                    Rect(0, 0, cropW, cropH),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                if (!current.isRecycled) current.recycle()
                current = cropped
            }
        }

        return current
    }

    private fun applyLensDistortion(pixels: IntArray, w: Int, h: Int, lensFix: Float) {
        val k = (lensFix / 50f) * 0.24f
        if (abs(k) < 0.002f) return
        val copy = pixels.clone()
        val cx = w * 0.5f
        val cy = h * 0.5f
        val maxR = hypot(cx, cy).coerceAtLeast(1f)
        for (y in 0 until h) {
            val dy = (y - cy) / maxR
            for (x in 0 until w) {
                val dx = (x - cx) / maxR
                val r2 = dx * dx + dy * dy
                val factor = 1f + k * r2
                val sx = (cx + dx * factor * maxR).roundToInt().coerceIn(0, w - 1)
                val sy = (cy + dy * factor * maxR).roundToInt().coerceIn(0, h - 1)
                pixels[y * w + x] = copy[sy * w + sx]
            }
        }
    }

    private fun applyChromaticAberrationCorrection(pixels: IntArray, w: Int, h: Int, amount: Float) {
        val strength = (amount / 100f) * 0.009f
        if (strength < 0.0005f) return
        val copy = pixels.clone()
        val cx = w * 0.5f
        val cy = h * 0.5f
        for (y in 0 until h) {
            val dy = y - cy
            for (x in 0 until w) {
                val dx = x - cx
                val rx = (x - dx * strength).roundToInt().coerceIn(0, w - 1)
                val ry = (y - dy * strength).roundToInt().coerceIn(0, h - 1)
                val bx = (x + dx * strength * 0.9f).roundToInt().coerceIn(0, w - 1)
                val by = (y + dy * strength * 0.9f).roundToInt().coerceIn(0, h - 1)

                val centerP = copy[y * w + x]
                val rP = copy[ry * w + rx]
                val bP = copy[by * w + bx]
                pixels[y * w + x] = (centerP and 0xFF00FF00.toInt()) or
                    (rP and 0x00FF0000) or
                    (bP and 0x000000FF)
            }
        }
    }

    private fun applySpotEdits(pixels: IntArray, w: Int, h: Int, spots: List<SpotEdit>) {
        val minDim = min(w, h).toFloat().coerceAtLeast(16f)
        for (spot in spots) {
            val cx = (spot.targetX * w).roundToInt().coerceIn(0, w - 1)
            val cy = (spot.targetY * h).roundToInt().coerceIn(0, h - 1)
            val radius = (spot.radiusNorm * minDim).roundToInt().coerceIn(4, 96)
            val rSq = radius * radius

            when (spot.mode) {
                SpotToolMode.CONTENT_REMOVE -> {
                    EditorImageEffects.applyContentAwareRemoveSpot(
                        pixels = pixels,
                        w = w,
                        h = h,
                        cx = cx,
                        cy = cy,
                        radius = radius,
                        intensity = spot.intensity
                    )
                }
                SpotToolMode.BLEMISH_HEAL -> {
                    val sampleOff = (radius * 1.55f).roundToInt()
                    val sxBase = if (cx - sampleOff >= radius) cx - sampleOff else (cx + sampleOff).coerceAtMost(w - 1)
                    val syBase = cy
                    val snapshot = pixels.clone()
                    for (dy in -radius..radius) {
                        val py = cy + dy
                        if (py !in 0 until h) continue
                        val sy = (syBase + dy).coerceIn(0, h - 1)
                        for (dx in -radius..radius) {
                            val d2 = dx * dx + dy * dy
                            if (d2 > rSq) continue
                            val px = cx + dx
                            if (px !in 0 until w) continue
                            val sx = (sxBase + dx).coerceIn(0, w - 1)
                            val distNorm = sqrt(d2.toFloat()) / radius.toFloat()
                            val blend = (1f - distNorm).pow(1.35f) * spot.intensity.coerceIn(0.2f, 1f)
                            pixels[py * w + px] = lerpColor(snapshot[py * w + px], snapshot[sy * w + sx], blend)
                        }
                    }
                }
                SpotToolMode.CLONE_STAMP -> {
                    val sxCenter = (spot.sourceX * w).roundToInt().coerceIn(0, w - 1)
                    val syCenter = (spot.sourceY * h).roundToInt().coerceIn(0, h - 1)
                    val snapshot = pixels.clone()
                    for (dy in -radius..radius) {
                        val py = cy + dy
                        if (py !in 0 until h) continue
                        val sy = (syCenter + dy).coerceIn(0, h - 1)
                        for (dx in -radius..radius) {
                            val d2 = dx * dx + dy * dy
                            if (d2 > rSq) continue
                            val px = cx + dx
                            if (px !in 0 until w) continue
                            val sx = (sxCenter + dx).coerceIn(0, w - 1)
                            val distNorm = sqrt(d2.toFloat()) / radius.toFloat()
                            val blend = smoothstep(1f, 0.25f, distNorm) * spot.intensity.coerceIn(0.2f, 1f)
                            pixels[py * w + px] = lerpColor(snapshot[py * w + px], snapshot[sy * w + sx], blend)
                        }
                    }
                }
                SpotToolMode.RED_EYE -> {
                    for (dy in -radius..radius) {
                        val py = cy + dy
                        if (py !in 0 until h) continue
                        for (dx in -radius..radius) {
                            val d2 = dx * dx + dy * dy
                            if (d2 > rSq) continue
                            val px = cx + dx
                            if (px !in 0 until w) continue
                            val p = pixels[py * w + px]
                            val a = (p ushr 24) and 0xFF
                            val r = (p shr 16) and 0xFF
                            val g = (p shr 8) and 0xFF
                            val b = p and 0xFF
                            val redDominance = r - max(g, b)
                            if (redDominance > 18 && r > 60) {
                                val distNorm = sqrt(d2.toFloat()) / radius.toFloat()
                                val wFix = (1f - distNorm * 0.65f) * spot.intensity.coerceIn(0.4f, 1f)
                                val darkPupil = ((g + b) * 0.36f).roundToInt().coerceIn(8, 95)
                                val nr = (r + (darkPupil - r) * wFix).roundToInt().coerceIn(0, 255)
                                val ng = (g + (darkPupil - g) * wFix * 0.45f).roundToInt().coerceIn(0, 255)
                                val nb = (b + (darkPupil - b) * wFix * 0.45f).roundToInt().coerceIn(0, 255)
                                pixels[py * w + px] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
                            }
                        }
                    }
                }
            }
        }
    }

    private fun renderOverlaysAndFrame(source: Bitmap, state: EditorEditState): Bitmap {
        val w = source.width
        val h = source.height
        val baseDim = min(w, h).toFloat().coerceAtLeast(32f)
        val hasFrame = state.frameStyle != FrameBorderStyle.NONE
        val borderPx = if (hasFrame) ((state.frameThickness / 500f) * baseDim).roundToInt().coerceAtLeast(8) else 0
        val bottomExtraPx = if (state.frameStyle == FrameBorderStyle.POLAROID) borderPx * 2 else 0

        val outW = w + borderPx * 2
        val outH = h + borderPx * 2 + bottomExtraPx
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        if (hasFrame) {
            canvas.drawColor(state.frameStyle.frameColorArgb.toInt())
        }

        val imgRect = RectF(
            borderPx.toFloat(),
            borderPx.toFloat(),
            (borderPx + w).toFloat(),
            (borderPx + h).toFloat()
        )
        val cornerPx = (state.frameCornerRadius / 360f) * baseDim
        if (cornerPx > 1f) {
            canvas.save()
            val clipPath = Path().apply {
                addRoundRect(imgRect, cornerPx, cornerPx, Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(source, borderPx.toFloat(), borderPx.toFloat(), null)
            canvas.restore()
        } else {
            canvas.drawBitmap(source, borderPx.toFloat(), borderPx.toFloat(), null)
        }

        // Draw Stickers
        if (state.stickerOverlays.isNotEmpty()) {
            val stickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
            }
            for (st in state.stickerOverlays) {
                val px = borderPx + st.xNorm.coerceIn(0f, 1f) * w
                val py = borderPx + st.yNorm.coerceIn(0f, 1f) * h
                stickerPaint.textSize = (baseDim * 0.14f * st.scale.coerceIn(0.3f, 3.2f))
                canvas.save()
                canvas.translate(px, py)
                canvas.rotate(st.rotationDeg)
                val fm = stickerPaint.fontMetrics
                val baseline = -(fm.ascent + fm.descent) * 0.5f
                canvas.drawText(st.glyph, 0f, baseline, stickerPaint)
                canvas.restore()
            }
        }

        // Draw Text Overlays
        if (state.textOverlays.isNotEmpty()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
            }
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            for (txt in state.textOverlays) {
                if (txt.text.isBlank()) continue
                val px = borderPx + txt.xNorm.coerceIn(0f, 1f) * w
                val py = borderPx + txt.yNorm.coerceIn(0f, 1f) * h
                textPaint.color = txt.colorArgb.toInt()
                textPaint.textSize = (baseDim * 0.068f * txt.scale.coerceIn(0.35f, 3.5f))
                textPaint.typeface = if (txt.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT

                val textWidth = textPaint.measureText(txt.text)
                val fm = textPaint.fontMetrics
                val textHeight = fm.descent - fm.ascent
                val padX = textPaint.textSize * 0.48f
                val padY = textPaint.textSize * 0.24f

                canvas.save()
                canvas.translate(px, py)
                canvas.rotate(txt.rotationDeg)
                if ((txt.pillBackgroundArgb ushr 24) > 0L) {
                    bgPaint.color = txt.pillBackgroundArgb.toInt()
                    val pillRect = RectF(
                        -textWidth * 0.5f - padX,
                        -textHeight * 0.5f - padY,
                        textWidth * 0.5f + padX,
                        textHeight * 0.5f + padY
                    )
                    canvas.drawRoundRect(pillRect, padY * 1.4f, padY * 1.4f, bgPaint)
                }
                val baseline = -(fm.ascent + fm.descent) * 0.5f
                canvas.drawText(txt.text, 0f, baseline, textPaint)
                canvas.restore()
            }
        }

        return out
    }

    /**
     * Computes a fast portrait/center-salient foreground mask [0f = background, 1f = subject].
     * Combines edge/color contrast relative to perimeter border palette + soft spatial portrait prior.
     */
    private fun computeSubjectSaliencyMask(pixels: IntArray, w: Int, h: Int): FloatArray {
        val out = FloatArray(w * h)
        // Sample border pixels to estimate dominant background palette
        var bgR = 0f
        var bgG = 0f
        var bgB = 0f
        var borderCount = 0
        val step = max(1, min(w, h) / 24)
        for (x in 0 until w step step) {
            val top = pixels[x]
            val bot = pixels[(h - 1) * w + x]
            bgR += ((top shr 16) and 0xFF) + ((bot shr 16) and 0xFF)
            bgG += ((top shr 8) and 0xFF) + ((bot shr 8) and 0xFF)
            bgB += (top and 0xFF) + (bot and 0xFF)
            borderCount += 2
        }
        for (y in 0 until h step step) {
            val left = pixels[y * w]
            val right = pixels[y * w + w - 1]
            bgR += ((left shr 16) and 0xFF) + ((right shr 16) and 0xFF)
            bgG += ((left shr 8) and 0xFF) + ((right shr 8) and 0xFF)
            bgB += (left and 0xFF) + (right and 0xFF)
            borderCount += 2
        }
        if (borderCount > 0) {
            bgR /= borderCount
            bgG /= borderCount
            bgB /= borderCount
        }

        val invW = 1f / max(1, w)
        val invH = 1f / max(1, h)
        for (y in 0 until h) {
            val yn = y * invH
            val dy = (yn - 0.48f) / 0.48f
            for (x in 0 until w) {
                val xn = x * invW
                val dx = (xn - 0.50f) / 0.44f
                val p = pixels[y * w + x]
                val r = ((p shr 16) and 0xFF).toFloat()
                val g = ((p shr 8) and 0xFF).toFloat()
                val b = (p and 0xFF).toFloat()

                val colorDist = (abs(r - bgR) + abs(g - bgG) + abs(b - bgB)) / (255f * 3f)
                val spatialPrior = (1f - hypot(dx, dy) * 0.72f).coerceIn(0f, 1f)
                val skinBonus = if (isLikelySkinRgb(r, g, b)) 0.28f else 0f
                val rawScore = (colorDist * 1.15f + spatialPrior * 0.55f + skinBonus).coerceIn(0f, 1f)
                out[y * w + x] = smoothstep(0.32f, 0.78f, rawScore)
            }
        }
        return out
    }

    private fun evaluateMaskWeight(
        mask: SelectiveMask,
        xNorm: Float,
        yNorm: Float,
        subjectScore: Float,
        skyScore: Float,
        r: Float,
        g: Float,
        b: Float,
        hsvScratch: FloatArray
    ): Float {
        val raw = when (mask.type) {
            MaskType.SUBJECT -> subjectScore
            MaskType.SKY -> skyScore
            MaskType.BACKGROUND -> 1f - subjectScore
            MaskType.COLOR_RANGE -> EditorImageEffects.evaluateColorRangeMask(mask, r, g, b, hsvScratch)
            MaskType.LUMINANCE_RANGE -> EditorImageEffects.evaluateLuminanceRangeMask(mask, r, g, b)
            MaskType.LINEAR_GRADIENT -> {
                val vx = mask.endX - mask.startX
                val vy = mask.endY - mask.startY
                val lenSq = (vx * vx + vy * vy).coerceAtLeast(0.001f)
                val proj = ((xNorm - mask.startX) * vx + (yNorm - mask.startY) * vy) / lenSq
                val featherEdge = mask.feather.coerceIn(0.05f, 1f)
                (1f - proj / featherEdge).coerceIn(0f, 1f)
            }
            MaskType.RADIAL_GRADIENT -> {
                val dx = (xNorm - mask.startX) / mask.radiusX.coerceAtLeast(0.05f)
                val dy = (yNorm - mask.startY) / mask.radiusY.coerceAtLeast(0.05f)
                val dist = hypot(dx, dy)
                val inner = (1f - mask.feather.coerceIn(0.05f, 0.95f))
                (1f - smoothstep(inner, 1f, dist)).coerceIn(0f, 1f)
            }
            MaskType.BRUSH -> {
                var maxBrush = 0f
                for (stroke in mask.brushStrokes) {
                    val rad = stroke.radiusNorm.coerceIn(0.015f, 0.25f)
                    for (pt in stroke.points) {
                        val d = hypot(xNorm - pt.x, yNorm - pt.y)
                        if (d < rad) {
                            val w = smoothstep(rad, rad * (1f - stroke.feather.coerceIn(0.1f, 0.9f)), d)
                            if (stroke.erase) {
                                maxBrush = (maxBrush - w).coerceAtLeast(0f)
                            } else if (w > maxBrush) {
                                maxBrush = w
                            }
                        }
                    }
                }
                maxBrush
            }
        }
        return if (mask.inverted) 1f - raw else raw
    }

    /**
     * Separable horizontal + vertical box blur in O(w * h) time.
     */
    private fun boxBlurArgb(src: IntArray, w: Int, h: Int, radius: Int): IntArray {
        val r = radius.coerceIn(1, 20)
        val tmp = IntArray(src.size)
        val dst = IntArray(src.size)
        val div = r * 2 + 1

        // Horizontal pass
        for (y in 0 until h) {
            val row = y * w
            var sumA = 0
            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (k in -r..r) {
                val p = src[row + k.coerceIn(0, w - 1)]
                sumA += (p ushr 24) and 0xFF
                sumR += (p shr 16) and 0xFF
                sumG += (p shr 8) and 0xFF
                sumB += p and 0xFF
            }
            for (x in 0 until w) {
                tmp[row + x] = ((sumA / div) shl 24) or
                    ((sumR / div) shl 16) or
                    ((sumG / div) shl 8) or
                    (sumB / div)
                val addP = src[row + (x + r + 1).coerceIn(0, w - 1)]
                val remP = src[row + (x - r).coerceIn(0, w - 1)]
                sumA += ((addP ushr 24) and 0xFF) - ((remP ushr 24) and 0xFF)
                sumR += ((addP shr 16) and 0xFF) - ((remP shr 16) and 0xFF)
                sumG += ((addP shr 8) and 0xFF) - ((remP shr 8) and 0xFF)
                sumB += (addP and 0xFF) - (remP and 0xFF)
            }
        }

        // Vertical pass
        for (x in 0 until w) {
            var sumA = 0
            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (k in -r..r) {
                val p = tmp[k.coerceIn(0, h - 1) * w + x]
                sumA += (p ushr 24) and 0xFF
                sumR += (p shr 16) and 0xFF
                sumG += (p shr 8) and 0xFF
                sumB += p and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] = ((sumA / div) shl 24) or
                    ((sumR / div) shl 16) or
                    ((sumG / div) shl 8) or
                    (sumB / div)
                val addP = tmp[(y + r + 1).coerceIn(0, h - 1) * w + x]
                val remP = tmp[(y - r).coerceIn(0, h - 1) * w + x]
                sumA += ((addP ushr 24) and 0xFF) - ((remP ushr 24) and 0xFF)
                sumR += ((addP shr 16) and 0xFF) - ((remP shr 16) and 0xFF)
                sumG += ((addP shr 8) and 0xFF) - ((remP shr 8) and 0xFF)
                sumB += (addP and 0xFF) - (remP and 0xFF)
            }
        }
        return dst
    }

    private fun buildToneCurveLut(nodes: CurveNodes): IntArray {
        val lut = IntArray(256)
        if (nodes.isIdentity()) {
            for (i in 0..255) lut[i] = i
            return lut
        }
        val xs = floatArrayOf(0f, 64f, 128f, 192f, 255f)
        val ys = floatArrayOf(nodes.y0, nodes.y1, nodes.y2, nodes.y3, nodes.y4)
        for (x in 0..255) {
            val seg = when {
                x < 64 -> 0
                x < 128 -> 1
                x < 192 -> 2
                else -> 3
            }
            val t = (x - xs[seg]) / (xs[seg + 1] - xs[seg]).coerceAtLeast(1f)
            val p0 = ys[max(0, seg - 1)]
            val p1 = ys[seg]
            val p2 = ys[seg + 1]
            val p3 = ys[min(4, seg + 2)]
            val t2 = t * t
            val t3 = t2 * t
            val yVal = 0.5f * (
                (2f * p1) +
                    (-p0 + p2) * t +
                    (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                    (-p0 + 3f * p1 - 3f * p2 + p3) * t3
                )
            lut[x] = yVal.roundToInt().coerceIn(0, 255)
        }
        return lut
    }

    private fun hueToRgbUnit(hueDeg: Float): FloatArray {
        val c = Color.HSVToColor(floatArrayOf((hueDeg % 360f + 360f) % 360f, 1f, 1f))
        return floatArrayOf(
            ((c shr 16) and 0xFF) / 255f,
            ((c shr 8) and 0xFF) / 255f,
            (c and 0xFF) / 255f
        )
    }

    private fun minHueDistance(a: Float, b: Float): Float {
        val d = abs(a - b) % 360f
        return if (d > 180f) 360f - d else d
    }

    private fun isLikelySkinRgb(r: Float, g: Float, b: Float): Boolean {
        return r > 70f && g > 40f && b > 20f &&
            (max(r, max(g, b)) - min(r, min(g, b))) > 15f &&
            abs(r - g) > 12f && r > g && r > b
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val denom = (edge1 - edge0).takeIf { abs(it) > 0.0001f } ?: return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / denom).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun lerpColor(c0: Int, c1: Int, t: Float): Int {
        val w = t.coerceIn(0f, 1f)
        val a0 = (c0 ushr 24) and 0xFF
        val r0 = (c0 shr 16) and 0xFF
        val g0 = (c0 shr 8) and 0xFF
        val b0 = c0 and 0xFF

        val a1 = (c1 ushr 24) and 0xFF
        val r1 = (c1 shr 16) and 0xFF
        val g1 = (c1 shr 8) and 0xFF
        val b1 = c1 and 0xFF

        return ((a0 + (a1 - a0) * w).roundToInt() shl 24) or
            ((r0 + (r1 - r0) * w).roundToInt() shl 16) or
            ((g0 + (g1 - g0) * w).roundToInt() shl 8) or
            (b0 + (b1 - b0) * w).roundToInt()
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

    /**
     * Full-resolution non-destructive export with progress callbacks, format selection (JPEG/PNG/WebP),
     * quality levels, custom dimensions, and optional confirmed overwrite or safe Pictures/FAZA Editor save.
     */
    suspend fun exportEditedPhoto(
        context: Context,
        sourceInfo: PhotoSourceInfo,
        state: EditorEditState,
        customPresets: List<EditorPreset>,
        format: PhotoOutputFormat,
        qualityPercent: Int,
        resolutionPreset: EditorExportResolution,
        customWidth: Int,
        customHeight: Int,
        preserveOriginal: Boolean,
        onProgress: (Float, String) -> Unit
    ): Result<EditorExportResult> = withContext(Dispatchers.IO) {
        var decodedFull: Bitmap? = null
        var renderedFull: Bitmap? = null
        var resizedOutput: Bitmap? = null
        try {
            onProgress(0.12f, "Decoding high-resolution source…")
            val targetMaxLongEdge = when (resolutionPreset) {
                EditorExportResolution.ORIGINAL -> 6000
                EditorExportResolution.K4 -> 3840
                EditorExportResolution.K2 -> 2560
                EditorExportResolution.P1080 -> 1920
                EditorExportResolution.CUSTOM -> when {
                    customWidth > 0 && customHeight > 0 -> max(customWidth, customHeight).coerceIn(64, 7680)
                    customWidth > 0 || customHeight > 0 -> (max(customWidth, customHeight) * 2).coerceIn(1920, 6000)
                    else -> 6000
                }
            }
            decodedFull = decodeWorkingBitmap(
                context = context,
                sourceUri = sourceInfo.uri,
                maxLongEdge = targetMaxLongEdge
            ) ?: error("Unable to decode image for export.")

            onProgress(0.38f, "Applying Lightroom adjustments, masks & grading…")
            renderedFull = renderEditedBitmap(
                source = decodedFull,
                state = state,
                customPresets = customPresets,
                applyCropGeometry = true
            )
            decodedFull.recycle()
            decodedFull = null

            onProgress(0.72f, "Scaling & encoding ${format.label}…")
            val (finalW, finalH) = resolveExportDimensions(
                renderedW = renderedFull.width,
                renderedH = renderedFull.height,
                resolutionPreset = resolutionPreset,
                customWidth = customWidth,
                customHeight = customHeight,
                stateResizeWidth = state.resizeWidth,
                stateResizeHeight = state.resizeHeight
            )

            val outputBitmap = if (finalW != renderedFull.width || finalH != renderedFull.height) {
                val out = Bitmap.createBitmap(finalW, finalH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                if (format == PhotoOutputFormat.JPG && renderedFull.hasAlpha()) {
                    canvas.drawColor(Color.WHITE)
                }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
                canvas.drawBitmap(
                    renderedFull,
                    android.graphics.Rect(0, 0, renderedFull.width, renderedFull.height),
                    android.graphics.Rect(0, 0, finalW, finalH),
                    paint
                )
                resizedOutput = out
                out
            } else if (format == PhotoOutputFormat.JPG && renderedFull.hasAlpha()) {
                val out = Bitmap.createBitmap(renderedFull.width, renderedFull.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(renderedFull, 0f, 0f, null)
                resizedOutput = out
                out
            } else {
                renderedFull
            }

            val shareDir = File(context.cacheDir, SHARE_CACHE_DIR).apply { if (!exists()) mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val cleanBase = sourceInfo.displayName.substringBeforeLast('.', "photo")
                .replace(Regex("[^A-Za-z0-9_-]+"), "_")
                .trim('_')
                .take(26)
                .ifBlank { "photo" }
            val fileName = "FAZA_EDIT_${cleanBase}_$stamp.${format.extension}"
            val stagedFile = File(shareDir, fileName)
            val safeQuality = if (format.supportsQuality) qualityPercent.coerceIn(10, 100) else 100

            FileOutputStream(stagedFile).use { fos ->
                val ok = outputBitmap.compress(compressFormatFor(format, safeQuality), safeQuality, fos)
                fos.flush()
                if (!ok) error("Failed to encode image in ${format.label} format.")
            }

            onProgress(0.90f, "Saving to device gallery…")
            var overwroteOriginal = false
            val savedUri = if (!preserveOriginal && tryOverwriteOriginal(context, sourceInfo.uri, stagedFile)) {
                overwroteOriginal = true
                sourceInfo.uri
            } else {
                persistExportToPictures(context, stagedFile, fileName, format.mimeType)
            }

            onProgress(1.0f, "Export complete!")
            Result.success(
                EditorExportResult(
                    savedUri = savedUri,
                    shareFile = stagedFile,
                    displayName = if (overwroteOriginal) sourceInfo.displayName else fileName,
                    folderPath = if (overwroteOriginal) "Original Location" else EXPORT_RELATIVE_PATH,
                    width = finalW,
                    height = finalH,
                    fileSizeBytes = stagedFile.length(),
                    mimeType = format.mimeType,
                    overwroteOriginal = overwroteOriginal
                )
            )
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            decodedFull?.takeIf { !it.isRecycled }?.recycle()
            renderedFull?.takeIf { !it.isRecycled }?.recycle()
            resizedOutput?.takeIf { !it.isRecycled }?.recycle()
        }
    }

    internal fun resolveExportDimensions(
        renderedW: Int,
        renderedH: Int,
        resolutionPreset: EditorExportResolution,
        customWidth: Int,
        customHeight: Int,
        stateResizeWidth: Int,
        stateResizeHeight: Int
    ): Pair<Int, Int> {
        val safeW = renderedW.coerceAtLeast(1)
        val safeH = renderedH.coerceAtLeast(1)
        if (resolutionPreset == EditorExportResolution.CUSTOM) {
            return when {
                customWidth > 0 && customHeight > 0 ->
                    PhotoResizeEngine.clampDimensionsSafely(customWidth, customHeight)
                customWidth > 0 -> {
                    val h = (customWidth.toDouble() * safeH / safeW).roundToInt().coerceAtLeast(1)
                    PhotoResizeEngine.clampDimensionsSafely(customWidth, h)
                }
                customHeight > 0 -> {
                    val w = (customHeight.toDouble() * safeW / safeH).roundToInt().coerceAtLeast(1)
                    PhotoResizeEngine.clampDimensionsSafely(w, customHeight)
                }
                else -> PhotoResizeEngine.clampDimensionsSafely(safeW, safeH)
            }
        }
        val maxEdge = resolutionPreset.maxLongEdgePx
        if (maxEdge != null && max(safeW, safeH) > maxEdge) {
            val scale = maxEdge.toDouble() / max(safeW, safeH).toDouble()
            return PhotoResizeEngine.clampDimensionsSafely(
                (safeW * scale).roundToInt(),
                (safeH * scale).roundToInt()
            )
        }
        if (resolutionPreset == EditorExportResolution.ORIGINAL && (stateResizeWidth > 0 || stateResizeHeight > 0)) {
            return when {
                stateResizeWidth > 0 && stateResizeHeight > 0 ->
                    PhotoResizeEngine.clampDimensionsSafely(stateResizeWidth, stateResizeHeight)
                stateResizeWidth > 0 -> {
                    val h = (stateResizeWidth.toDouble() * safeH / safeW).roundToInt().coerceAtLeast(1)
                    PhotoResizeEngine.clampDimensionsSafely(stateResizeWidth, h)
                }
                else -> {
                    val w = (stateResizeHeight.toDouble() * safeW / safeH).roundToInt().coerceAtLeast(1)
                    PhotoResizeEngine.clampDimensionsSafely(w, stateResizeHeight)
                }
            }
        }
        return PhotoResizeEngine.clampDimensionsSafely(safeW, safeH)
    }

    private fun compressFormatFor(format: PhotoOutputFormat, quality: Int): Bitmap.CompressFormat {
        return when (format) {
            PhotoOutputFormat.JPG -> Bitmap.CompressFormat.JPEG
            PhotoOutputFormat.PNG -> Bitmap.CompressFormat.PNG
            PhotoOutputFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (quality >= 100) Bitmap.CompressFormat.WEBP_LOSSLESS else Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }
    }

    private fun tryOverwriteOriginal(context: Context, targetUri: Uri, stagedFile: File): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                stagedFile.inputStream().use { input -> input.copyTo(out) }
                true
            } ?: false
        }.getOrDefault(false)
    }

    private fun persistExportToPictures(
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
                put(MediaStore.Images.Media.RELATIVE_PATH, EXPORT_RELATIVE_PATH)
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
            val targetDir = File(publicPictures, "FAZA Player/FAZA Editor").let { dir ->
                if (dir.exists() || dir.mkdirs()) dir
                else {
                    val fallback = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
                    File(fallback, "FAZA Player/FAZA Editor").apply { mkdirs() }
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

    fun shareExportedFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String
    ): Result<Unit> = runCatching {
        require(file.exists() && file.length() > 0L) { "Exported image file is unavailable." }
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "image/*" }
            putExtra(Intent.EXTRA_STREAM, contentUri)
            clipData = ClipData.newUri(context.contentResolver, file.name, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        val targets = context.packageManager.queryIntentActivities(sendIntent, PackageManager.MATCH_DEFAULT_ONLY)
        for (info in targets) {
            runCatching {
                context.grantUriPermission(
                    info.activityInfo.packageName,
                    contentUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        context.startActivity(chooser)
    }
}
