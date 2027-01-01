package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.AccentColorSource
import com.example.data.model.AccentPreset
import com.example.data.model.ThemeMode

val FazaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun buildDarkColorScheme(accent: AccentPreset): ColorScheme {
    val isCrimson = accent == AccentPreset.FAZA_CRIMSON
    val isIndigo = accent == AccentPreset.ELECTRIC_INDIGO
    val primary = when {
        isIndigo -> AccentIndigoLight
        isCrimson -> FazaCrimsonLight
        else -> accent.darkPrimary
    }
    val onPrimary = when {
        isIndigo -> AccentIndigoOnDarkPrimary
        isCrimson -> FazaCrimsonOnDarkPrimary
        else -> contrastOnColor(primary)
    }
    val container = when {
        isIndigo -> AccentIndigoContainerDark
        isCrimson -> FazaCrimsonContainerDark
        else -> accent.darkContainer
    }
    val onContainer = when {
        isIndigo -> AccentIndigoOnContainerDark
        isCrimson -> FazaCrimsonOnContainerDark
        else -> Color(0xFFF4F5FC)
    }

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = if (isCrimson) Color(0xFFE3BDC6) else Color(0xFFC0C7E6),
        onSecondary = if (isCrimson) Color(0xFF422930) else Color(0xFF1B203B),
        secondaryContainer = if (isCrimson) Color(0xFF5A2536) else DarkSurfaceHigh,
        onSecondaryContainer = if (isCrimson) Color(0xFFFFD9E2) else DarkOnSurface,
        tertiary = AccentEmeraldLight,
        onTertiary = Color(0xFF042F2E),
        tertiaryContainer = Color(0xFF115E59),
        onTertiaryContainer = Color(0xFFCCFBF1),
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkBackground,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = DarkSurfaceLowest,
        surfaceContainerLow = DarkSurface,
        surfaceContainer = DarkSurfaceVariant,
        surfaceContainerHigh = DarkSurfaceHigh,
        surfaceContainerHighest = DarkSurfaceHighest,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        inverseSurface = DarkOnSurface,
        inverseOnSurface = Color(0xFF131724),
        inversePrimary = AccentIndigo,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )
}

private fun buildLightColorScheme(accent: AccentPreset): ColorScheme {
    val isCrimson = accent == AccentPreset.FAZA_CRIMSON
    val isIndigo = accent == AccentPreset.ELECTRIC_INDIGO
    val primary = when {
        isIndigo -> AccentIndigo
        isCrimson -> FazaCrimson
        else -> accent.seedColor
    }
    val container = when {
        isIndigo -> AccentIndigoContainerLight
        isCrimson -> FazaCrimsonContainerLight
        else -> accent.lightContainer
    }
    val onContainer = when {
        isIndigo -> AccentIndigoOnContainerLight
        isCrimson -> FazaCrimsonOnContainer
        else -> contrastOnColor(container)
    }

    return lightColorScheme(
        primary = primary,
        onPrimary = contrastOnColor(primary),
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = if (isCrimson) Color(0xFF74565E) else Color(0xFF4C5578),
        onSecondary = Color.White,
        secondaryContainer = if (isCrimson) Color(0xFFFFE5EB) else LightSurfaceHigh,
        onSecondaryContainer = if (isCrimson) Color(0xFF3E1823) else LightOnSurface,
        tertiary = AccentEmerald,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFCCFBF1),
        onTertiaryContainer = Color(0xFF042F2E),
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightBackground,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = LightSurface,
        surfaceContainer = LightSurfaceVariant,
        surfaceContainerHigh = LightSurfaceHigh,
        surfaceContainerHighest = LightSurfaceHighest,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
        inverseSurface = Color(0xFF1E2336),
        inverseOnSurface = Color(0xFFF2F4FA),
        inversePrimary = AccentIndigoLight,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002)
    )
}

private fun buildCustomDarkColorScheme(seedArgb: Long): ColorScheme {
    val seedColor = Color(seedArgb.toInt() or 0xFF000000.toInt())
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seedColor.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    val value = hsv[2]

    val darkPrimary = hsvToComposeColor(
        h = hue,
        s = (sat * 0.68f).coerceIn(0.28f, 0.82f),
        v = value.coerceIn(0.86f, 0.98f)
    )
    val darkContainer = hsvToComposeColor(
        h = hue,
        s = (sat * 0.78f).coerceIn(0.35f, 0.85f),
        v = 0.44f
    )
    val onDarkContainer = hsvToComposeColor(
        h = hue,
        s = (sat * 0.18f).coerceIn(0.05f, 0.22f),
        v = 0.98f
    )
    val secondary = hsvToComposeColor(
        h = (hue + 14f) % 360f,
        s = (sat * 0.65f).coerceIn(0.25f, 0.80f),
        v = value.coerceIn(0.76f, 0.95f)
    )
    val tertiary = hsvToComposeColor(
        h = (hue + 52f) % 360f,
        s = 0.58f,
        v = 0.90f
    )

    return darkColorScheme(
        primary = darkPrimary,
        onPrimary = contrastOnColor(darkPrimary),
        primaryContainer = darkContainer,
        onPrimaryContainer = onDarkContainer,
        secondary = secondary,
        onSecondary = contrastOnColor(secondary),
        secondaryContainer = DarkSurfaceHigh,
        onSecondaryContainer = DarkOnSurface,
        tertiary = tertiary,
        onTertiary = contrastOnColor(tertiary),
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkBackground,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = DarkSurfaceLowest,
        surfaceContainerLow = DarkSurface,
        surfaceContainer = DarkSurfaceVariant,
        surfaceContainerHigh = DarkSurfaceHigh,
        surfaceContainerHighest = DarkSurfaceHighest,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        inverseSurface = DarkOnSurface,
        inverseOnSurface = Color(0xFF131724),
        inversePrimary = AccentIndigo,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )
}

private fun buildCustomLightColorScheme(seedArgb: Long): ColorScheme {
    val seedColor = Color(seedArgb.toInt() or 0xFF000000.toInt())
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seedColor.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    val value = hsv[2]

    val lightPrimary = ensureLightModeInkContrast(
        h = hue,
        s = sat.coerceIn(0.45f, 0.92f),
        initialV = value.coerceIn(0.40f, 0.76f)
    )
    val lightContainer = hsvToComposeColor(
        h = hue,
        s = (sat * 0.22f).coerceIn(0.08f, 0.24f),
        v = 0.97f
    )
    val onLightContainer = hsvToComposeColor(
        h = hue,
        s = (sat * 0.88f).coerceIn(0.45f, 0.92f),
        v = 0.24f
    )
    val secondary = ensureLightModeInkContrast(
        h = (hue + 14f) % 360f,
        s = (sat * 0.78f).coerceIn(0.32f, 0.82f),
        initialV = value.coerceIn(0.38f, 0.74f)
    )
    val tertiary = ensureLightModeInkContrast(
        h = (hue + 52f) % 360f,
        s = 0.72f,
        initialV = 0.58f
    )

    return lightColorScheme(
        primary = lightPrimary,
        onPrimary = contrastOnColor(lightPrimary),
        primaryContainer = lightContainer,
        onPrimaryContainer = onLightContainer,
        secondary = secondary,
        onSecondary = contrastOnColor(secondary),
        secondaryContainer = LightSurfaceHigh,
        onSecondaryContainer = LightOnSurface,
        tertiary = tertiary,
        onTertiary = contrastOnColor(tertiary),
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightBackground,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = LightSurface,
        surfaceContainer = LightSurfaceVariant,
        surfaceContainerHigh = LightSurfaceHigh,
        surfaceContainerHighest = LightSurfaceHighest,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
        inverseSurface = Color(0xFF1E2336),
        inverseOnSurface = Color(0xFFF2F4FA),
        inversePrimary = AccentIndigoLight,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002)
    )
}

/**
 * Ensures any Light Mode accent remains dark enough (luminance <= 0.135f, >= 4.5:1 on #FFFFFF and
 * surfaceContainerHigh) so both white `onPrimary` text and accent-tinted labels/icons are legible.
 */
private fun ensureLightModeInkContrast(h: Float, s: Float, initialV: Float): Color {
    var v = initialV.coerceIn(0.18f, 0.85f)
    var candidate = hsvToComposeColor(h, s, v)
    repeat(20) {
        if (candidate.luminance() <= 0.135f || v <= 0.18f) return candidate
        v = (v * 0.84f).coerceAtLeast(0.18f)
        candidate = hsvToComposeColor(h, (s * 1.04f).coerceAtMost(0.95f), v)
    }
    return candidate
}

private fun hsvToComposeColor(h: Float, s: Float, v: Float): Color {
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)))
}

fun contrastOnColor(background: Color): Color {
    val bgLum = background.luminance()
    val whiteContrast = (1.0f + 0.05f) / (bgLum + 0.05f)
    val darkInk = Color(0xFF151520)
    val darkLum = darkInk.luminance()
    val darkContrast = (maxOf(bgLum, darkLum) + 0.05f) / (minOf(bgLum, darkLum) + 0.05f)
    return if (darkContrast >= whiteContrast) darkInk else Color.White
}

@Composable
fun FazaPlayerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.ELECTRIC_INDIGO,
    accentColorSource: AccentColorSource = AccentColorSource.PRESET,
    customAccentArgb: Long = 0xFF1460D4L,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = when (accentColorSource) {
        AccentColorSource.DYNAMIC_WALLPAPER -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (isDark) buildDarkColorScheme(accentPreset) else buildLightColorScheme(accentPreset)
            }
        }
        AccentColorSource.CUSTOM -> {
            if (isDark) buildCustomDarkColorScheme(customAccentArgb)
            else buildCustomLightColorScheme(customAccentArgb)
        }
        AccentColorSource.PRESET -> {
            if (isDark) buildDarkColorScheme(accentPreset) else buildLightColorScheme(accentPreset)
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findThemeActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FazaTypography,
        shapes = FazaShapes,
        content = content
    )
}

private tailrec fun Context.findThemeActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findThemeActivity()
    else -> null
}
