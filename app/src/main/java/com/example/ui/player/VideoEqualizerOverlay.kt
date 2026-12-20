package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.AutoFitText
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DEFAULT_VIDEO_EQ_BANDS
import com.example.data.model.VideoEqPreset
import com.example.data.model.VideoEqualizerSettings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.roundToInt

@Composable
fun VideoEqualizerOverlay(
    visible: Boolean,
    settings: VideoEqualizerSettings,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (VideoEqPreset) -> Unit,
    onBandLevelChange: (bandIndex: Int, gainDb: Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onResetFlat: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(150)),
        modifier = modifier.fillMaxSize()
    ) {
        val backdropInteraction = remember { MutableInteractionSource() }
        val cardInteraction = remember { MutableInteractionSource() }
        val activeBands = settings.activeBandsDb
        val accentColor = MaterialTheme.colorScheme.primary
        val secondaryColor = MaterialTheme.colorScheme.tertiary

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = backdropInteraction,
                    indication = null,
                    onClick = onDismiss
                )
                .displayCutoutPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val fontScale = LocalDensity.current.fontScale
            val isNarrowOrLargeFont = maxWidth < 360.dp || fontScale >= 1.35f
            val isCompactHeight = maxHeight < 470.dp
            val cardMaxWidth = if (maxWidth > 620.dp) 520.dp else 440.dp
            val scrollState = rememberScrollState()

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF0C1017).copy(alpha = 0.95f),
                border = BorderStroke(
                    1.dp,
                    if (settings.enabled) accentColor.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.16f)
                ),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .widthIn(max = cardMaxWidth)
                    .fillMaxWidth()
                    .heightIn(max = (maxHeight - 20.dp).coerceAtLeast(240.dp))
                    .clickable(
                        interactionSource = cardInteraction,
                        indication = null,
                        onClick = {}
                    )
                    .testTag("video_equalizer_overlay_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(
                            horizontal = if (isCompactHeight) 16.dp else 20.dp,
                            vertical = if (isCompactHeight) 14.dp else 18.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp)
                ) {
                    // 1. Header with Master Enable Toggle, Reset & Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (settings.enabled) {
                                accentColor.copy(alpha = 0.24f)
                            } else {
                                Color.White.copy(alpha = 0.10f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (settings.enabled) accentColor.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Equalizer,
                                    contentDescription = null,
                                    tint = if (settings.enabled) accentColor else Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            AutoFitText(
                                text = stringResource(R.string.video_eq_title),
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                minVisualSizeDp = 9.5.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val subtitleText = if (settings.enabled) {
                                val bassSuffix = if (settings.bassBoostPercent > 0) {
                                    " • Bass ${settings.bassBoostPercent}%"
                                } else {
                                    ""
                                }
                                "${settings.preset.label}$bassSuffix"
                            } else {
                                stringResource(R.string.video_eq_off_label)
                            }
                            AutoFitText(
                                text = subtitleText,
                                color = if (settings.enabled) accentColor else Color.White.copy(alpha = 0.56f),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                minVisualSizeDp = 7.5.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val canReset = settings.preset != VideoEqPreset.FLAT ||
                            settings.bassBoostPercent > 0 ||
                            activeBands.any { it != 0f }
                        if (canReset) {
                            IconButton(
                                onClick = onResetFlat,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("video_eq_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = stringResource(R.string.video_eq_reset),
                                    tint = Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Switch(
                            checked = settings.enabled,
                            onCheckedChange = onToggleEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = accentColor,
                                uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
                                uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
                                uncheckedBorderColor = Color.White.copy(alpha = 0.24f)
                            ),
                            modifier = Modifier.testTag("video_eq_master_switch")
                        )

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("video_eq_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.video_eq_close_desc),
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // 2. Preset Profile Selector Strip (Flat, Bass Boost, Vocal, Cinema, Night, Treble, Custom)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.video_eq_presets_label),
                            color = Color.White.copy(alpha = 0.62f),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.labelSmall
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(VideoEqPreset.entries, key = { it.name }) { preset ->
                                val isSelected = settings.preset == preset && settings.enabled
                                Surface(
                                    onClick = { onSelectPreset(preset) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isSelected) {
                                        accentColor
                                    } else {
                                        Color.White.copy(alpha = 0.08f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) {
                                            accentColor
                                        } else {
                                            Color.White.copy(alpha = 0.14f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("video_eq_preset_${preset.name.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = preset.label,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                Color.White.copy(alpha = 0.88f)
                                            },
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Smooth Glowing Frequency Response Curve Visualizer
                    VideoEqCurveVisualizer(
                        bandGainsDb = activeBands,
                        enabled = settings.enabled,
                        accentColor = accentColor,
                        secondaryColor = secondaryColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactHeight) 56.dp else 72.dp)
                    )

                    // 4. Interactive 5-Band Graphic Equalizer Faders
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isNarrowOrLargeFont) Modifier.horizontalScroll(rememberScrollState())
                                else Modifier
                            )
                            .alpha(if (settings.enabled) 1f else 0.56f),
                        horizontalArrangement = if (isNarrowOrLargeFont) {
                            Arrangement.spacedBy(8.dp)
                        } else {
                            Arrangement.SpaceEvenly
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DEFAULT_VIDEO_EQ_BANDS.forEachIndexed { idx, spec ->
                            val bandDb = activeBands.getOrElse(idx) { 0f }
                            VideoEqBandSliderColumn(
                                freqLabel = spec.freqLabel,
                                roleLabel = spec.roleLabel,
                                gainDb = bandDb,
                                enabled = settings.enabled,
                                accentColor = accentColor,
                                faderHeight = if (isCompactHeight) 104.dp else 132.dp,
                                onGainChange = { newDb -> onBandLevelChange(idx, newDb) },
                                modifier = Modifier
                                    .then(
                                        if (isNarrowOrLargeFont) Modifier.widthIn(min = 64.dp)
                                        else Modifier.weight(1f)
                                    )
                                    .testTag("video_eq_band_$idx")
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    // 5. Dedicated Bass Boost Hardware Slider (0% - 100%)
                    if (isNarrowOrLargeFont) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (settings.enabled) 1f else 0.56f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = if (settings.enabled && settings.bassBoostPercent > 0) {
                                            secondaryColor
                                        } else {
                                            Color.White.copy(alpha = 0.68f)
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    AutoFitText(
                                        text = stringResource(R.string.video_eq_bass_boost_label),
                                        color = Color.White,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.labelMedium,
                                        minVisualSizeDp = 8.dp
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (settings.enabled && settings.bassBoostPercent > 0) {
                                        secondaryColor.copy(alpha = 0.22f)
                                    } else {
                                        Color.White.copy(alpha = 0.08f)
                                    }
                                ) {
                                    Text(
                                        text = "${settings.bassBoostPercent}%",
                                        color = if (settings.enabled && settings.bassBoostPercent > 0) {
                                            secondaryColor
                                        } else {
                                            Color.White.copy(alpha = 0.72f)
                                        },
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            FazaSlider(
                                value = settings.bassBoostPercent.toFloat(),
                                onValueChange = { onBassBoostChange(it.roundToInt().coerceIn(0, 100)) },
                                valueRange = 0f..100f,
                                activeTrackColor = secondaryColor,
                                inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("video_eq_bass_slider")
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (settings.enabled) 1f else 0.56f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = if (settings.enabled && settings.bassBoostPercent > 0) {
                                    secondaryColor
                                } else {
                                    Color.White.copy(alpha = 0.68f)
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.video_eq_bass_boost_label),
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                            FazaSlider(
                                value = settings.bassBoostPercent.toFloat(),
                                onValueChange = { onBassBoostChange(it.roundToInt().coerceIn(0, 100)) },
                                valueRange = 0f..100f,
                                activeTrackColor = secondaryColor,
                                inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("video_eq_bass_slider")
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (settings.enabled && settings.bassBoostPercent > 0) {
                                    secondaryColor.copy(alpha = 0.22f)
                                } else {
                                    Color.White.copy(alpha = 0.08f)
                                }
                            ) {
                                Text(
                                    text = "${settings.bassBoostPercent}%",
                                    color = if (settings.enabled && settings.bassBoostPercent > 0) {
                                        secondaryColor
                                    } else {
                                        Color.White.copy(alpha = 0.72f)
                                    },
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoEqCurveVisualizer(
    bandGainsDb: List<Float>,
    enabled: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedGains = List(5) { idx ->
        val target = if (enabled) bandGainsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f) else 0f
        animateFloatAsState(
            targetValue = target,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "video_eq_curve_band_$idx"
        ).value
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val w = size.width
            val h = size.height
            val centerY = h / 2f

            // Subtle dashed 0 dB center reference line
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(0f, centerY),
                end = Offset(w, centerY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )

            val points = animatedGains.mapIndexed { idx, gainDb ->
                val x = if (animatedGains.size <= 1) w / 2f else (idx.toFloat() / (animatedGains.size - 1)) * w
                val norm = (gainDb / 12f).coerceIn(-1f, 1f)
                val y = centerY - norm * (h * 0.42f)
                Offset(x, y)
            }

            if (points.size >= 2) {
                val strokePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(points.last().x, h)
                    lineTo(points.first().x, h)
                    close()
                }

                val lineTint = if (enabled) accentColor else Color.White.copy(alpha = 0.35f)
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineTint.copy(alpha = if (enabled) 0.32f else 0.10f),
                            Color.Transparent
                        )
                    )
                )
                drawPath(
                    path = strokePath,
                    brush = Brush.horizontalGradient(
                        colors = if (enabled) {
                            listOf(secondaryColor, accentColor, accentColor)
                        } else {
                            listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.35f))
                        }
                    ),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )

                points.forEach { pt ->
                    if (enabled) {
                        drawCircle(
                            color = accentColor.copy(alpha = 0.28f),
                            radius = 6.dp.toPx(),
                            center = pt
                        )
                    }
                    drawCircle(
                        color = if (enabled) Color.White else Color.White.copy(alpha = 0.5f),
                        radius = 3.dp.toPx(),
                        center = pt
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoEqBandSliderColumn(
    freqLabel: String,
    roleLabel: String,
    gainDb: Float,
    enabled: Boolean,
    accentColor: Color,
    faderHeight: androidx.compose.ui.unit.Dp,
    onGainChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clampedGain = gainDb.coerceIn(-12f, 12f)
    val animatedGain by animateFloatAsState(
        targetValue = clampedGain,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "eq_band_slider_$freqLabel"
    )
    val latestOnGainChange by rememberUpdatedState(onGainChange)

    val gainInt = clampedGain.roundToInt()
    val gainLabel = when {
        gainInt > 0 -> "+${gainInt}dB"
        else -> "${gainInt}dB"
    }

    Column(
        modifier = modifier.widthIn(min = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = gainLabel,
            color = when {
                !enabled -> Color.White.copy(alpha = 0.45f)
                gainInt != 0 -> accentColor
                else -> Color.White.copy(alpha = 0.72f)
            },
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center
        )

        // Vertical Touch-Draggable Fader
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(faderHeight)
                .pointerInput(freqLabel) {
                    detectTapGestures { offset ->
                        val usableH = (size.height - 20f).coerceAtLeast(1f)
                        val fracFromTop = ((offset.y - 10f) / usableH).coerceIn(0f, 1f)
                        val db = ((1f - fracFromTop) * 24f - 12f).roundToInt().toFloat()
                        latestOnGainChange(db.coerceIn(-12f, 12f))
                    }
                }
                .pointerInput(freqLabel) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val usableH = (size.height - 20f).coerceAtLeast(1f)
                        val fracFromTop = ((change.position.y - 10f) / usableH).coerceIn(0f, 1f)
                        val db = ((1f - fracFromTop) * 24f - 12f).roundToInt().toFloat()
                        latestOnGainChange(db.coerceIn(-12f, 12f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxHeight().width(28.dp)) {
                val trackW = 6.5.dp.toPx()
                val padY = 10.dp.toPx()
                val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                val centerX = size.width / 2f
                val centerY = padY + usableH / 2f

                // Track rail
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(centerX - trackW / 2f, padY),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                // Center tick mark (0 dB)
                drawLine(
                    color = Color.White.copy(alpha = 0.32f),
                    start = Offset(centerX - 7.dp.toPx(), centerY),
                    end = Offset(centerX + 7.dp.toPx(), centerY),
                    strokeWidth = 1.dp.toPx()
                )

                // Active gain bar anchored at 0 dB center
                val norm = (animatedGain / 12f).coerceIn(-1f, 1f)
                val thumbY = centerY - norm * (usableH / 2f)
                val activeTop = minOf(centerY, thumbY)
                val activeHeight = kotlin.math.abs(thumbY - centerY)
                if (activeHeight > 1f) {
                    drawRoundRect(
                        color = if (enabled) accentColor else Color.White.copy(alpha = 0.4f),
                        topLeft = Offset(centerX - trackW / 2f, activeTop),
                        size = Size(trackW, activeHeight),
                        cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                    )
                }

                // Crisp light thumb with colored ring (unified FAZA slider style)
                val outerRadiusPx = 9.5.dp.toPx()
                val innerRadiusPx = (outerRadiusPx - 2.6.dp.toPx()).coerceAtLeast(2.dp.toPx())
                drawCircle(
                    color = if (enabled) accentColor else Color.White.copy(alpha = 0.55f),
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

        Text(
            text = freqLabel,
            color = Color.White.copy(alpha = 0.90f),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = roleLabel,
            color = Color.White.copy(alpha = 0.50f),
            fontFamily = OutfitFontFamily,
            fontSize = 9.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}
