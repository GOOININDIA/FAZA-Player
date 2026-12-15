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
    val primary = if (isCrimson) FazaCrimsonLight else accent.darkPrimary
    val onPrimary = if (isCrimson) FazaCrimsonOnDarkPrimary else contrastOnColor(primary)
    val container = if (isCrimson) FazaCrimsonContainerDark else accent.darkContainer
    val onContainer = if (isCrimson) FazaCrimsonOnContainerDark else Color(0xFFF4F4FA)

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = if (isCrimson) Color(0xFFE3BDC6) else Color(0xFFC5C7DC),
        onSecondary = if (isCrimson) Color(0xFF422930) else Color(0xFF1F2233),
        secondaryContainer = if (isCrimson) Color(0xFF5A2536) else DarkSurfaceHigh,
        onSecondaryContainer = if (isCrimson) Color(0xFFFFD9E2) else DarkOnSurface,
        tertiary = Color(0xFF83DBC4),
        onTertiary = Color(0xFF00382C),
        tertiaryContainer = Color(0xFF0F5747),
        onTertiaryContainer = Color(0xFFA7F3DF),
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
        inverseOnSurface = Color(0xFF1B1B24),
        inversePrimary = FazaCrimson,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )
}

private fun buildLightColorScheme(accent: AccentPreset): ColorScheme {
    val isCrimson = accent == AccentPreset.FAZA_CRIMSON
    val primary = if (isCrimson) FazaCrimson else accent.seedColor
    val container = if (isCrimson) FazaCrimsonContainerLight else accent.lightContainer
    val onContainer = if (isCrimson) FazaCrimsonOnContainer else contrastOnColor(container)

    return lightColorScheme(
        primary = primary,
        onPrimary = contrastOnColor(primary),
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = if (isCrimson) Color(0xFF74565E) else Color(0xFF525670),
        onSecondary = Color.White,
        secondaryContainer = if (isCrimson) Color(0xFFFFE5EB) else LightSurfaceHigh,
        onSecondaryContainer = if (isCrimson) Color(0xFF3E1823) else LightOnSurface,
        tertiary = Color(0xFF0D6A57),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD5F5EC),
        onTertiaryContainer = Color(0xFF003B2E),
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
        inverseSurface = Color(0xFF232330),
        inverseOnSurface = Color(0xFFF4F4FA),
        inversePrimary = FazaCrimsonLight,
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
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
}

private fun buildCustomLightColorScheme(seedArgb: Long): ColorScheme {
    val seedColor = Color(seedArgb.toInt() or 0xFF000000.toInt())
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seedColor.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    val value = hsv[2]

    val lightPrimary = hsvToComposeColor(
        h = hue,
        s = sat.coerceIn(0.45f, 0.92f),
        v = value.coerceIn(0.42f, 0.76f)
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
    val secondary = hsvToComposeColor(
        h = (hue + 14f) % 360f,
        s = (sat * 0.78f).coerceIn(0.32f, 0.82f),
        v = value.coerceIn(0.40f, 0.74f)
    )
    val tertiary = hsvToComposeColor(
        h = (hue + 52f) % 360f,
        s = 0.70f,
        v = 0.58f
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
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
}

private fun hsvToComposeColor(h: Float, s: Float, v: Float): Color {
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)))
}

private fun contrastOnColor(background: Color): Color {
    return if (background.luminance() > 0.45f) Color(0xFF151520) else Color.White
}

@Composable
fun FazaPlayerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.FAZA_CRIMSON,
    accentColorSource: AccentColorSource = AccentColorSource.PRESET,
    customAccentArgb: Long = 0xFFB31242L,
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
