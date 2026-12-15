package com.example.ui.player

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import kotlin.math.roundToInt

internal const val MIN_VIDEO_ZOOM = 1.0f
internal const val MAX_VIDEO_ZOOM = 3.0f
internal const val DOUBLE_TAP_ZOOM_SCALE = 2.0f

@Immutable
internal data class VideoZoomTransform(
    val scale: Float = MIN_VIDEO_ZOOM,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    val zoomPercent: Int
        get() = (scale * 100f).roundToInt().coerceIn(100, 300)

    val isZoomed: Boolean
        get() = scale > 1.01f

    companion object {
        val IDENTITY = VideoZoomTransform(scale = MIN_VIDEO_ZOOM, offsetX = 0f, offsetY = 0f)
    }
}

internal object PlayerZoomController {

    /**
     * Applies an incremental multi-touch pinch zoom and pan step centered around [centroid],
     * strictly maintaining uniform X/Y aspect ratio and clamping pan offsets within viewport edges.
     */
    fun applyPinchStep(
        current: VideoZoomTransform,
        zoomFactor: Float,
        panDelta: Offset,
        centroid: Offset,
        viewportWidth: Float,
        viewportHeight: Float
    ): VideoZoomTransform {
        if (!zoomFactor.isFinite() || zoomFactor <= 0f) return current
        val safeScale = (current.scale * zoomFactor).coerceIn(MIN_VIDEO_ZOOM, MAX_VIDEO_ZOOM)
        if (safeScale <= 1.005f) {
            return VideoZoomTransform.IDENTITY
        }
        val safeWidth = viewportWidth.coerceAtLeast(1f)
        val safeHeight = viewportHeight.coerceAtLeast(1f)
        val centerX = safeWidth * 0.5f
        val centerY = safeHeight * 0.5f

        val focusX = if (centroid.isSpecifiedAndFinite()) centroid.x - centerX else 0f
        val focusY = if (centroid.isSpecifiedAndFinite()) centroid.y - centerY else 0f
        val ratio = safeScale / current.scale.coerceAtLeast(MIN_VIDEO_ZOOM)

        val panX = if (panDelta.isSpecifiedAndFinite()) panDelta.x else 0f
        val panY = if (panDelta.isSpecifiedAndFinite()) panDelta.y else 0f

        val rawOffsetX = (current.offsetX - focusX) * ratio + focusX + panX
        val rawOffsetY = (current.offsetY - focusY) * ratio + focusY + panY

        return clampOffsets(
            scale = safeScale,
            offsetX = rawOffsetX,
            offsetY = rawOffsetY,
            viewportWidth = safeWidth,
            viewportHeight = safeHeight
        )
    }

    /**
     * Double-tap zoom helper: resets smoothly to 100% when zoomed in, or zooms to 200%
     * centered on [tapPosition] when currently at 100%.
     */
    fun toggleDoubleTapZoom(
        current: VideoZoomTransform,
        tapPosition: Offset,
        viewportWidth: Float,
        viewportHeight: Float
    ): VideoZoomTransform {
        if (current.isZoomed) {
            return VideoZoomTransform.IDENTITY
        }
        val safeWidth = viewportWidth.coerceAtLeast(1f)
        val safeHeight = viewportHeight.coerceAtLeast(1f)
        val centerX = safeWidth * 0.5f
        val centerY = safeHeight * 0.5f
        val focusX = if (tapPosition.isSpecifiedAndFinite()) tapPosition.x - centerX else 0f
        val focusY = if (tapPosition.isSpecifiedAndFinite()) tapPosition.y - centerY else 0f

        val targetScale = DOUBLE_TAP_ZOOM_SCALE.coerceIn(MIN_VIDEO_ZOOM, MAX_VIDEO_ZOOM)
        val rawOffsetX = -focusX * (targetScale - 1f)
        val rawOffsetY = -focusY * (targetScale - 1f)

        return clampOffsets(
            scale = targetScale,
            offsetX = rawOffsetX,
            offsetY = rawOffsetY,
            viewportWidth = safeWidth,
            viewportHeight = safeHeight
        )
    }

    /**
     * Re-clamps zoom offsets cleanly when orientation or screen bounds change.
     */
    fun clampToViewport(
        current: VideoZoomTransform,
        viewportWidth: Float,
        viewportHeight: Float
    ): VideoZoomTransform {
        if (!current.isZoomed) return VideoZoomTransform.IDENTITY
        return clampOffsets(
            scale = current.scale.coerceIn(MIN_VIDEO_ZOOM, MAX_VIDEO_ZOOM),
            offsetX = current.offsetX,
            offsetY = current.offsetY,
            viewportWidth = viewportWidth.coerceAtLeast(1f),
            viewportHeight = viewportHeight.coerceAtLeast(1f)
        )
    }

    private fun clampOffsets(
        scale: Float,
        offsetX: Float,
        offsetY: Float,
        viewportWidth: Float,
        viewportHeight: Float
    ): VideoZoomTransform {
        val maxPanX = ((viewportWidth * (scale - 1f)) * 0.5f).coerceAtLeast(0f)
        val maxPanY = ((viewportHeight * (scale - 1f)) * 0.5f).coerceAtLeast(0f)
        return VideoZoomTransform(
            scale = scale,
            offsetX = offsetX.coerceIn(-maxPanX, maxPanX),
            offsetY = offsetY.coerceIn(-maxPanY, maxPanY)
        )
    }

    private fun Offset.isSpecifiedAndFinite(): Boolean {
        return this != Offset.Unspecified && x.isFinite() && y.isFinite()
    }
}
