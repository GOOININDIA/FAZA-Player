package com.example.editz.engine

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure-Kotlin image math helpers for adjustments, color matrices, crop clamping, and preview scaling.
 * Intentionally free of Android framework dependencies so every calculation can be unit-tested on the JVM.
 */
object AdjustmentMath {

    /**
     * Computes scale factor and target dimensions so the longest edge never exceeds [maxLongEdgePx].
     */
    fun computeDownscaledSize(
        sourceWidth: Int,
        sourceHeight: Int,
        maxLongEdgePx: Int = 2048
    ): Pair<Int, Int> {
        if (sourceWidth <= 0 || sourceHeight <= 0) return 1 to 1
        val longEdge = max(sourceWidth, sourceHeight)
        if (longEdge <= maxLongEdgePx) return sourceWidth to sourceHeight
        val scale = maxLongEdgePx.toFloat() / longEdge.toFloat()
        val w = (sourceWidth * scale).roundToInt().coerceAtLeast(1)
        val h = (sourceHeight * scale).roundToInt().coerceAtLeast(1)
        return w to h
    }

    /**
     * Builds a 4x5 (20-element) row-major RGBA ColorMatrix array combining:
     * - [brightness] in [-1f, 1f]
     * - [contrast] in [-1f, 1f] (0f = neutral 1.0x)
     * - [saturation] in [0f, 2f] (1f = neutral)
     * - [warmth] in [-1f, 1f] (negative = cool blue, positive = warm amber)
     */
    fun buildAdjustmentMatrix(
        brightness: Float,
        contrast: Float,
        saturation: Float,
        warmth: Float
    ): FloatArray {
        var result = identityMatrix()

        // 1. Saturation (Rec. 709 luminance weights)
        val sat = saturation.coerceIn(0f, 2f)
        if (sat != 1f) {
            val invSat = 1f - sat
            val rWeight = 0.2126f * invSat
            val gWeight = 0.7152f * invSat
            val bWeight = 0.0722f * invSat
            val satMatrix = floatArrayOf(
                rWeight + sat, gWeight, bWeight, 0f, 0f,
                rWeight, gWeight + sat, bWeight, 0f, 0f,
                rWeight, gWeight, bWeight + sat, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
            result = multiplyMatrices(satMatrix, result)
        }

        // 2. Warmth (R/B channel temperature shift)
        val w = warmth.coerceIn(-1f, 1f)
        if (w != 0f) {
            val rGain = (1f + w * 0.18f).coerceIn(0.6f, 1.4f)
            val gGain = (1f + w * 0.04f).coerceIn(0.85f, 1.15f)
            val bGain = (1f - w * 0.18f).coerceIn(0.6f, 1.4f)
            val warmthOffset = w * 14f
            val warmMatrix = floatArrayOf(
                rGain, 0f, 0f, 0f, warmthOffset,
                0f, gGain, 0f, 0f, warmthOffset * 0.25f,
                0f, 0f, bGain, 0f, -warmthOffset,
                0f, 0f, 0f, 1f, 0f
            )
            result = multiplyMatrices(warmMatrix, result)
        }

        // 3. Contrast (scales around mid-gray 128)
        val c = contrast.coerceIn(-1f, 1f)
        if (c != 0f) {
            val scale = if (c >= 0f) 1f + c * 1.25f else (1f + c * 0.75f).coerceAtLeast(0.25f)
            val translate = (-0.5f * scale + 0.5f) * 255f
            val contrastMatrix = floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
            result = multiplyMatrices(contrastMatrix, result)
        }

        // 4. Brightness (additive luminance shift in [-100, +100])
        val b = brightness.coerceIn(-1f, 1f)
        if (b != 0f) {
            val shift = b * 100f
            val brightMatrix = floatArrayOf(
                1f, 0f, 0f, 0f, shift,
                0f, 1f, 0f, 0f, shift,
                0f, 0f, 1f, 0f, shift,
                0f, 0f, 0f, 1f, 0f
            )
            result = multiplyMatrices(brightMatrix, result)
        }

        return result
    }

    /**
     * Blends an identity 4x5 matrix toward [targetMatrix] by [intensity] in [0f, 1f].
     */
    fun interpolateColorMatrix(targetMatrix: FloatArray, intensity: Float): FloatArray {
        require(targetMatrix.size == 20) { "ColorMatrix must have 20 elements" }
        val t = intensity.coerceIn(0f, 1f)
        val id = identityMatrix()
        return FloatArray(20) { i ->
            id[i] + (targetMatrix[i] - id[i]) * t
        }
    }

    /**
     * Multiplies two 4x5 color matrices (a * b).
     */
    fun multiplyMatrices(a: FloatArray, b: FloatArray): FloatArray {
        require(a.size == 20 && b.size == 20) { "Matrices must have 20 elements" }
        val out = FloatArray(20)
        for (row in 0 until 4) {
            val rowOffset = row * 5
            for (col in 0 until 4) {
                var sum = 0f
                for (k in 0 until 4) {
                    sum += a[rowOffset + k] * b[k * 5 + col]
                }
                out[rowOffset + col] = sum
            }
            var offsetSum = a[rowOffset + 4]
            for (k in 0 until 4) {
                offsetSum += a[rowOffset + k] * b[k * 5 + 4]
            }
            out[rowOffset + 4] = offsetSum
        }
        return out
    }

    fun identityMatrix(): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    /**
     * Computes vignette darkening alpha [0f..0.88f] for a normalized radial distance from center.
     * [vignetteStrength] in [0f, 1f], [normalizedRadius] in [0f, ~1.414f].
     */
    fun computeVignetteAlpha(vignetteStrength: Float, normalizedRadius: Float): Float {
        val strength = vignetteStrength.coerceIn(0f, 1f)
        if (strength <= 0.001f) return 0f
        val r = normalizedRadius.coerceAtLeast(0f)
        val innerStart = 0.42f - strength * 0.14f
        if (r <= innerStart) return 0f
        val falloff = ((r - innerStart) / (1.05f - innerStart).coerceAtLeast(0.1f)).coerceIn(0f, 1f)
        val smooth = falloff * falloff * (3f - 2f * falloff)
        return (smooth * strength * 0.85f).coerceIn(0f, 0.88f)
    }

    /**
     * Computes unsharp-mask sharpened RGB channel value given [center], [neighborAverage], and [sharpness] in [0f, 1f].
     */
    fun applyUnsharpChannel(center: Int, neighborAverage: Int, sharpness: Float): Int {
        val amount = sharpness.coerceIn(0f, 1f) * 1.6f
        val sharpened = center + amount * (center - neighborAverage)
        return sharpened.roundToInt().coerceIn(0, 255)
    }

    /**
     * Fits a normalized crop rectangle inside [0f..1f] while matching [targetAspectRatio] (width / height)
     * relative to a canvas of [sourceWidth] x [sourceHeight]. If [targetAspectRatio] is null, clamps freely.
     */
    data class NormalizedRect(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float
    ) {
        val width: Float get() = (right - left).coerceAtLeast(0.05f)
        val height: Float get() = (bottom - top).coerceAtLeast(0.05f)
    }

    fun fitNormalizedCropRect(
        current: NormalizedRect,
        sourceWidth: Int,
        sourceHeight: Int,
        targetAspectRatio: Float?
    ): NormalizedRect {
        val safeL = current.left.coerceIn(0f, 0.9f)
        val safeT = current.top.coerceIn(0f, 0.9f)
        val safeR = current.right.coerceIn(safeL + 0.1f, 1f)
        val safeB = current.bottom.coerceIn(safeT + 0.1f, 1f)
        if (targetAspectRatio == null || sourceWidth <= 0 || sourceHeight <= 0) {
            return NormalizedRect(safeL, safeT, safeR, safeB)
        }
        val sourceRatio = sourceWidth.toFloat() / sourceHeight.toFloat()
        // Desired normalized width / height ratio
        val normRatio = targetAspectRatio / sourceRatio
        val centerX = (safeL + safeR) * 0.5f
        val centerY = (safeT + safeB) * 0.5f
        val currentW = safeR - safeL
        val currentH = safeB - safeT

        var newW = currentW
        var newH = currentW / normRatio
        if (newH > currentH) {
            newH = currentH
            newW = currentH * normRatio
        }
        if (newW > 1f) {
            newW = 1f
            newH = (1f / normRatio).coerceAtMost(1f)
        }
        if (newH > 1f) {
            newH = 1f
            newW = normRatio.coerceAtMost(1f)
        }
        val halfW = newW * 0.5f
        val halfH = newH * 0.5f
        val clampedCx = centerX.coerceIn(halfW, 1f - halfW)
        val clampedCy = centerY.coerceIn(halfH, 1f - halfH)
        return NormalizedRect(
            left = (clampedCx - halfW).coerceIn(0f, 1f),
            top = (clampedCy - halfH).coerceIn(0f, 1f),
            right = (clampedCx + halfW).coerceIn(0f, 1f),
            bottom = (clampedCy + halfH).coerceIn(0f, 1f)
        )
    }

    fun distanceBetween(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }
}
