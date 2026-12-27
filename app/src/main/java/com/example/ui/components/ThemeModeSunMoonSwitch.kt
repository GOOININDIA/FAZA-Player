// From Uiverse.io by andrew-demchenk0 - https://uiverse.io/andrew-demchenk0/honest-stingray-90
// MIT License, Copyright (c) andrew-demchenk0 (A)

package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ThemeMode

private val SunMoonSkyBlueTrack = Color(0xFF73C0FC)
private val SunMoonDarkNavyTrack = Color(0xFF183153)
private val SunMoonThumbColor = Color(0xFFE8E8E8)
private val SunIconGold = Color(0xFFFFD43B)
private val MoonIconBlue = Color(0xFF73C0FC)

private val SunMoonSwitchWidth = 64.dp
private val SunMoonSwitchHeight = 34.dp
private val SunMoonThumbSize = 30.dp
private val SunMoonThumbInset = 2.dp
private val SunMoonThumbSlideDistance = 30.dp
private const val SUN_MOON_TRANSITION_MS = 400
private const val SUN_ROTATION_DURATION_MS = 15_000
private const val MOON_TILT_DURATION_MS = 5_000

/**
 * Cycles through the three theme modes in the requested order:
 * Light -> Dark -> Auto (System Default) -> Light.
 */
fun ThemeMode.nextInCycle(): ThemeMode = when (this) {
    ThemeMode.LIGHT -> ThemeMode.DARK
    ThemeMode.DARK -> ThemeMode.SYSTEM
    ThemeMode.SYSTEM -> ThemeMode.LIGHT
}

fun ThemeMode.shortModeLabel(): String = when (this) {
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
    ThemeMode.SYSTEM -> "Auto"
}

fun ThemeMode.emojiModeLabel(): String = when (this) {
    ThemeMode.LIGHT -> "\u2600\uFE0F Light"
    ThemeMode.DARK -> "\uD83C\uDF19 Dark"
    ThemeMode.SYSTEM -> "\u2699\uFE0F Auto"
}

@Composable
private fun rememberSunMoonReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        scale == 0f
    }
}

/**
 * Animated 64x34 Sun & Moon theme switch adapted from Uiverse.io by andrew-demchenk0
 * (honest-stingray-90). Extended to cycle Light -> Dark -> Auto (System Default) -> Light
 * while preserving the original dimensions, icons, colors, and 0.4s transitions.
 */
@Composable
fun ThemeModeSunMoonSwitch(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    systemIsDark: Boolean = isSystemInDarkTheme()
) {
    val reducedMotion = rememberSunMoonReducedMotion()
    val transitionMs = if (reducedMotion) 0 else SUN_MOON_TRANSITION_MS

    val showDarkVisual = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemIsDark
    }

    val trackColor by animateColorAsState(
        targetValue = if (showDarkVisual) SunMoonDarkNavyTrack else SunMoonSkyBlueTrack,
        animationSpec = tween(durationMillis = transitionMs),
        label = "sun_moon_track_color"
    )
    val thumbOffsetX by animateDpAsState(
        targetValue = if (showDarkVisual) {
            SunMoonThumbInset + SunMoonThumbSlideDistance
        } else {
            SunMoonThumbInset
        },
        animationSpec = tween(durationMillis = transitionMs),
        label = "sun_moon_thumb_offset"
    )

    val sunRotation: Float
    val moonTilt: Float
    if (reducedMotion) {
        sunRotation = 0f
        moonTilt = 0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "sun_moon_icons_transition")
        val animatedSunRotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = SUN_ROTATION_DURATION_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sun_rotation"
        )
        val animatedMoonTilt by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = MOON_TILT_DURATION_MS
                    0f at 0 using LinearEasing
                    -10f at 1250 using LinearEasing
                    10f at 3750 using LinearEasing
                    0f at 5000 using LinearEasing
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "moon_tilt"
        )
        sunRotation = animatedSunRotation
        moonTilt = animatedMoonTilt
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val nextMode = themeMode.nextInCycle()
    val modeStateText = when (themeMode) {
        ThemeMode.LIGHT -> "Light mode"
        ThemeMode.DARK -> "Dark mode"
        ThemeMode.SYSTEM -> "Auto mode, currently ${if (systemIsDark) "Dark" else "Light"} from system"
    }

    // Reserve >= 48.dp touch target height while preserving the exact 64.dp x 34.dp switch visual.
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = SunMoonSwitchWidth, minHeight = 48.dp)
            .clip(RoundedCornerShape(30.dp))
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 34.dp),
                onClick = { onSelectThemeMode(nextMode) }
            )
            .semantics {
                role = Role.Button
                contentDescription = "Theme mode switch. Tap to switch to ${nextMode.shortModeLabel()} mode."
                stateDescription = modeStateText
            }
            .testTag("theme_mode_sun_moon_switch"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = SunMoonSwitchWidth, height = SunMoonSwitchHeight)
                .then(
                    if (isFocused) {
                        Modifier.border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(30.dp)
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(30.dp))
                .background(trackColor)
        ) {
            // Rotating Sun icon (right side, revealed in Light state)
            Icon(
                painter = painterResource(id = R.drawable.ic_theme_sun),
                contentDescription = null,
                tint = SunIconGold,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = 35.dp)
                    .size(24.dp)
                    .graphicsLayer { rotationZ = sunRotation }
            )

            // Tilting Moon icon (left side, revealed in Dark state)
            Icon(
                painter = painterResource(id = R.drawable.ic_theme_moon),
                contentDescription = null,
                tint = MoonIconBlue,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = 6.dp)
                    .size(22.dp)
                    .graphicsLayer { rotationZ = moonTilt }
            )

            // Sliding circular toggle knob
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = thumbOffsetX)
                    .size(SunMoonThumbSize)
                    .clip(CircleShape)
                    .background(SunMoonThumbColor)
            )
        }
    }
}
