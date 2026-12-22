package com.example.editz

import com.example.editz.engine.AdjustmentMath
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdjustmentMathTest {

    @Test
    fun computeDownscaledSize_capsLongEdgeAt2048PreservingAspectRatio() {
        val (w1, h1) = AdjustmentMath.computeDownscaledSize(4096, 2048, maxLongEdgePx = 2048)
        assertEquals(2048, w1)
        assertEquals(1024, h1)

        val (w2, h2) = AdjustmentMath.computeDownscaledSize(1500, 3000, maxLongEdgePx = 2048)
        assertEquals(1024, w2)
        assertEquals(2048, h2)

        val (w3, h3) = AdjustmentMath.computeDownscaledSize(1200, 800, maxLongEdgePx = 2048)
        assertEquals(1200, w3)
        assertEquals(800, h3)
    }

    @Test
    fun buildAdjustmentMatrix_neutralProducesIdentity() {
        val matrix = AdjustmentMath.buildAdjustmentMatrix(
            brightness = 0f,
            contrast = 0f,
            saturation = 1f,
            warmth = 0f
        )
        assertArrayEquals(AdjustmentMath.identityMatrix(), matrix, 0.0001f)
    }

    @Test
    fun buildAdjustmentMatrix_brightnessShiftsAllChannelsEqually() {
        val matrix = AdjustmentMath.buildAdjustmentMatrix(
            brightness = 0.5f,
            contrast = 0f,
            saturation = 1f,
            warmth = 0f
        )
        assertEquals(50f, matrix[4], 0.01f)
        assertEquals(50f, matrix[9], 0.01f)
        assertEquals(50f, matrix[14], 0.01f)
    }

    @Test
    fun buildAdjustmentMatrix_zeroSaturationCollapsesToRec709Luminance() {
        val matrix = AdjustmentMath.buildAdjustmentMatrix(
            brightness = 0f,
            contrast = 0f,
            saturation = 0f,
            warmth = 0f
        )
        // Row 0, 1, 2 should match Rec.709 weights (0.2126, 0.7152, 0.0722)
        assertEquals(0.2126f, matrix[0], 0.001f)
        assertEquals(0.7152f, matrix[1], 0.001f)
        assertEquals(0.0722f, matrix[2], 0.001f)
        assertEquals(matrix[0], matrix[5], 0.001f)
        assertEquals(matrix[1], matrix[6], 0.001f)
        assertEquals(matrix[2], matrix[7], 0.001f)
    }

    @Test
    fun buildAdjustmentMatrix_warmthBoostsRedAndReducesBlue() {
        val warm = AdjustmentMath.buildAdjustmentMatrix(
            brightness = 0f,
            contrast = 0f,
            saturation = 1f,
            warmth = 0.8f
        )
        assertTrue("Expected red gain > 1", warm[0] > 1f)
        assertTrue("Expected blue gain < 1", warm[12] < 1f)
        assertTrue("Expected positive red offset", warm[4] > 0f)
        assertTrue("Expected negative blue offset", warm[14] < 0f)
    }

    @Test
    fun buildAdjustmentMatrix_positiveContrastIncreasesDiagonalScale() {
        val contrast = AdjustmentMath.buildAdjustmentMatrix(
            brightness = 0f,
            contrast = 0.5f,
            saturation = 1f,
            warmth = 0f
        )
        assertTrue(contrast[0] > 1f)
        assertTrue(contrast[6] > 1f)
        assertTrue(contrast[12] > 1f)
        assertTrue(contrast[4] < 0f) // negative translation keeps mid-gray anchored
    }

    @Test
    fun vignetteAlpha_isZeroAtCenterAndIncreasesTowardEdges() {
        assertEquals(0f, AdjustmentMath.computeVignetteAlpha(0.8f, 0f), 0.0001f)
        val mid = AdjustmentMath.computeVignetteAlpha(0.8f, 0.65f)
        val edge = AdjustmentMath.computeVignetteAlpha(0.8f, 1.0f)
        assertTrue(mid > 0f)
        assertTrue(edge > mid)
        assertTrue(edge <= 0.88f)
    }

    @Test
    fun unsharpChannel_amplifiesEdgeDifferenceAndClamps0To255() {
        val sharpened = AdjustmentMath.applyUnsharpChannel(center = 160, neighborAverage = 120, sharpness = 0.5f)
        assertTrue(sharpened > 160)
        val clampedHigh = AdjustmentMath.applyUnsharpChannel(center = 250, neighborAverage = 50, sharpness = 1f)
        assertEquals(255, clampedHigh)
        val clampedLow = AdjustmentMath.applyUnsharpChannel(center = 10, neighborAverage = 200, sharpness = 1f)
        assertEquals(0, clampedLow)
    }

    @Test
    fun fitNormalizedCropRect_enforcesAspectRatiosWithinUnitBounds() {
        val full = AdjustmentMath.NormalizedRect(0f, 0f, 1f, 1f)
        val square = AdjustmentMath.fitNormalizedCropRect(full, sourceWidth = 2000, sourceHeight = 1000, targetAspectRatio = 1f)
        val pixelW = square.width * 2000f
        val pixelH = square.height * 1000f
        assertEquals(1f, pixelW / pixelH, 0.02f)

        val portrait45 = AdjustmentMath.fitNormalizedCropRect(full, sourceWidth = 1000, sourceHeight = 1000, targetAspectRatio = 4f / 5f)
        assertEquals(0.8f, (portrait45.width * 1000f) / (portrait45.height * 1000f), 0.02f)

        val wide169 = AdjustmentMath.fitNormalizedCropRect(full, sourceWidth = 1000, sourceHeight = 1000, targetAspectRatio = 16f / 9f)
        assertEquals(16f / 9f, (wide169.width * 1000f) / (wide169.height * 1000f), 0.02f)
    }
}
