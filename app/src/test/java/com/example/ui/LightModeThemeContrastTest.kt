package com.example.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.model.AccentColorSource
import com.example.data.model.AccentPreset
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import com.example.ui.components.BreakTimerWordLoader
import com.example.ui.components.DynamicColorThemePicker
import com.example.ui.components.LaunchIntroOverlay
import com.example.ui.screens.AboutUpdateScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LookAndFeelScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FazaPlayerTheme
import com.example.ui.theme.PhotosBorderLight
import com.example.ui.theme.contrastOnColor
import kotlin.math.max
import kotlin.math.min
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class LightModeThemeContrastTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun contrastRatio(a: Color, b: Color): Float {
        val lumA = a.luminance()
        val lumB = b.luminance()
        val lighter = max(lumA, lumB)
        val darker = min(lumA, lumB)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun lightMode_allPresetsMaintainAccessibleContrastAndVisibleBorders() {
        val schemes = mutableMapOf<AccentPreset, ColorScheme>()
        composeRule.setContent {
            AccentPreset.entries.forEach { preset ->
                FazaPlayerTheme(
                    themeMode = ThemeMode.LIGHT,
                    accentPreset = preset,
                    accentColorSource = AccentColorSource.PRESET
                ) {
                    schemes[preset] = MaterialTheme.colorScheme
                }
            }
        }
        composeRule.waitForIdle()

        AccentPreset.entries.forEach { preset ->
            val cs = requireNotNull(schemes[preset]) { "Missing ColorScheme for $preset" }
            assertEquals("Light card lowest surface should be pure white for $preset", Color.White, cs.surfaceContainerLowest)
            assertTrue("Light background should stay bright for $preset", cs.background.luminance() > 0.90f)
            assertTrue(
                "Primary vs onPrimary contrast too low for $preset (${contrastRatio(cs.primary, cs.onPrimary)})",
                contrastRatio(cs.primary, cs.onPrimary) >= 4.5f
            )
            assertTrue(
                "Primary vs white card contrast too low for $preset (${contrastRatio(cs.primary, Color.White)})",
                contrastRatio(cs.primary, Color.White) >= 4.5f
            )
            assertTrue(
                "Primary vs surfaceContainerHigh contrast too low for $preset (${contrastRatio(cs.primary, cs.surfaceContainerHigh)})",
                contrastRatio(cs.primary, cs.surfaceContainerHigh) >= 4.5f
            )
            assertTrue(
                "onPrimaryContainer vs primaryContainer contrast too low for $preset (${contrastRatio(cs.onPrimaryContainer, cs.primaryContainer)})",
                contrastRatio(cs.onPrimaryContainer, cs.primaryContainer) >= 4.5f
            )
            assertTrue(
                "onSurfaceVariant contrast too low for $preset (${contrastRatio(cs.onSurfaceVariant, Color.White)})",
                contrastRatio(cs.onSurfaceVariant, Color.White) >= 4.5f
            )
            assertTrue(
                "outlineVariant too bright to distinguish from white card for $preset (${cs.outlineVariant.luminance()})",
                cs.outlineVariant.luminance() < 0.78f
            )
        }
        assertTrue("PhotosBorderLight should stay visibly distinct from pure white", PhotosBorderLight.luminance() < 0.78f)
    }

    @Test
    fun darkMode_allPresetsPreserveDeepBackgroundAndReadableContrast() {
        val schemes = mutableMapOf<AccentPreset, ColorScheme>()
        composeRule.setContent {
            AccentPreset.entries.forEach { preset ->
                FazaPlayerTheme(
                    themeMode = ThemeMode.DARK,
                    accentPreset = preset,
                    accentColorSource = AccentColorSource.PRESET
                ) {
                    schemes[preset] = MaterialTheme.colorScheme
                }
            }
        }
        composeRule.waitForIdle()

        AccentPreset.entries.forEach { preset ->
            val cs = requireNotNull(schemes[preset]) { "Missing Dark ColorScheme for $preset" }
            assertTrue("Dark background must remain obsidian for $preset", cs.background.luminance() < 0.05f)
            assertTrue(
                "Dark primary vs onPrimary contrast too low for $preset (${contrastRatio(cs.primary, cs.onPrimary)})",
                contrastRatio(cs.primary, cs.onPrimary) >= 4.5f
            )
            assertTrue(
                "Dark primary vs card contrast too low for $preset (${contrastRatio(cs.primary, cs.surfaceContainerLowest)})",
                contrastRatio(cs.primary, cs.surfaceContainerLowest) >= 4.5f
            )
            assertTrue(
                "Dark onPrimaryContainer vs primaryContainer too low for $preset",
                contrastRatio(cs.onPrimaryContainer, cs.primaryContainer) >= 4.5f
            )
        }
    }

    @Test
    fun lightMode_brightCustomAccentsClampForReadableWhiteInkAndWhiteCards() {
        val brightSeeds = listOf(
            "PureYellow" to 0xFFFFFF00L,
            "SkyCyan" to 0xFF38BDF8L,
            "BrightLime" to 0xFF84CC16L,
            "PastelPink" to 0xFFF472B6L
        )
        val schemes = mutableMapOf<String, ColorScheme>()

        composeRule.setContent {
            brightSeeds.forEach { (name, argb) ->
                FazaPlayerTheme(
                    themeMode = ThemeMode.LIGHT,
                    accentColorSource = AccentColorSource.CUSTOM,
                    customAccentArgb = argb
                ) {
                    schemes[name] = MaterialTheme.colorScheme
                }
            }
        }
        composeRule.waitForIdle()

        brightSeeds.forEach { (name, argb) ->
            val cs = requireNotNull(schemes[name]) { "Missing ColorScheme for $name" }
            assertEquals("Custom light onPrimary should be white for $name", Color.White, cs.onPrimary)
            assertTrue(
                "Custom light primary ($name) contrast on white failed: ${contrastRatio(cs.primary, Color.White)}",
                contrastRatio(cs.primary, Color.White) >= 4.5f
            )
            assertTrue(
                "Custom light primary ($name) contrast on surfaceContainerHigh failed: ${contrastRatio(cs.primary, cs.surfaceContainerHigh)}",
                contrastRatio(cs.primary, cs.surfaceContainerHigh) >= 4.5f
            )
            assertTrue(
                "Custom light secondary ($name) contrast on white failed: ${contrastRatio(cs.secondary, Color.White)}",
                contrastRatio(cs.secondary, Color.White) >= 4.5f
            )
            assertTrue(
                "Custom light tertiary ($name) contrast on white failed: ${contrastRatio(cs.tertiary, Color.White)}",
                contrastRatio(cs.tertiary, Color.White) >= 4.5f
            )
            val rawColor = Color(argb.toInt() or 0xFF000000.toInt())
            assertTrue(
                "contrastOnColor failed WCAG AA on raw seed $name",
                contrastRatio(rawColor, contrastOnColor(rawColor)) >= 4.5f
            )
        }
    }

    @Test
    fun lightMode_settingsAndLookAndFeelRenderWithCustomBrightAccent() {
        val lightSettings = AppSettings(
            themeMode = ThemeMode.LIGHT,
            accentColorSource = AccentColorSource.CUSTOM,
            customAccentArgb = 0xFFFFFF00L
        )
        composeRule.setContent {
            FazaPlayerTheme(
                themeMode = lightSettings.themeMode,
                accentPreset = lightSettings.accentPreset,
                accentColorSource = lightSettings.accentColorSource,
                customAccentArgb = lightSettings.customAccentArgb
            ) {
                LookAndFeelScreen(
                    settings = lightSettings,
                    onSetThemeMode = {},
                    onSetAccentPreset = {},
                    onSetDynamicWallpaperAccent = {},
                    onSetCustomAccentColor = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_mode_active_indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_mode_light").assertIsDisplayed()
    }

    @Test
    fun lightAndDarkMode_liveSwitchingUpdatesThemeCleanlyAcrossScreens() {
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var capturedScheme: ColorScheme? = null

        composeRule.setContent {
            val currentSettings = AppSettings(themeMode = mode)
            FazaPlayerTheme(themeMode = mode) {
                capturedScheme = MaterialTheme.colorScheme
                SettingsScreen(
                    settings = currentSettings,
                    onOpenLookAndFeel = {},
                    onOpenHwEngine = {},
                    onOpenPlayerUiSettings = {},
                    onOpenAppSettings = {},
                    onOpenProfileSettings = {},
                    onOpenAbout = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue("Initial mode must be light", requireNotNull(capturedScheme).background.luminance() > 0.90f)
        composeRule.onNodeWithTag("settings_about_row").assertIsDisplayed()

        composeRule.runOnUiThread { mode = ThemeMode.DARK }
        composeRule.waitForIdle()
        assertTrue("Switched mode must be dark", requireNotNull(capturedScheme).background.luminance() < 0.05f)
        composeRule.onNodeWithTag("settings_about_row").assertIsDisplayed()

        composeRule.runOnUiThread { mode = ThemeMode.LIGHT }
        composeRule.waitForIdle()
        assertTrue("Switched back mode must be light", requireNotNull(capturedScheme).background.luminance() > 0.90f)
    }

    @Test
    fun lightMode_homeAboutAndCoreComponentsRenderWithoutCrash() {
        val lightSettings = AppSettings(themeMode = ThemeMode.LIGHT, accentPreset = AccentPreset.SUNSET_CORAL)
        var screenMode by mutableStateOf(0)
        composeRule.setContent {
            FazaPlayerTheme(
                themeMode = lightSettings.themeMode,
                accentPreset = lightSettings.accentPreset
            ) {
                when (screenMode) {
                    0 -> androidx.compose.foundation.layout.Column {
                        BreakTimerWordLoader()
                        DynamicColorThemePicker(
                            accentPreset = lightSettings.accentPreset,
                            accentColorSource = lightSettings.accentColorSource,
                            customAccentArgb = lightSettings.customAccentArgb,
                            onSelectPreset = {},
                            onToggleDynamicWallpaper = {},
                            onSelectCustomAccent = {}
                        )
                    }
                    1 -> AboutUpdateScreen(
                        onOpenBuyMeCoffee = {},
                        onOpenCheckUpdate = {},
                        onOpenWhatsNew = {},
                        onBack = {}
                    )
                    else -> HomeScreen(
                        folders = emptyList(),
                        isScanning = false,
                        hasVideoPermission = true,
                        onRefreshScan = {},
                        onAddSafFolder = {},
                        onRemoveSafFolder = {},
                        onPlayFolderVideo = { _, _ -> },
                        onPickSingleVideo = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("break_timer_uiverse_loader").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_picker_live_preview").assertIsDisplayed()

        composeRule.runOnUiThread { screenMode = 1 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_back_button").assertIsDisplayed()

        composeRule.runOnUiThread { screenMode = 2 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("compact_telemetry_pill_row").assertDoesNotExist()
        composeRule.onNodeWithTag("home_mesh_hero_card").assertIsDisplayed()
    }

    @Test
    fun lightAndDarkMode_launchIntroOverlayRendersAndCompletesCleanly() {
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var finished = false
        composeRule.setContent {
            FazaPlayerTheme(themeMode = mode) {
                LaunchIntroOverlay(onFinished = { finished = true })
            }
        }
        composeRule.onNodeWithTag("launch_intro_overlay").assertIsDisplayed()

        composeRule.runOnUiThread { mode = ThemeMode.DARK }
        composeRule.onNodeWithTag("launch_intro_overlay").assertIsDisplayed()

        composeRule.mainClock.advanceTimeBy(1_500L)
        composeRule.waitForIdle()
        assertTrue("LaunchIntroOverlay must invoke onFinished after boot sequence", finished)
    }
}

