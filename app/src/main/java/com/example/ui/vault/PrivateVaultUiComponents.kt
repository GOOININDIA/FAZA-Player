package com.example.ui.vault

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AutoFitText
import com.example.ui.theme.OutfitFontFamily

/**
 * Photos-inspired visual palette derived strictly from the app's active MaterialTheme.colorScheme.
 * Adapts automatically to light mode, dark mode, preset accents, custom accents, and dynamic colors.
 */
@Immutable
internal data class VaultUiPalette(
    val isDark: Boolean,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val card: Color,
    val cardSolid: Color,
    val panel: Color,
    val chipBg: Color,
    val border: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val backgroundBrush: Brush
)

@Composable
internal fun rememberVaultUiPalette(): VaultUiPalette {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    return remember(cs, isDark) {
        val topTint = lerp(cs.background, cs.primaryContainer, if (isDark) 0.20f else 0.28f)
        val midTint = lerp(cs.background, cs.surfaceContainerLow, if (isDark) 0.35f else 0.45f)
        val bottomTint = lerp(cs.background, cs.secondaryContainer, if (isDark) 0.14f else 0.20f)
        VaultUiPalette(
            isDark = isDark,
            primary = cs.primary,
            onPrimary = cs.onPrimary,
            primaryContainer = cs.primaryContainer,
            onPrimaryContainer = cs.onPrimaryContainer,
            secondaryContainer = cs.secondaryContainer,
            onSecondaryContainer = cs.onSecondaryContainer,
            tertiary = cs.tertiary,
            card = if (isDark) cs.surfaceContainerLow.copy(alpha = 0.94f) else cs.surfaceContainerLowest,
            cardSolid = if (isDark) cs.surfaceContainer else cs.surfaceContainerLowest,
            panel = if (isDark) cs.surfaceContainer.copy(alpha = 0.72f) else cs.surfaceContainerLowest.copy(alpha = 0.82f),
            chipBg = if (isDark) cs.surfaceContainerHigh.copy(alpha = 0.78f) else cs.surfaceContainerLowest.copy(alpha = 0.92f),
            border = cs.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.65f),
            inkPrimary = cs.onSurface,
            inkSecondary = cs.onSurfaceVariant,
            backgroundBrush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to topTint,
                    0.45f to midTint,
                    1.0f to bottomTint
                )
            )
        )
    }
}

/**
 * Circular action button matching PhotosCircularAction (48.dp touch target, hairline border, soft elevation).
 */
@Composable
internal fun VaultCircularAction(
    icon: ImageVector,
    contentDescription: String,
    palette: VaultUiPalette,
    testTag: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (highlighted) palette.primaryContainer else palette.chipBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) palette.primary.copy(alpha = 0.42f) else palette.border
        ),
        shadowElevation = if (palette.isDark) 0.dp else 1.5.dp,
        modifier = modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) palette.primary else palette.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Rounded shortcut card matching PhotosShortcutCard with layered squircle badge and press scale animation.
 */
@Composable
internal fun VaultShortcutCard(
    label: String,
    icon: ImageVector,
    palette: VaultUiPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    countBadge: Int? = null,
    selected: Boolean = false,
    badgeTint: Color = palette.primary,
    badgeHalo: Color = palette.primaryContainer.copy(alpha = if (palette.isDark) 0.65f else 0.78f),
    testTag: String = ""
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "vault_shortcut_scale_$label"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.border,
        animationSpec = tween(160),
        label = "vault_shortcut_border_$label"
    )
    val cardBg by animateColorAsState(
        targetValue = if (selected) palette.primaryContainer.copy(alpha = if (palette.isDark) 0.42f else 0.48f) else palette.card,
        animationSpec = tween(160),
        label = "vault_shortcut_bg_$label"
    )
    val shape = RoundedCornerShape(20.dp)

    Surface(
        shape = shape,
        color = cardBg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (palette.isDark) 0.dp else if (selected) 3.dp else 2.dp,
        modifier = modifier
            .heightIn(min = 86.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .semantics { this.selected = selected }
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = palette.primary.copy(alpha = 0.18f)),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeHalo),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(badgeTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (badgeTint == palette.primary) palette.onPrimary else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            AutoFitText(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.5.sp
                ),
                color = palette.inkPrimary,
                textAlign = TextAlign.Center,
                minVisualSizeDp = 7.5.dp,
                allowWrapFallback = false,
                modifier = Modifier.fillMaxWidth()
            )
            if (countBadge != null) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "$countBadge ${if (countBadge == 1) "file" else "files"}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = OutfitFontFamily,
                        fontSize = 10.sp
                    ),
                    color = if (selected) palette.primary else palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Menu card row matching PhotosMoreMenuCard (rounded 18.dp card, layered circular halo badge, chevron).
 */
@Composable
internal fun VaultMoreMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    palette: VaultUiPalette,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = palette.card,
        border = BorderStroke(1.dp, palette.border),
        shadowElevation = if (palette.isDark) 0.dp else 1.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(palette.primaryContainer.copy(alpha = if (palette.isDark) 0.65f else 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.onPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.inkPrimary,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = OutfitFontFamily,
                        fontSize = 11.5.sp
                    ),
                    color = palette.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.inkSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
