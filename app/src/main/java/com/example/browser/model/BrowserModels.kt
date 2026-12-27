package com.example.browser.model

import java.util.UUID

enum class SearchEngine(
    val displayName: String,
    val searchUrlTemplate: String,
    val homeUrl: String
) {
    GOOGLE(
        displayName = "Google",
        searchUrlTemplate = "https://www.google.com/search?q=%s",
        homeUrl = "https://www.google.com"
    ),
    DUCKDUCKGO(
        displayName = "DuckDuckGo",
        searchUrlTemplate = "https://duckduckgo.com/?q=%s",
        homeUrl = "https://duckduckgo.com"
    ),
    BING(
        displayName = "Bing",
        searchUrlTemplate = "https://www.bing.com/search?q=%s",
        homeUrl = "https://www.bing.com"
    ),
    YAHOO(
        displayName = "Yahoo",
        searchUrlTemplate = "https://search.yahoo.com/search?p=%s",
        homeUrl = "https://search.yahoo.com"
    ),
    BRAVE(
        displayName = "Brave Search",
        searchUrlTemplate = "https://search.brave.com/search?q=%s",
        homeUrl = "https://search.brave.com"
    );

    companion object {
        fun fromName(name: String?): SearchEngine =
            entries.firstOrNull { it.name == name } ?: GOOGLE
    }
}

enum class BrowserHomepageMode {
    FAZA_HOME,
    CUSTOM_URL;

    companion object {
        fun fromName(name: String?): BrowserHomepageMode =
            entries.firstOrNull { it.name == name } ?: FAZA_HOME
    }
}

enum class DownloadLocationMode {
    DEFAULT_DOWNLOADS,
    CUSTOM_FOLDER;

    companion object {
        fun fromName(name: String?): DownloadLocationMode =
            entries.firstOrNull { it.name == name } ?: DEFAULT_DOWNLOADS
    }
}

enum class DownloadAccelerationMode(val displayName: String) {
    AUTOMATIC("Automatic"),
    STANDARD("Standard");

    companion object {
        fun fromName(name: String?): DownloadAccelerationMode =
            entries.firstOrNull { it.name == name } ?: AUTOMATIC
    }
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED;

    val isTerminal: Boolean
        get() = this == COMPLETED || this == CANCELLED

    companion object {
        fun fromName(name: String?): DownloadStatus =
            entries.firstOrNull { it.name == name } ?: FAILED
    }
}

enum class AdBlockRuleType {
    BLOCK_WEBSITE,
    BLOCK_ELEMENT,
    CUSTOM_URL_FILTER,
    WHITELIST_WEBSITE;

    companion object {
        fun fromName(name: String?): AdBlockRuleType =
            entries.firstOrNull { it.name == name } ?: CUSTOM_URL_FILTER
    }
}

data class BrowserCustomBlockRule(
    val id: Long = 0L,
    val type: AdBlockRuleType,
    val pattern: String,
    val targetDomain: String = "",
    val enabled: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class AdBlockStats(
    val totalAdsBlocked: Long = 0L,
    val trackersBlocked: Long = 0L,
    val popupsBlocked: Long = 0L,
    val estimatedDataSavedBytes: Long = 0L
)

data class BrowserSettings(
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val homepageMode: BrowserHomepageMode = BrowserHomepageMode.FAZA_HOME,
    val customHomepageUrl: String = "https://www.google.com",
    val downloadLocationMode: DownloadLocationMode = DownloadLocationMode.DEFAULT_DOWNLOADS,
    val customDownloadTreeUri: String? = null,
    val customDownloadDisplayName: String? = null,
    val javaScriptEnabled: Boolean = true,
    val desktopSiteDefault: Boolean = false,
    val httpsFirstEnabled: Boolean = true,
    val safeBrowsingEnabled: Boolean = true,
    val adBlockEnabled: Boolean = false,
    val downloadAccelerationMode: DownloadAccelerationMode = DownloadAccelerationMode.AUTOMATIC,
    val parallelDownloadsEnabled: Boolean = true,
    val maxSimultaneousDownloads: Int = 3,
    val wifiOnlyDownloads: Boolean = false,
    val showDownloadSpeed: Boolean = true,
    val showRemainingTime: Boolean = true
) {
    val resolvedDownloadLocationLabel: String
        get() = if (
            downloadLocationMode == DownloadLocationMode.CUSTOM_FOLDER &&
            !customDownloadDisplayName.isNullOrBlank()
        ) {
            customDownloadDisplayName
        } else {
            "Downloads/FAZA Browser"
        }
}

data class QuickAccessSite(
    val id: String,
    val title: String,
    val url: String,
    val badge: String
)

object DefaultQuickAccessSites {
    val items: List<QuickAccessSite> = listOf(
        QuickAccessSite("google", "Google", "https://www.google.com", "G"),
        QuickAccessSite("youtube", "YouTube", "https://m.youtube.com", "YT"),
        QuickAccessSite("wikipedia", "Wikipedia", "https://en.m.wikipedia.org", "W"),
        QuickAccessSite("github", "GitHub", "https://github.com", "GH"),
        QuickAccessSite("reddit", "Reddit", "https://www.reddit.com", "R"),
        QuickAccessSite("duckduckgo", "DuckDuckGo", "https://duckduckgo.com", "DD"),
        QuickAccessSite("bbc", "BBC News", "https://www.bbc.com/news", "BBC"),
        QuickAccessSite("archive", "Archive", "https://archive.org", "IA")
    )
}

data class BrowserTabState(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "FAZA Browser",
    val url: String = "",
    val isHome: Boolean = true,
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isSecureHttps: Boolean = false,
    val errorMessage: String? = null,
    val errorCode: Int? = null,
    val failedUrl: String? = null,
    val sslErrorHost: String? = null,
    val findInPageQuery: String = "",
    val findMatchActiveIndex: Int = 0,
    val findMatchTotal: Int = 0,
    val blockedAdsOnPage: Int = 0
)

data class BrowserBookmarkItem(
    val url: String,
    val title: String,
    val createdAtMs: Long
)

data class BrowserHistoryItem(
    val id: Long,
    val url: String,
    val title: String,
    val visitedAtMs: Long
)

data class DownloadLiveMetrics(
    val currentSpeedBytesPerSec: Long = 0L,
    val averageSpeedBytesPerSec: Long = 0L,
    val etaSeconds: Long = ETA_CALCULATING,
    val elapsedDurationMs: Long = 0L,
    val completedDurationMs: Long = 0L,
    val segmentsActive: Int = 1,
    val isParallel: Boolean = false,
    val isResumable: Boolean = false,
    val hasSpeedSample: Boolean = false,
    val waitingForWifi: Boolean = false
) {
    companion object {
        const val ETA_CALCULATING = -1L
        const val ETA_UNKNOWN = -2L
    }
}

data class BrowserDownloadItem(
    val id: String,
    val url: String,
    val fileName: String,
    val mimeType: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: DownloadStatus,
    val localUriString: String?,
    val stagingPath: String?,
    val displayFolder: String,
    val errorMessage: String?,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val currentSpeedBytesPerSec: Long = 0L,
    val averageSpeedBytesPerSec: Long = 0L,
    val etaSeconds: Long = DownloadLiveMetrics.ETA_CALCULATING,
    val completedDurationMs: Long = 0L,
    val isParallel: Boolean = false,
    val segmentsActive: Int = 1,
    val isResumable: Boolean = false,
    val hasSpeedSample: Boolean = false,
    val waitingForWifi: Boolean = false
) {
    val progressPercent: Int
        get() = when {
            status == DownloadStatus.COMPLETED -> 100
            totalBytes > 0L -> ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
            else -> 0
        }
}

data class PendingDownloadRequest(
    val url: String,
    val suggestedFileName: String,
    val mimeType: String,
    val contentLength: Long,
    val userAgent: String?,
    val isPotentiallyUnsafe: Boolean,
    val isApkPackage: Boolean
)

data class ExternalLinkPrompt(
    val url: String,
    val hostOrScheme: String
)

enum class BrowserOverlayScreen {
    NONE,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    TABS,
    SETTINGS,
    CUSTOM_BLOCK
}
