package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Unified FAZA Slider matching the minimalist cinema scrubber bar:
 * - Rounded continuous capsule track (no Material 3 thumb gap)
 * - Theme-colored active fill and muted translucent inactive track
 * - Crisp light circular thumb framed by a thick theme-colored ring
 */
@Composable
fun FazaSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    activeTrackColor: Color = MaterialTheme.colorScheme.primary,
    inactiveTrackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f),
    thumbInnerColor: Color = Color(0xFFF4F2F6),
    thumbRingColor: Color = activeTrackColor,
    showTrack: Boolean = true
) {
    val start = valueRange.start
    val end = valueRange.endInclusive
    val span = (end - start).takeIf { it > 0f } ?: 1f
    val coercedValue = value.coerceIn(start, end)
    val fraction = ((coercedValue - start) / span).coerceIn(0f, 1f)

    var widthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val thumbEdgePaddingPx = remember(density) { with(density) { 12.dp.toPx() } }

    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    val latestStart by rememberUpdatedState(start)
    val latestEnd by rememberUpdatedState(end)
    val latestSpan by rememberUpdatedState(span)
    val latestSteps by rememberUpdatedState(steps)

    fun mapXToValue(x: Float): Float {
        val usable = (widthPx - thumbEdgePaddingPx * 2f).coerceAtLeast(1f)
        val rawFraction = ((x - thumbEdgePaddingPx) / usable).coerceIn(0f, 1f)
        val steppedFraction = if (latestSteps > 0) {
            val intervals = latestSteps + 1
            ((rawFraction * intervals).roundToInt().toFloat() / intervals.toFloat()).coerceIn(0f, 1f)
        } else {
            rawFraction
        }
        return (latestStart + steppedFraction * latestSpan).coerceIn(latestStart, latestEnd)
    }

    val outerThumbRadius by animateDpAsState(
        targetValue = if (isDragging) 11.5.dp else 10.dp,
        animationSpec = tween(durationMillis = 100),
        label = "faza_slider_thumb_radius"
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = coercedValue,
                    range = valueRange,
                    steps = steps.coerceAtLeast(0)
                )
                if (!enabled) {
                    disabled()
                }
                setProgress { target ->
                    if (!enabled) return@setProgress false
                    val clamped = target.coerceIn(start, end)
                    val snapped = if (steps > 0) {
                        val f = ((clamped - start) / span).coerceIn(0f, 1f)
                        val intervals = steps + 1
                        start + ((f * intervals).roundToInt().toFloat() / intervals.toFloat()) * span
                    } else {
                        clamped
                    }
                    onValueChange(snapped.coerceIn(start, end))
                    onValueChangeFinished?.invoke()
                    true
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    latestOnValueChange(mapXToValue(offset.x))
                    latestOnValueChangeFinished?.invoke()
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        latestOnValueChange(mapXToValue(startOffset.x))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        latestOnValueChange(mapXToValue(change.position.x))
                    },
                    onDragEnd = {
                        isDragging = false
                        latestOnValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        latestOnValueChangeFinished?.invoke()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val contentAlpha = if (enabled) 1f else 0.42f
            val trackHeightPx = 7.dp.toPx()
            val cy = size.height / 2f
            val trackTop = cy - trackHeightPx / 2f
            val corner = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)

            val padPx = thumbEdgePaddingPx.coerceAtMost(size.width / 2f)
            val trackStartX = padPx
            val trackEndX = (size.width - padPx).coerceAtLeast(trackStartX + 1f)
            val usableWidth = (trackEndX - trackStartX).coerceAtLeast(1f)
            val thumbCenterX = (trackStartX + usableWidth * fraction).coerceIn(trackStartX, trackEndX)

            if (showTrack) {
                if (inactiveTrackColor.alpha > 0f) {
                    drawRoundRect(
                        color = inactiveTrackColor.copy(alpha = inactiveTrackColor.alpha * contentAlpha),
                        topLeft = Offset(trackStartX, trackTop),
                        size = Size(usableWidth, trackHeightPx),
                        cornerRadius = corner
                    )
                }

                val fillWidth = (thumbCenterX - trackStartX).coerceIn(0f, usableWidth)
                if (fillWidth > 0f && activeTrackColor.alpha > 0f) {
                    drawRoundRect(
                        color = activeTrackColor.copy(alpha = activeTrackColor.alpha * contentAlpha),
                        topLeft = Offset(trackStartX, trackTop),
                        size = Size(fillWidth, trackHeightPx),
                        cornerRadius = corner
                    )
                }
            }

            val outerRadiusPx = outerThumbRadius.toPx()
            val ringThicknessPx = 2.8.dp.toPx()
            val innerRadiusPx = (outerRadiusPx - ringThicknessPx).coerceAtLeast(2.dp.toPx())

            drawCircle(
                color = thumbRingColor.copy(alpha = thumbRingColor.alpha * contentAlpha),
                radius = outerRadiusPx,
                center = Offset(thumbCenterX, cy)
            )
            drawCircle(
                color = thumbInnerColor.copy(alpha = thumbInnerColor.alpha * contentAlpha),
                radius = innerRadiusPx,
                center = Offset(thumbCenterX, cy)
            )
        }
    }
}
