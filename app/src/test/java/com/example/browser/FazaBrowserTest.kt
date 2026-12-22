package com.example.browser

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.browser.data.BrowserBookmarkEntity
import com.example.browser.data.BrowserHistoryEntity
import com.example.browser.data.BrowserSettingsStore
import com.example.browser.engine.BrowserDownloadManager
import com.example.browser.engine.BrowserUrlHelper
import com.example.browser.model.BrowserOverlayScreen
import com.example.browser.model.DownloadStatus
import com.example.browser.model.SearchEngine
import com.example.browser.ui.FazaBrowserScreen
import com.example.browser.viewmodel.BrowserViewModel
import com.example.calendar.CalendarFilterType
import com.example.data.local.FazaDatabase
import com.example.data.model.ThemeMode
import com.example.ui.screens.WorkScreen
import com.example.ui.theme.FazaPlayerTheme
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class FazaBrowserTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: FazaDatabase
    private lateinit var settingsStore: BrowserSettingsStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, FazaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsStore = BrowserSettingsStore(context)
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, "faza_browser_tmp").deleteRecursively()
        File(context.filesDir, "faza_browser_downloads").deleteRecursively()
    }

    @Test
    fun urlHelper_resolvesSearchAndUrlsWithHttpsFirstAndSafetyBlocks() {
        assertEquals(
            "https://www.google.com/search?q=android%20kotlin",
            BrowserUrlHelper.resolveInputToUrl("android kotlin", SearchEngine.GOOGLE, httpsFirstEnabled = true)
        )
        assertEquals(
            "https://duckduckgo.com/?q=privacy%20browser",
            BrowserUrlHelper.resolveInputToUrl("privacy browser", SearchEngine.DUCKDUCKGO, httpsFirstEnabled = true)
        )
        assertEquals(
            "https://wikipedia.org/wiki/Android",
            BrowserUrlHelper.resolveInputToUrl("http://wikipedia.org/wiki/Android", SearchEngine.GOOGLE, httpsFirstEnabled = true)
        )
        assertEquals(
            "https://github.com",
            BrowserUrlHelper.resolveInputToUrl("github.com", SearchEngine.GOOGLE, httpsFirstEnabled = true)
        )
        assertEquals(
            "http://localhost:8080/test",
            BrowserUrlHelper.resolveInputToUrl("localhost:8080/test", SearchEngine.GOOGLE, httpsFirstEnabled = true)
        )

        assertTrue(BrowserUrlHelper.isSafeWebViewUrl("https://example.com"))
        assertTrue(BrowserUrlHelper.isSafeWebViewUrl("http://example.com"))
        assertFalse(BrowserUrlHelper.isSafeWebViewUrl("file:///etc/passwd"))
        assertFalse(BrowserUrlHelper.isSafeWebViewUrl("javascript:alert(1)"))
        assertTrue(BrowserUrlHelper.isBlockedNavigationUrl("javascript:alert(1)"))
        assertTrue(BrowserUrlHelper.isBlockedNavigationUrl("file:///data/local/tmp"))
        assertTrue(BrowserUrlHelper.isExternalAppUrl("mailto:help@example.com"))
        assertTrue(BrowserUrlHelper.isExternalAppUrl("tel:+15551234"))
    }

    @Test
    fun urlHelper_deduplicatesNamesAndDetectsUnsafeFileExtensions() {
        val existing = setOf("report.pdf", "Report (1).pdf", "photo.jpg")
        assertEquals("report (2).pdf", BrowserUrlHelper.deduplicateFileName("report.pdf", existing))
        assertEquals("notes.txt", BrowserUrlHelper.deduplicateFileName("notes.txt", existing))

        val (apkUnsafe, isApk) = BrowserUrlHelper.classifyDownloadSafety(
            "sample-release.apk",
            "application/vnd.android.package-archive"
        )
        assertTrue(apkUnsafe)
        assertTrue(isApk)

        val (pdfUnsafe, pdfIsApk) = BrowserUrlHelper.classifyDownloadSafety("document.pdf", "application/pdf")
        assertFalse(pdfUnsafe)
        assertFalse(pdfIsApk)
    }

    @Test
    fun roomDaos_persistBookmarksAndHistoryCleanly() = runBlocking {
        val bookmarkDao = db.browserBookmarkDao()
        val historyDao = db.browserHistoryDao()

        bookmarkDao.upsert(BrowserBookmarkEntity("https://kotlinlang.org", "Kotlin", 100L))
        bookmarkDao.upsert(BrowserBookmarkEntity("https://developer.android.com", "Android Developers", 200L))
        assertEquals(2, bookmarkDao.observeAll().first().size)
        assertTrue(bookmarkDao.observeIsBookmarked("https://kotlinlang.org").first())

        bookmarkDao.deleteByUrl("https://kotlinlang.org")
        assertEquals(1, bookmarkDao.observeAll().first().size)

        historyDao.insert(BrowserHistoryEntity(url = "https://a.com", title = "A", visitedAtMs = 10L))
        historyDao.insert(BrowserHistoryEntity(url = "https://a.com", title = "A2", visitedAtMs = 30L))
        historyDao.insert(BrowserHistoryEntity(url = "https://b.com", title = "B", visitedAtMs = 20L))

        assertEquals(3, historyDao.observeAll().first().size)
        val recent = historyDao.observeRecentSites(5).first()
        assertEquals(2, recent.size)
        assertEquals("https://a.com", recent.first().url)

        historyDao.clearAll()
        assertTrue(historyDao.observeAll().first().isEmpty())
    }

    @Test
    fun downloadManager_downloadsFileSafelyHandlesDuplicatesAndDeletes() {
        val payload = "FAZA Browser PDF Test Content".encodeToByteArray()
        val requestCounter = AtomicInteger(0)
        val fakeClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requestCounter.incrementAndGet()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(payload.toResponseBody("application/pdf".toMediaType()))
                    .build()
            }
            .build()

        val downloadManager = BrowserDownloadManager(
            context = context,
            downloadDao = db.browserDownloadDao(),
            settingsStore = settingsStore,
            okHttpClient = fakeClient
        )

        val firstEnqueue = runBlocking {
            downloadManager.enqueueDownload(
                url = "https://example.com/guide.pdf",
                suggestedFileName = "guide.pdf",
                mimeType = "application/pdf",
                expectedTotalBytes = payload.size.toLong()
            )
        }
        assertTrue(firstEnqueue.isSuccess)

        val secondEnqueue = runBlocking {
            downloadManager.enqueueDownload(
                url = "https://example.com/guide.pdf",
                suggestedFileName = "guide.pdf",
                mimeType = "application/pdf",
                expectedTotalBytes = payload.size.toLong()
            )
        }
        assertTrue(secondEnqueue.isSuccess)
        assertEquals("guide (1).pdf", secondEnqueue.getOrNull()?.fileName)

        // Wait up to 3s for background IO coroutine completion
        val deadline = System.currentTimeMillis() + 3000L
        var list = emptyList<com.example.browser.model.BrowserDownloadItem>()
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            list = runBlocking { downloadManager.downloadsFlow.first() }
            if (list.size == 2 && list.all { it.status == DownloadStatus.COMPLETED }) break
            Thread.sleep(25)
        }

        assertEquals(2, list.size)
        assertTrue(list.all { it.status == DownloadStatus.COMPLETED })
        assertTrue(list.all { it.progressPercent == 100 })
        assertNotNull(list.first().localUriString)
        assertEquals(2, requestCounter.get())

        val rejected = runBlocking {
            downloadManager.enqueueDownload(
                url = "file:///etc/passwd",
                suggestedFileName = "passwd.txt",
                mimeType = "text/plain"
            )
        }
        assertTrue(rejected.isFailure)

        downloadManager.deleteDownload(list.first().id)
        val afterDeleteDeadline = System.currentTimeMillis() + 2000L
        var remaining = list
        while (System.currentTimeMillis() < afterDeleteDeadline) {
            ShadowLooper.idleMainLooper()
            remaining = runBlocking { downloadManager.downloadsFlow.first() }
            if (remaining.size == 1) break
            Thread.sleep(20)
        }
        assertEquals(1, remaining.size)
    }

    @Test
    fun browserUi_showsHomeMenuOverlaysAndWorkCard() {
        val downloadManager = BrowserDownloadManager(
            context = context,
            downloadDao = db.browserDownloadDao(),
            settingsStore = settingsStore,
            okHttpClient = OkHttpClient()
        )
        val viewModel = BrowserViewModel(
            context = context,
            settingsStore = settingsStore,
            bookmarkDao = db.browserBookmarkDao(),
            historyDao = db.browserHistoryDao(),
            adBlockRuleDao = db.browserAdBlockRuleDao(),
            downloadManager = downloadManager
        )

        var openedBrowser = false
        composeRule.setContent {
            FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                FazaBrowserScreen(
                    viewModel = viewModel,
                    onBack = { openedBrowser = false }
                )
            }
        }

        composeRule.onNodeWithTag("faza_browser_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("browser_home_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("browser_shortcut_downloads").assertIsDisplayed()
        composeRule.onNodeWithTag("browser_shortcut_history").assertIsDisplayed()
        composeRule.onNodeWithTag("browser_shortcut_bookmarks").assertIsDisplayed()

        // Open 3-dot menu and verify required items
        composeRule.onNodeWithTag("browser_menu_button").performClick()
        composeRule.onNodeWithText("New Tab").assertIsDisplayed()
        composeRule.onNodeWithText("Desktop Site").assertIsDisplayed()
        composeRule.onNodeWithText("Find in Page").assertIsDisplayed()
        composeRule.onNodeWithText("Share Page").assertIsDisplayed()
        composeRule.onNodeWithText("Clear Browsing Data").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").performClick()

        composeRule.onNodeWithTag("browser_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("browser_engine_chip_DUCKDUCKGO").performClick()
        composeRule.onNodeWithTag("browser_overlay_back").performClick()

        // Verify Downloads overlay opens cleanly
        composeRule.onNodeWithTag("browser_shortcut_downloads").performClick()
        composeRule.onNodeWithTag("browser_downloads_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("browser_overlay_back").performClick()

        // Verify New Tab adds a tab
        viewModel.openNewTab()
        viewModel.openOverlay(BrowserOverlayScreen.TABS)
        composeRule.onNodeWithTag("browser_tabs_screen").assertIsDisplayed()
        assertEquals(2, viewModel.uiState.value.tabs.size)
    }

    @Test
    fun workScreen_showsFazaBrowserCardAndLaunches() {
        var openedBrowser = false
        composeRule.setContent {
            FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                WorkScreen(
                    docCount = 0,
                    photoCount = 0,
                    statusCount = 0,
                    calendarFilter = CalendarFilterType.ALL,
                    onOpenFazaDoc = {},
                    onOpenResizePhoto = {},
                    onOpenPrivateVault = {},
                    onOpenPhotos = {},
                    onOpenStatusSaver = {},
                    onOpenUtilityTool = {},
                    onOpenFazaBrowser = { openedBrowser = true }
                )
            }
        }
        composeRule.onNodeWithTag("work_card_faza_browser").performClick()
        assertTrue(openedBrowser)
    }
}
