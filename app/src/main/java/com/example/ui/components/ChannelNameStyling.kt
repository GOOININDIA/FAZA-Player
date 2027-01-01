package com.example.ui.components

import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChannelColorMode
import com.example.data.model.ChannelFontStyle
import com.example.data.model.ChannelGradientDirection
import com.example.data.model.ChannelGradientPreset
import com.example.data.model.ChannelIconPosition
import com.example.data.model.PlayerUiSettings
import kotlin.math.roundToInt

private val ChannelModernFontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
private val ChannelBroadcastFontFamily = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))
private val ChannelCinemaFontFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
private val ChannelMonoFontFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
private val ChannelSignatureFontFamily = FontFamily(Font(R.font.pacifico, FontWeight.Normal))
private val ChannelMinimalFontFamily = FontFamily(Font(R.font.instrument_sans, FontWeight.Normal))

private data class ChannelTypographySpec(
    val fontFamily: FontFamily,
    val fontWeight: FontWeight,
    val fontStyle: FontStyle = FontStyle.Normal,
    val letterSpacing: TextUnit = 0.4.sp,
    val sizeScale: Float = 1.0f
)

private fun ChannelFontStyle.toTypographySpec(): ChannelTypographySpec = when (this) {
    ChannelFontStyle.SYSTEM_DEFAULT -> ChannelTypographySpec(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.35.sp
    )
    ChannelFontStyle.MODERN_BOLD -> ChannelTypographySpec(
        fontFamily = ChannelModernFontFamily,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp
    )
    ChannelFontStyle.BROADCAST -> ChannelTypographySpec(
        fontFamily = ChannelBroadcastFontFamily,
        fontWeight = FontWeight.Normal,
        letterSpacing = 1.4.sp,
        sizeScale = 1.18f
    )
    ChannelFontStyle.CINEMA_SERIF -> ChannelTypographySpec(
        fontFamily = ChannelCinemaFontFamily,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp
    )
    ChannelFontStyle.TECH_MONO -> ChannelTypographySpec(
        fontFamily = ChannelMonoFontFamily,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        sizeScale = 0.94f
    )
    ChannelFontStyle.SIGNATURE -> ChannelTypographySpec(
        fontFamily = ChannelSignatureFontFamily,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.2.sp,
        sizeScale = 1.05f
    )
    ChannelFontStyle.ELEGANT_ITALIC -> ChannelTypographySpec(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontStyle = FontStyle.Italic,
        letterSpacing = 0.5.sp
    )
    ChannelFontStyle.CLEAN_LIGHT -> ChannelTypographySpec(
        fontFamily = ChannelMinimalFontFamily,
        fontWeight = FontWeight.Light,
        letterSpacing = 1.1.sp
    )
}

fun resolveChannelGradientColors(playerUi: PlayerUiSettings): List<Color> {
    return if (playerUi.channelGradientPreset == ChannelGradientPreset.CUSTOM) {
        listOf(
            Color(playerUi.channelGradientStartArgb),
            Color(playerUi.channelGradientEndArgb)
        )
    } else {
        listOf(
            Color(playerUi.channelGradientPreset.startArgb),
            Color(playerUi.channelGradientPreset.endArgb)
        )
    }
}

fun buildChannelGradientBrush(
    colors: List<Color>,
    direction: ChannelGradientDirection
): Brush = when (direction) {
    ChannelGradientDirection.HORIZONTAL -> Brush.horizontalGradient(colors)
    ChannelGradientDirection.VERTICAL -> Brush.verticalGradient(colors)
    ChannelGradientDirection.DIAGONAL -> Brush.linearGradient(
        colors = colors,
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )
}

/**
 * Single source of truth for Channel Name typography, custom solid colour, and gradient brush
 * shared across VideoPlayerScreen, PlayerOverlayLivePreview, and Channel settings previews.
 */
fun buildChannelNameTextStyle(
    playerUi: PlayerUiSettings,
    baseFontSizeSp: Float,
    includeShadow: Boolean = true,
    platformStyle: PlatformTextStyle? = null,
    lineHeightStyle: LineHeightStyle? = null
): TextStyle {
    val spec = playerUi.channelFontStyle.toTypographySpec()
    val scaledSize = (baseFontSizeSp * spec.sizeScale).coerceIn(8f, 34f)
    val shadow = if (includeShadow) {
        Shadow(
            color = Color.Black.copy(alpha = 0.58f),
            offset = Offset(0f, 1.5f),
            blurRadius = 4f
        )
    } else {
        null
    }

    return if (playerUi.channelColorMode == ChannelColorMode.GRADIENT) {
        val brush = buildChannelGradientBrush(
            colors = resolveChannelGradientColors(playerUi),
            direction = playerUi.channelGradientDirection
        )
        TextStyle(
            brush = brush,
            fontFamily = spec.fontFamily,
            fontWeight = spec.fontWeight,
            fontStyle = spec.fontStyle,
            fontSize = scaledSize.sp,
            lineHeight = (scaledSize * 1.12f).sp,
            letterSpacing = spec.letterSpacing,
            shadow = shadow,
            platformStyle = platformStyle,
            lineHeightStyle = lineHeightStyle
        )
    } else {
        TextStyle(
            color = Color(playerUi.channelSolidColorArgb),
            fontFamily = spec.fontFamily,
            fontWeight = spec.fontWeight,
            fontStyle = spec.fontStyle,
            fontSize = scaledSize.sp,
            lineHeight = (scaledSize * 1.12f).sp,
            letterSpacing = spec.letterSpacing,
            shadow = shadow,
            platformStyle = platformStyle,
            lineHeightStyle = lineHeightStyle
        )
    }
}

private val QuickChannelSwatches: List<Pair<String, Long>> = listOf(
    "White" to 0xFFFFFFFFL,
    "Crimson" to 0xFFFF1E56L,
    "Gold" to 0xFFFFC107L,
    "Cyan" to 0xFF00E5FFL,
    "Emerald" to 0xFF10B981L,
    "Violet" to 0xFFA855F7L,
    "Coral" to 0xFFFF6B6BL,
    "Sky" to 0xFF38BDF8L,
    "Lime" to 0xFFA3E635L,
    "Pink" to 0xFFEC4899L,
    "Silver" to 0xFFCBD5E1L,
    "Black" to 0xFF111827L
)

private fun argbToHsv(argb: Long): FloatArray {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(argb.toInt(), hsv)
    return hsv
}

private fun hsvToArgbLong(h: Float, s: Float, v: Float): Long {
    val colorInt = AndroidColor.HSVToColor(
        floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
    )
    return colorInt.toLong() and 0xFFFFFFFFL
}

private fun formatHexColor(argb: Long): String {
    return String.format("#%06X", (argb.toInt() and 0xFFFFFF))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChannelNameStyleEditor(
    playerUi: PlayerUiSettings,
    enabled: Boolean,
    onUpdate: (PlayerUiSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSolidCustomPicker by remember { mutableStateOf(false) }
    var editingGradientStop by remember { mutableIntStateOf(0) } // 0 = start, 1 = end
    var showGradientCustomPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        Spacer(modifier = Modifier.height(14.dp))

        // 1. Font Style Selector
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.TextFields,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.channel_font_style_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(ChannelFontStyle.entries, key = { it.name }) { fontStyle ->
                val isSelected = playerUi.channelFontStyle == fontStyle
                val spec = fontStyle.toTypographySpec()
                Surface(
                    onClick = {
                        if (enabled) {
                            onUpdate(playerUi.copy(channelFontStyle = fontStyle))
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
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
                        .heightIn(min = 58.dp)
                        .testTag("channel_font_style_${fontStyle.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Aa",
                            style = TextStyle(
                                fontFamily = spec.fontFamily,
                                fontWeight = spec.fontWeight,
                                fontStyle = spec.fontStyle,
                                fontSize = (18f * spec.sizeScale).coerceIn(15f, 22f).sp,
                                letterSpacing = spec.letterSpacing,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = fontStyle.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Colour Style Selector (Custom Colour vs Gradient Colour)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (playerUi.channelColorMode == ChannelColorMode.GRADIENT) {
                    Icons.Rounded.Gradient
                } else {
                    Icons.Rounded.ColorLens
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.channel_colour_options_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
            val modes = ChannelColorMode.entries
            AdaptiveSplitOrStack(
                shouldStack = metrics.isNarrowPhone || metrics.isLargeFont,
                spacing = 8.dp,
                first = { itemModifier ->
                    val mode = modes[0]
                    val isSelected = playerUi.channelColorMode == mode
                    Surface(
                        onClick = {
                            if (enabled) {
                                onUpdate(playerUi.copy(channelColorMode = mode))
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = if (isSelected) {
                            null
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        },
                        modifier = itemModifier
                            .heightIn(min = 48.dp)
                            .testTag("channel_color_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ColorLens,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                },
                second = { itemModifier ->
                    val mode = modes[1]
                    val isSelected = playerUi.channelColorMode == mode
                    Surface(
                        onClick = {
                            if (enabled) {
                                onUpdate(playerUi.copy(channelColorMode = mode))
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = if (isSelected) {
                            null
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        },
                        modifier = itemModifier
                            .heightIn(min = 48.dp)
                            .testTag("channel_color_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Gradient,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (playerUi.channelColorMode == ChannelColorMode.SOLID) {
            // Solid / Custom Colour Swatches
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickChannelSwatches.forEach { (name, argb) ->
                    val isSelected = (playerUi.channelSolidColorArgb and 0xFFFFFFFFL) == (argb and 0xFFFFFFFFL)
                    ColorSwatchCircle(
                        argb = argb,
                        isSelected = isSelected,
                        enabled = enabled,
                        contentDescription = "Select $name colour",
                        testTag = "channel_solid_swatch_${name.lowercase()}",
                        onClick = {
                            onUpdate(playerUi.copy(channelSolidColorArgb = argb))
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Toggle Custom HSV Colour Sliders
            Surface(
                onClick = { if (enabled) showSolidCustomPicker = !showSolidCustomPicker },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (showSolidCustomPicker) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("channel_solid_custom_picker_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(playerUi.channelSolidColorArgb))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                    Text(
                        text = stringResource(R.string.channel_custom_colour_mixer),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatHexColor(playerUi.channelSolidColorArgb),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = showSolidCustomPicker && enabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                HsvColorMixerPanel(
                    argb = playerUi.channelSolidColorArgb,
                    testTagPrefix = "channel_solid_hsv",
                    onColorChange = { updatedArgb ->
                        onUpdate(playerUi.copy(channelSolidColorArgb = updatedArgb))
                    },
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        } else {
            // Gradient Colour Presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ChannelGradientPreset.entries.forEach { preset ->
                    val isSelected = playerUi.channelGradientPreset == preset
                    val presetColors = if (preset == ChannelGradientPreset.CUSTOM) {
                        listOf(
                            Color(playerUi.channelGradientStartArgb),
                            Color(playerUi.channelGradientEndArgb)
                        )
                    } else {
                        listOf(Color(preset.startArgb), Color(preset.endArgb))
                    }
                    Surface(
                        onClick = {
                            if (enabled) {
                                if (preset == ChannelGradientPreset.CUSTOM) {
                                    showGradientCustomPicker = true
                                    onUpdate(playerUi.copy(channelGradientPreset = preset))
                                } else {
                                    onUpdate(
                                        playerUi.copy(
                                            channelGradientPreset = preset,
                                            channelGradientStartArgb = preset.startArgb,
                                            channelGradientEndArgb = preset.endArgb
                                        )
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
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
                            .testTag("channel_gradient_preset_${preset.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 24.dp, height = 14.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(presetColors))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(999.dp)
                                    )
                            )
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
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

            Spacer(modifier = Modifier.height(12.dp))

            // Gradient Direction Chips
            Text(
                text = stringResource(R.string.channel_gradient_direction_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ChannelGradientDirection.entries.forEach { dir ->
                    FilterChip(
                        selected = playerUi.channelGradientDirection == dir,
                        enabled = enabled,
                        onClick = {
                            onUpdate(playerUi.copy(channelGradientDirection = dir))
                        },
                        label = {
                            Text(
                                text = dir.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("channel_gradient_dir_${dir.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Custom Start & End Colour Bar + Swap
            val startArgb = if (playerUi.channelGradientPreset == ChannelGradientPreset.CUSTOM) {
                playerUi.channelGradientStartArgb
            } else {
                playerUi.channelGradientPreset.startArgb
            }
            val endArgb = if (playerUi.channelGradientPreset == ChannelGradientPreset.CUSTOM) {
                playerUi.channelGradientEndArgb
            } else {
                playerUi.channelGradientPreset.endArgb
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val barMetrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
                    val swapAction = {
                        if (enabled) {
                            onUpdate(
                                playerUi.copy(
                                    channelGradientPreset = ChannelGradientPreset.CUSTOM,
                                    channelGradientStartArgb = endArgb,
                                    channelGradientEndArgb = startArgb
                                )
                            )
                        }
                    }
                    if (barMetrics.isNarrowPhone || barMetrics.isLargeFont) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GradientStopChip(
                                label = stringResource(R.string.channel_gradient_start_label),
                                argb = startArgb,
                                selected = showGradientCustomPicker && editingGradientStop == 0,
                                enabled = enabled,
                                testTag = "channel_gradient_start_stop",
                                onClick = {
                                    if (showGradientCustomPicker && editingGradientStop == 0) {
                                        showGradientCustomPicker = false
                                    } else {
                                        editingGradientStop = 0
                                        showGradientCustomPicker = true
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            IconButton(
                                onClick = swapAction,
                                enabled = enabled,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("channel_gradient_swap_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = stringResource(R.string.channel_gradient_swap_desc),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            GradientStopChip(
                                label = stringResource(R.string.channel_gradient_end_label),
                                argb = endArgb,
                                selected = showGradientCustomPicker && editingGradientStop == 1,
                                enabled = enabled,
                                testTag = "channel_gradient_end_stop",
                                onClick = {
                                    if (showGradientCustomPicker && editingGradientStop == 1) {
                                        showGradientCustomPicker = false
                                    } else {
                                        editingGradientStop = 1
                                        showGradientCustomPicker = true
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GradientStopChip(
                                label = stringResource(R.string.channel_gradient_start_label),
                                argb = startArgb,
                                selected = showGradientCustomPicker && editingGradientStop == 0,
                                enabled = enabled,
                                testTag = "channel_gradient_start_stop",
                                onClick = {
                                    if (showGradientCustomPicker && editingGradientStop == 0) {
                                        showGradientCustomPicker = false
                                    } else {
                                        editingGradientStop = 0
                                        showGradientCustomPicker = true
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            IconButton(
                                onClick = swapAction,
                                enabled = enabled,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("channel_gradient_swap_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = stringResource(R.string.channel_gradient_swap_desc),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            GradientStopChip(
                                label = stringResource(R.string.channel_gradient_end_label),
                                argb = endArgb,
                                selected = showGradientCustomPicker && editingGradientStop == 1,
                                enabled = enabled,
                                testTag = "channel_gradient_end_stop",
                                onClick = {
                                    if (showGradientCustomPicker && editingGradientStop == 1) {
                                        showGradientCustomPicker = false
                                    } else {
                                        editingGradientStop = 1
                                        showGradientCustomPicker = true
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showGradientCustomPicker && enabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val activeStopArgb = if (editingGradientStop == 0) startArgb else endArgb
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuickChannelSwatches.forEach { (name, argb) ->
                            ColorSwatchCircle(
                                argb = argb,
                                isSelected = (activeStopArgb and 0xFFFFFFFFL) == (argb and 0xFFFFFFFFL),
                                enabled = enabled,
                                contentDescription = "Set gradient colour to $name",
                                testTag = "channel_gradient_stop_swatch_${name.lowercase()}",
                                onClick = {
                                    onUpdate(
                                        if (editingGradientStop == 0) {
                                            playerUi.copy(
                                                channelGradientPreset = ChannelGradientPreset.CUSTOM,
                                                channelGradientStartArgb = argb,
                                                channelGradientEndArgb = endArgb
                                            )
                                        } else {
                                            playerUi.copy(
                                                channelGradientPreset = ChannelGradientPreset.CUSTOM,
                                                channelGradientStartArgb = startArgb,
                                                channelGradientEndArgb = argb
                                            )
                                        }
                                    )
                                }
                            )
                        }
                    }

                    HsvColorMixerPanel(
                        argb = activeStopArgb,
                        testTagPrefix = "channel_gradient_hsv",
                        onColorChange = { updatedArgb ->
                            onUpdate(
                                if (editingGradientStop == 0) {
                                    playerUi.copy(
                                        channelGradientPreset = ChannelGradientPreset.CUSTOM,
                                        channelGradientStartArgb = updatedArgb,
                                        channelGradientEndArgb = endArgb
                                    )
                                } else {
                                    playerUi.copy(
                                        channelGradientPreset = ChannelGradientPreset.CUSTOM,
                                        channelGradientStartArgb = startArgb,
                                        channelGradientEndArgb = updatedArgb
                                    )
                                }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GradientStopChip(
    label: String,
    argb: Long,
    selected: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatHexColor(argb),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchCircle(
    argb: Long,
    isSelected: Boolean,
    enabled: Boolean,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    val swatchColor = Color(argb)
    val checkTint = if (swatchColor.luminance() > 0.55f) Color.Black else Color.White
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    },
                    shape = CircleShape
                )
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = contentDescription,
                    tint = checkTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun HsvColorMixerPanel(
    argb: Long,
    testTagPrefix: String,
    onColorChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val hsv = remember(argb) { argbToHsv(argb) }
    val hue = hsv[0]
    val saturation = hsv[1]
    val brightness = hsv[2]
    val rainbowBrush = remember {
        Brush.horizontalGradient(
            listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hue",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${hue.roundToInt()}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(rainbowBrush)
            )
            val hueColor = Color(hsvToArgbLong(hue, 1f, 1f))
            FazaSlider(
                value = hue,
                onValueChange = { newHue ->
                    val nextSat = if (saturation < 0.08f) 0.85f else saturation
                    val nextVal = if (brightness < 0.15f) 0.95f else brightness
                    onColorChange(hsvToArgbLong(newHue, nextSat, nextVal))
                },
                valueRange = 0f..360f,
                activeTrackColor = hueColor,
                thumbRingColor = hueColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_hue_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Saturation",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(saturation * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            FazaSlider(
                value = saturation,
                onValueChange = { newSat ->
                    onColorChange(hsvToArgbLong(hue, newSat, brightness))
                },
                valueRange = 0f..1f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_sat_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Brightness",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(brightness * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            FazaSlider(
                value = brightness,
                onValueChange = { newVal ->
                    onColorChange(hsvToArgbLong(hue, saturation, newVal))
                },
                valueRange = 0.08f..1f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_val_slider")
            )
        }
    }
}

/**
 * Shared layout for rendering the Channel watermark icon and optional name according
 * to the user's chosen [ChannelIconPosition] (Left, Right, Top, or Bottom).
 */
@Composable
fun ChannelWatermarkLayout(
    iconPosition: ChannelIconPosition,
    showName: Boolean,
    horizontalSpacing: Dp = 4.dp,
    verticalSpacing: Dp = 2.dp,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    name: @Composable () -> Unit
) {
    if (!showName) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        return
    }
    when (iconPosition) {
        ChannelIconPosition.LEFT -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacing)
            ) {
                icon()
                name()
            }
        }
        ChannelIconPosition.RIGHT -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacing)
            ) {
                name()
                icon()
            }
        }
        ChannelIconPosition.TOP -> {
            Column(
                modifier = modifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(verticalSpacing)
            ) {
                icon()
                name()
            }
        }
        ChannelIconPosition.BOTTOM -> {
            Column(
                modifier = modifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(verticalSpacing)
            ) {
                name()
                icon()
            }
        }
    }
}

/**
 * Visual 4-way selector allowing users to place the Channel Icon to the
 * Left, Right, Top, or Bottom of the Channel Name.
 */
@Composable
fun ChannelIconPositionSelector(
    selectedPosition: ChannelIconPosition,
    enabled: Boolean,
    onSelect: (ChannelIconPosition) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
    ) {
        Text(
            text = stringResource(R.string.channel_icon_position_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.channel_icon_position_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val posMetrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
            val rows = if (posMetrics.isNarrowPhone || posMetrics.isLargeFont) {
                ChannelIconPosition.entries.chunked(2)
            } else {
                listOf(ChannelIconPosition.entries.toList())
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { rowPositions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPositions.forEach { position ->
                            val isSelected = position == selectedPosition
                            val primary = MaterialTheme.colorScheme.primary
                            val accentTint = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant
                            val lineTint = if (isSelected) {
                                primary.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            }

                            Surface(
                                onClick = { if (enabled) onSelect(position) },
                                enabled = enabled,
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    primary.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 60.dp)
                                    .testTag("channel_icon_pos_${position.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.height(20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when (position) {
                                            ChannelIconPosition.LEFT -> {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(9.dp)
                                                            .clip(CircleShape)
                                                            .background(accentTint)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .width(16.dp)
                                                            .height(4.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(lineTint)
                                                    )
                                                }
                                            }
                                            ChannelIconPosition.RIGHT -> {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(16.dp)
                                                            .height(4.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(lineTint)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(9.dp)
                                                            .clip(CircleShape)
                                                            .background(accentTint)
                                                    )
                                                }
                                            }
                                            ChannelIconPosition.TOP -> {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(accentTint)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .width(18.dp)
                                                            .height(4.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(lineTint)
                                                    )
                                                }
                                            }
                                            ChannelIconPosition.BOTTOM -> {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(18.dp)
                                                            .height(4.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(lineTint)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(accentTint)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = position.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

private val ChannelIconSizePresets: List<Pair<String, Float>> = listOf(
    "Small" to 22f,
    "Medium" to 30f,
    "Large" to 44f,
    "XL" to 58f
)

/**
 * Dedicated Channel Icon Size selector with quick size presets (Small / Medium / Large / XL)
 * and a precision dp slider (16–72 dp).
 */
@Composable
fun ChannelIconSizeEditor(
    iconSizeDp: Float,
    enabled: Boolean,
    onSizeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clampedSize = iconSizeDp.coerceIn(16f, 72f)
    val roundedDp = clampedSize.roundToInt()
    val primary = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        Column(modifier = Modifier.fillMaxWidth()) {
            val badgeRow: @Composable () -> Unit = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (roundedDp != 30) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(enabled = enabled) { onSizeChange(30f) }
                                .testTag("channel_icon_size_reset")
                        ) {
                            Text(
                                text = stringResource(R.string.channel_icon_size_reset),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "$roundedDp dp",
                            style = MaterialTheme.typography.labelMedium,
                            color = primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("channel_icon_size_value")
                        )
                    }
                }
            }

            if (metrics.isNarrowPhone || metrics.isLargeFont) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.channel_icon_size_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.channel_icon_size_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    badgeRow()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.channel_icon_size_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.channel_icon_size_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    badgeRow()
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val presetRows = if (metrics.isNarrowPhone || metrics.isLargeFont) {
                ChannelIconSizePresets.chunked(2)
            } else {
                listOf(ChannelIconSizePresets)
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetRows.forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPresets.forEach { (label, presetDp) ->
                            val isSelected = kotlin.math.abs(clampedSize - presetDp) <= 1.5f
                            Surface(
                                onClick = { if (enabled) onSizeChange(presetDp) },
                                enabled = enabled,
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    primary.copy(alpha = 0.15f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("channel_icon_size_preset_${label.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) primary else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${presetDp.roundToInt()}dp",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) primary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

        Spacer(modifier = Modifier.height(6.dp))

        FazaSlider(
            value = clampedSize,
            enabled = enabled,
            onValueChange = { onSizeChange(it.coerceIn(16f, 72f)) },
            valueRange = 16f..72f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("channel_icon_size_slider")
        )
        }
    }
}
