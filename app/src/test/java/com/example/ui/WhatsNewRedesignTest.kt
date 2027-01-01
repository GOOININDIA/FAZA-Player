package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentColorSource
import com.example.data.model.AccentPreset
import com.example.data.model.ThemeMode
import com.example.data.model.UpdateInfo
import com.example.data.repository.UpdateRepository
import com.example.ui.screens.CheckUpdateScreen
import com.example.ui.screens.UpdateAvailablePopupDialog
import com.example.ui.screens.WhatsNewDialog
import com.example.ui.theme.FazaPlayerTheme
import com.example.util.ApkDownloadState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class WhatsNewRedesignTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun whatsNewDialog_rendersAnimatedCloudEmblemAndFullUntruncatedText() {
        var dismissed = false
        val firstHighlight = UpdateRepository.currentVersionHighlights.first()
        val lastHighlight = UpdateRepository.currentVersionHighlights.last()

        composeRule.setContent {
            FazaPlayerTheme(
                themeMode = ThemeMode.LIGHT,
                accentPreset = AccentPreset.ELECTRIC_INDIGO,
                accentColorSource = AccentColorSource.PRESET
            ) {
                WhatsNewDialog(onDismiss = { dismissed = true })
            }
        }

        composeRule.onNodeWithTag("whats_new_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("whats_new_emblem_header").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_cloud_emblem").assertIsDisplayed()
        composeRule.onNodeWithText(firstHighlight.title).assertIsDisplayed()
        composeRule.onNodeWithText(firstHighlight.description).assertIsDisplayed()

        val gotItBounds = composeRule.onNodeWithTag("whats_new_got_it_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue((gotItBounds.bottom - gotItBounds.top) >= 48.dp)

        val closeBounds = composeRule.onNodeWithTag("whats_new_close_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue((closeBounds.bottom - closeBounds.top) >= 48.dp)
        assertTrue((closeBounds.right - closeBounds.left) >= 48.dp)

        // Scroll down inside the LazyColumn to confirm the last highlight renders in full
        composeRule.onNodeWithTag("whats_new_highlights_list")
            .performScrollToNode(hasText(lastHighlight.title))
        composeRule.onNodeWithText(lastHighlight.title).assertIsDisplayed()
        composeRule.onNodeWithText(lastHighlight.description).assertIsDisplayed()

        composeRule.onNodeWithTag("whats_new_got_it_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun checkUpdateScreen_showsWhatsNewCloudEmblemAndFullDescriptionsInDarkMode() {
        val firstHighlight = UpdateRepository.currentVersionHighlights.first()

        composeRule.setContent {
            FazaPlayerTheme(
                themeMode = ThemeMode.DARK,
                accentPreset = AccentPreset.FAZA_CRIMSON,
                accentColorSource = AccentColorSource.PRESET
            ) {
                CheckUpdateScreen(
                    updateInfo = null,
                    isChecking = false,
                    apkDownloadState = ApkDownloadState.Idle,
                    onCheckUpdates = {},
                    onStartDirectDownload = { _, _, _ -> },
                    onCancelDirectDownload = {},
                    onOpenDownloads = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("whats_new_emblem_header")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_cloud_emblem")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(firstHighlight.title)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(firstHighlight.description)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun updateAvailablePopupDialog_rendersIridescentEmblemAndFullReleaseNotesWithoutTruncation() {
        val longNotes = (1..12).joinToString("\n") { idx ->
            "Change #$idx: Full detailed release update description that must never be ellipsized or hidden."
        }
        val sampleUpdate = UpdateInfo(
            currentVersionName = "v1.0.0",
            currentVersionCode = 100,
            latestVersionName = "v2.0.0",
            releaseTitle = "FAZA Player 2.0 Holographic Release",
            releaseDate = "January 1, 2027",
            releaseNotes = longNotes,
            releaseUrl = "https://github.com/GOOININDIA/FAZA-Player/releases/latest",
            apkAssetName = "FAZA-Player-v2.0.0.apk",
            apkDownloadUrl = "https://github.com/GOOININDIA/FAZA-Player/releases/download/v2.0.0/FAZA-Player-v2.0.0.apk",
            apkSizeBytes = 24_500_000L,
            isUpdateAvailable = true,
            statusMessage = "New GitHub release v2.0.0 is available!"
        )
        var downloadClicked = false
        var laterClicked = false

        composeRule.setContent {
            FazaPlayerTheme(
                themeMode = ThemeMode.LIGHT,
                accentPreset = AccentPreset.ELECTRIC_INDIGO,
                accentColorSource = AccentColorSource.PRESET
            ) {
                UpdateAvailablePopupDialog(
                    updateInfo = sampleUpdate,
                    apkDownloadState = ApkDownloadState.Idle,
                    onDownloadNow = { downloadClicked = true },
                    onLater = { laterClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("update_available_popup_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("update_popup_emblem_header").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_cloud_emblem").assertIsDisplayed()
        composeRule.onNodeWithText("FAZA Player 2.0 Holographic Release").assertIsDisplayed()
        composeRule.onNodeWithText(longNotes).assertExists()

        val downloadBounds = composeRule.onNodeWithTag("popup_update_now_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue((downloadBounds.bottom - downloadBounds.top) >= 48.dp)

        val laterBounds = composeRule.onNodeWithTag("popup_update_later_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue((laterBounds.bottom - laterBounds.top) >= 48.dp)

        val closeBounds = composeRule.onNodeWithTag("update_popup_close_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue((closeBounds.bottom - closeBounds.top) >= 48.dp)
        assertTrue((closeBounds.right - closeBounds.left) >= 48.dp)

        composeRule.onNodeWithTag("popup_update_now_button").performClick()
        assertTrue(downloadClicked)
        composeRule.onNodeWithTag("popup_update_later_button").performClick()
        assertTrue(laterClicked)
    }

    @Test
    fun updateAvailablePopupDialog_rendersDownloadingStateInDarkMode() {
        val sampleUpdate = UpdateInfo(
            currentVersionName = "v1.0.0",
            currentVersionCode = 100,
            latestVersionName = "v2.0.0",
            releaseTitle = "Major Release",
            releaseDate = "January 1, 2027",
            releaseNotes = "Full notes remain accessible.",
            releaseUrl = "https://github.com/GOOININDIA/FAZA-Player/releases/latest",
            apkAssetName = "FAZA-Player-v2.0.0.apk",
            apkDownloadUrl = "https://github.com/GOOININDIA/FAZA-Player/releases/download/v2.0.0/FAZA-Player-v2.0.0.apk",
            apkSizeBytes = 24_500_000L,
            isUpdateAvailable = true,
            statusMessage = "Downloading"
        )

        composeRule.setContent {
            FazaPlayerTheme(
                themeMode = ThemeMode.DARK,
                accentPreset = AccentPreset.FAZA_CRIMSON,
                accentColorSource = AccentColorSource.PRESET
            ) {
                UpdateAvailablePopupDialog(
                    updateInfo = sampleUpdate,
                    apkDownloadState = ApkDownloadState.Downloading(
                        downloadId = 101L,
                        fileName = "FAZA-Player-v2.0.0.apk",
                        versionName = "v2.0.0",
                        downloadedBytes = 10_000_000L,
                        totalBytes = 24_500_000L,
                        progressFraction = 0.41f
                    ),
                    onDownloadNow = {},
                    onCancelDownload = {},
                    onLater = {}
                )
            }
        }

        composeRule.onNodeWithTag("update_available_popup_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("faza_ai_cloud_emblem").assertIsDisplayed()
        composeRule.onNodeWithTag("direct_download_progress_card").assertIsDisplayed()
        composeRule.onNodeWithTag("popup_cancel_download_button").assertIsDisplayed()
        composeRule.onNodeWithTag("popup_update_background_button").assertIsDisplayed()
    }
}
