package com.example.ui.doc

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Unified flagship design tokens for FAZA Doc.
 * Adapts cleanly to both Dark Mode and Light Mode via MaterialTheme.colorScheme luminance,
 * while keeping optical darkroom tokens for the Camera Scanner, Cropper, and Page Editor.
 */
@Immutable
data class FazaDocPalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfacePill: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentContainer: Color,
    val onAccent: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val amber: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val danger: Color,
    val dangerContainer: Color
)

object FazaDocStudioColors {
    val Background = Color(0xFF0A0D13)
    val DockSurface = Color(0xFF131822)
    val PillSurface = Color(0xFF1C2331)
    val PillActive = Color(0xFF2B3A57)
    val FrostedOverlay = Color(0xBC10151F)
    val Border = Color(0x1CFFFFFF)
    val BorderStrong = Color(0x2EFFFFFF)
    val Cobalt = Color(0xFF2563EB)
    val CobaltBright = Color(0xFF3B82F6)
    val CobaltGlow = Color(0xFF60A5FA)
    val Emerald = Color(0xFF22C55E)
    val Amber = Color(0xFFFBBF24)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF94A3B8)
}

@Composable
fun rememberFazaDocPalette(): FazaDocPalette {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    return remember(isDark) {
        if (isDark) {
            FazaDocPalette(
                isDark = true,
                canvas = Color(0xFF0B0E14),
                surface = Color(0xFF131822),
                surfaceElevated = Color(0xFF1A2130),
                surfacePill = Color(0xFF1F2738),
                hairline = Color(0x14FFFFFF),
                hairlineStrong = Color(0x26FFFFFF),
                accent = Color(0xFF2563EB),
                accentSoft = Color(0xFF60A5FA),
                accentContainer = Color(0xFF192B4D),
                onAccent = Color.White,
                emerald = Color(0xFF22C55E),
                emeraldContainer = Color(0xFF123020),
                amber = Color(0xFFFBBF24),
                textPrimary = Color(0xFFF8FAFC),
                textSecondary = Color(0xFF94A3B8),
                textMuted = Color(0xFF64748B),
                danger = Color(0xFFF87171),
                dangerContainer = Color(0xFF3B1519)
            )
        } else {
            FazaDocPalette(
                isDark = false,
                canvas = Color(0xFFF4F6FA),
                surface = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFEEF2F8),
                surfacePill = Color(0xFFE5ECF6),
                hairline = Color(0x120F172A),
                hairlineStrong = Color(0x220F172A),
                accent = Color(0xFF2563EB),
                accentSoft = Color(0xFF1D4ED8),
                accentContainer = Color(0xFFDBEAFE),
                onAccent = Color.White,
                emerald = Color(0xFF16A34A),
                emeraldContainer = Color(0xFFDCFCE7),
                amber = Color(0xFFD97706),
                textPrimary = Color(0xFF0F172A),
                textSecondary = Color(0xFF475569),
                textMuted = Color(0xFF64748B),
                danger = Color(0xFFDC2626),
                dangerContainer = Color(0xFFFEE2E2)
            )
        }
    }
}
