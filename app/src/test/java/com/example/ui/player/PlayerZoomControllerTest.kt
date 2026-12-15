package com.example.ui.player

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerZoomControllerTest {

    @Test
    fun identityTransformIs100PercentAndNotZoomed() {
        val identity = VideoZoomTransform.IDENTITY
        assertEquals(100, identity.zoomPercent)
        assertFalse(identity.isZoomed)
        assertEquals(0f, identity.offsetX, 0.001f)
        assertEquals(0f, identity.offsetY, 0.001f)
    }

    @Test
    fun pinchZoomClampsBetween100And300Percent() {
        val zoomedIn = PlayerZoomController.applyPinchStep(
            current = VideoZoomTransform.IDENTITY,
            zoomFactor = 5.0f,
            panDelta = Offset.Zero,
            centroid = Offset(540f, 960f),
            viewportWidth = 1080f,
            viewportHeight = 1920f
        )
        assertEquals(300, zoomedIn.zoomPercent)
        assertEquals(MAX_VIDEO_ZOOM, zoomedIn.scale, 0.001f)

        val zoomedOut = PlayerZoomController.applyPinchStep(
            current = zoomedIn,
            zoomFactor = 0.1f,
            panDelta = Offset.Zero,
            centroid = Offset(540f, 960f),
            viewportWidth = 1080f,
            viewportHeight = 1920f
        )
        assertEquals(100, zoomedOut.zoomPercent)
        assertEquals(VideoZoomTransform.IDENTITY, zoomedOut)
    }

    @Test
    fun pinchZoomTracksFocalPointAndClampsOffsetsInsideViewport() {
        // Pinch around upper-left quadrant (270, 480) on 1080x1920 viewport
        val step = PlayerZoomController.applyPinchStep(
            current = VideoZoomTransform.IDENTITY,
            zoomFactor = 2.0f,
            panDelta = Offset.Zero,
            centroid = Offset(270f, 480f),
            viewportWidth = 1080f,
            viewportHeight = 1920f
        )
        assertEquals(200, step.zoomPercent)
        assertTrue(step.offsetX > 0f)
        assertTrue(step.offsetY > 0f)

        val maxPanX = 1080f * (2f - 1f) * 0.5f
        val maxPanY = 1920f * (2f - 1f) * 0.5f
        assertTrue(step.offsetX in -maxPanX..maxPanX)
        assertTrue(step.offsetY in -maxPanY..maxPanY)
    }

    @Test
    fun doubleTapTogglesBetween100And200AndResetsFromAnyZoomLevel() {
        val zoomed = PlayerZoomController.toggleDoubleTapZoom(
            current = VideoZoomTransform.IDENTITY,
            tapPosition = Offset(540f, 960f),
            viewportWidth = 1080f,
            viewportHeight = 1920f
        )
        assertEquals(200, zoomed.zoomPercent)
        assertTrue(zoomed.isZoomed)

        val reset = PlayerZoomController.toggleDoubleTapZoom(
            current = zoomed,
            tapPosition = Offset(540f, 960f),
            viewportWidth = 1080f,
            viewportHeight = 1920f
        )
        assertEquals(100, reset.zoomPercent)
        assertFalse(reset.isZoomed)

        val customZoom = VideoZoomTransform(scale = 1.65f, offsetX = 120f, offsetY = -80f)
        val resetFromCustom = PlayerZoomController.toggleDoubleTapZoom(
            current = customZoom,
            tapPosition = Offset(300f, 400f),
            viewportWidth = 1080f,
            viewportHeight = 1920f
        )
        assertEquals(VideoZoomTransform.IDENTITY, resetFromCustom)
    }

    @Test
    fun clampToViewportKeepsOffsetsSafeOnOrientationChange() {
        val landscapeZoom = VideoZoomTransform(scale = 2.0f, offsetX = 800f, offsetY = 200f)
        val clampedPortrait = PlayerZoomController.clampToViewport(
            current = landscapeZoom,
            viewportWidth = 1080f,
            viewportHeight = 1920f
        )
        assertEquals(540f, clampedPortrait.offsetX, 0.01f)
        assertEquals(200f, clampedPortrait.offsetY, 0.01f)
    }
}
