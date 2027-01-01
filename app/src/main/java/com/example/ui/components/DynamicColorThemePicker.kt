package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccentColorSource
import com.example.data.model.AccentPreset
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveStatusGreen
import com.example.ui.theme.contrastOnColor

private val quickCustomShadeSwatches: List<Pair<String, Long>> = listOf(
    "Mint" to 0xFF14B8A6L,
    "Tangerine" to 0xFFF97316L,
    "Sky" to 0xFF38BDF8L,
    "Hot Pink" to 0xFFEC4899L,
    "Lime" to 0xFF84CC16L,
    "Ruby" to 0xFFBE123CL
)

private val hueRainbowStops: List<Color> = listOf(
    Color(0xFFFF0000),
    Color(0xFFFFFF00),
    Color(0xFF00FF00),
    Color(0xFF00FFFF),
    Color(0xFF0000FF),
    Color(0xFFFF00FF),
    Color(0xFFFF0000)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DynamicColorThemePicker(
    accentPreset: AccentPreset,
    accentColorSource: AccentColorSource,
    customAccentArgb: Long,
    onSelectPreset: (AccentPreset) -> Unit,
    onToggleDynamicWallpaper: (Boolean) -> Unit,
    onSelectCustomAccent: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val supportsDynamicWallpaper = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val isDynamicActive = supportsDynamicWallpaper && accentColorSource == AccentColorSource.DYNAMIC_WALLPAPER
    val isCustomActive = accentColorSource == AccentColorSource.CUSTOM
    var showCustomStudio by rememberSaveable(isCustomActive) { mutableStateOf(isCustomActive) }

    val initialHsv = remember(customAccentArgb) {
        val out = FloatArray(3)
        android.graphics.Color.colorToHSV(customAccentArgb.toInt() or 0xFF000000.toInt(), out)
        out
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1].coerceIn(0.25f, 1f)) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0.40f, 1f)) }
    var isDraggingSlider by remember { mutableStateOf(false) }

    LaunchedEffect(customAccentArgb, isDraggingSlider) {
        if (!isDraggingSlider) {
            val out = FloatArray(3)
            android.graphics.Color.colorToHSV(customAccentArgb.toInt() or 0xFF000000.toInt(), out)
            hue = out[0]
            saturation = out[1].coerceIn(0.25f, 1f)
            brightness = out[2].coerceIn(0.40f, 1f)
        }
    }

    val activeSeed = remember(hue, saturation, brightness) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness)))
    }
    val livePrimaryColor = if (isDraggingSlider) activeSeed else MaterialTheme.colorScheme.primary
    val liveOnPrimary = if (isDraggingSlider) {
        contrastOnColor(livePrimaryColor)
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val liveHex = remember(livePrimaryColor) {
        "#%06X".format(livePrimaryColor.toArgb() and 0xFFFFFF)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Theme Preview Card (Playing UI Style)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_picker_live_preview"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(LiveStatusGreen)
                        )
                        Text(
                            text = stringResource(R.string.theme_picker_preview_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${accentColorSource.label} • $liveHex",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                // Mini Playing UI transport preview strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = livePrimaryColor,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.theme_picker_preview_sample_button),
                                tint = liveOnPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Mini Playing UI scrubber track
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.64f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(livePrimaryColor)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "12:40",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "19:55",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = livePrimaryColor
                    ) {
                        Text(
                            text = stringResource(R.string.theme_picker_preview_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = liveOnPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // 2. System Dynamic Wallpaper Color (Material You on Android 12+)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = supportsDynamicWallpaper) {
                    onToggleDynamicWallpaper(!isDynamicActive)
                }
                .testTag("dynamic_wallpaper_theme_toggle"),
            shape = RoundedCornerShape(12.dp),
            color = if (isDynamicActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (isDynamicActive) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isDynamicActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.theme_picker_dynamic_title),
                        tint = if (isDynamicActive) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.theme_picker_dynamic_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (supportsDynamicWallpaper) {
                            stringResource(R.string.theme_picker_dynamic_subtitle)
                        } else {
                            stringResource(R.string.theme_picker_dynamic_unavailable)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (supportsDynamicWallpaper) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isDynamicActive,
                        onCheckedChange = { onToggleDynamicWallpaper(it) }
                    )
                }
            }
        }

        // 3. Curated Presets + Custom Rainbow Swatch
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.theme_picker_presets_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                // Custom rainbow swatch button first for fast discovery
                item(key = "custom_accent_swatch") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .widthIn(min = 56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showCustomStudio = true
                                if (!isCustomActive) {
                                    onSelectCustomAccent(customAccentArgb)
                                }
                            }
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                            .testTag("accent_color_custom_swatch")
                    ) {
                        val customSwatchColor = Color(customAccentArgb.toInt() or 0xFF000000.toInt())
                        val customInkTint = contrastOnColor(customSwatchColor)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Brush.sweepGradient(hueRainbowStops))
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(customSwatchColor)
                                .border(
                                    width = if (isCustomActive) 2.5.dp else 1.dp,
                                    color = if (isCustomActive) {
                                        customInkTint
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isCustomActive) Icons.Rounded.Check else Icons.Rounded.Colorize,
                                contentDescription = stringResource(R.string.theme_picker_custom_swatch),
                                tint = customInkTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.theme_picker_custom_swatch),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isCustomActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCustomActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 72.dp)
                        )
                    }
                }

                items(AccentPreset.entries, key = { it.name }) { preset ->
                    val selected = accentColorSource == AccentColorSource.PRESET && accentPreset == preset
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .widthIn(min = 56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showCustomStudio = false
                                onSelectPreset(preset)
                            }
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                            .testTag("accent_color_${preset.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(preset.seedColor)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected accent ${preset.displayName}",
                                    tint = contrastOnColor(preset.seedColor),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = preset.displayName.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 72.dp)
                        )
                    }
                }
            }
        }

        // 4. Interactive Custom Primary Color Studio (Hue + Vibrancy + Tone + Quick Shades)
        AnimatedVisibility(
            visible = showCustomStudio || isCustomActive,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val fullHueColor = remember(hue) {
                Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
            }
            val mutedHueColor = remember(hue, brightness) {
                Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.25f, brightness)))
            }
            val darkToneColor = remember(hue, saturation) {
                Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, 0.40f)))
            }
            val brightToneColor = remember(hue, saturation) {
                Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, 1f)))
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_accent_color_studio"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(activeSeed)
                                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), CircleShape)
                            )
                            Text(
                                text = stringResource(R.string.theme_picker_custom_studio_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        TextButton(
                            onClick = {
                                showCustomStudio = false
                                onSelectPreset(AccentPreset.ELECTRIC_INDIGO)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("custom_accent_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.theme_picker_reset_default),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    // Hue Slider with Rainbow Track
                    ColorGradientSliderRow(
                        label = stringResource(R.string.theme_picker_hue_label),
                        valueLabel = "${hue.toInt()}°",
                        value = hue,
                        valueRange = 0f..360f,
                        gradientColors = hueRainbowStops,
                        thumbColor = fullHueColor,
                        onValueChange = { newHue ->
                            isDraggingSlider = true
                            hue = newHue
                        },
                        onValueChangeFinished = {
                            isDraggingSlider = false
                            val argb = android.graphics.Color.HSVToColor(
                                floatArrayOf(hue, saturation, brightness)
                            ).toLong() and 0xFFFFFFFFL
                            onSelectCustomAccent(argb)
                        },
                        testTag = "custom_accent_hue_slider"
                    )

                    // Saturation / Vibrancy Slider
                    ColorGradientSliderRow(
                        label = stringResource(R.string.theme_picker_saturation_label),
                        valueLabel = "${(saturation * 100).toInt()}%",
                        value = saturation,
                        valueRange = 0.25f..1f,
                        gradientColors = listOf(mutedHueColor, fullHueColor),
                        thumbColor = activeSeed,
                        onValueChange = { newSat ->
                            isDraggingSlider = true
                            saturation = newSat
                        },
                        onValueChangeFinished = {
                            isDraggingSlider = false
                            val argb = android.graphics.Color.HSVToColor(
                                floatArrayOf(hue, saturation, brightness)
                            ).toLong() and 0xFFFFFFFFL
                            onSelectCustomAccent(argb)
                        },
                        testTag = "custom_accent_saturation_slider"
                    )

                    // Brightness / Tone Slider
                    ColorGradientSliderRow(
                        label = stringResource(R.string.theme_picker_brightness_label),
                        valueLabel = "${(brightness * 100).toInt()}%",
                        value = brightness,
                        valueRange = 0.40f..1f,
                        gradientColors = listOf(darkToneColor, brightToneColor),
                        thumbColor = activeSeed,
                        onValueChange = { newVal ->
                            isDraggingSlider = true
                            brightness = newVal
                        },
                        onValueChangeFinished = {
                            isDraggingSlider = false
                            val argb = android.graphics.Color.HSVToColor(
                                floatArrayOf(hue, saturation, brightness)
                            ).toLong() and 0xFFFFFFFFL
                            onSelectCustomAccent(argb)
                        },
                        testTag = "custom_accent_brightness_slider"
                    )

                    // Quick Custom Shade Chips
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.theme_picker_quick_shades),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickCustomShadeSwatches.forEach { (label, argb) ->
                                val swatchColor = Color(argb.toInt() or 0xFF000000.toInt())
                                val isCurrent = isCustomActive && (customAccentArgb and 0xFFFFFFL) == (argb and 0xFFFFFFL)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isCurrent) 2.5.dp else 1.dp,
                                            color = if (isCurrent) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectCustomAccent(argb) }
                                        .testTag("quick_custom_shade_${label.lowercase().replace(" ", "_")}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = label,
                                            tint = contrastOnColor(swatchColor),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorGradientSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    gradientColors: List<Color>,
    thumbColor: Color,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(gradientColors))
            )
            FazaSlider(
                value = value,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                showTrack = false,
                thumbRingColor = thumbColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )
        }
    }
}
