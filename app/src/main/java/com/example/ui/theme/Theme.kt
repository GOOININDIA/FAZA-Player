package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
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
        onPrimary = Color(0xFF14060E),
        primaryContainer = container,
        onPrimaryContainer = Color(0xFFFFEEF4),
        secondary = accent.seedColor,
        onSecondary = Color.White,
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
        onPrimary = Color.White,
        primaryContainer = container,
        onPrimaryContainer = Color(0xFF220515),
        secondary = accent.seedColor.copy(alpha = 0.85f),
        onSecondary = Color.White,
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

@Composable
fun FazaPlayerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.FAZA_CRIMSON,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) buildDarkColorScheme(accentPreset) else buildLightColorScheme(accentPreset)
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
