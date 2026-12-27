package com.example.browser.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.browser.model.AdBlockStats
import com.example.browser.model.BrowserHomepageMode
import com.example.browser.model.BrowserSettings
import com.example.browser.model.DownloadAccelerationMode
import com.example.browser.model.DownloadLocationMode
import com.example.browser.model.SearchEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.browserSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "faza_browser_settings"
)

@Singleton
class BrowserSettingsStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val SEARCH_ENGINE = stringPreferencesKey("browser_search_engine")
        val HOMEPAGE_MODE = stringPreferencesKey("browser_homepage_mode")
        val CUSTOM_HOMEPAGE_URL = stringPreferencesKey("browser_custom_homepage_url")
        val DOWNLOAD_LOCATION_MODE = stringPreferencesKey("browser_download_location_mode")
        val CUSTOM_DOWNLOAD_TREE_URI = stringPreferencesKey("browser_custom_download_tree_uri")
        val CUSTOM_DOWNLOAD_DISPLAY_NAME = stringPreferencesKey("browser_custom_download_display_name")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("browser_javascript_enabled")
        val DESKTOP_SITE_DEFAULT = booleanPreferencesKey("browser_desktop_site_default")
        val HTTPS_FIRST_ENABLED = booleanPreferencesKey("browser_https_first_enabled")
        val SAFE_BROWSING_ENABLED = booleanPreferencesKey("browser_safe_browsing_enabled")
        val AD_BLOCK_ENABLED = booleanPreferencesKey("browser_ad_block_enabled")
        val STATS_ADS_BLOCKED = longPreferencesKey("browser_stats_ads_blocked")
        val STATS_TRACKERS_BLOCKED = longPreferencesKey("browser_stats_trackers_blocked")
        val STATS_POPUPS_BLOCKED = longPreferencesKey("browser_stats_popups_blocked")
        val STATS_DATA_SAVED_BYTES = longPreferencesKey("browser_stats_data_saved_bytes")
        val DOWNLOAD_ACCELERATION_MODE = stringPreferencesKey("browser_download_acceleration_mode")
        val PARALLEL_DOWNLOADS_ENABLED = booleanPreferencesKey("browser_parallel_downloads_enabled")
        val MAX_SIMULTANEOUS_DOWNLOADS = intPreferencesKey("browser_max_simultaneous_downloads")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("browser_wifi_only_downloads")
        val SHOW_DOWNLOAD_SPEED = booleanPreferencesKey("browser_show_download_speed")
        val SHOW_REMAINING_TIME = booleanPreferencesKey("browser_show_remaining_time")
    }

    val settingsFlow: Flow<BrowserSettings> = context.browserSettingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            BrowserSettings(
                searchEngine = SearchEngine.fromName(prefs[Keys.SEARCH_ENGINE]),
                homepageMode = BrowserHomepageMode.fromName(prefs[Keys.HOMEPAGE_MODE]),
                customHomepageUrl = prefs[Keys.CUSTOM_HOMEPAGE_URL] ?: "https://www.google.com",
                downloadLocationMode = DownloadLocationMode.fromName(prefs[Keys.DOWNLOAD_LOCATION_MODE]),
                customDownloadTreeUri = prefs[Keys.CUSTOM_DOWNLOAD_TREE_URI],
                customDownloadDisplayName = prefs[Keys.CUSTOM_DOWNLOAD_DISPLAY_NAME],
                javaScriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
                desktopSiteDefault = prefs[Keys.DESKTOP_SITE_DEFAULT] ?: false,
                httpsFirstEnabled = prefs[Keys.HTTPS_FIRST_ENABLED] ?: true,
                safeBrowsingEnabled = prefs[Keys.SAFE_BROWSING_ENABLED] ?: true,
                adBlockEnabled = prefs[Keys.AD_BLOCK_ENABLED] ?: false,
                downloadAccelerationMode = DownloadAccelerationMode.fromName(prefs[Keys.DOWNLOAD_ACCELERATION_MODE]),
                parallelDownloadsEnabled = prefs[Keys.PARALLEL_DOWNLOADS_ENABLED] ?: true,
                maxSimultaneousDownloads = (prefs[Keys.MAX_SIMULTANEOUS_DOWNLOADS] ?: 3).coerceIn(1, 5),
                wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: false,
                showDownloadSpeed = prefs[Keys.SHOW_DOWNLOAD_SPEED] ?: true,
                showRemainingTime = prefs[Keys.SHOW_REMAINING_TIME] ?: true
            )
        }

    val adBlockStatsFlow: Flow<AdBlockStats> = context.browserSettingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            AdBlockStats(
                totalAdsBlocked = (prefs[Keys.STATS_ADS_BLOCKED] ?: 0L).coerceAtLeast(0L),
                trackersBlocked = (prefs[Keys.STATS_TRACKERS_BLOCKED] ?: 0L).coerceAtLeast(0L),
                popupsBlocked = (prefs[Keys.STATS_POPUPS_BLOCKED] ?: 0L).coerceAtLeast(0L),
                estimatedDataSavedBytes = (prefs[Keys.STATS_DATA_SAVED_BYTES] ?: 0L).coerceAtLeast(0L)
            )
        }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.browserSettingsDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setHomepage(mode: BrowserHomepageMode, customUrl: String? = null) {
        context.browserSettingsDataStore.edit { prefs ->
            prefs[Keys.HOMEPAGE_MODE] = mode.name
            if (customUrl != null) {
                prefs[Keys.CUSTOM_HOMEPAGE_URL] = customUrl.trim()
            }
        }
    }

    suspend fun setDefaultDownloadLocation() {
        context.browserSettingsDataStore.edit { prefs ->
            prefs[Keys.DOWNLOAD_LOCATION_MODE] = DownloadLocationMode.DEFAULT_DOWNLOADS.name
            prefs.remove(Keys.CUSTOM_DOWNLOAD_TREE_URI)
            prefs.remove(Keys.CUSTOM_DOWNLOAD_DISPLAY_NAME)
        }
    }

    suspend fun setCustomDownloadLocation(treeUri: String, displayName: String) {
        context.browserSettingsDataStore.edit { prefs ->
            prefs[Keys.DOWNLOAD_LOCATION_MODE] = DownloadLocationMode.CUSTOM_FOLDER.name
            prefs[Keys.CUSTOM_DOWNLOAD_TREE_URI] = treeUri
            prefs[Keys.CUSTOM_DOWNLOAD_DISPLAY_NAME] = displayName
        }
    }

    suspend fun setJavaScriptEnabled(enabled: Boolean) {
        context.browserSettingsDataStore.edit { it[Keys.JAVASCRIPT_ENABLED] = enabled }
    }

    suspend fun setDesktopSiteDefault(enabled: Boolean) {
        context.browserSettingsDataStore.edit { it[Keys.DESKTOP_SITE_DEFAULT] = enabled }
    }

    suspend fun setHttpsFirstEnabled(enabled: Boolean) {
        context.browserSettingsDataStore.edit { it[Keys.HTTPS_FIRST_ENABLED] = enabled }
    }

    suspend fun setSafeBrowsingEnabled(enabled: Boolean) {
        context.browserSettingsDataStore.edit { it[Keys.SAFE_BROWSING_ENABLED] = enabled }
    }

    suspend fun setAdBlockEnabled(enabled: Boolean) {
        context.browserSettingsDataStore.edit { it[Keys.AD_BLOCK_ENABLED] = enabled }
    }

    suspend fun setDownloadAccelerationMode(mode: DownloadAccelerationMode) {
        context.browserSettingsDataStore.edit { it[Keys.DOWNLOAD_ACCELERATION_MODE] = mode.name }
    }

    suspend fun setParallelDownloadsEnabled(enabled: Boolean) {
        context.browserSettingsDataStore.edit { it[Keys.PARALLEL_DOWNLOADS_ENABLED] = enabled }
    }

    suspend fun setMaxSimultaneousDownloads(count: Int) {
        context.browserSettingsDataStore.edit {
            it[Keys.MAX_SIMULTANEOUS_DOWNLOADS] = count.coerceIn(1, 5)
        }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.browserSettingsDataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = enabled }
    }

    suspend fun setShowDownloadSpeed(enabled: Boolean) {
        context.browserSettingsDataStore.edit { it[Keys.SHOW_DOWNLOAD_SPEED] = enabled }
    }

    suspend fun setShowRemainingTime(enabled: Boolean) {
        context.browserSettingsDataStore.edit { it[Keys.SHOW_REMAINING_TIME] = enabled }
    }

    suspend fun recordBlockedEvents(
        adsDelta: Long = 0L,
        trackersDelta: Long = 0L,
        popupsDelta: Long = 0L,
        dataSavedBytesDelta: Long = 0L
    ) {
        if (adsDelta <= 0L && trackersDelta <= 0L && popupsDelta <= 0L && dataSavedBytesDelta <= 0L) {
            return
        }
        context.browserSettingsDataStore.edit { prefs ->
            if (adsDelta > 0L) {
                prefs[Keys.STATS_ADS_BLOCKED] = (prefs[Keys.STATS_ADS_BLOCKED] ?: 0L) + adsDelta
            }
            if (trackersDelta > 0L) {
                prefs[Keys.STATS_TRACKERS_BLOCKED] = (prefs[Keys.STATS_TRACKERS_BLOCKED] ?: 0L) + trackersDelta
            }
            if (popupsDelta > 0L) {
                prefs[Keys.STATS_POPUPS_BLOCKED] = (prefs[Keys.STATS_POPUPS_BLOCKED] ?: 0L) + popupsDelta
            }
            if (dataSavedBytesDelta > 0L) {
                prefs[Keys.STATS_DATA_SAVED_BYTES] = (prefs[Keys.STATS_DATA_SAVED_BYTES] ?: 0L) + dataSavedBytesDelta
            }
        }
    }

    suspend fun resetAdBlockStats() {
        context.browserSettingsDataStore.edit { prefs ->
            prefs[Keys.STATS_ADS_BLOCKED] = 0L
            prefs[Keys.STATS_TRACKERS_BLOCKED] = 0L
            prefs[Keys.STATS_POPUPS_BLOCKED] = 0L
            prefs[Keys.STATS_DATA_SAVED_BYTES] = 0L
        }
    }
}
