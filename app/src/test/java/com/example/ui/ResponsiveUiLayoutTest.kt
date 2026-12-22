package com.example.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.calendar.CalendarFilterType
import com.example.data.model.BreakSettings
import com.example.data.model.MainTab
import com.example.data.model.PlayerUiSettings
import com.example.data.model.ThemeMode
import androidx.compose.foundation.layout.width
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.ui.components.AdaptiveMetrics
import com.example.ui.components.AutoFitText
import com.example.ui.components.BottomBarSize
import com.example.ui.components.FazaLoadingScanScreen
import com.example.ui.components.solveAutoFitFontSize
import com.example.ui.components.FazaScanContext
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.WindowHeightTier
import com.example.ui.components.WindowWidthTier
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.doc.FazaDocDetailAddBar
import com.example.ui.doc.rememberFazaDocPalette
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayerUiSettingsScreen
import com.example.ui.screens.WorkScreen
import com.example.ui.theme.FazaPlayerTheme
import com.example.ui.vault.PrivateVaultLockScreen
import com.example.vault.VaultLockState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1000dp-h1200dp")
class ResponsiveUiLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    private data class DeviceViewportCase(
        val name: String,
        val width: Dp,
        val height: Dp,
        val densityScale: Float,
        val fontScale: Float
    )

    private val verificationCases = listOf(
        DeviceViewportCase("narrow_phone_200pct", 320.dp, 533.dp, densityScale = 2.0f, fontScale = 2.0f),
        DeviceViewportCase("compact_16_9_150pct", 360.dp, 640.dp, densityScale = 2.0f, fontScale = 1.5f),
        DeviceViewportCase("tall_20_9_130pct", 412.dp, 915.dp, densityScale = 2.625f, fontScale = 1.3f),
        DeviceViewportCase("landscape_16_9_115pct", 640.dp, 360.dp, densityScale = 2.0f, fontScale = 1.15f),
        DeviceViewportCase("foldable_tablet_100pct", 840.dp, 1000.dp, densityScale = 2.0f, fontScale = 1.0f)
    )

    @Test
    fun adaptiveMetricsBreakpoints_matchScreenSizesAndFontScales() {
        var narrowMetrics: AdaptiveMetrics? = null
        var landscapeMetrics: AdaptiveMetrics? = null
        var tabletMetrics: AdaptiveMetrics? = null
        var narrowLargeFontMetrics: AdaptiveMetrics? = null

        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 1.0f)) {
                narrowMetrics = rememberAdaptiveMetrics(maxWidth = 320.dp, maxHeight = 533.dp)
                landscapeMetrics = rememberAdaptiveMetrics(maxWidth = 640.dp, maxHeight = 360.dp)
                tabletMetrics = rememberAdaptiveMetrics(maxWidth = 840.dp, maxHeight = 1000.dp)
            }
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 1.5f)) {
                narrowLargeFontMetrics = rememberAdaptiveMetrics(maxWidth = 320.dp, maxHeight = 533.dp)
            }
        }
        composeRule.waitForIdle()

        val narrow = requireNotNull(narrowMetrics)
        assertTrue(narrow.isNarrowPhone)
        assertFalse(narrow.isCompactHeight)
        assertEquals(WindowWidthTier.COMPACT, narrow.widthTier)
        assertEquals(12.dp, narrow.horizontalPadding)
        assertEquals(2, narrow.adaptiveGridColumns(minCellWidth = 152.dp))
        assertFalse(narrow.shouldStackDenseControls)

        val landscape = requireNotNull(landscapeMetrics)
        assertTrue(landscape.isCompactHeight)
        assertTrue(landscape.isTabletOrFoldable)
        assertEquals(WindowWidthTier.MEDIUM, landscape.widthTier)
        assertEquals(WindowHeightTier.COMPACT, landscape.heightTier)
        assertEquals(3, landscape.adaptiveGridColumns(minCellWidth = 152.dp))

        val tablet = requireNotNull(tabletMetrics)
        assertTrue(tablet.isExpandedWidth)
        assertEquals(WindowWidthTier.EXPANDED, tablet.widthTier)
        assertEquals(28.dp, tablet.horizontalPadding)
        assertEquals(780.dp, tablet.contentMaxWidth)
        assertEquals(4, tablet.adaptiveGridColumns(minCellWidth = 152.dp))

        val narrowLarge = requireNotNull(narrowLargeFontMetrics)
        assertTrue(narrowLarge.isLargeFont)
        assertTrue(narrowLarge.shouldStackDenseControls)
    }

    @Test
    fun bottomNavBar_staysWithinBoundsAndMeetsTouchTargetsAcrossDevices() {
        var activeDevice by mutableStateOf(verificationCases.first())

        composeRule.setContent {
            val device = activeDevice
            key(device.name) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = device.densityScale,
                        fontScale = device.fontScale
                    )
                ) {
                    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                        Box(modifier = Modifier.size(device.width, device.height)) {
                            FloatingBottomNavBar(
                                selectedTab = MainTab.WORK,
                                onSelectTab = {},
                                modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }

        verificationCases.forEach { device ->
            composeRule.runOnIdle { activeDevice = device }
            composeRule.waitForIdle()

            val navBarBounds = composeRule.onNodeWithTag("floating_bottom_nav_bar")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertTrue(
                "${device.name}: floating bottom nav overflows ${device.width} ($navBarBounds)",
                navBarBounds.left >= 0.dp && navBarBounds.right <= device.width + 1.dp
            )

            listOf("nav_tab_home", "nav_tab_work", "nav_tab_me", "nav_tab_setting").forEach { tag ->
                val tabBounds = composeRule.onNodeWithTag(tag)
                    .assertIsDisplayed()
                    .getUnclippedBoundsInRoot()
                val tabHeight = tabBounds.bottom - tabBounds.top
                assertTrue(
                    "${device.name}: $tag touch target height too small ($tabHeight)",
                    tabHeight >= 48.dp
                )
            }
        }
    }

    @Test
    fun bottomNavBar_smallVariantComputesHalfScreenAndKeepsTouchTargets() {
        val smallTestDevices = listOf(
            DeviceViewportCase("phone_small", 412.dp, 915.dp, densityScale = 1.0f, fontScale = 1.0f),
            DeviceViewportCase("compact_phone_small", 360.dp, 640.dp, densityScale = 1.0f, fontScale = 1.0f),
            DeviceViewportCase("tablet_small", 840.dp, 1000.dp, densityScale = 1.0f, fontScale = 1.0f)
        )
        var activeDevice by mutableStateOf(smallTestDevices.first())
        var selectedTab by mutableStateOf(MainTab.WORK)

        composeRule.setContent {
            val device = activeDevice
            val baseConfig = LocalConfiguration.current
            val overrideConfig = Configuration(baseConfig).apply {
                screenWidthDp = device.width.value.toInt()
                screenHeightDp = device.height.value.toInt()
            }
            key(device.name) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = device.densityScale,
                        fontScale = device.fontScale
                    ),
                    LocalConfiguration provides overrideConfig
                ) {
                    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                        Box(modifier = Modifier.size(device.width, device.height)) {
                            FloatingBottomNavBar(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it },
                                size = BottomBarSize.Small,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }

        smallTestDevices.forEach { device ->
            composeRule.runOnIdle {
                activeDevice = device
                selectedTab = MainTab.WORK
            }
            composeRule.waitForIdle()

            val containerBounds = composeRule.onNodeWithTag("floating_bottom_nav_bar_container")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            val containerWidth = containerBounds.right - containerBounds.left
            val containerHeight = containerBounds.bottom - containerBounds.top
            val expectedHalfWidth = device.width * 0.5f
            val expectedHalfHeight = device.height * 0.5f

            assertTrue(
                "${device.name}: expected Small container width ~$expectedHalfWidth, got $containerWidth",
                kotlin.math.abs((containerWidth - expectedHalfWidth).value) <= 1.dp.value
            )
            assertTrue(
                "${device.name}: expected Small container height ~$expectedHalfHeight, got $containerHeight",
                kotlin.math.abs((containerHeight - expectedHalfHeight).value) <= 1.dp.value
            )

            val capsuleBounds = composeRule.onNodeWithTag("floating_bottom_nav_bar")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            val capsuleWidth = capsuleBounds.right - capsuleBounds.left
            assertTrue(
                "${device.name}: capsule width $capsuleWidth exceeded 380.dp cap",
                capsuleWidth <= 380.dp + 1.dp
            )
            assertTrue(
                "${device.name}: capsule overflows half-screen container ($capsuleBounds vs $containerBounds)",
                capsuleBounds.left >= containerBounds.left - 1.dp &&
                    capsuleBounds.right <= containerBounds.right + 1.dp
            )
            val leftGap = capsuleBounds.left - 0.dp
            val rightGap = device.width - capsuleBounds.right
            assertTrue(
                "${device.name}: capsule is not horizontally centered (left=$leftGap, right=$rightGap)",
                kotlin.math.abs((leftGap - rightGap).value) <= 2.dp.value
            )

            listOf("nav_tab_home", "nav_tab_work", "nav_tab_me", "nav_tab_setting").forEach { tag ->
                val tabBounds = composeRule.onNodeWithTag(tag)
                    .assertIsDisplayed()
                    .getUnclippedBoundsInRoot()
                val tabWidth = tabBounds.right - tabBounds.left
                val tabHeight = tabBounds.bottom - tabBounds.top
                assertTrue(
                    "${device.name}: $tag touch target width too small ($tabWidth)",
                    tabWidth >= 48.dp
                )
                assertTrue(
                    "${device.name}: $tag touch target height too small ($tabHeight)",
                    tabHeight >= 48.dp
                )
            }
        }

        // Verify clicking another tab updates selection cleanly in Small mode
        composeRule.onNodeWithTag("nav_tab_setting").performClick()
        composeRule.waitForIdle()
        assertEquals(MainTab.SETTING, selectedTab)
    }

    @Test
    fun workScreen_rendersWithinBoundsAndMeetsTouchTargetsAcrossDevices() {
        val compactAndWideCases = listOf(
            verificationCases[0], // 320x533 @ 200%
            verificationCases[3], // 640x360 landscape @ 115%
            verificationCases[4]  // 840x1000 tablet @ 100%
        )
        var activeDevice by mutableStateOf(compactAndWideCases.first())

        composeRule.setContent {
            val device = activeDevice
            key(device.name) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = device.densityScale,
                        fontScale = device.fontScale
                    )
                ) {
                    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                        Box(modifier = Modifier.size(device.width, device.height)) {
                            WorkScreen(
                                docCount = 3,
                                photoCount = 12,
                                statusCount = 4,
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
        }

        compactAndWideCases.forEach { device ->
            composeRule.runOnIdle { activeDevice = device }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("work_card_music").assertDoesNotExist()
            listOf(
                "work_card_faza_doc",
                "work_card_resize_photo",
                "work_card_faza_editz",
                "work_card_faza_qr",
                "work_card_faza_browser"
            ).forEach { cardTag ->
                val node = composeRule.onNodeWithTag(cardTag)
                node.performScrollTo()
                val cardBounds = node
                    .assertIsDisplayed()
                    .getUnclippedBoundsInRoot()
                assertTrue(
                    "${device.name}: $cardTag exceeds width ($cardBounds)",
                    cardBounds.left >= 0.dp && cardBounds.right <= device.width + 1.dp
                )
                assertTrue(
                    "${device.name}: $cardTag height < 48dp ($cardBounds)",
                    (cardBounds.bottom - cardBounds.top) >= 48.dp
                )
            }
        }
    }

    @Test
    fun homeScreen_headerControlsStayWithinBoundsAndMeetTouchTargetsAcrossDevices() {
        val compactAndWideCases = listOf(
            verificationCases[0], // 320x533 @ 200%
            verificationCases[3], // 640x360 landscape @ 115%
            verificationCases[4]  // 840x1000 tablet @ 100%
        )
        var activeDevice by mutableStateOf(compactAndWideCases.first())

        composeRule.setContent {
            val device = activeDevice
            key(device.name) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = device.densityScale,
                        fontScale = device.fontScale
                    )
                ) {
                    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                        Box(modifier = Modifier.size(device.width, device.height)) {
                            HomeScreen(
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
            }
        }

        compactAndWideCases.forEach { device ->
            composeRule.runOnIdle { activeDevice = device }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("home_music_button").assertDoesNotExist()
            val pickBounds = composeRule.onNodeWithTag("home_pick_video_button")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertTrue(
                "${device.name}: home_pick_video_button exceeds bounds ($pickBounds)",
                pickBounds.left >= 0.dp && pickBounds.right <= device.width + 1.dp
            )
            val addFolderBounds = composeRule.onNodeWithTag("home_add_folder_button")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertTrue(
                "${device.name}: home_add_folder_button exceeds bounds ($addFolderBounds)",
                addFolderBounds.left >= 0.dp && addFolderBounds.right <= device.width + 1.dp
            )
            assertTrue(
                "${device.name}: home_add_folder_button touch target < 48dp ($addFolderBounds)",
                (addFolderBounds.right - addFolderBounds.left) >= 48.dp &&
                    (addFolderBounds.bottom - addFolderBounds.top) >= 48.dp
            )
        }
    }

    @Test
    fun fazaDocActionBar_stacksOnNarrow200PctAndSplitsOnLargePhones() {
        var activeDevice by mutableStateOf(verificationCases[0]) // 320x533 @ 200%

        composeRule.setContent {
            val device = activeDevice
            key(device.name) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = device.densityScale,
                        fontScale = device.fontScale
                    )
                ) {
                    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                        val palette = rememberFazaDocPalette()
                        Box(
                            modifier = Modifier
                                .size(device.width, device.height)
                                .padding(12.dp)
                        ) {
                            FazaDocDetailAddBar(
                                palette = palette,
                                onCameraClick = {},
                                onGalleryClick = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val narrowCam = composeRule.onNodeWithTag("faza_doc_banner_camera")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val narrowGal = composeRule.onNodeWithTag("faza_doc_banner_gallery")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        assertTrue("Narrow camera height >= 48dp", (narrowCam.bottom - narrowCam.top) >= 48.dp)
        assertTrue("Narrow gallery height >= 48dp", (narrowGal.bottom - narrowGal.top) >= 48.dp)
        assertTrue("Gallery stacks below Camera on 320dp@200%", narrowGal.top >= narrowCam.bottom - 1.dp)
        assertTrue("Stacked buttons stay inside 320dp width", narrowCam.right <= 320.dp && narrowGal.right <= 320.dp)

        // Large 20:9 phone at 100% font scale keeps Scan Page and Gallery side-by-side
        composeRule.runOnIdle {
            activeDevice = DeviceViewportCase("tall_20_9_100pct", 412.dp, 915.dp, densityScale = 2.625f, fontScale = 1.0f)
        }
        composeRule.waitForIdle()

        val wideCam = composeRule.onNodeWithTag("faza_doc_banner_camera")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val wideGal = composeRule.onNodeWithTag("faza_doc_banner_gallery")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        assertTrue("Side-by-side buttons align on row", wideGal.left >= wideCam.right - 1.dp)
        assertTrue("Side-by-side buttons fit within 412dp width", wideGal.right <= 412.dp)
    }

    @Test
    fun loadingScanScreen_rendersWithinBoundsAcrossPortraitLandscapeAnd200PctFont() {
        val compactAndWideCases = listOf(
            verificationCases[0], // 320x533 @ 200%
            verificationCases[3], // 640x360 landscape @ 115%
            verificationCases[4]  // 840x1000 tablet @ 100%
        )
        var activeDevice by mutableStateOf(compactAndWideCases.first())

        composeRule.setContent {
            val device = activeDevice
            key(device.name) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = device.densityScale,
                        fontScale = device.fontScale
                    )
                ) {
                    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                        Box(modifier = Modifier.size(device.width, device.height)) {
                            FazaLoadingScanScreen(
                                scanContext = FazaScanContext.VIDEOS,
                                fullScreen = true,
                                isComplete = true
                            )
                        }
                    }
                }
            }
        }

        compactAndWideCases.forEach { device ->
            composeRule.runOnIdle { activeDevice = device }
            composeRule.waitForIdle()

            val scanBounds = composeRule.onNodeWithTag("faza_loading_scan_screen")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertTrue(
                "${device.name}: scan screen exceeds container ($scanBounds)",
                scanBounds.right <= device.width + 1.dp && scanBounds.bottom <= device.height + 1.dp
            )
        }
    }

    @Test
    fun vaultLockScreen_rendersWithinBoundsAndKeepsTouchTargetsAcrossDevices() {
        val compactAndWideCases = listOf(
            verificationCases[0], // 320x533 @ 200%
            verificationCases[3], // 640x360 landscape @ 115%
            verificationCases[4]  // 840x1000 tablet @ 100%
        )
        var activeDevice by mutableStateOf(compactAndWideCases.first())

        composeRule.setContent {
            val device = activeDevice
            key(device.name) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = device.densityScale,
                        fontScale = device.fontScale
                    )
                ) {
                    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                        Box(modifier = Modifier.size(device.width, device.height)) {
                            PrivateVaultLockScreen(
                                lockState = VaultLockState.NEEDS_SETUP,
                                pinErrorMessage = null,
                                lockoutRemainingSeconds = 0,
                                requirePasscodeAfterLockout = false,
                                isAuthBusy = false,
                                biometricReady = false,
                                biometricLabel = "Biometric",
                                onCreatePin = {},
                                onVerifyPin = {},
                                onTriggerBiometric = {},
                                onRecoverWithCode = { _, _, cb -> cb(true, "") },
                                onWipeVault = {},
                                onClearError = {},
                                onBack = {}
                            )
                        }
                    }
                }
            }
        }

        compactAndWideCases.forEach { device ->
            composeRule.runOnIdle { activeDevice = device }
            composeRule.waitForIdle()

            val backBounds = composeRule.onNodeWithTag("vault_lock_back_button")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertTrue(
                "${device.name}: vault back button touch target < 48dp ($backBounds)",
                (backBounds.right - backBounds.left) >= 48.dp &&
                    (backBounds.bottom - backBounds.top) >= 48.dp
            )
            assertTrue(
                "${device.name}: vault back button exceeds width ($backBounds)",
                backBounds.right <= device.width + 1.dp
            )
        }
    }

    @Test
    fun solveAutoFitFontSize_fastPathsShrinksAndFallsBackAccurately() {
        // 1. Fits at target size -> fast path preserves exact target size
        val exact = solveAutoFitFontSize(targetSp = 18f, minSp = 8f, stepSp = 0.25f) { it <= 20f }
        assertTrue(exact.fitsSingleLine)
        assertEquals(18f, exact.fontSizeSp, 0.001f)

        // 2. Overflows at target, fits below 13.5sp -> binary search selects 13.5sp
        val shrunk = solveAutoFitFontSize(targetSp = 18f, minSp = 8f, stepSp = 0.25f) { it <= 13.6f }
        assertTrue(shrunk.fitsSingleLine)
        assertEquals(13.5f, shrunk.fontSizeSp, 0.001f)

        // 3. Cannot fit even at readable floor -> returns minSp with fitsSingleLine=false so UI wraps without truncation
        val wrapped = solveAutoFitFontSize(targetSp = 14f, minSp = 8f, stepSp = 0.25f) { it <= 5f }
        assertFalse(wrapped.fitsSingleLine)
        assertEquals(8f, wrapped.fontSizeSp, 0.001f)
    }

    @Test
    fun autoFitText_rendersFullTextWithinBoundsAcrossAllViewports() {
        val sampleLabel = "FAZA Media & Utilities"
        val longText = "This is a very long descriptive subtitle that stays completely visible without truncation across every device viewport."
        var activeDevice by mutableStateOf(verificationCases.first())
        var showLongFallback by mutableStateOf(false)
        var resolvedSize: TextUnit = TextUnit.Unspecified

        composeRule.setContent {
            val device = activeDevice
            key(device.name, showLongFallback) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = device.densityScale,
                        fontScale = device.fontScale
                    )
                ) {
                    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                        if (!showLongFallback) {
                            Box(modifier = Modifier.width(device.width)) {
                                AutoFitText(
                                    text = sampleLabel,
                                    fontSize = 18.sp,
                                    minVisualSizeDp = 8.dp,
                                    onFitResult = { _, size -> resolvedSize = size }
                                )
                            }
                        } else {
                            Box(modifier = Modifier.width(80.dp)) {
                                AutoFitText(
                                    text = longText,
                                    fontSize = 14.sp,
                                    minVisualSizeDp = 8.dp,
                                    allowWrapFallback = true
                                )
                            }
                        }
                    }
                }
            }
        }

        verificationCases.forEach { device ->
            composeRule.runOnIdle { activeDevice = device }
            composeRule.waitForIdle()
            val bounds = composeRule.onNodeWithText(sampleLabel)
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertTrue(
                "${device.name}: AutoFitText exceeds container width ($bounds)",
                bounds.right <= device.width + 1.dp
            )
            assertTrue(
                "${device.name}: Expected positive resolved fontSize (got $resolvedSize)",
                resolvedSize.isSp && resolvedSize.value > 0f
            )
        }

        // Verify graceful fallback path under constrained width never clips/loses text
        composeRule.runOnIdle {
            activeDevice = verificationCases.first()
            showLongFallback = true
        }
        composeRule.waitForIdle()
        val wrappedBounds = composeRule.onNodeWithText(longText)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Expected wrapped node width to stay within 80dp ($wrappedBounds)",
            wrappedBounds.right <= 81.dp
        )
    }
}
