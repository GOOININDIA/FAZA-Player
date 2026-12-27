// From Uiverse.io by david-mohseni - https://uiverse.io/david-mohseni/brave-shrimp-86
// MIT License, Copyright (c) david-mohseni (David Mohseni)

package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import kotlinx.coroutines.delay

private val SocialBounceEasing = CubicBezierEasing(0.68f, -0.55f, 0.265f, 1.55f)
private val SocialRestBackground = Color(0xFFFFFFFF)
private val SocialRestIconColor = Color(0xFF1F1F1F)
private val SocialActiveForeground = Color(0xFFFFFFFF)
private val SocialShadowColor = Color(0x1A000000) // rgba(0, 0, 0, 0.1)
private val SocialFacebookColor = Color(0xFF1877F2)
private val SocialInstagramColor = Color(0xFFE4405F)

private data class SocialContactButtonSpec(
    val label: String,
    @DrawableRes val iconRes: Int,
    val activeColor: Color,
    val testTag: String,
    val isNarrowIcon: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Circular social icon buttons with spring-animated floating tooltips, adapted from
 * Uiverse.io by david-mohseni (brave-shrimp-86) for the About & Update Contact Us section.
 */
@Composable
fun SocialContactButtons(
    onFacebookClick: () -> Unit,
    onInstagramClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val poppinsFamily = remember {
        FontFamily(Font(R.font.poppins, FontWeight.Normal))
    }

    val buttons = remember(onFacebookClick, onInstagramClick) {
        listOf(
            SocialContactButtonSpec(
                label = "Facebook",
                iconRes = R.drawable.ic_social_facebook,
                activeColor = SocialFacebookColor,
                testTag = "contact_facebook",
                isNarrowIcon = true,
                onClick = onFacebookClick
            ),
            SocialContactButtonSpec(
                label = "Instagram",
                iconRes = R.drawable.ic_social_instagram,
                activeColor = SocialInstagramColor,
                testTag = "contact_instagram",
                onClick = onInstagramClick
            )
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
            .padding(top = 40.dp)
            .testTag("contact_social_buttons_wrapper"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        buttons.forEach { spec ->
            SocialContactTooltipButton(
                spec = spec,
                fontFamily = poppinsFamily
            )
        }
    }
}

@Composable
private fun SocialContactTooltipButton(
    spec: SocialContactButtonSpec,
    fontFamily: FontFamily
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    var tapActive by remember { mutableStateOf(false) }

    LaunchedEffect(tapActive) {
        if (tapActive) {
            delay(700L)
            tapActive = false
        }
    }

    val isActive = isHovered || isPressed || isFocused || tapActive

    val iconBgColor by animateColorAsState(
        targetValue = if (isActive) spec.activeColor else SocialRestBackground,
        animationSpec = tween(durationMillis = 200, easing = SocialBounceEasing),
        label = "social_bg_${spec.label}"
    )
    val iconTintColor by animateColorAsState(
        targetValue = if (isActive) SocialActiveForeground else SocialRestIconColor,
        animationSpec = tween(durationMillis = 200, easing = SocialBounceEasing),
        label = "social_icon_tint_${spec.label}"
    )
    val tooltipBgColor by animateColorAsState(
        targetValue = if (isActive) spec.activeColor else SocialRestBackground,
        animationSpec = tween(durationMillis = 300, easing = SocialBounceEasing),
        label = "social_tooltip_bg_${spec.label}"
    )
    val tooltipOffsetY by animateDpAsState(
        targetValue = if (isActive) (-45).dp else 0.dp,
        animationSpec = tween(durationMillis = 300, easing = SocialBounceEasing),
        label = "social_tooltip_offset_${spec.label}"
    )
    val tooltipAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = SocialBounceEasing),
        label = "social_tooltip_alpha_${spec.label}"
    )

    // 10.dp outer spacing matches CSS margin: 10px around the 50.dp circle
    Box(
        modifier = Modifier
            .padding(10.dp)
            .size(50.dp)
            .zIndex(if (isActive) 1f else 0f),
        contentAlignment = Alignment.Center
    ) {
        // Floating tooltip matching CSS .tooltip + .tooltip::before diamond caret
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .wrapContentSize(unbounded = true)
                .offset(y = tooltipOffsetY)
                .graphicsLayer { alpha = tooltipAlpha.coerceIn(0f, 1f) }
                .zIndex(2f),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 3.dp)
                    .size(8.dp)
                    .graphicsLayer { rotationZ = 45f }
                    .background(tooltipBgColor)
            )
            Box(
                modifier = Modifier
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(5.dp),
                        ambientColor = SocialShadowColor,
                        spotColor = SocialShadowColor
                    )
                    .background(tooltipBgColor, RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = spec.label,
                    color = SocialActiveForeground,
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Circular 50.dp icon button (satisfies >= 48.dp touch target)
        Box(
            modifier = Modifier
                .size(50.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = SocialShadowColor,
                    spotColor = SocialShadowColor
                )
                .background(iconBgColor, CircleShape)
                .clip(CircleShape)
                .hoverable(interactionSource = interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = SocialActiveForeground),
                    onClick = {
                        tapActive = true
                        spec.onClick()
                    }
                )
                .semantics {
                    contentDescription = spec.label
                    role = Role.Button
                }
                .testTag(spec.testTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = spec.iconRes),
                contentDescription = null,
                tint = iconTintColor,
                modifier = if (spec.isNarrowIcon) {
                    Modifier.size(width = 14.dp, height = 22.dp)
                } else {
                    Modifier.size(22.dp)
                }
            )
        }
    }
}
