package com.example.browser

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.browser.data.BrowserAdBlockRuleEntity
import com.example.browser.data.BrowserSettingsStore
import com.example.browser.engine.BlockedCategory
import com.example.browser.engine.BrowserAdBlockEngine
import com.example.browser.engine.BrowserDownloadManager
import com.example.browser.model.AdBlockRuleType
import com.example.browser.model.BrowserCustomBlockRule
import com.example.browser.model.BrowserOverlayScreen
import com.example.browser.ui.FazaBrowserScreen
import com.example.browser.viewmodel.BrowserViewModel
import com.example.data.local.FazaDatabase
import com.example.data.model.ThemeMode
import com.example.ui.theme.FazaPlayerTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class FazaBrowserAdBlockTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: FazaDatabase
    private lateinit var settingsStore: BrowserSettingsStore
    private lateinit var viewModel: BrowserViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, FazaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsStore = BrowserSettingsStore(context)
        runBlocking {
            settingsStore.setAdBlockEnabled(false)
            settingsStore.resetAdBlockStats()
            db.browserAdBlockRuleDao().clearAll()
        }
        val downloadManager = BrowserDownloadManager(
            context = context,
            downloadDao = db.browserDownloadDao(),
            settingsStore = settingsStore,
            okHttpClient = OkHttpClient()
        )
        viewModel = BrowserViewModel(
            context = context,
            settingsStore = settingsStore,
            bookmarkDao = db.browserBookmarkDao(),
            historyDao = db.browserHistoryDao(),
            adBlockRuleDao = db.browserAdBlockRuleDao(),
            downloadManager = downloadManager
        )
    }

    @After
    fun tearDown() {
        runBlocking {
            settingsStore.setAdBlockEnabled(false)
            settingsStore.resetAdBlockStats()
            db.browserAdBlockRuleDao().clearAll()
        }
        db.close()
    }

    @Test
    fun adBlockIsOffByDefaultAndAllowsRequestsWhenDisabled() = runBlocking {
        val defaultSettings = settingsStore.settingsFlow.first()
        assertFalse(defaultSettings.adBlockEnabled)

        val snapshot = BrowserAdBlockEngine.compileSnapshot(
            adBlockEnabled = false,
            rules = listOf(
                BrowserCustomBlockRule(
                    id = 1L,
                    type = AdBlockRuleType.BLOCK_WEBSITE,
                    pattern = "ads-example.com",
                    enabled = true
                )
            )
        )
        assertFalse(
            BrowserAdBlockEngine.evaluateSubResourceRequest(
                requestUrl = "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
                pageUrl = "https://news-example.com",
                isMainFrame = false,
                snapshot = snapshot
            ).blocked
        )
        assertFalse(
            BrowserAdBlockEngine.shouldBlockMainFrameNavigation(
                targetUrl = "https://ads-example.com",
                isRedirect = false,
                snapshot = snapshot
            ).blocked
        )
    }

    @Test
    fun engineBlocksAdsTrackersPopupsAndPreservesEssentialHostsAndWhitelist() {
        val snapshot = BrowserAdBlockEngine.compileSnapshot(
            adBlockEnabled = true,
            rules = listOf(
                BrowserCustomBlockRule(
                    id = 1L,
                    type = AdBlockRuleType.BLOCK_WEBSITE,
                    pattern = "bad-site.example",
                    enabled = true
                ),
                BrowserCustomBlockRule(
                    id = 2L,
                    type = AdBlockRuleType.CUSTOM_URL_FILTER,
                    pattern = "*/promo-banner/*",
                    enabled = true
                ),
                BrowserCustomBlockRule(
                    id = 3L,
                    type = AdBlockRuleType.BLOCK_ELEMENT,
                    pattern = ".annoying-overlay",
                    targetDomain = "news.example",
                    enabled = true
                ),
                BrowserCustomBlockRule(
                    id = 4L,
                    type = AdBlockRuleType.WHITELIST_WEBSITE,
                    pattern = "trusted.example",
                    enabled = true
                )
            )
        )

        // Built-in ad network blocked
        val adDecision = BrowserAdBlockEngine.evaluateSubResourceRequest(
            requestUrl = "https://securepubads.g.doubleclick.net/tag/js/gpt.js",
            pageUrl = "https://news.example/article",
            isMainFrame = false,
            snapshot = snapshot
        )
        assertTrue(adDecision.blocked)
        assertEquals(BlockedCategory.AD, adDecision.category)

        // Built-in tracker blocked
        val trackerDecision = BrowserAdBlockEngine.evaluateSubResourceRequest(
            requestUrl = "https://www.google-analytics.com/analytics.js",
            pageUrl = "https://news.example/article",
            isMainFrame = false,
            snapshot = snapshot
        )
        assertTrue(trackerDecision.blocked)
        assertEquals(BlockedCategory.TRACKER, trackerDecision.category)

        // Pop-up / redirect ad blocked
        val popupDecision = BrowserAdBlockEngine.shouldBlockMainFrameNavigation(
            targetUrl = "https://serve.popads.net/pop.php",
            isRedirect = true,
            snapshot = snapshot
        )
        assertTrue(popupDecision.blocked)
        assertEquals(BlockedCategory.POPUP, popupDecision.category)

        // Custom URL filter with wildcard blocked
        val customUrlDecision = BrowserAdBlockEngine.evaluateSubResourceRequest(
            requestUrl = "https://cdn.other.com/assets/promo-banner/hero.png",
            pageUrl = "https://news.example/article",
            isMainFrame = false,
            snapshot = snapshot
        )
        assertTrue(customUrlDecision.blocked)
        assertEquals(BlockedCategory.CUSTOM_RULE, customUrlDecision.category)

        // Custom blocked website blocked at main frame
        val blockedSiteDecision = BrowserAdBlockEngine.shouldBlockMainFrameNavigation(
            targetUrl = "https://sub.bad-site.example/index.html",
            isRedirect = false,
            snapshot = snapshot
        )
        assertTrue(blockedSiteDecision.blocked)
        assertEquals(BlockedCategory.CUSTOM_RULE, blockedSiteDecision.category)

        // Essential login/video hosts & first-party scripts remain untouched
        assertFalse(
            BrowserAdBlockEngine.evaluateSubResourceRequest(
                requestUrl = "https://accounts.google.com/gsi/client",
                pageUrl = "https://news.example/login",
                isMainFrame = false,
                snapshot = snapshot
            ).blocked
        )
        assertFalse(
            BrowserAdBlockEngine.evaluateSubResourceRequest(
                requestUrl = "https://news.example/static/main.js",
                pageUrl = "https://news.example/article",
                isMainFrame = false,
                snapshot = snapshot
            ).blocked
        )

        // Whitelisted website bypasses all sub-resource blocking & element hiding
        assertFalse(
            BrowserAdBlockEngine.evaluateSubResourceRequest(
                requestUrl = "https://securepubads.g.doubleclick.net/tag/js/gpt.js",
                pageUrl = "https://www.trusted.example/page",
                isMainFrame = false,
                snapshot = snapshot
            ).blocked
        )
        assertNull(
            BrowserAdBlockEngine.buildElementHidingCss("https://trusted.example/page", snapshot)
        )

        // Domain-scoped element hiding applies on news.example and safely rejects invalid CSS
        val css = BrowserAdBlockEngine.buildElementHidingCss("https://news.example/article", snapshot)
        assertNotNull(css)
        assertTrue(css!!.contains(".annoying-overlay"))
        assertNull(BrowserAdBlockEngine.sanitizeCssSelector(".ad { color: red; } <script>"))
        assertNotNull(BrowserAdBlockEngine.sanitizeCssSelector("div.banner > [data-promo=\"1\"]"))
    }

    @Test
    fun ruleDaoAndStatsPersistAcrossCrudAndReset() = runBlocking {
        val dao = db.browserAdBlockRuleDao()
        val id = dao.upsert(
            BrowserAdBlockRuleEntity(
                typeName = AdBlockRuleType.BLOCK_WEBSITE.name,
                pattern = "ads.sample.org",
                targetDomain = "",
                enabled = true,
                createdAtMs = 100L
            )
        )
        assertEquals(1, dao.observeAll().first().size)

        dao.setEnabled(id, false)
        assertFalse(dao.observeAll().first().first().enabled)

        dao.upsert(
            BrowserAdBlockRuleEntity(
                id = id,
                typeName = AdBlockRuleType.BLOCK_WEBSITE.name,
                pattern = "updated-ads.sample.org",
                targetDomain = "",
                enabled = true,
                createdAtMs = 200L
            )
        )
        assertEquals("updated-ads.sample.org", dao.observeAll().first().first().pattern)

        dao.deleteById(id)
        assertTrue(dao.observeAll().first().isEmpty())

        settingsStore.recordBlockedEvents(
            adsDelta = 4L,
            trackersDelta = 2L,
            popupsDelta = 1L,
            dataSavedBytesDelta = 128_000L
        )
        val stats = settingsStore.adBlockStatsFlow.first()
        assertEquals(4L, stats.totalAdsBlocked)
        assertEquals(2L, stats.trackersBlocked)
        assertEquals(1L, stats.popupsBlocked)
        assertEquals(128_000L, stats.estimatedDataSavedBytes)

        settingsStore.resetAdBlockStats()
        val cleared = settingsStore.adBlockStatsFlow.first()
        assertEquals(0L, cleared.totalAdsBlocked)
        assertEquals(0L, cleared.trackersBlocked)
        assertEquals(0L, cleared.popupsBlocked)
        assertEquals(0L, cleared.estimatedDataSavedBytes)
    }

    @Test
    fun viewModelSiteWhitelistAndBlockedWebsiteFlowPersist() {
        viewModel.setAdBlockEnabled(true)
        awaitCondition { viewModel.uiState.value.settings.adBlockEnabled }

        assertTrue(
            viewModel.saveCustomBlockRule(
                type = AdBlockRuleType.BLOCK_WEBSITE,
                rawPattern = "https://www.blocked-ads.example/path"
            )
        )
        awaitCondition { viewModel.uiState.value.adBlockRules.any { it.pattern == "blocked-ads.example" } }

        // Invalid selector is rejected cleanly
        assertFalse(
            viewModel.saveCustomBlockRule(
                type = AdBlockRuleType.BLOCK_ELEMENT,
                rawPattern = ".bad { display: block; }"
            )
        )

        // Navigating to blocked domain shows blocked notice & increments stats
        viewModel.openUrlInActiveTab("https://blocked-ads.example/landing")
        awaitCondition { viewModel.uiState.value.activeTab.errorMessage != null }
        assertTrue(viewModel.uiState.value.activeTab.errorMessage!!.contains("blocked-ads.example"))
        assertEquals(1, viewModel.uiState.value.activeTab.blockedAdsOnPage)
        awaitCondition { viewModel.uiState.value.adBlockStats.totalAdsBlocked >= 1L }

        // Visiting a normal page allows per-site whitelist toggle and auto-reapplies on revisit
        viewModel.openUrlInActiveTab("https://trusted-news.example/story")
        awaitCondition { viewModel.uiState.value.activeTab.url == "https://trusted-news.example/story" }
        assertFalse(viewModel.uiState.value.isCurrentSiteWhitelisted)

        viewModel.toggleWhitelistCurrentSite()
        awaitCondition { viewModel.uiState.value.isCurrentSiteWhitelisted }

        // Navigate home and return to trusted-news.example -> saved preference still applies
        viewModel.navigateHome()
        awaitCondition { viewModel.uiState.value.activeTab.isHome }
        viewModel.openUrlInActiveTab("https://trusted-news.example/another")
        awaitCondition { viewModel.uiState.value.isCurrentSiteWhitelisted }

        // Re-enable blocking for this site removes the whitelist rule
        viewModel.toggleWhitelistCurrentSite()
        awaitCondition { !viewModel.uiState.value.isCurrentSiteWhitelisted }
    }

    @Test
    fun composeUi_settingsCustomBlockStatsAndWebsiteControlsWorkEndToEnd() {
        viewModel.recordBlockedResource(
            tabId = viewModel.uiState.value.activeTabId,
            category = BlockedCategory.AD,
            estimatedBytesSaved = 50_000L
        )
        awaitCondition { viewModel.uiState.value.adBlockStats.totalAdsBlocked == 1L }

        composeRule.setContent {
            FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                FazaBrowserScreen(
                    viewModel = viewModel,
                    onBack = {}
                )
            }
        }

        // Open Settings via 3-dot menu and verify Ads Block is OFF by default
        composeRule.onNodeWithTag("browser_menu_button").performClick()
        composeRule.onNodeWithText("Ads Block").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").performClick()

        composeRule.onNodeWithTag("browser_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("browser_settings_list")
            .performScrollToNode(hasTestTag("browser_switch_ad_block"))
        composeRule.onNodeWithTag("browser_switch_ad_block").assertIsDisplayed().assertIsOff()

        // Toggle Ads Block ON
        composeRule.onNodeWithTag("browser_switch_ad_block").performClick()
        awaitCondition { viewModel.uiState.value.settings.adBlockEnabled }
        composeRule.onNodeWithTag("browser_switch_ad_block").assertIsOn()

        // Scroll to Blocking Statistics and Reset
        composeRule.onNodeWithTag("browser_settings_list")
            .performScrollToNode(hasTestTag("browser_ad_block_reset_stats"))
        composeRule.onNodeWithTag("browser_ad_block_reset_stats").assertIsDisplayed().performClick()
        awaitCondition { viewModel.uiState.value.adBlockStats.totalAdsBlocked == 0L }

        // Open Custom Block manager
        composeRule.onNodeWithTag("browser_settings_list")
            .performScrollToNode(hasTestTag("browser_open_custom_block"))
        composeRule.onNodeWithTag("browser_open_custom_block").performClick()
        composeRule.onNodeWithTag("browser_custom_block_screen").assertIsDisplayed()

        // Add a custom Block Website rule
        composeRule.onNodeWithTag("browser_custom_block_add").performClick()
        composeRule.onNodeWithTag("browser_rule_pattern_input").performTextReplacement("promo-ads.example")
        composeRule.onNodeWithTag("browser_rule_save_btn").performClick()
        awaitCondition { viewModel.uiState.value.adBlockRules.size == 1 }
        val createdRule = viewModel.uiState.value.adBlockRules.first()

        composeRule.waitForIdle()
        composeRule.onNodeWithText("promo-ads.example").assertIsDisplayed()

        // Toggle rule disabled and edit pattern
        composeRule.onNodeWithTag("browser_rule_toggle_${createdRule.id}").performClick()
        awaitCondition { !viewModel.uiState.value.adBlockRules.first().enabled }

        composeRule.onNodeWithTag("browser_rule_edit_${createdRule.id}").performClick()
        composeRule.onNodeWithTag("browser_rule_pattern_input").performTextReplacement("edited-ads.example")
        composeRule.onNodeWithTag("browser_rule_save_btn").performClick()
        awaitCondition { viewModel.uiState.value.adBlockRules.first().pattern == "edited-ads.example" }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("edited-ads.example").assertIsDisplayed()

        // Delete the rule
        composeRule.onNodeWithTag("browser_rule_delete_${createdRule.id}").performClick()
        awaitCondition { viewModel.uiState.value.adBlockRules.isEmpty() }

        // Exit Custom Block & Settings back to Browser
        viewModel.closeOverlay()
        viewModel.openUrlInActiveTab("https://sample-news.example/post")
        awaitCondition { !viewModel.uiState.value.activeTab.isHome }
        composeRule.waitForIdle()

        // Verify omnibar shield indicator and Website Controls dialog
        composeRule.onNodeWithTag("browser_adblock_badge").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("sample-news.example").fetchSemanticsNodes().isNotEmpty())

        composeRule.onNodeWithTag("browser_site_dialog_whitelist_switch").performClick()
        awaitCondition { viewModel.uiState.value.isCurrentSiteWhitelisted }
    }

    private fun awaitCondition(timeoutMs: Long = 3000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            if (predicate()) return
            Thread.sleep(20)
        }
        assertTrue("Condition was not met within ${timeoutMs}ms", predicate())
    }
}
