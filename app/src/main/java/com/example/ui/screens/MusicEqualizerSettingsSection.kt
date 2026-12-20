package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.DEFAULT_MUSIC_EQ_BANDS
import com.example.music.MusicEqBandSpec
import com.example.music.MusicEqPreset
import com.example.music.MusicPlayerSettings
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt

private const val EQ_MIN_DB = -12f
private const val EQ_MAX_DB = 12f

@Composable
internal fun MusicEqualizerSettingsContent(
    musicSettings: MusicPlayerSettings,
    onUpdateMusicSettings: (MusicPlayerSettings) -> Unit
) {
    val activeBands = musicSettings.activeEqBandsDb
    val eqActive = musicSettings.equalizerEnabled

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 14.dp)
    ) {
        // 1. Master Equalizer Enable Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = null,
                    tint = if (eqActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "5-Band Graphic Equalizer",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (eqActive) {
                            "${musicSettings.equalizerPreset.label} curve active for Local Music"
                        } else {
                            "Enable to shape Bass, Mid & Treble frequencies"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = eqActive,
                onCheckedChange = { enabled ->
                    onUpdateMusicSettings(musicSettings.copy(equalizerEnabled = enabled))
                },
                modifier = Modifier.testTag("settings_eq_master_switch")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Equalizer Preset Chips
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MusicEqPreset.entries) { preset ->
                val isSelected = musicSettings.equalizerPreset == preset
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        }
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            if (preset == MusicEqPreset.CUSTOM) {
                                onUpdateMusicSettings(
                                    musicSettings.copy(
                                        equalizerEnabled = true,
                                        equalizerPreset = MusicEqPreset.CUSTOM,
                                        customEqBandsDb = activeBands
                                    )
                                )
                            } else {
                                onUpdateMusicSettings(
                                    musicSettings.copy(
                                        equalizerEnabled = preset != MusicEqPreset.FLAT || musicSettings.equalizerEnabled,
                                        equalizerPreset = preset,
                                        customEqBandsDb = preset.bandGainsDb
                                    )
                                )
                            }
                        }
                        .testTag("settings_eq_preset_${preset.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = OutfitFontFamily,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Live Frequency Curve Graph
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .alpha(if (eqActive) 1f else 0.45f)
        ) {
            EqualizerCurveVisualizer(
                bandsDb = activeBands,
                enabled = eqActive
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 4. Interactive 5-Band Frequency Fader Console
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .alpha(if (eqActive) 1f else 0.58f),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val eqMetrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
                    val trackHeight = if (eqMetrics.isCompactHeight) 128.dp else 162.dp
                    val useHorizontalScroll = maxWidth < 310.dp || eqMetrics.isLargeFont
                    Row(
                        modifier = if (useHorizontalScroll) {
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        } else {
                            Modifier.fillMaxWidth()
                        },
                        horizontalArrangement = if (useHorizontalScroll) Arrangement.spacedBy(8.dp) else Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DEFAULT_MUSIC_EQ_BANDS.forEach { spec ->
                            val bandDb = activeBands.getOrElse(spec.index) { 0f }
                            EqualizerBandFaderColumn(
                                spec = spec,
                                gainDb = bandDb,
                                enabled = eqActive,
                                trackHeight = trackHeight,
                                onGainChange = { newDb ->
                                    val updatedBands = activeBands.toMutableList().apply {
                                        this[spec.index] = newDb.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
                                    }
                                    onUpdateMusicSettings(
                                        musicSettings.copy(
                                            equalizerEnabled = true,
                                            equalizerPreset = MusicEqPreset.CUSTOM,
                                            customEqBandsDb = updatedBands
                                        )
                                    )
                                },
                                modifier = if (useHorizontalScroll) Modifier.width(64.dp) else Modifier.weight(1f)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Drag or tap any frequency band (+12 dB to -12 dB) to customize sound",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 14.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )

        // 5. Dedicated Bass Boost Control
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Extra Bass Boost",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (musicSettings.bassBoostPercent > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = if (musicSettings.bassBoostPercent == 0) "Off" else "${musicSettings.bassBoostPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = if (musicSettings.bassBoostPercent > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            FazaSlider(
                value = musicSettings.bassBoostPercent.toFloat(),
                onValueChange = { raw ->
                    val pct = ((raw / 5f).roundToInt() * 5).coerceIn(0, 100)
                    if (pct != musicSettings.bassBoostPercent) {
                        onUpdateMusicSettings(musicSettings.copy(bassBoostPercent = pct))
                    }
                },
                valueRange = 0f..100f,
                steps = 19,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_eq_bass_boost_slider")
            )
        }
    }
}

@Composable
private fun EqualizerCurveVisualizer(
    bandsDb: List<Float>,
    enabled: Boolean
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLowest

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .testTag("settings_eq_curve_visualizer"),
        shape = RoundedCornerShape(16.dp),
        color = surfaceBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                val w = size.width
                val h = size.height
                val midY = h / 2f

                // Subtle +12 dB, 0 dB (dashed), -12 dB guides
                drawLine(
                    color = gridColor.copy(alpha = 0.35f),
                    start = Offset(0f, 0f),
                    end = Offset(w, 0f),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, midY),
                    end = Offset(w, midY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
                drawLine(
                    color = gridColor.copy(alpha = 0.35f),
                    start = Offset(0f, h),
                    end = Offset(w, h),
                    strokeWidth = 1.dp.toPx()
                )

                val count = bandsDb.size.coerceAtLeast(2)
                val stepX = w / (count - 1).toFloat()
                val points = bandsDb.mapIndexed { idx, db ->
                    val normalized = ((db - EQ_MIN_DB) / (EQ_MAX_DB - EQ_MIN_DB)).coerceIn(0f, 1f)
                    val x = idx * stepX
                    val y = h - (normalized * h)
                    Offset(x, y)
                }

                // Smooth cubic Bezier response curve
                val curvePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val controlX = (p0.x + p1.x) / 2f
                        cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(curvePath)
                    lineTo(points.last().x, h)
                    lineTo(points.first().x, h)
                    close()
                }

                val activeStrokeColor = if (enabled) primaryColor else primaryColor.copy(alpha = 0.45f)
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            activeStrokeColor.copy(alpha = 0.28f),
                            activeStrokeColor.copy(alpha = 0.02f)
                        )
                    )
                )

                drawPath(
                    path = curvePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(activeStrokeColor, accentColor, activeStrokeColor)
                    ),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Band anchor dots
                points.forEach { pt ->
                    drawCircle(
                        color = activeStrokeColor.copy(alpha = 0.24f),
                        radius = 7.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = activeStrokeColor,
                        radius = 3.5.dp.toPx(),
                        center = pt
                    )
                }
            }

            // Corner scale indicators
            Text(
                text = "+12",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 6.dp, top = 4.dp)
            )
            Text(
                text = "0dB",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
            )
            Text(
                text = "-12",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 6.dp, bottom = 4.dp)
            )
        }
    }
}

@Composable
private fun EqualizerBandFaderColumn(
    spec: MusicEqBandSpec,
    gainDb: Float,
    enabled: Boolean,
    trackHeight: androidx.compose.ui.unit.Dp = 162.dp,
    onGainChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentGain by rememberUpdatedState(gainDb)
    val currentCallback by rememberUpdatedState(onGainChange)
    var trackHeightPx by remember { mutableFloatStateOf(1f) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val trackBgColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val zeroTickColor = MaterialTheme.colorScheme.outlineVariant
    val isBoostedOrCut = abs(gainDb) >= 0.4f

    fun yToSnappedDb(yPx: Float, heightPx: Float): Float {
        val safeHeight = heightPx.coerceAtLeast(1f)
        val fractionFromBottom = (1f - (yPx / safeHeight)).coerceIn(0f, 1f)
        val rawDb = EQ_MIN_DB + fractionFromBottom * (EQ_MAX_DB - EQ_MIN_DB)
        // Snap cleanly to 0.5 dB steps with subtle magnet at 0 dB
        val snapped = (rawDb * 2f).roundToInt() / 2f
        return if (abs(snapped) < 0.4f) 0f else snapped.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
    }

    Column(
        modifier = modifier
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Live dB Readout Badge
        Text(
            text = formatDbBadge(gainDb),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled && isBoostedOrCut) {
                primaryColor
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Vertical Fader Track (48dp touch width x adaptive height)
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(trackHeight)
                .clip(RoundedCornerShape(14.dp))
                .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(spec.index) {
                    detectTapGestures { offset ->
                        currentCallback(yToSnappedDb(offset.y, trackHeightPx))
                    }
                }
                .pointerInput(spec.index) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        currentCallback(yToSnappedDb(change.position.y, trackHeightPx))
                    }
                }
                .testTag("settings_eq_band_slider_${spec.index}"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp)
            ) {
                val centerX = size.width / 2f
                val trackW = 7.dp.toPx()
                val trackLeft = centerX - trackW / 2f
                val midY = size.height / 2f

                // Track background groove
                drawRoundRect(
                    color = trackBgColor,
                    topLeft = Offset(trackLeft, 0f),
                    size = Size(trackW, size.height),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                // Center 0 dB reference tick
                drawLine(
                    color = zeroTickColor,
                    start = Offset(centerX - 11.dp.toPx(), midY),
                    end = Offset(centerX + 11.dp.toPx(), midY),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Thumb Y position from current gainDb
                val norm = ((currentGain - EQ_MIN_DB) / (EQ_MAX_DB - EQ_MIN_DB)).coerceIn(0f, 1f)
                val thumbY = size.height * (1f - norm)

                // Active gain fill from 0 dB center to thumb
                val fillTop = minOf(midY, thumbY)
                val fillHeight = abs(thumbY - midY)
                if (fillHeight > 1f) {
                    drawRoundRect(
                        color = if (enabled) primaryColor else primaryColor.copy(alpha = 0.45f),
                        topLeft = Offset(trackLeft, fillTop),
                        size = Size(trackW, fillHeight),
                        cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                    )
                }

                // Crisp light thumb with colored ring (unified FAZA slider style)
                val knobColor = if (enabled) primaryColor else Color.Gray
                val outerRadiusPx = 10.dp.toPx()
                val innerRadiusPx = (outerRadiusPx - 2.8.dp.toPx()).coerceAtLeast(2.dp.toPx())
                drawCircle(
                    color = knobColor,
                    radius = outerRadiusPx,
                    center = Offset(centerX, thumbY)
                )
                drawCircle(
                    color = Color(0xFFF4F2F6),
                    radius = innerRadiusPx,
                    center = Offset(centerX, thumbY)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Frequency label (e.g., 60Hz)
        Text(
            text = spec.freqLabel,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        // Role label (e.g., Bass, Mid, Treble)
        Text(
            text = spec.roleLabel,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatDbBadge(gainDb: Float): String {
    val roundedHalf = (gainDb * 2f).roundToInt() / 2f
    if (abs(roundedHalf) < 0.1f) return "0dB"
    val sign = if (roundedHalf > 0f) "+" else ""
    return if (abs(roundedHalf - roundedHalf.roundToInt()) < 0.05f) {
        "$sign${roundedHalf.roundToInt()}dB"
    } else {
        "$sign${roundedHalf}dB"
    }
}
