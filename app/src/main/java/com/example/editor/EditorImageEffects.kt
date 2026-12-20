package com.example.editor

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Modular image processing kernels for FAZA Editor's Lightroom-style tools:
 * - Sky, Color Range, and Luminance Range mask evaluators
 * - White balance & color eyedropper samplers
 * - Glow (Bloom, Diffusion, Halation, Motion, Streak)
 * - Bokeh-styled Lens Blur (Circle, Bubble, 5-blade, Ring)
 * - Chrominance-only Color Noise Reduction
 * - Object Remove (perimeter patch interpolation)
 * - Geometry distortion & aspect warp
 */
internal object EditorImageEffects {

    fun sampleWhiteBalanceFromNormalizedPoint(
        bitmap: Bitmap,
        xNorm: Float,
        yNorm: Float
    ): Pair<Float, Float> {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return 0f to 0f
        val cx = (xNorm * w).roundToInt().coerceIn(0, w - 1)
        val cy = (yNorm * h).roundToInt().coerceIn(0, h - 1)
        var sumR = 0f
        var sumG = 0f
        var sumB = 0f
        var count = 0
        for (dy in -2..2) {
            for (dx in -2..2) {
                val px = (cx + dx).coerceIn(0, w - 1)
                val py = (cy + dy).coerceIn(0, h - 1)
                val p = bitmap.getPixel(px, py)
                sumR += ((p shr 16) and 0xFF)
                sumG += ((p shr 8) and 0xFF)
                sumB += (p and 0xFF)
                count++
            }
        }
        if (count == 0) return 0f to 0f
        val r = sumR / count
        val g = sumG / count
        val b = sumB / count
        val avg = ((r + g + b) / 3f).coerceAtLeast(16f)
        // Neutralizing warm cast shifts Temperature cooler, neutralizing green cast shifts Tint magenta
        val temp = (((b - r) / avg) * 95f).coerceIn(-100f, 100f).roundToInt().toFloat()
        val tint = (((g - (r + b) * 0.5f) / avg) * 95f).coerceIn(-100f, 100f).roundToInt().toFloat()
        return temp to tint
    }

    fun computeAutoWhiteBalance(bitmap: Bitmap): Pair<Float, Float> {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return 0f to 0f
        val stepX = max(1, w / 64)
        val stepY = max(1, h / 64)
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var n = 0L
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val p = bitmap.getPixel(x, y)
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val luma = (r + g + b) / 3
                if (luma in 24..235) {
                    sumR += r
                    sumG += g
                    sumB += b
                    n++
                }
                x += stepX
            }
            y += stepY
        }
        if (n == 0L) return 0f to 0f
        val avgR = sumR.toFloat() / n
        val avgG = sumG.toFloat() / n
        val avgB = sumB.toFloat() / n
        val temp = (((avgB - avgR) / 255f) * 110f).coerceIn(-65f, 65f).roundToInt().toFloat()
        val tint = (((avgG - (avgR + avgB) * 0.5f) / 255f) * 95f).coerceIn(-45f, 45f).roundToInt().toFloat()
        return temp to tint
    }

    fun sampleHsvFromNormalizedPoint(
        bitmap: Bitmap,
        xNorm: Float,
        yNorm: Float
    ): Triple<Float, Float, Float> {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return Triple(45f, 0.5f, 0.5f)
        val cx = (xNorm * w).roundToInt().coerceIn(0, w - 1)
        val cy = (yNorm * h).roundToInt().coerceIn(0, h - 1)
        var sumR = 0
        var sumG = 0
        var sumB = 0
        var n = 0
        for (dy in -2..2) {
            for (dx in -2..2) {
                val p = bitmap.getPixel((cx + dx).coerceIn(0, w - 1), (cy + dy).coerceIn(0, h - 1))
                sumR += (p shr 16) and 0xFF
                sumG += (p shr 8) and 0xFF
                sumB += p and 0xFF
                n++
            }
        }
        val avgRgb = Color.rgb(
            (sumR / max(1, n)).coerceIn(0, 255),
            (sumG / max(1, n)).coerceIn(0, 255),
            (sumB / max(1, n)).coerceIn(0, 255)
        )
        val hsv = FloatArray(3)
        Color.colorToHSV(avgRgb, hsv)
        val luma = (0.299f * (sumR / max(1, n)) + 0.587f * (sumG / max(1, n)) + 0.114f * (sumB / max(1, n))) / 255f
        return Triple(hsv[0], hsv[1], luma.coerceIn(0f, 1f))
    }

    fun bandForHue(hueDeg: Float): HslColorBand {
        return HslColorBand.entries.minByOrNull { band ->
            val d = abs(hueDeg - band.centerHueDeg) % 360f
            if (d > 180f) 360f - d else d
        } ?: HslColorBand.RED
    }

    fun computeSkySaliencyMask(pixels: IntArray, w: Int, h: Int): FloatArray {
        val out = FloatArray(w * h)
        val invH = 1f / max(1, h)
        val hsv = FloatArray(3)
        for (y in 0 until h) {
            val yNorm = y * invH
            val verticalPrior = (1f - smoothstep(0.18f, 0.72f, yNorm))
            val rowOffset = y * w
            for (x in 0 until w) {
                val p = pixels[rowOffset + x]
                val r = ((p shr 16) and 0xFF).toFloat()
                val g = ((p shr 8) and 0xFF).toFloat()
                val b = (p and 0xFF).toFloat()
                val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                Color.colorToHSV(p, hsv)
                val hue = hsv[0]
                val sat = hsv[1]
                // Blue/cyan sky OR bright overcast/sunset sky in upper frame
                val blueSky = if (hue in 175f..255f) (1f - abs(hue - 210f) / 45f).coerceIn(0f, 1f) else 0f
                val warmSky = if (hue in 10f..55f && luma > 0.48f) 0.55f else 0f
                val brightNeutral = if (luma > 0.55f && sat < 0.25f) (luma - 0.45f) * 1.3f else 0f
                val colorPrior = max(blueSky * 0.95f, max(warmSky, brightNeutral)).coerceIn(0f, 1f)
                val score = (verticalPrior * 0.58f + colorPrior * 0.62f * verticalPrior.coerceAtLeast(0.25f)).coerceIn(0f, 1f)
                out[rowOffset + x] = smoothstep(0.28f, 0.72f, score)
            }
        }
        return out
    }

    fun evaluateColorRangeMask(
        mask: SelectiveMask,
        r: Float,
        g: Float,
        b: Float,
        hsvScratch: FloatArray
    ): Float {
        val rgbInt = (r.roundToInt().coerceIn(0, 255) shl 16) or
            (g.roundToInt().coerceIn(0, 255) shl 8) or
            b.roundToInt().coerceIn(0, 255)
        Color.colorToHSV(rgbInt, hsvScratch)
        val hue = hsvScratch[0]
        val sat = hsvScratch[1]
        val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        val dHueRaw = abs(hue - mask.targetHue) % 360f
        val dHue = (if (dHueRaw > 180f) 360f - dHueRaw else dHueRaw) / 180f
        val dSat = abs(sat - mask.targetSat)
        val dLum = abs(luma - mask.targetLuma)
        val dist = sqrt(dHue * dHue * 1.8f + dSat * dSat * 0.65f + dLum * dLum * 0.35f)
        val radius = (mask.rangeRefine / 100f * 0.75f).coerceIn(0.06f, 0.85f)
        return 1f - smoothstep(radius * 0.35f, radius, dist)
    }

    fun evaluateLuminanceRangeMask(mask: SelectiveMask, r: Float, g: Float, b: Float): Float {
        val luma = ((0.299f * r + 0.587f * g + 0.114f * b) / 255f).coerceIn(0f, 1f)
        val lo = min(mask.lumMin, mask.lumMax)
        val hi = max(mask.lumMin, mask.lumMax)
        val falloff = (mask.feather * 0.25f).coerceIn(0.04f, 0.28f)
        val lowPass = smoothstep(lo - falloff, lo + falloff * 0.4f, luma)
        val highPass = 1f - smoothstep(hi - falloff * 0.4f, hi + falloff, luma)
        return (lowPass * highPass).coerceIn(0f, 1f)
    }

    fun applyGeometryWarp(
        pixels: IntArray,
        w: Int,
        h: Int,
        distortion: Float,
        aspectStretch: Float,
        scalePct: Float,
        offsetXPct: Float,
        offsetYPct: Float,
        expandMirrored: Boolean
    ) {
        val k = (distortion / 100f) * 0.38f
        val aspFactor = (1f + (aspectStretch / 100f) * 0.32f).coerceIn(0.65f, 1.45f)
        val scale = (scalePct / 100f).coerceIn(0.5f, 2.0f)
        val shiftX = (offsetXPct / 100f) * w * 0.35f
        val shiftY = (offsetYPct / 100f) * h * 0.35f
        if (abs(k) < 0.002f && abs(aspFactor - 1f) < 0.002f && abs(scale - 1f) < 0.002f && abs(shiftX) < 0.5f && abs(shiftY) < 0.5f) {
            return
        }
        val copy = pixels.clone()
        val cx = w * 0.5f
        val cy = h * 0.5f
        val maxR = hypot(cx, cy).coerceAtLeast(1f)
        for (y in 0 until h) {
            val dyNorm = (y - cy - shiftY) / (scale * maxR)
            for (x in 0 until w) {
                val dxNorm = ((x - cx - shiftX) / aspFactor) / (scale * maxR)
                val r2 = dxNorm * dxNorm + dyNorm * dyNorm
                val distFactor = 1f + k * r2
                val sxF = cx + dxNorm * distFactor * maxR
                val syF = cy + dyNorm * distFactor * maxR
                val sx = sxF.roundToInt()
                val sy = syF.roundToInt()
                pixels[y * w + x] = if (sx in 0 until w && sy in 0 until h) {
                    copy[sy * w + sx]
                } else if (expandMirrored) {
                    val mx = mirrorIndex(sx, w)
                    val my = mirrorIndex(sy, h)
                    copy[my * w + mx]
                } else {
                    0xFF0A0B0F.toInt()
                }
            }
        }
    }

    private fun mirrorIndex(i: Int, limit: Int): Int {
        if (limit <= 1) return 0
        var v = i
        while (v < 0 || v >= limit) {
            v = if (v < 0) -v else (2 * limit - 2 - v)
        }
        return v.coerceIn(0, limit - 1)
    }

    /**
     * Chrominance-only noise reduction: preserves luminance detail while smoothing chroma blotches.
     */
    fun applyColorNoiseReduction(
        pixels: IntArray,
        w: Int,
        h: Int,
        amount: Float,
        detail: Float,
        smoothness: Float,
        boxBlurFn: (IntArray, Int, Int, Int) -> IntArray
    ) {
        if (amount <= 0.5f) return
        val radius = (1 + ((smoothness / 100f) * 5f)).roundToInt().coerceIn(1, 7)
        val blurred = boxBlurFn(pixels, w, h, radius)
        val strength = ((amount / 100f) * (1.1f - (detail / 100f) * 0.45f)).coerceIn(0f, 0.95f)
        for (i in pixels.indices) {
            val p = pixels[i]
            val bp = blurred[i]
            val a = (p ushr 24) and 0xFF
            val r = ((p shr 16) and 0xFF).toFloat()
            val g = ((p shr 8) and 0xFF).toFloat()
            val b = (p and 0xFF).toFloat()
            val lumaOrig = 0.299f * r + 0.587f * g + 0.114f * b

            val br = ((bp shr 16) and 0xFF).toFloat()
            val bg = ((bp shr 8) and 0xFF).toFloat()
            val bb = (bp and 0xFF).toFloat()
            val lumaBlur = 0.299f * br + 0.587f * bg + 0.114f * bb

            // Blend only chroma difference (channel - luma), preserving sharp luminance edges
            val targetR = lumaOrig + (br - lumaBlur)
            val targetG = lumaOrig + (bg - lumaBlur)
            val targetB = lumaOrig + (bb - lumaBlur)

            val nr = (r + (targetR - r) * strength).roundToInt().coerceIn(0, 255)
            val ng = (g + (targetG - g) * strength).roundToInt().coerceIn(0, 255)
            val nb = (b + (targetB - b) * strength).roundToInt().coerceIn(0, 255)
            pixels[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
        }
    }

    /**
     * Optical Glow pass supporting Bloom, Diffusion, Halation, Motion, and Anamorphic Streak.
     */
    fun applyGlowEffect(
        pixels: IntArray,
        w: Int,
        h: Int,
        style: GlowStyle,
        amount: Float,
        blurRadiusScale: Float,
        boxBlurFn: (IntArray, Int, Int, Int) -> IntArray
    ) {
        if (amount <= 0.5f) return
        val strength = (amount / 100f).coerceIn(0f, 1f)
        val count = pixels.size
        val highlightBuf = IntArray(count)

        val lumaThreshold = when (style) {
            GlowStyle.DIFFUSION -> 75f
            GlowStyle.MOTION -> 95f
            GlowStyle.BLOOM -> 145f
            GlowStyle.HALATION -> 165f
            GlowStyle.STREAK -> 185f
        }

        for (i in 0 until count) {
            val p = pixels[i]
            val r = ((p shr 16) and 0xFF).toFloat()
            val g = ((p shr 8) and 0xFF).toFloat()
            val b = (p and 0xFF).toFloat()
            val luma = 0.299f * r + 0.587f * g + 0.114f * b
            val gate = smoothstep(lumaThreshold, 250f, luma)
            val hr = (r * gate).roundToInt().coerceIn(0, 255)
            val hg = (g * gate).roundToInt().coerceIn(0, 255)
            val hb = (b * gate).roundToInt().coerceIn(0, 255)
            highlightBuf[i] = (0xFF shl 24) or (hr shl 16) or (hg shl 8) or hb
        }

        val glowField = when (style) {
            GlowStyle.BLOOM, GlowStyle.DIFFUSION, GlowStyle.HALATION -> {
                val r = (10f * blurRadiusScale).roundToInt().coerceIn(3, 18)
                boxBlurFn(highlightBuf, w, h, r)
            }
            GlowStyle.MOTION -> {
                // Directional diagonal motion streak
                directionalBlur(highlightBuf, w, h, (14f * blurRadiusScale).roundToInt().coerceIn(4, 24), diag = true)
            }
            GlowStyle.STREAK -> {
                // Anamorphic horizontal light streaks
                directionalBlur(highlightBuf, w, h, (22f * blurRadiusScale).roundToInt().coerceIn(6, 36), diag = false)
            }
        }

        for (i in 0 until count) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            var r = ((p shr 16) and 0xFF).toFloat()
            var g = ((p shr 8) and 0xFF).toFloat()
            var b = (p and 0xFF).toFloat()

            val gp = glowField[i]
            val gr = ((gp shr 16) and 0xFF).toFloat()
            val gg = ((gp shr 8) and 0xFF).toFloat()
            val gb = (gp and 0xFF).toFloat()

            when (style) {
                GlowStyle.BLOOM -> {
                    val f = strength * 0.92f
                    r = screenBlend(r, gr * f)
                    g = screenBlend(g, gg * f)
                    b = screenBlend(b, gb * f)
                }
                GlowStyle.DIFFUSION -> {
                    val f = strength * 0.52f
                    r += (gr - r * 0.25f) * f
                    g += (gg - g * 0.25f) * f
                    b += (gb - b * 0.25f) * f
                }
                GlowStyle.HALATION -> {
                    val f = strength * 1.1f
                    r = screenBlend(r, gr * f * 1.25f)
                    g = screenBlend(g, gg * f * 0.42f)
                    b = screenBlend(b, gb * f * 0.14f)
                }
                GlowStyle.MOTION -> {
                    val f = strength * 0.78f
                    r = r + (gr - r) * f * 0.45f + gr * f * 0.45f
                    g = g + (gg - g) * f * 0.45f + gg * f * 0.45f
                    b = b + (gb - b) * f * 0.45f + gb * f * 0.45f
                }
                GlowStyle.STREAK -> {
                    val f = strength * 1.05f
                    r = screenBlend(r, gr * f * 0.9f)
                    g = screenBlend(g, gg * f * 0.95f)
                    b = screenBlend(b, gb * f * 1.18f)
                }
            }

            pixels[i] = (a shl 24) or
                (r.roundToInt().coerceIn(0, 255) shl 16) or
                (g.roundToInt().coerceIn(0, 255) shl 8) or
                b.roundToInt().coerceIn(0, 255)
        }
    }

    private fun directionalBlur(src: IntArray, w: Int, h: Int, radius: Int, diag: Boolean): IntArray {
        val dst = IntArray(src.size)
        val r = radius.coerceIn(2, 36)
        for (y in 0 until h) {
            for (x in 0 until w) {
                var sr = 0
                var sg = 0
                var sb = 0
                var count = 0
                for (k in -r..r step 2) {
                    val sx = (x + k).coerceIn(0, w - 1)
                    val sy = (if (diag) y + k / 2 else y).coerceIn(0, h - 1)
                    val p = src[sy * w + sx]
                    sr += (p shr 16) and 0xFF
                    sg += (p shr 8) and 0xFF
                    sb += p and 0xFF
                    count++
                }
                dst[y * w + x] = (0xFF shl 24) or
                    ((sr / count) shl 16) or
                    ((sg / count) shl 8) or
                    (sb / count)
            }
        }
        return dst
    }

    fun applyContentAwareRemoveSpot(
        pixels: IntArray,
        w: Int,
        h: Int,
        cx: Int,
        cy: Int,
        radius: Int,
        intensity: Float
    ) {
        val rSq = radius * radius
        val snapshot = pixels.clone()
        val ringR = (radius + max(3, radius / 3)).coerceAtLeast(4)
        for (dy in -radius..radius) {
            val py = cy + dy
            if (py !in 0 until h) continue
            for (dx in -radius..radius) {
                val d2 = dx * dx + dy * dy
                if (d2 > rSq) continue
                val px = cx + dx
                if (px !in 0 until w) continue
                // Sample 4 opposite perimeter neighbors around the spot and inverse-distance weight them
                var accR = 0f
                var accG = 0f
                var accB = 0f
                var accW = 0f
                val angles = 6
                for (k in 0 until angles) {
                    val ang = (k.toFloat() / angles) * (2f * PI.toFloat())
                    val sx = (cx + cos(ang) * ringR + dx * 0.25f).roundToInt().coerceIn(0, w - 1)
                    val sy = (cy + sin(ang) * ringR + dy * 0.25f).roundToInt().coerceIn(0, h - 1)
                    val distToSample = hypot((px - sx).toFloat(), (py - sy).toFloat()).coerceAtLeast(1f)
                    val weight = 1f / (distToSample * distToSample)
                    val sp = snapshot[sy * w + sx]
                    accR += ((sp shr 16) and 0xFF) * weight
                    accG += ((sp shr 8) and 0xFF) * weight
                    accB += (sp and 0xFF) * weight
                    accW += weight
                }
                if (accW > 0f) {
                    val distNorm = sqrt(d2.toFloat()) / radius.toFloat().coerceAtLeast(1f)
                    val blend = smoothstep(1f, 0.18f, distNorm) * intensity.coerceIn(0.4f, 1f)
                    val cur = snapshot[py * w + px]
                    val cr = ((cur shr 16) and 0xFF).toFloat()
                    val cg = ((cur shr 8) and 0xFF).toFloat()
                    val cb = (cur and 0xFF).toFloat()
                    val fillR = accR / accW
                    val fillG = accG / accW
                    val fillB = accB / accW
                    val nr = (cr + (fillR - cr) * blend).roundToInt().coerceIn(0, 255)
                    val ng = (cg + (fillG - cg) * blend).roundToInt().coerceIn(0, 255)
                    val nb = (cb + (fillB - cb) * blend).roundToInt().coerceIn(0, 255)
                    pixels[py * w + px] = (cur and 0xFF000000.toInt()) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }
    }

    /**
     * Evaluates lens blur depth weight [0 = sharp in focus, 1 = blurred out of focus].
     */
    fun computeLensBlurFocusWeight(
        xNorm: Float,
        yNorm: Float,
        subjectScore: Float?,
        state: EditorEditState
    ): Float {
        return if (state.blurFocusSubject && subjectScore != null) {
            (1f - subjectScore).coerceIn(0f, 1f)
        } else {
            val d = hypot(xNorm - state.blurFocusX, yNorm - state.blurFocusY)
            val focusR = state.blurFocusRange.coerceIn(0.10f, 0.85f)
            smoothstep(focusR * 0.45f, focusR * 1.45f, d)
        }
    }

    fun applyBokehHighlightShape(
        r: Float,
        g: Float,
        b: Float,
        br: Float,
        bg: Float,
        bb: Float,
        blurWeight: Float,
        style: BokehStyle
    ): Triple<Float, Float, Float> {
        val bLuma = (0.299f * br + 0.587f * bg + 0.114f * bb) / 255f
        val origLuma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        val boost = when (style) {
            BokehStyle.CIRCLE -> 0f
            BokehStyle.BUBBLE -> if (bLuma > 0.65f) (bLuma - 0.65f) * 58f * blurWeight else 0f
            BokehStyle.FIVE_BLADE -> if (bLuma > 0.60f) (bLuma - 0.60f) * 34f * blurWeight else 0f
            BokehStyle.RING -> if (bLuma > 0.62f && abs(bLuma - origLuma) > 0.04f) (bLuma - 0.58f) * 64f * blurWeight else 0f
        }
        val nr = (r + (br - r) * blurWeight + boost).coerceIn(0f, 255f)
        val ng = (g + (bg - g) * blurWeight + boost).coerceIn(0f, 255f)
        val nb = (b + (bb - b) * blurWeight + boost).coerceIn(0f, 255f)
        return Triple(nr, ng, nb)
    }

    private fun screenBlend(base: Float, add: Float): Float {
        val a = (base / 255f).coerceIn(0f, 1f)
        val b = (add / 255f).coerceIn(0f, 1f)
        return (1f - (1f - a) * (1f - b)) * 255f
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val denom = (edge1 - edge0).takeIf { abs(it) > 0.0001f } ?: return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / denom).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
