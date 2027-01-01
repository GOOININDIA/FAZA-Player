package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentColorSource
import com.example.data.model.AccentPreset
import com.example.data.model.ChannelLogoStyle
import com.example.data.model.PlayerUiSettings
import com.example.data.model.ThemeMode
import com.example.ui.components.ChannelLogoGraphic
import com.example.ui.components.ChannelLogoStyleSelector
import com.example.ui.theme.FazaPlayerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ChannelLogoEmblemTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun playerUiSettings_defaultsToDefaultLogoMakingCloudEmblemOptional() {
        val defaults = PlayerUiSettings()
        assertEquals(ChannelLogoStyle.DEFAULT_LOGO, defaults.channelLogoStyle)
    }

    @Test
    fun channelLogoStyleSelector_meetsTouchTargetsAndSelectsCloudEmblem() {
        var selected = ChannelLogoStyle.DEFAULT_LOGO
        var pngPickerInvoked = false

        composeRule.setContent {
            FazaPlayerTheme(
                themeMode = ThemeMode.LIGHT,
                accentPreset = AccentPreset.ELECTRIC_INDIGO,
                accentColorSource = AccentColorSource.PRESET
            ) {
                ChannelLogoStyleSelector(
                    selectedStyle = selected,
                    customIconFile = null,
                    enabled = true,
                    onSelectDefault = { selected = ChannelLogoStyle.DEFAULT_LOGO },
                    onSelectCloudEmblem = { selected = ChannelLogoStyle.IRIDESCENT_CLOUD },
                    onSelectCustomPng = { pngPickerInvoked = true }
                )
            }
        }

        listOf(
            "channel_logo_style_default_logo",
            "channel_logo_style_iridescent_cloud",
            "channel_logo_style_custom_png"
        ).forEach { tag ->
            val bounds = composeRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertTrue("Touch height for $tag must be >= 48dp", (bounds.bottom - bounds.top) >= 48.dp)
        }

        composeRule.onNodeWithTag("channel_logo_style_iridescent_cloud").performClick()
        assertEquals(ChannelLogoStyle.IRIDESCENT_CLOUD, selected)

        composeRule.onNodeWithTag("channel_logo_style_custom_png").performClick()
        assertTrue(pngPickerInvoked)
    }

    @Test
    fun channelLogoGraphic_rendersAnimatedCloudEmblemWhenSelected() {
        composeRule.setContent {
            FazaPlayerTheme(
                themeMode = ThemeMode.DARK,
                accentPreset = AccentPreset.FAZA_CRIMSON,
                accentColorSource = AccentColorSource.PRESET
            ) {
                ChannelLogoGraphic(
                    logoStyle = ChannelLogoStyle.IRIDESCENT_CLOUD,
                    customIconFile = null,
                    iconSize = 36.dp,
                    contentDescription = "Channel Icon",
                    trimDefaultLogoMargin = true
                )
            }
        }

        composeRule.onNodeWithTag("faza_ai_cloud_emblem").assertIsDisplayed()
    }

    @Test
    fun channelLogoGraphic_doesNotRenderCloudEmblemForDefaultLogo() {
        composeRule.setContent {
            FazaPlayerTheme(
                themeMode = ThemeMode.DARK,
                accentPreset = AccentPreset.FAZA_CRIMSON,
                accentColorSource = AccentColorSource.PRESET
            ) {
                ChannelLogoGraphic(
                    logoStyle = ChannelLogoStyle.DEFAULT_LOGO,
                    customIconFile = null,
                    iconSize = 36.dp,
                    contentDescription = "Channel Icon",
                    trimDefaultLogoMargin = true
                )
            }
        }

        composeRule.onNodeWithTag("faza_ai_cloud_emblem").assertDoesNotExist()
    }
}
