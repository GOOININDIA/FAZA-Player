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
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private fun buildDarkColorScheme(accent: AccentPreset): ColorScheme {
    val primary = accent.darkPrimary
    val container = accent.darkContainer
    return darkColorScheme(
        primary = primary,
        onPrimary = contrastOnColor(primary),
        primaryContainer = container,
        onPrimaryContainer = Color(0xFFFFEEF4),
        secondary = accent.seedColor,
        onSecondary = contrastOnColor(accent.seedColor),
        secondaryContainer = DarkSurfaceHigh,
        onSecondaryContainer = DarkOnSurface,
        tertiary = Color(0xFFF59E0B),
        onTertiary = Color(0xFF1F1200),
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = DarkBackground,
        surfaceContainerLow = DarkSurface,
        surfaceContainer = DarkSurfaceVariant,
        surfaceContainerHigh = DarkSurfaceHigh,
        surfaceContainerHighest = Color(0xFF2F2F42),
        outline = DarkOutline,
        outlineVariant = Color(0xFF242434),
        error = Color(0xFFFF6B6B),
        onError = Color(0xFF290005)
    )
}

private fun buildLightColorScheme(accent: AccentPreset): ColorScheme {
    val primary = accent.seedColor
    val container = accent.lightContainer
    return lightColorScheme(
        primary = primary,
        onPrimary = contrastOnColor(primary),
        primaryContainer = container,
        onPrimaryContainer = Color(0xFF220515),
        secondary = accent.seedColor.copy(alpha = 0.85f),
        onSecondary = contrastOnColor(accent.seedColor),
        secondaryContainer = LightSurfaceHigh,
        onSecondaryContainer = LightOnSurface,
        tertiary = Color(0xFFD97706),
        onTertiary = Color.White,
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightSurface,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = LightBackground,
        surfaceContainer = LightSurfaceVariant,
        surfaceContainerHigh = LightSurfaceHigh,
        surfaceContainerHighest = Color(0xFFE0D7E8),
        outline = LightOutline,
        outlineVariant = Color(0xFFE7DFEE),
        error = Color(0xFFDC2626),
        onError = Color.White
    )
}

private fun buildCustomDarkColorScheme(seedArgb: Long): ColorScheme {
    val seedColor = Color(seedArgb.toInt() or 0xFF000000.toInt())
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seedColor.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    val value = hsv[2]

    // Ensure high contrast bright primary on dark surfaces
    val darkPrimary = hsvToComposeColor(
        h = hue,
        s = (sat * 0.78f).coerceIn(0.28f, 0.88f),
        v = value.coerceIn(0.84f, 0.99f)
    )
    val darkContainer = hsvToComposeColor(
        h = hue,
        s = (sat * 0.85f).coerceIn(0.32f, 0.85f),
        v = 0.34f
    )
    val onDarkContainer = hsvToComposeColor(
        h = hue,
        s = (sat * 0.25f).coerceIn(0.06f, 0.28f),
        v = 0.98f
    )
    val secondary = hsvToComposeColor(
        h = (hue + 14f) % 360f,
        s = (sat * 0.82f).coerceIn(0.28f, 0.90f),
        v = value.coerceIn(0.72f, 0.95f)
    )
    val tertiary = hsvToComposeColor(
        h = (hue + 52f) % 360f,
        s = 0.72f,
        v = 0.94f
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
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = DarkBackground,
        surfaceContainerLow = DarkSurface,
        surfaceContainer = DarkSurfaceVariant,
        surfaceContainerHigh = DarkSurfaceHigh,
        surfaceContainerHighest = Color(0xFF2F2F42),
        outline = DarkOutline,
        outlineVariant = Color(0xFF242434),
        error = Color(0xFFFF6B6B),
        onError = Color(0xFF290005)
    )
}

private fun buildCustomLightColorScheme(seedArgb: Long): ColorScheme {
    val seedColor = Color(seedArgb.toInt() or 0xFF000000.toInt())
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seedColor.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    val value = hsv[2]

    // Ensure crisp legible primary on light surfaces
    val lightPrimary = hsvToComposeColor(
        h = hue,
        s = sat.coerceIn(0.45f, 0.96f),
        v = value.coerceIn(0.42f, 0.80f)
    )
    val lightContainer = hsvToComposeColor(
        h = hue,
        s = (sat * 0.24f).coerceIn(0.08f, 0.28f),
        v = 0.97f
    )
    val onLightContainer = hsvToComposeColor(
        h = hue,
        s = (sat * 0.92f).coerceIn(0.45f, 0.95f),
        v = 0.26f
    )
    val secondary = hsvToComposeColor(
        h = (hue + 14f) % 360f,
        s = (sat * 0.85f).coerceIn(0.35f, 0.88f),
        v = value.coerceIn(0.40f, 0.76f)
    )
    val tertiary = hsvToComposeColor(
        h = (hue + 52f) % 360f,
        s = 0.78f,
        v = 0.72f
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
        surface = LightSurface,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = LightBackground,
        surfaceContainer = LightSurfaceVariant,
        surfaceContainerHigh = LightSurfaceHigh,
        surfaceContainerHighest = Color(0xFFE0D7E8),
        outline = LightOutline,
        outlineVariant = Color(0xFFE7DFEE),
        error = Color(0xFFDC2626),
        onError = Color.White
    )
}

private fun hsvToComposeColor(h: Float, s: Float, v: Float): Color {
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)))
}

private fun contrastOnColor(background: Color): Color {
    return if (background.luminance() > 0.48f) Color(0xFF140A12) else Color.White
}

@Composable
fun FazaPlayerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.FAZA_CRIMSON,
    accentColorSource: AccentColorSource = AccentColorSource.PRESET,
    customAccentArgb: Long = 0xFFE11D48L,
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
