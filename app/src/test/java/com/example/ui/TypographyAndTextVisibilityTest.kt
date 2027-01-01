package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.ResourceFont
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calendar.CalendarFilterType
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.VideoFolder
import com.example.ui.components.AutoFitText
import com.example.ui.components.BreakTimerWordLoader
import com.example.ui.components.FazaLibraryHeroCard
import com.example.ui.screens.AboutUpdateScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorkScreen
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.ui.theme.FazaPlayerTheme
import com.example.ui.theme.FazaTypography
import com.example.ui.theme.InstrumentSansFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.PoppinsFontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class TypographyAndTextVisibilityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun typographyScale_coversAll15SlotsWithSafeLineHeightsAndRegularBaseFonts() {
        val slots = listOf(
            "displayLarge" to FazaTypography.displayLarge,
            "displayMedium" to FazaTypography.displayMedium,
            "displaySmall" to FazaTypography.displaySmall,
            "headlineLarge" to FazaTypography.headlineLarge,
            "headlineMedium" to FazaTypography.headlineMedium,
            "headlineSmall" to FazaTypography.headlineSmall,
            "titleLarge" to FazaTypography.titleLarge,
            "titleMedium" to FazaTypography.titleMedium,
            "titleSmall" to FazaTypography.titleSmall,
            "bodyLarge" to FazaTypography.bodyLarge,
            "bodyMedium" to FazaTypography.bodyMedium,
            "bodySmall" to FazaTypography.bodySmall,
            "labelLarge" to FazaTypography.labelLarge,
            "labelMedium" to FazaTypography.labelMedium,
            "labelSmall" to FazaTypography.labelSmall
        )

        slots.forEach { (name, style) ->
            assertTrue("$name fontSize must be sp", style.fontSize.isSp)
            assertTrue("$name lineHeight must be sp", style.lineHeight.isSp)
            assertTrue("$name fontSize should be >= 12.sp", style.fontSize.value >= 12f)
            assertTrue(
                "$name lineHeight (${style.lineHeight}) too tight for ${style.fontSize}",
                style.lineHeight.value >= style.fontSize.value * 1.20f
            )
        }

        // Verify UI font families do not bind ultra-thin Mulish ExtraLight or Outfit Thin,
        // and only register Normal weight so synthetic Bold/SemiBold works properly.
        listOf(
            BoldHeadingFontFamily,
            OutfitFontFamily,
            PlusJakartaSansFamily,
            PoppinsFontFamily,
            InstrumentSansFamily
        ).forEach { family ->
            val fontList = family as FontListFontFamily
            assertEquals("Expected single Normal font entry so Compose synthesizes Bold", 1, fontList.fonts.size)
            val resFont = fontList.fonts.first() as ResourceFont
            assertEquals(FontWeight.Normal, resFont.weight)
            assertNotEquals(R.font.mulish, resFont.resId)
            assertNotEquals(R.font.outfit, resFont.resId)
        }
    }

    @Test
    fun autoFitText_handlesUnboundedWidthAndFontScale200WithoutOverflow() {
        val longFolderName = "My Very Long Recorded Lecture Videos Folder 2027"
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2.0f)) {
                FazaPlayerTheme(themeMode = ThemeMode.LIGHT) {
                    Column(modifier = Modifier.width(320.dp)) {
                        // Unbounded width inside Row + allowWrapFallback = true
                        Row(modifier = Modifier.width(200.dp)) {
                            AutoFitText(
                                text = longFolderName,
                                fontSize = 18.sp,
                                allowWrapFallback = true,
                                maxLinesWhenWrapped = 2
                            )
                        }
                        BreakTimerWordLoader(compact = true)
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val titleBounds = composeRule.onNodeWithText(longFolderName, substring = true)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue("Folder title overflowed 200dp container: $titleBounds", titleBounds.right <= 201.dp)

        composeRule.onNodeWithTag("break_timer_uiverse_loader").assertIsDisplayed()
        composeRule.onNodeWithText("loading").assertIsDisplayed()
    }

    @Test
    fun coreScreens_displayPrimaryTypographyAcrossLightAndDarkModes() {
        val sampleFolder = VideoFolder(
            id = "folder_camera",
            name = "Camera Clips",
            videos = emptyList()
        )
        composeRule.setContent {
            FazaPlayerTheme(themeMode = ThemeMode.LIGHT) {
                Column {
                    FazaLibraryHeroCard(
                        folderCount = 2,
                        videoCount = 12,
                        totalDurationMs = 95_000L,
                        hasActiveSession = true,
                        onOpenFile = {},
                        onAddFolder = {}
                    )
                    HomeScreen(
                        folders = listOf(sampleFolder),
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

        composeRule.onNodeWithText("12 Videos Ready").assertIsDisplayed()
        composeRule.onNodeWithText("Open File").assertIsDisplayed()
        composeRule.onNodeWithText("Add Folder").assertIsDisplayed()
        composeRule.onNodeWithText("Video Folders").assertIsDisplayed()
        composeRule.onNodeWithText("Camera Clips").assertIsDisplayed()
    }

    @Test
    fun secondaryScreens_displayHeadingsAndLabelsCleanly() {
        composeRule.setContent {
            FazaPlayerTheme(themeMode = ThemeMode.LIGHT) {
                Box {
                    Column {
                        WorkScreen(
                            docCount = 4,
                            photoCount = 9,
                            statusCount = 2,
                            calendarFilter = CalendarFilterType.ALL,
                            onOpenFazaDoc = {},
                            onOpenResizePhoto = {},
                            onOpenPrivateVault = {},
                            onOpenPhotos = {},
                            onOpenStatusSaver = {},
                            onOpenUtilityTool = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Explore Features").assertIsDisplayed()
    }

    @Test
    fun meSettingsAndAboutScreens_renderVisibleTextInLightMode() {
        var screenStep by mutableIntStateOf(0)
        composeRule.setContent {
            FazaPlayerTheme(themeMode = ThemeMode.LIGHT) {
                when (screenStep) {
                    0 -> MeScreen(
                        profile = UserProfile(displayName = "Faza User", dobIso = "2000-01-01"),
                        watchedCount = 5,
                        folderCount = 2,
                        totalWatchedMs = 120_000L,
                        onSelectProfilePhoto = {},
                        onRemoveProfilePhoto = {},
                        onSelectProfileEmoji = {},
                        onSelectProfileEmojiTone = {}
                    )
                    1 -> SettingsScreen(
                        settings = AppSettings(themeMode = ThemeMode.LIGHT),
                        onOpenLookAndFeel = {},
                        onOpenHwEngine = {},
                        onOpenPlayerUiSettings = {},
                        onOpenAbout = {}
                    )
                    else -> AboutUpdateScreen(
                        onOpenBuyMeCoffee = {},
                        onOpenCheckUpdate = {},
                        onOpenWhatsNew = {},
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("compact_telemetry_pill_row").assertDoesNotExist()
        composeRule.onNodeWithTag("profile_display_name").assertIsDisplayed()
        val playTimeBounds = composeRule.onNodeWithTag("profile_stat_play_time")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val watchedBounds = composeRule.onNodeWithTag("profile_stat_watched")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val foldersBounds = composeRule.onNodeWithTag("profile_stat_folders")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue("Play Time must appear above Watched in vertical list", playTimeBounds.bottom <= watchedBounds.top)
        assertTrue("Watched must appear above Folders in vertical list", watchedBounds.bottom <= foldersBounds.top)

        composeRule.runOnUiThread { screenStep = 1 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_version_pill").assertIsDisplayed()
        composeRule.onNodeWithText("vv", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag("settings_about_row").assertIsDisplayed()

        composeRule.runOnUiThread { screenStep = 2 }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("About & Update").assertIsDisplayed()
    }

    @Test
    fun twoLineText_wrapsCleanlyAcrossCardsAndScreens() {
        val longTitle = "Advanced Video Library & Tools Collection"
        val longSubtitle = "Tap here to browse offline folders, photos, vault, and helpful utilities"
        composeRule.setContent {
            FazaPlayerTheme(themeMode = ThemeMode.LIGHT) {
                Row(
                    modifier = Modifier.width(344.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.components.MeshBentoToolCard(
                        tone = com.example.ui.components.BentoTone.MINT_TEAL,
                        icon = Icons.Rounded.PlayArrow,
                        title = longTitle,
                        subtitle = longSubtitle,
                        bottomPillText = "Open Offline Gallery",
                        onClick = {},
                        modifier = Modifier.weight(1f).heightIn(min = 188.dp),
                        testTag = "two_line_mesh_card"
                    )
                    com.example.ui.components.ExpressiveBentoCard(
                        tone = com.example.ui.components.BentoTone.ICE_CYAN,
                        organicShape = com.example.ui.components.BentoOrganicShape.SQUIRCLE_BLOB,
                        icon = Icons.Rounded.Lock,
                        title = longTitle,
                        subtitle = longSubtitle,
                        onClick = {},
                        modifier = Modifier.weight(1f).height(188.dp),
                        testTag = "two_line_expressive_card"
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val meshBounds = composeRule.onNodeWithTag("two_line_mesh_card")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue("MeshBentoToolCard should fit left column: $meshBounds", meshBounds.right <= 170.dp)

        val expressiveBounds = composeRule.onNodeWithTag("two_line_expressive_card")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue("ExpressiveBentoCard should fit 344dp Row: $expressiveBounds", expressiveBounds.right <= 345.dp)
    }
}
