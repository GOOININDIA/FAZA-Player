package com.example.browser.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.browser.data.BrowserAdBlockRuleDao
import com.example.browser.data.BrowserAdBlockRuleEntity
import com.example.browser.data.BrowserBookmarkDao
import com.example.browser.data.BrowserBookmarkEntity
import com.example.browser.data.BrowserHistoryDao
import com.example.browser.data.BrowserHistoryEntity
import com.example.browser.data.BrowserSettingsStore
import com.example.browser.engine.AdBlockRuleSnapshot
import com.example.browser.engine.BlockedCategory
import com.example.browser.engine.BrowserAdBlockEngine
import com.example.browser.engine.BrowserDownloadManager
import com.example.browser.engine.BrowserUrlHelper
import com.example.browser.model.AdBlockRuleType
import com.example.browser.model.AdBlockStats
import com.example.browser.model.BrowserBookmarkItem
import com.example.browser.model.BrowserCustomBlockRule
import com.example.browser.model.BrowserDownloadItem
import com.example.browser.model.BrowserHistoryItem
import com.example.browser.model.BrowserHomepageMode
import com.example.browser.model.BrowserOverlayScreen
import com.example.browser.model.BrowserSettings
import com.example.browser.model.BrowserTabState
import com.example.browser.model.DownloadAccelerationMode
import com.example.browser.model.ExternalLinkPrompt
import com.example.browser.model.PendingDownloadRequest
import com.example.browser.model.SearchEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface BrowserWebCommand {
    data class LoadUrl(val tabId: String, val url: String) : BrowserWebCommand
    data class GoBack(val tabId: String) : BrowserWebCommand
    data class GoForward(val tabId: String) : BrowserWebCommand
    data class Reload(val tabId: String) : BrowserWebCommand
    data class StopLoading(val tabId: String) : BrowserWebCommand
    data class FindInPage(val tabId: String, val query: String) : BrowserWebCommand
    data class FindNext(val tabId: String, val forward: Boolean) : BrowserWebCommand
    data class ClearFindInPage(val tabId: String) : BrowserWebCommand
    data class DisposeTab(val tabId: String) : BrowserWebCommand
    data class RefreshCosmeticRules(val tabId: String) : BrowserWebCommand
    data object ClearCacheAndCookies : BrowserWebCommand
}

data class BrowserUiState(
    val tabs: List<BrowserTabState> = listOf(BrowserTabState()),
    val activeTabId: String = tabs.first().id,
    val overlayScreen: BrowserOverlayScreen = BrowserOverlayScreen.NONE,
    val findInPageVisible: Boolean = false,
    val pendingDownload: PendingDownloadRequest? = null,
    val externalLinkPrompt: ExternalLinkPrompt? = null,
    val settings: BrowserSettings = BrowserSettings(),
    val bookmarks: List<BrowserBookmarkItem> = emptyList(),
    val history: List<BrowserHistoryItem> = emptyList(),
    val recentSites: List<BrowserHistoryItem> = emptyList(),
    val downloads: List<BrowserDownloadItem> = emptyList(),
    val isCurrentPageBookmarked: Boolean = false,
    val adBlockStats: AdBlockStats = AdBlockStats(),
    val adBlockRules: List<BrowserCustomBlockRule> = emptyList(),
    val adBlockSnapshot: AdBlockRuleSnapshot = AdBlockRuleSnapshot(),
    val isCurrentSiteWhitelisted: Boolean = false
) {
    val activeTab: BrowserTabState
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
}

@HiltViewModel
class BrowserViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsStore: BrowserSettingsStore,
    private val bookmarkDao: BrowserBookmarkDao,
    private val historyDao: BrowserHistoryDao,
    private val adBlockRuleDao: BrowserAdBlockRuleDao,
    private val downloadManager: BrowserDownloadManager
) : ViewModel() {

    private val initialTab = BrowserTabState(title = context.getString(R.string.browser_title))
    private val _tabs = MutableStateFlow(listOf(initialTab))
    private val _activeTabId = MutableStateFlow(initialTab.id)
    private val _overlayScreen = MutableStateFlow(BrowserOverlayScreen.NONE)
    private val _findInPageVisible = MutableStateFlow(false)
    private val _pendingDownload = MutableStateFlow<PendingDownloadRequest?>(null)
    private val _externalLinkPrompt = MutableStateFlow<ExternalLinkPrompt?>(null)

    private val _commands = MutableSharedFlow<BrowserWebCommand>(extraBufferCapacity = 32)
    val commands: SharedFlow<BrowserWebCommand> = _commands.asSharedFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val settingsFlow: StateFlow<BrowserSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BrowserSettings()
    )

    private val bookmarksFlow = bookmarkDao.observeAll()
        .map { list -> list.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val historyFlow = historyDao.observeAll()
        .map { list -> list.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val recentSitesFlow = historyDao.observeRecentSites(limit = 6)
        .map { list -> list.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val downloadsFlow = downloadManager.downloadsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val adBlockStatsFlow = settingsStore.adBlockStatsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AdBlockStats())

    private val adBlockRulesFlow = adBlockRuleDao.observeAll()
        .map { list -> list.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val adBlockBundleFlow = combine(
        settingsFlow,
        adBlockStatsFlow,
        adBlockRulesFlow
    ) { settings, stats, rules ->
        AdBlockBundle(
            stats = stats,
            rules = rules,
            snapshot = BrowserAdBlockEngine.compileSnapshot(
                adBlockEnabled = settings.adBlockEnabled,
                rules = rules
            )
        )
    }

    private data class AdBlockBundle(
        val stats: AdBlockStats,
        val rules: List<BrowserCustomBlockRule>,
        val snapshot: AdBlockRuleSnapshot
    )

    private data class CoreTabState(
        val tabs: List<BrowserTabState>,
        val activeTabId: String,
        val overlayScreen: BrowserOverlayScreen,
        val findInPageVisible: Boolean,
        val pendingDownload: PendingDownloadRequest?,
        val externalLinkPrompt: ExternalLinkPrompt?
    )

    private val coreTabFlow = combine(
        _tabs,
        _activeTabId,
        _overlayScreen,
        _findInPageVisible,
        _pendingDownload,
        _externalLinkPrompt
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        CoreTabState(
            tabs = values[0] as List<BrowserTabState>,
            activeTabId = values[1] as String,
            overlayScreen = values[2] as BrowserOverlayScreen,
            findInPageVisible = values[3] as Boolean,
            pendingDownload = values[4] as PendingDownloadRequest?,
            externalLinkPrompt = values[5] as ExternalLinkPrompt?
        )
    }

    private val browserRecordsFlow = combine(
        bookmarksFlow,
        historyFlow,
        recentSitesFlow,
        downloadsFlow
    ) { bookmarks, history, recent, downloads ->
        BrowserRecordsBundle(
            bookmarks = bookmarks,
            history = history,
            recentSites = recent,
            downloads = downloads
        )
    }

    private data class BrowserRecordsBundle(
        val bookmarks: List<BrowserBookmarkItem>,
        val history: List<BrowserHistoryItem>,
        val recentSites: List<BrowserHistoryItem>,
        val downloads: List<BrowserDownloadItem>
    )

    val uiState: StateFlow<BrowserUiState> = combine(
        coreTabFlow,
        settingsFlow,
        browserRecordsFlow,
        adBlockBundleFlow
    ) { core, settings, records, adBlock ->
        val activeTab = core.tabs.firstOrNull { it.id == core.activeTabId } ?: core.tabs.first()
        val isBookmarked = !activeTab.isHome && activeTab.url.isNotBlank() &&
            records.bookmarks.any { it.url == activeTab.url }
        val isSiteWhitelisted = !activeTab.isHome &&
            BrowserAdBlockEngine.isPageWhitelisted(activeTab.url, adBlock.snapshot)

        BrowserUiState(
            tabs = core.tabs,
            activeTabId = activeTab.id,
            overlayScreen = core.overlayScreen,
            findInPageVisible = core.findInPageVisible,
            pendingDownload = core.pendingDownload,
            externalLinkPrompt = core.externalLinkPrompt,
            settings = settings,
            bookmarks = records.bookmarks,
            history = records.history,
            recentSites = records.recentSites,
            downloads = records.downloads,
            isCurrentPageBookmarked = isBookmarked,
            adBlockStats = adBlock.stats,
            adBlockRules = adBlock.rules,
            adBlockSnapshot = adBlock.snapshot,
            isCurrentSiteWhitelisted = isSiteWhitelisted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BrowserUiState(tabs = listOf(initialTab), activeTabId = initialTab.id)
    )

    fun submitInputOrUrl(rawInput: String) {
        val currentSettings = settingsFlow.value
        val resolvedUrl = BrowserUrlHelper.resolveInputToUrl(
            rawInput = rawInput,
            searchEngine = currentSettings.searchEngine,
            httpsFirstEnabled = currentSettings.httpsFirstEnabled
        )
        if (resolvedUrl.isBlank()) return
        openUrlInActiveTab(resolvedUrl)
    }

    fun openUrlInActiveTab(url: String) {
        if (!BrowserUrlHelper.isSafeWebViewUrl(url)) {
            _messages.tryEmit(context.getString(R.string.browser_blocked_unsafe_url))
            return
        }
        val tabId = _activeTabId.value
        _overlayScreen.value = BrowserOverlayScreen.NONE
        _findInPageVisible.value = false
        val mainBlock = BrowserAdBlockEngine.shouldBlockMainFrameNavigation(
            targetUrl = url,
            isRedirect = false,
            snapshot = uiState.value.adBlockSnapshot
        )
        if (mainBlock.blocked) {
            recordBlockedResource(
                tabId = tabId,
                category = mainBlock.category ?: BlockedCategory.CUSTOM_RULE,
                estimatedBytesSaved = mainBlock.estimatedBytesSaved
            )
            onBlockedWebsiteNavigation(tabId = tabId, blockedUrl = url)
            return
        }
        updateTab(tabId) { tab ->
            tab.copy(
                url = url,
                isHome = false,
                isLoading = true,
                progress = 10,
                isSecureHttps = url.startsWith("https://", ignoreCase = true),
                errorMessage = null,
                errorCode = null,
                failedUrl = null,
                sslErrorHost = null,
                findInPageQuery = "",
                findMatchTotal = 0,
                findMatchActiveIndex = 0,
                blockedAdsOnPage = 0
            )
        }
        _commands.tryEmit(BrowserWebCommand.LoadUrl(tabId, url))
    }

    fun openNewTab(url: String? = null) {
        val currentSettings = settingsFlow.value
        val newTabId = UUID.randomUUID().toString()
        val hasTarget = !url.isNullOrBlank() && BrowserUrlHelper.isSafeWebViewUrl(url)
        val newTab = BrowserTabState(
            id = newTabId,
            title = if (hasTarget) BrowserUrlHelper.displayHostOrTitle(url, null) else context.getString(R.string.browser_title),
            url = if (hasTarget) url.orEmpty() else "",
            isHome = !hasTarget,
            isDesktopMode = currentSettings.desktopSiteDefault,
            isSecureHttps = hasTarget && url!!.startsWith("https://", ignoreCase = true)
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTabId
        _overlayScreen.value = BrowserOverlayScreen.NONE
        _findInPageVisible.value = false
        if (hasTarget) {
            _commands.tryEmit(BrowserWebCommand.LoadUrl(newTabId, url!!))
        }
    }

    fun openIncomingWebUrl(url: String) {
        val trimmed = url.trim()
        if (!BrowserUrlHelper.isSafeWebViewUrl(trimmed)) {
            _messages.tryEmit(context.getString(R.string.browser_blocked_unsafe_url))
            return
        }
        val active = uiState.value.activeTab
        if (active.isHome) {
            openUrlInActiveTab(trimmed)
        } else {
            openNewTab(trimmed)
        }
    }

    fun switchTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            _activeTabId.value = tabId
            _overlayScreen.value = BrowserOverlayScreen.NONE
            _findInPageVisible.value = false
        }
    }

    fun closeTab(tabId: String) {
        val currentTabs = _tabs.value
        if (currentTabs.size <= 1) {
            navigateHome()
            _overlayScreen.value = BrowserOverlayScreen.NONE
            return
        }
        val closingIndex = currentTabs.indexOfFirst { it.id == tabId }.coerceAtLeast(0)
        val remaining = currentTabs.filterNot { it.id == tabId }
        _tabs.value = remaining
        if (_activeTabId.value == tabId) {
            val nextIndex = closingIndex.coerceAtMost(remaining.lastIndex)
            _activeTabId.value = remaining[nextIndex].id
        }
        _commands.tryEmit(BrowserWebCommand.DisposeTab(tabId))
    }

    fun navigateHome() {
        val currentSettings = settingsFlow.value
        val tabId = _activeTabId.value
        _findInPageVisible.value = false
        _overlayScreen.value = BrowserOverlayScreen.NONE
        if (currentSettings.homepageMode == BrowserHomepageMode.CUSTOM_URL &&
            BrowserUrlHelper.isSafeWebViewUrl(currentSettings.customHomepageUrl)
        ) {
            openUrlInActiveTab(currentSettings.customHomepageUrl)
            return
        }
        updateTab(tabId) { tab ->
            tab.copy(
                title = context.getString(R.string.browser_title),
                url = "",
                isHome = true,
                isLoading = false,
                progress = 0,
                canGoBack = false,
                canGoForward = false,
                errorMessage = null,
                errorCode = null,
                failedUrl = null,
                sslErrorHost = null,
                findInPageQuery = "",
                findMatchTotal = 0,
                findMatchActiveIndex = 0,
                blockedAdsOnPage = 0
            )
        }
        _commands.tryEmit(BrowserWebCommand.StopLoading(tabId))
    }

    fun goBack(): Boolean {
        if (_overlayScreen.value != BrowserOverlayScreen.NONE) {
            _overlayScreen.value = BrowserOverlayScreen.NONE
            return true
        }
        if (_findInPageVisible.value) {
            closeFindInPage()
            return true
        }
        val active = uiState.value.activeTab
        if (active.isHome) return false
        if (active.canGoBack) {
            _commands.tryEmit(BrowserWebCommand.GoBack(active.id))
            return true
        }
        navigateHome()
        return true
    }

    fun goForward() {
        val active = uiState.value.activeTab
        if (!active.isHome && active.canGoForward) {
            _commands.tryEmit(BrowserWebCommand.GoForward(active.id))
        }
    }

    fun refreshOrStop() {
        val active = uiState.value.activeTab
        if (active.isHome) return
        if (active.isLoading) {
            _commands.tryEmit(BrowserWebCommand.StopLoading(active.id))
            updateTab(active.id) { it.copy(isLoading = false, progress = 0) }
        } else {
            val targetUrl = active.failedUrl ?: active.url
            updateTab(active.id) {
                it.copy(
                    errorMessage = null,
                    errorCode = null,
                    sslErrorHost = null,
                    isLoading = true
                )
            }
            if (active.failedUrl != null) {
                _commands.tryEmit(BrowserWebCommand.LoadUrl(active.id, targetUrl))
            } else {
                _commands.tryEmit(BrowserWebCommand.Reload(active.id))
            }
        }
    }

    fun toggleDesktopModeForActiveTab() {
        val active = uiState.value.activeTab
        val newMode = !active.isDesktopMode
        updateTab(active.id) { it.copy(isDesktopMode = newMode) }
        if (!active.isHome) {
            _commands.tryEmit(BrowserWebCommand.Reload(active.id))
        }
        _messages.tryEmit(
            context.getString(
                if (newMode) R.string.browser_desktop_mode_on else R.string.browser_desktop_mode_off
            )
        )
    }

    fun openOverlay(screen: BrowserOverlayScreen) {
        _overlayScreen.value = screen
    }

    fun closeOverlay() {
        _overlayScreen.value = BrowserOverlayScreen.NONE
    }

    fun openFindInPage() {
        val active = uiState.value.activeTab
        if (active.isHome) {
            _messages.tryEmit(context.getString(R.string.browser_find_requires_page))
            return
        }
        _overlayScreen.value = BrowserOverlayScreen.NONE
        _findInPageVisible.value = true
    }

    fun closeFindInPage() {
        val active = uiState.value.activeTab
        _findInPageVisible.value = false
        updateTab(active.id) {
            it.copy(findInPageQuery = "", findMatchActiveIndex = 0, findMatchTotal = 0)
        }
        _commands.tryEmit(BrowserWebCommand.ClearFindInPage(active.id))
    }

    fun updateFindInPageQuery(query: String) {
        val active = uiState.value.activeTab
        updateTab(active.id) { it.copy(findInPageQuery = query) }
        _commands.tryEmit(BrowserWebCommand.FindInPage(active.id, query))
    }

    fun findNextMatch(forward: Boolean) {
        val active = uiState.value.activeTab
        _commands.tryEmit(BrowserWebCommand.FindNext(active.id, forward))
    }

    fun onFindMatchesUpdated(tabId: String, activeOrdinal: Int, count: Int) {
        updateTab(tabId) {
            it.copy(
                findMatchActiveIndex = if (count > 0) activeOrdinal + 1 else 0,
                findMatchTotal = count
            )
        }
    }

    fun toggleBookmarkCurrentPage() {
        val active = uiState.value.activeTab
        if (active.isHome || !BrowserUrlHelper.isSafeWebViewUrl(active.url)) return
        viewModelScope.launch {
            val currentlyBookmarked = uiState.value.isCurrentPageBookmarked
            if (currentlyBookmarked) {
                bookmarkDao.deleteByUrl(active.url)
                _messages.tryEmit(context.getString(R.string.browser_bookmark_removed))
            } else {
                bookmarkDao.upsert(
                    BrowserBookmarkEntity(
                        url = active.url,
                        title = BrowserUrlHelper.displayHostOrTitle(active.url, active.title),
                        createdAtMs = System.currentTimeMillis()
                    )
                )
                _messages.tryEmit(context.getString(R.string.browser_bookmark_saved))
            }
        }
    }

    fun removeBookmark(url: String) {
        viewModelScope.launch { bookmarkDao.deleteByUrl(url) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { historyDao.deleteById(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyDao.clearAll()
            _messages.tryEmit(context.getString(R.string.browser_history_cleared))
        }
    }

    fun clearCacheAndCookies() {
        _commands.tryEmit(BrowserWebCommand.ClearCacheAndCookies)
        _messages.tryEmit(context.getString(R.string.browser_cache_cookies_cleared))
    }

    fun clearAllBrowsingData() {
        viewModelScope.launch {
            historyDao.clearAll()
            _commands.tryEmit(BrowserWebCommand.ClearCacheAndCookies)
            _messages.tryEmit(context.getString(R.string.browser_all_data_cleared))
        }
    }

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { settingsStore.setSearchEngine(engine) }
    }

    fun setHomepageSettings(mode: BrowserHomepageMode, customUrl: String? = null) {
        viewModelScope.launch {
            val normalizedCustom = customUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) raw
                else "https://$raw"
            }
            settingsStore.setHomepage(mode, normalizedCustom)
        }
    }

    fun resetDefaultDownloadLocation() {
        viewModelScope.launch { settingsStore.setDefaultDownloadLocation() }
    }

    fun setCustomDownloadLocation(treeUri: String, displayName: String) {
        viewModelScope.launch { settingsStore.setCustomDownloadLocation(treeUri, displayName) }
    }

    fun setDownloadAccelerationMode(mode: DownloadAccelerationMode) {
        viewModelScope.launch { settingsStore.setDownloadAccelerationMode(mode) }
    }

    fun setParallelDownloadsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setParallelDownloadsEnabled(enabled) }
    }

    fun setMaxSimultaneousDownloads(count: Int) {
        viewModelScope.launch { settingsStore.setMaxSimultaneousDownloads(count) }
    }

    fun setWifiOnlyDownloads(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setWifiOnlyDownloads(enabled) }
    }

    fun setShowDownloadSpeed(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setShowDownloadSpeed(enabled) }
    }

    fun setShowRemainingTime(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setShowRemainingTime(enabled) }
    }

    fun setJavaScriptEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setJavaScriptEnabled(enabled) }
    }

    fun setDesktopSiteDefault(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setDesktopSiteDefault(enabled)
            updateTab(_activeTabId.value) { it.copy(isDesktopMode = enabled) }
        }
    }

    fun setHttpsFirstEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setHttpsFirstEnabled(enabled) }
    }

    fun setSafeBrowsingEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setSafeBrowsingEnabled(enabled) }
    }

    fun setAdBlockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setAdBlockEnabled(enabled)
            _messages.tryEmit(
                context.getString(
                    if (enabled) R.string.browser_adblock_enabled_toast
                    else R.string.browser_adblock_disabled_toast
                )
            )
            val active = uiState.value.activeTab
            if (!active.isHome) {
                _commands.tryEmit(BrowserWebCommand.RefreshCosmeticRules(active.id))
            }
        }
    }

    fun toggleWhitelistCurrentSite() {
        val active = uiState.value.activeTab
        if (active.isHome) return
        val host = BrowserAdBlockEngine.extractHost(active.url)
        if (host.isBlank()) return
        val currentlyWhitelisted = uiState.value.isCurrentSiteWhitelisted
        viewModelScope.launch {
            if (currentlyWhitelisted) {
                adBlockRuleDao.deleteWhitelistByDomain(host)
                _messages.tryEmit(context.getString(R.string.browser_adblock_site_enabled_toast, host))
            } else {
                adBlockRuleDao.upsert(
                    BrowserAdBlockRuleEntity(
                        typeName = AdBlockRuleType.WHITELIST_WEBSITE.name,
                        pattern = host,
                        targetDomain = "",
                        enabled = true,
                        createdAtMs = System.currentTimeMillis()
                    )
                )
                _messages.tryEmit(context.getString(R.string.browser_adblock_site_disabled_toast, host))
            }
            _commands.tryEmit(BrowserWebCommand.RefreshCosmeticRules(active.id))
            _commands.tryEmit(BrowserWebCommand.Reload(active.id))
        }
    }

    fun saveCustomBlockRule(
        id: Long = 0L,
        type: AdBlockRuleType,
        rawPattern: String,
        rawTargetDomain: String = "",
        enabled: Boolean = true
    ): Boolean {
        val cleanPattern: String
        val cleanDomain: String
        when (type) {
            AdBlockRuleType.BLOCK_WEBSITE,
            AdBlockRuleType.WHITELIST_WEBSITE -> {
                val normalized = BrowserAdBlockEngine.normalizeDomainPattern(rawPattern)
                if (normalized.isBlank() || normalized.contains(' ') ||
                    (!normalized.contains('.') && normalized != "localhost")
                ) {
                    _messages.tryEmit(context.getString(R.string.browser_adblock_invalid_domain))
                    return false
                }
                cleanPattern = normalized
                cleanDomain = ""
            }
            AdBlockRuleType.BLOCK_ELEMENT -> {
                val selector = BrowserAdBlockEngine.sanitizeCssSelector(rawPattern)
                if (selector == null) {
                    _messages.tryEmit(context.getString(R.string.browser_adblock_invalid_selector))
                    return false
                }
                cleanPattern = selector
                cleanDomain = BrowserAdBlockEngine.normalizeDomainPattern(rawTargetDomain)
            }
            AdBlockRuleType.CUSTOM_URL_FILTER -> {
                val trimmed = rawPattern.trim()
                if (trimmed.length < 3 || trimmed.contains(' ')) {
                    _messages.tryEmit(context.getString(R.string.browser_adblock_invalid_url_filter))
                    return false
                }
                cleanPattern = trimmed
                cleanDomain = ""
            }
        }

        viewModelScope.launch {
            adBlockRuleDao.upsert(
                BrowserAdBlockRuleEntity(
                    id = id,
                    typeName = type.name,
                    pattern = cleanPattern,
                    targetDomain = cleanDomain,
                    enabled = enabled,
                    createdAtMs = System.currentTimeMillis()
                )
            )
            _messages.tryEmit(context.getString(R.string.browser_adblock_rule_saved))
            val active = uiState.value.activeTab
            if (!active.isHome) {
                _commands.tryEmit(BrowserWebCommand.RefreshCosmeticRules(active.id))
            }
        }
        return true
    }

    fun toggleCustomBlockRule(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            adBlockRuleDao.setEnabled(id, enabled)
            val active = uiState.value.activeTab
            if (!active.isHome) {
                _commands.tryEmit(BrowserWebCommand.RefreshCosmeticRules(active.id))
            }
        }
    }

    fun deleteCustomBlockRule(id: Long) {
        viewModelScope.launch {
            adBlockRuleDao.deleteById(id)
            _messages.tryEmit(context.getString(R.string.browser_adblock_rule_deleted))
            val active = uiState.value.activeTab
            if (!active.isHome) {
                _commands.tryEmit(BrowserWebCommand.RefreshCosmeticRules(active.id))
            }
        }
    }

    fun recordBlockedResource(
        tabId: String,
        category: BlockedCategory,
        estimatedBytesSaved: Long
    ) {
        updateTab(tabId) { tab ->
            tab.copy(blockedAdsOnPage = tab.blockedAdsOnPage + 1)
        }
        viewModelScope.launch {
            val adsDelta = if (category == BlockedCategory.AD || category == BlockedCategory.CUSTOM_RULE) 1L else 0L
            val trackersDelta = if (category == BlockedCategory.TRACKER) 1L else 0L
            val popupsDelta = if (category == BlockedCategory.POPUP) 1L else 0L
            settingsStore.recordBlockedEvents(
                adsDelta = adsDelta,
                trackersDelta = trackersDelta,
                popupsDelta = popupsDelta,
                dataSavedBytesDelta = estimatedBytesSaved.coerceAtLeast(0L)
            )
        }
    }

    fun onBlockedWebsiteNavigation(tabId: String, blockedUrl: String) {
        val host = BrowserAdBlockEngine.extractHost(blockedUrl)
            .ifBlank { context.getString(R.string.browser_unknown_site) }
        updateTab(tabId) { tab ->
            tab.copy(
                url = blockedUrl,
                title = host,
                isHome = false,
                isLoading = false,
                progress = 0,
                errorCode = -1001,
                failedUrl = blockedUrl,
                errorMessage = context.getString(R.string.browser_adblock_blocked_site_body, host)
            )
        }
    }

    fun resetAdBlockStats() {
        viewModelScope.launch {
            settingsStore.resetAdBlockStats()
            _messages.tryEmit(context.getString(R.string.browser_adblock_stats_reset_toast))
        }
    }

    fun onPageStarted(tabId: String, url: String, canGoBack: Boolean, canGoForward: Boolean) {
        updateTab(tabId) {
            it.copy(
                url = url,
                isHome = false,
                isLoading = true,
                progress = 15,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                isSecureHttps = url.startsWith("https://", ignoreCase = true),
                errorMessage = null,
                errorCode = null,
                failedUrl = null,
                sslErrorHost = null,
                blockedAdsOnPage = 0
            )
        }
    }

    fun onProgressChanged(tabId: String, progress: Int) {
        updateTab(tabId) {
            it.copy(
                progress = progress.coerceIn(0, 100),
                isLoading = progress < 100
            )
        }
    }

    fun onTitleReceived(tabId: String, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        updateTab(tabId) { it.copy(title = clean) }
    }

    fun onPageFinished(
        tabId: String,
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean
    ) {
        val cleanTitle = BrowserUrlHelper.displayHostOrTitle(url, title)
        updateTab(tabId) {
            if (it.isHome) it
            else it.copy(
                url = url,
                title = cleanTitle,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                isSecureHttps = url.startsWith("https://", ignoreCase = true)
            )
        }
        if (BrowserUrlHelper.isSafeWebViewUrl(url) && _tabs.value.firstOrNull { it.id == tabId }?.isHome == false) {
            viewModelScope.launch {
                historyDao.insert(
                    BrowserHistoryEntity(
                        url = url,
                        title = cleanTitle,
                        visitedAtMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun onPageError(tabId: String, failedUrl: String?, errorCode: Int, description: String) {
        updateTab(tabId) {
            it.copy(
                isLoading = false,
                progress = 0,
                errorCode = errorCode,
                errorMessage = description,
                failedUrl = failedUrl ?: it.url
            )
        }
    }

    fun onSslCertificateError(tabId: String, host: String) {
        updateTab(tabId) {
            it.copy(
                isLoading = false,
                progress = 0,
                sslErrorHost = host.ifBlank { context.getString(R.string.browser_unknown_site) }
            )
        }
    }

    fun onWebDownloadRequested(
        url: String,
        contentDisposition: String?,
        mimeType: String?,
        contentLength: Long,
        userAgent: String?
    ) {
        if (!BrowserUrlHelper.isSafeWebViewUrl(url)) {
            _messages.tryEmit(context.getString(R.string.browser_download_unsupported_url))
            return
        }
        val guessedName = BrowserUrlHelper.guessDownloadFileName(url, contentDisposition, mimeType)
        val resolvedMime = BrowserUrlHelper.resolveMimeType(guessedName, mimeType)
        val (isUnsafe, isApk) = BrowserUrlHelper.classifyDownloadSafety(guessedName, resolvedMime)
        _pendingDownload.value = PendingDownloadRequest(
            url = url,
            suggestedFileName = guessedName,
            mimeType = resolvedMime,
            contentLength = contentLength,
            userAgent = userAgent,
            isPotentiallyUnsafe = isUnsafe,
            isApkPackage = isApk
        )
    }

    fun dismissPendingDownload() {
        _pendingDownload.value = null
    }

    fun confirmPendingDownload() {
        val pending = _pendingDownload.value ?: return
        _pendingDownload.value = null
        viewModelScope.launch {
            val result = downloadManager.enqueueDownload(
                url = pending.url,
                suggestedFileName = pending.suggestedFileName,
                mimeType = pending.mimeType,
                expectedTotalBytes = pending.contentLength
            )
            result.onSuccess {
                _messages.tryEmit(context.getString(R.string.browser_download_started, it.fileName))
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: context.getString(R.string.browser_download_failed_generic))
            }
        }
    }

    fun onExternalLinkRequested(url: String) {
        val scheme = runCatching { android.net.Uri.parse(url).scheme }.getOrNull().orEmpty()
        _externalLinkPrompt.value = ExternalLinkPrompt(
            url = url,
            hostOrScheme = scheme.ifBlank { "external" }
        )
    }

    fun dismissExternalLinkPrompt() {
        _externalLinkPrompt.value = null
    }

    fun pauseDownload(id: String) = downloadManager.pauseDownload(id)
    fun resumeDownload(id: String) = downloadManager.resumeDownload(id)
    fun retryDownload(id: String) = downloadManager.retryDownload(id)
    fun cancelDownload(id: String) = downloadManager.cancelDownload(id)
    fun deleteDownload(id: String) = downloadManager.deleteDownload(id)
    fun clearFinishedDownloads() = downloadManager.clearFinished()

    fun buildOpenDownloadIntent(item: BrowserDownloadItem): Intent? =
        downloadManager.buildOpenFileIntent(item)

    fun buildShareDownloadIntent(item: BrowserDownloadItem): Intent? =
        downloadManager.buildShareFileIntent(item)

    fun buildShareCurrentPageIntent(): Intent? {
        val active = uiState.value.activeTab
        if (active.isHome || !BrowserUrlHelper.isSafeWebViewUrl(active.url)) return null
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, active.title)
            putExtra(Intent.EXTRA_TEXT, active.url)
        }
        return Intent.createChooser(shareIntent, context.getString(R.string.browser_share_page_chooser))
    }

    private fun updateTab(tabId: String, transform: (BrowserTabState) -> BrowserTabState) {
        _tabs.update { current ->
            current.map { tab ->
                if (tab.id == tabId) transform(tab) else tab
            }
        }
    }
}
