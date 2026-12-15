package com.example.photos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoResizeEngineTest {

    @Test
    fun resolutionPresetsPreserveLandscapeAndPortraitAspectRatio() {
        // 16:9 Landscape
        val (w480, h480) = PhotoResizeEngine.dimensionsForPreset(3840, 2160, ResolutionPreset.P480)
        assertEquals(854, w480)
        assertEquals(480, h480)

        val (w720, h720) = PhotoResizeEngine.dimensionsForPreset(3840, 2160, ResolutionPreset.P720)
        assertEquals(1280, w720)
        assertEquals(720, h720)

        val (w1080, h1080) = PhotoResizeEngine.dimensionsForPreset(3840, 2160, ResolutionPreset.P1080)
        assertEquals(1920, w1080)
        assertEquals(1080, h1080)

        val (w2k, h2k) = PhotoResizeEngine.dimensionsForPreset(3840, 2160, ResolutionPreset.K2)
        assertEquals(2560, w2k)
        assertEquals(1440, h2k)

        val (w4k, h4k) = PhotoResizeEngine.dimensionsForPreset(1920, 1080, ResolutionPreset.K4)
        assertEquals(3840, w4k)
        assertEquals(2160, h4k)

        // 9:16 Portrait
        val (pw1080, ph1080) = PhotoResizeEngine.dimensionsForPreset(2160, 3840, ResolutionPreset.P1080)
        assertEquals(1080, pw1080)
        assertEquals(1920, ph1080)
    }

    @Test
    fun percentageScalingComputesExactDimensions() {
        assertEquals(500 to 250, PhotoResizeEngine.dimensionsForPercentage(2000, 1000, 25))
        assertEquals(1000 to 500, PhotoResizeEngine.dimensionsForPercentage(2000, 1000, 50))
        assertEquals(1500 to 750, PhotoResizeEngine.dimensionsForPercentage(2000, 1000, 75))
        assertEquals(2000 to 1000, PhotoResizeEngine.dimensionsForPercentage(2000, 1000, 100))
        assertEquals(3000 to 1500, PhotoResizeEngine.dimensionsForPercentage(2000, 1000, 150))
        assertEquals(4000 to 2000, PhotoResizeEngine.dimensionsForPercentage(2000, 1000, 200))
    }

    @Test
    fun aspectRatioLockCalculatesMatchingDimensions() {
        assertEquals(1080, PhotoResizeEngine.heightForLockedWidth(1920, 3840, 2160))
        assertEquals(1920, PhotoResizeEngine.widthForLockedHeight(1080, 3840, 2160))
    }

    @Test
    fun clampDimensionsPreventsExcessivePixelCountsAndZeroBounds() {
        val (minW, minH) = PhotoResizeEngine.clampDimensionsSafely(1, 0)
        assertEquals(PhotoResizeEngine.MIN_DIMENSION_PX, minW)
        assertEquals(PhotoResizeEngine.MIN_DIMENSION_PX, minH)

        val (safeW, safeH) = PhotoResizeEngine.clampDimensionsSafely(9000, 9000)
        assertTrue(safeW.toLong() * safeH.toLong() <= PhotoResizeEngine.MAX_TOTAL_PIXELS)
    }

    @Test
    fun safeInSampleSizeScalesDownLargeSourcesInPowersOfTwo() {
        val sample = PhotoResizeEngine.calculateSafeInSampleSize(
            rawWidth = 8000,
            rawHeight = 6000,
            targetWidth = 1000,
            targetHeight = 750
        )
        assertTrue(sample >= 4)
        assertEquals(0, sample and (sample - 1)) // power of two
    }

    @Test
    fun uniqueFileNamesRespectFormatAndPreventCollisions() {
        val name1 = PhotoResizeEngine.buildUniqueOutputFileName("Holiday Shot.jpeg", 1920, 1080, PhotoOutputFormat.WEBP, 1700000000000L)
        val name2 = PhotoResizeEngine.buildUniqueOutputFileName("Holiday Shot.jpeg", 1920, 1080, PhotoOutputFormat.PNG, 1700000000050L)

        assertTrue(name1.startsWith("FAZA_Holiday_Shot_1920x1080_"))
        assertTrue(name1.endsWith(".webp"))
        assertTrue(name2.endsWith(".png"))
        assertNotEquals(name1, name2)
    }

    @Test
    fun formatDetectionRecognizesJpgPngAndWebp() {
        assertEquals(PhotoOutputFormat.JPG, PhotoOutputFormat.fromMimeOrName("image/jpeg", "pic.jpeg"))
        assertEquals(PhotoOutputFormat.PNG, PhotoOutputFormat.fromMimeOrName("image/png", "logo.png"))
        assertEquals(PhotoOutputFormat.WEBP, PhotoOutputFormat.fromMimeOrName("image/webp", "sticker.webp"))
    }

    @Test
    fun parseTargetFileSizeBytesHandlesKbMbDecimalsAndClamping() {
        assertEquals(200L * 1024L, PhotoResizeEngine.parseTargetFileSizeBytes("200", TargetFileSizeUnit.KB))
        assertEquals(1_572_864L, PhotoResizeEngine.parseTargetFileSizeBytes("1.5", TargetFileSizeUnit.MB))
        assertEquals(PhotoResizeEngine.MIN_TARGET_FILE_SIZE_BYTES, PhotoResizeEngine.parseTargetFileSizeBytes("1", TargetFileSizeUnit.KB))
        assertEquals(PhotoResizeEngine.MAX_TARGET_FILE_SIZE_BYTES, PhotoResizeEngine.parseTargetFileSizeBytes("999", TargetFileSizeUnit.MB))
        assertEquals(null, PhotoResizeEngine.parseTargetFileSizeBytes("", TargetFileSizeUnit.KB))
        assertEquals(null, PhotoResizeEngine.parseTargetFileSizeBytes("0", TargetFileSizeUnit.MB))
        assertEquals(null, PhotoResizeEngine.parseTargetFileSizeBytes("abc", TargetFileSizeUnit.KB))
    }

    @Test
    fun sanitizeFileSizeInputAndFormatValueForUnitStayClean() {
        assertEquals("1.52", PhotoResizeEngine.sanitizeFileSizeInput("1.5.29abc"))
        assertEquals("0.5", PhotoResizeEngine.sanitizeFileSizeInput(".5"))
        assertEquals("1024", PhotoResizeEngine.formatValueForUnit(1024L * 1024L, TargetFileSizeUnit.KB))
        assertEquals("0.5", PhotoResizeEngine.formatValueForUnit(512L * 1024L, TargetFileSizeUnit.MB))
    }

    @Test
    fun computeScaledDimensionsForFactorPreservesAspectRatioAndMinBounds() {
        assertEquals(2000 to 1500, PhotoResizeEngine.computeScaledDimensionsForFactor(4000, 3000, 0.5))
        val (tinyW, tinyH) = PhotoResizeEngine.computeScaledDimensionsForFactor(100, 50, 0.05)
        assertTrue(tinyW >= PhotoResizeEngine.MIN_DIMENSION_PX)
        assertTrue(tinyH >= PhotoResizeEngine.MIN_DIMENSION_PX)
    }
}
