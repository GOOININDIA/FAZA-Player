package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
internal data class EmiPalette(
    val isDark: Boolean,
    val primaryBlue: Color,
    val onPrimary: Color,
    val deepNavy: Color,
    val interestLavender: Color,
    val canvas: Color,
    val card: Color,
    val inputBg: Color,
    val inputBorder: Color,
    val suffixBg: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val divider: Color,
    val glow: Color,
    val emptyTrack: Color
)

@Composable
internal fun rememberEmiPalette(): EmiPalette {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    return remember(colorScheme, isDark) {
        val primary = colorScheme.primary
        val onPrimary = colorScheme.onPrimary
        val gradientStart = if (onPrimary.luminance() > 0.5f) {
            lerp(primary, Color.Black, 0.28f)
        } else {
            lerp(primary, Color.White, 0.14f)
        }
        val secondarySegment = lerp(colorScheme.primaryContainer, primary, if (isDark) 0.22f else 0.16f)

        EmiPalette(
            isDark = isDark,
            primaryBlue = primary,
            onPrimary = onPrimary,
            deepNavy = gradientStart,
            interestLavender = secondarySegment,
            canvas = colorScheme.background,
            card = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
            inputBg = if (isDark) colorScheme.surfaceContainer else colorScheme.surfaceContainerLowest,
            inputBorder = colorScheme.outlineVariant,
            suffixBg = colorScheme.surfaceContainerHigh,
            inkPrimary = colorScheme.onSurface,
            inkSecondary = colorScheme.onSurfaceVariant,
            divider = colorScheme.outlineVariant,
            glow = primary.copy(alpha = if (isDark) 0.28f else 0.18f),
            emptyTrack = colorScheme.surfaceContainerHighest
        )
    }
}

/**
 * Overlapping glowing circular donut hero matching the reference Screen 2 visual layout.
 * Principal/Base arc renders in the theme primary color, secondary arc in the theme container tint.
 */
@Composable
internal fun EmiHeroDonut(
    palette: EmiPalette,
    principalShare: Float,
    hasPayable: Boolean,
    emiDisplay: String,
    captionTop: String,
    captionBottom: String,
    irrActiveBadgeText: String?,
    modifier: Modifier = Modifier,
    valueTestTag: String = "emi_monthly_value",
    badgeTestTag: String = "emi_irr_active_badge"
) {
    val animatedShare by animateFloatAsState(
        targetValue = if (hasPayable) principalShare.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "emi_donut_sweep"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(182.dp)
            .shadow(
                elevation = if (palette.isDark) 20.dp else 18.dp,
                shape = CircleShape,
                ambientColor = palette.glow,
                spotColor = palette.glow
            )
            .clip(CircleShape)
            .background(palette.card)
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.size(168.dp)) {
            val strokeWidth = 17.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = androidx.compose.ui.geometry.Size(
                width = size.width - strokeWidth,
                height = size.height - strokeWidth
            )
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)

            if (!hasPayable) {
                drawArc(
                    color = palette.emptyTrack,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
            } else {
                // Full soft-lavender ring base (represents Interest portion)
                drawArc(
                    color = palette.interestLavender,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                // Royal-blue arc sweeping clockwise from 12 o'clock (represents Principal portion)
                val principalSweep = (360f * animatedShare).coerceIn(0f, 360f)
                if (principalSweep > 0.5f) {
                    drawArc(
                        color = palette.primaryBlue,
                        startAngle = -90f,
                        sweepAngle = principalSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            if (irrActiveBadgeText != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.primaryBlue.copy(alpha = if (palette.isDark) 0.22f else 0.10f),
                    modifier = Modifier.padding(bottom = 3.dp)
                ) {
                    Text(
                        text = irrActiveBadgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.primaryBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(horizontal = 7.dp, vertical = 1.dp)
                            .testTag(badgeTestTag)
                    )
                }
            }
            Text(
                text = captionTop,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            AutoFitText(
                text = emiDisplay,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.inkPrimary,
                minVisualSizeDp = 12.dp,
                allowWrapFallback = false,
                modifier = Modifier.testTag(valueTestTag)
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = captionBottom,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tappable currency card styled after the reference Loan Type selector tiles.
 */
@Composable
internal fun EmiCurrencyCard(
    symbol: String,
    label: String,
    selected: Boolean,
    palette: EmiPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "emi_currency_$symbol"
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primaryBlue else palette.inputBorder,
        animationSpec = tween(180),
        label = "emi_currency_border"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.inkPrimary else palette.inkSecondary,
        animationSpec = tween(180),
        label = "emi_currency_ink"
    )
    val cardBg by animateColorAsState(
        targetValue = when {
            selected && palette.isDark -> palette.primaryBlue.copy(alpha = 0.16f)
            selected -> palette.card
            else -> palette.inputBg
        },
        animationSpec = tween(180),
        label = "emi_currency_bg"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = borderColor
        ),
        shadowElevation = if (selected && !palette.isDark) 3.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .semantics { this.selected = selected }
            .clickable(
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.primaryBlue),
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 18.sp
                ),
                color = if (selected) palette.primaryBlue else contentColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Clean flat white/dark numeric field with optional leading prefix (₹) and trailing shaded suffix badge (%).
 * Mirrors the exact geometry and affordance of the uploaded reference input fields.
 */
@Composable
internal fun EmiStyledInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    palette: EmiPalette,
    modifier: Modifier = Modifier,
    leadingPrefix: String? = null,
    trailingSuffixBadge: String? = null,
    keyboardType: KeyboardType = KeyboardType.Number,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) palette.primaryBlue else palette.inputBorder,
        animationSpec = tween(160),
        label = "emi_input_border"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp
            ),
            color = palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.inputBg)
                .border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(10.dp)
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingPrefix != null) {
                Box(
                    modifier = Modifier
                        .padding(start = 14.dp, end = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = leadingPrefix,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        ),
                        color = palette.inkPrimary
                    )
                }
            }

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                interactionSource = interactionSource,
                cursorBrush = SolidColor(palette.primaryBlue),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = palette.inkPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    fontFeatureSettings = "tnum"
                ),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (leadingPrefix != null) 2.dp else 14.dp,
                                end = 12.dp
                            ),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = "0",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = palette.inkSecondary.copy(alpha = 0.6f),
                                    fontSize = 16.sp
                                )
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag(testTag)
            )

            if (trailingSuffixBadge != null) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(50.dp)
                        .background(palette.suffixBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = trailingSuffixBadge,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        ),
                        color = palette.inkPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Connected two-segment toggle (`Yr | Mo` or `% | ₹`) matching the uploaded Screen 1 toggle box.
 */
@Composable
internal fun EmiSegmentedUnitToggle(
    firstLabel: String,
    secondLabel: String,
    isFirstSelected: Boolean,
    palette: EmiPalette,
    onSelectFirst: () -> Unit,
    onSelectSecond: () -> Unit,
    firstTestTag: String,
    secondTestTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, palette.inputBorder, RoundedCornerShape(10.dp))
            .background(palette.suffixBg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SegmentHalf(
            label = firstLabel,
            selected = isFirstSelected,
            palette = palette,
            onClick = onSelectFirst,
            testTag = firstTestTag,
            modifier = Modifier
                .width(50.dp)
                .fillMaxHeight()
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(palette.inputBorder.copy(alpha = 0.7f))
        )
        SegmentHalf(
            label = secondLabel,
            selected = !isFirstSelected,
            palette = palette,
            onClick = onSelectSecond,
            testTag = secondTestTag,
            modifier = Modifier
                .width(50.dp)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun SegmentHalf(
    label: String,
    selected: Boolean,
    palette: EmiPalette,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) palette.inputBg else Color.Transparent,
        animationSpec = tween(160),
        label = "emi_segment_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) palette.inkPrimary else palette.inkSecondary,
        animationSpec = tween(160),
        label = "emi_segment_ink"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(bg)
            .semantics { this.selected = selected }
            .clickable(
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.primaryBlue),
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.5.sp
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Clean summary legend row with optional circular color key dot and right-aligned tabular figure.
 */
@Composable
internal fun EmiSummaryLegendRow(
    dotColor: Color?,
    label: String,
    value: String,
    emphasized: Boolean,
    palette: EmiPalette,
    modifier: Modifier = Modifier,
    valueTestTag: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 14.sp
                ),
                color = if (emphasized) palette.inkPrimary else palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (emphasized) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 15.5.sp,
                fontFeatureSettings = "tnum"
            ),
            color = palette.inkPrimary,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (valueTestTag != null) Modifier.testTag(valueTestTag) else Modifier
        )
    }
}

/**
 * Dark-navy-to-royal-blue gradient button matching Screen 1's signature CTA aesthetic.
 */
@Composable
internal fun EmiGradientActionButton(
    text: String,
    icon: ImageVector,
    palette: EmiPalette,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val gradient = remember(palette) {
        Brush.horizontalGradient(
            colors = listOf(palette.deepNavy, palette.primaryBlue)
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .shadow(
                elevation = if (palette.isDark) 10.dp else 8.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = palette.glow,
                spotColor = palette.glow
            )
            .clip(RoundedCornerShape(12.dp))
            .background(gradient)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.onPrimary),
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.onPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 0.2.sp
                ),
                color = palette.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
