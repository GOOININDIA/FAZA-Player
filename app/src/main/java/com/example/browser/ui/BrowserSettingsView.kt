package com.example.browser.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.example.R
import android.widget.Toast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.browser.engine.BrowserUrlHelper
import com.example.browser.engine.DefaultBrowserHelper
import com.example.browser.engine.FazaBrowserLinkMode
import com.example.browser.model.AdBlockStats
import com.example.browser.model.BrowserHomepageMode
import com.example.browser.model.BrowserSettings
import com.example.browser.model.DownloadAccelerationMode
import com.example.browser.model.DownloadLocationMode
import com.example.browser.model.SearchEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowserSettingsOverlay(
    settings: BrowserSettings,
    adBlockStats: AdBlockStats,
    customBlockRuleCount: Int,
    onBack: () -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onUpdateHomepage: (BrowserHomepageMode, String?) -> Unit,
    onResetDefaultDownloadFolder: () -> Unit,
    onSetCustomDownloadFolder: (treeUri: String, displayName: String) -> Unit,
    onSetJavaScriptEnabled: (Boolean) -> Unit,
    onSetDesktopSiteDefault: (Boolean) -> Unit,
    onSetHttpsFirstEnabled: (Boolean) -> Unit,
    onSetSafeBrowsingEnabled: (Boolean) -> Unit,
    onSetAdBlockEnabled: (Boolean) -> Unit,
    onOpenCustomBlock: () -> Unit,
    onResetAdBlockStats: () -> Unit,
    onClearHistory: () -> Unit,
    onClearCacheAndCookies: () -> Unit,
    onClearAllData: () -> Unit,
    onSetDownloadAccelerationMode: (DownloadAccelerationMode) -> Unit = {},
    onSetParallelDownloadsEnabled: (Boolean) -> Unit = {},
    onSetMaxSimultaneousDownloads: (Int) -> Unit = {},
    onSetWifiOnlyDownloads: (Boolean) -> Unit = {},
    onSetShowDownloadSpeed: (Boolean) -> Unit = {},
    onSetShowRemainingTime: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var customHomepageInput by remember(settings.customHomepageUrl) {
        mutableStateOf(settings.customHomepageUrl)
    }
    var isSystemDefaultBrowser by remember {
        mutableStateOf(DefaultBrowserHelper.isFazaSystemDefaultBrowser(context))
    }
    var systemDefaultLabel by remember {
        mutableStateOf(DefaultBrowserHelper.getCurrentSystemDefaultBrowserLabel(context))
    }
    var preferredBrowserMode by remember {
        mutableStateOf(DefaultBrowserHelper.getPreferredMode(context))
    }

    fun refreshDefaultBrowserStatus() {
        isSystemDefaultBrowser = DefaultBrowserHelper.isFazaSystemDefaultBrowser(context)
        systemDefaultLabel = DefaultBrowserHelper.getCurrentSystemDefaultBrowserLabel(context)
        preferredBrowserMode = DefaultBrowserHelper.getPreferredMode(context)
    }

    val defaultBrowserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshDefaultBrowserStatus()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshDefaultBrowserStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val displayName = DocumentFile.fromTreeUri(context, uri)?.name
                ?: uri.lastPathSegment
                ?: "Custom Folder"
            onSetCustomDownloadFolder(uri.toString(), displayName)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("browser_settings_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BrowserOverlayTopBar(
                title = stringResource(R.string.browser_menu_settings),
                onBack = onBack
            )
            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally)
                    .testTag("browser_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "settings_default_browser") {
                    SettingsSectionCard(title = stringResource(R.string.browser_default_section_title)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (isSystemDefaultBrowser) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.Language
                                },
                                contentDescription = null,
                                tint = if (isSystemDefaultBrowser) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isSystemDefaultBrowser) {
                                    stringResource(R.string.browser_default_status_faza)
                                } else {
                                    stringResource(R.string.browser_default_status_other, systemDefaultLabel)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("browser_default_status_text")
                            )
                        }
                        Text(
                            text = stringResource(R.string.browser_default_choice_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = preferredBrowserMode == FazaBrowserLinkMode.USE_FAZA_BROWSER,
                                onClick = {
                                    DefaultBrowserHelper.setPreferredMode(
                                        context,
                                        FazaBrowserLinkMode.USE_FAZA_BROWSER
                                    )
                                    preferredBrowserMode = FazaBrowserLinkMode.USE_FAZA_BROWSER
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.browser_default_pref_faza_saved),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                label = { Text(stringResource(R.string.browser_default_use_faza)) },
                                modifier = Modifier.testTag("browser_choice_use_faza")
                            )
                            FilterChip(
                                selected = preferredBrowserMode == FazaBrowserLinkMode.USE_OTHER_BROWSER,
                                onClick = {
                                    DefaultBrowserHelper.setPreferredMode(
                                        context,
                                        FazaBrowserLinkMode.USE_OTHER_BROWSER
                                    )
                                    preferredBrowserMode = FazaBrowserLinkMode.USE_OTHER_BROWSER
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.browser_default_pref_other_saved),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                label = { Text(stringResource(R.string.browser_default_use_other)) },
                                modifier = Modifier.testTag("browser_choice_use_other")
                            )
                        }
                        if (isSystemDefaultBrowser) {
                            OutlinedButton(
                                onClick = {
                                    val manageIntent = android.content.Intent(
                                        android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS
                                    )
                                    runCatching {
                                        defaultBrowserLauncher.launch(manageIntent)
                                    }.onFailure {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.browser_default_system_unavailable),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.testTag("browser_default_manage_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.browser_default_manage_system_btn))
                            }
                        } else {
                            Button(
                                onClick = {
                                    val intent = DefaultBrowserHelper.createSystemDefaultBrowserIntent(context)
                                    if (intent != null) {
                                        runCatching {
                                            defaultBrowserLauncher.launch(intent)
                                        }.onFailure {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.browser_default_system_unavailable),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    } else {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.browser_default_system_unavailable),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.testTag("browser_default_set_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.browser_default_set_system_btn))
                            }
                        }
                    }
                }

                item(key = "settings_search_engine") {
                    SettingsSectionCard(title = stringResource(R.string.browser_settings_search_engine)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SearchEngine.entries.forEach { engine ->
                                FilterChip(
                                    selected = settings.searchEngine == engine,
                                    onClick = { onSelectSearchEngine(engine) },
                                    label = { Text(engine.displayName) },
                                    modifier = Modifier.testTag("browser_engine_chip_${engine.name}")
                                )
                            }
                        }
                    }
                }

                item(key = "settings_homepage") {
                    SettingsSectionCard(title = stringResource(R.string.browser_settings_homepage)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = settings.homepageMode == BrowserHomepageMode.FAZA_HOME,
                                onClick = { onUpdateHomepage(BrowserHomepageMode.FAZA_HOME, null) },
                                label = { Text(stringResource(R.string.browser_homepage_faza_home)) }
                            )
                            FilterChip(
                                selected = settings.homepageMode == BrowserHomepageMode.CUSTOM_URL,
                                onClick = { onUpdateHomepage(BrowserHomepageMode.CUSTOM_URL, customHomepageInput) },
                                label = { Text(stringResource(R.string.browser_homepage_custom_url)) }
                            )
                        }

                        if (settings.homepageMode == BrowserHomepageMode.CUSTOM_URL) {
                            Spacer(modifier = Modifier.size(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customHomepageInput,
                                    onValueChange = { customHomepageInput = it },
                                    singleLine = true,
                                    label = { Text(stringResource(R.string.browser_homepage_url_hint)) },
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        onUpdateHomepage(BrowserHomepageMode.CUSTOM_URL, customHomepageInput)
                                    }
                                ) {
                                    Text(stringResource(R.string.browser_action_save))
                                }
                            }
                        }
                    }
                }

                item(key = "settings_download_location") {
                    SettingsSectionCard(title = stringResource(R.string.browser_settings_downloads_title)) {
                        Text(
                            text = stringResource(R.string.browser_settings_download_acceleration),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.browser_settings_download_acceleration_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DownloadAccelerationMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.downloadAccelerationMode == mode,
                                    onClick = { onSetDownloadAccelerationMode(mode) },
                                    label = { Text(mode.displayName) },
                                    modifier = Modifier.testTag("browser_download_accel_${mode.name}")
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.browser_settings_parallel_downloads),
                            subtitle = stringResource(R.string.browser_settings_parallel_downloads_desc),
                            checked = settings.parallelDownloadsEnabled,
                            onCheckedChange = onSetParallelDownloadsEnabled,
                            testTag = "browser_switch_parallel_downloads"
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = stringResource(R.string.browser_settings_max_simultaneous),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 2, 3, 4, 5).forEach { count ->
                                FilterChip(
                                    selected = settings.maxSimultaneousDownloads == count,
                                    onClick = { onSetMaxSimultaneousDownloads(count) },
                                    label = { Text(count.toString()) },
                                    modifier = Modifier.testTag("browser_download_concurrency_$count")
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = stringResource(R.string.browser_settings_download_location),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(
                                R.string.browser_downloads_saved_in,
                                settings.resolvedDownloadLocationLabel
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { folderPickerLauncher.launch(null) },
                                modifier = Modifier.testTag("browser_choose_download_folder")
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.browser_choose_folder))
                            }
                            if (settings.downloadLocationMode == DownloadLocationMode.CUSTOM_FOLDER) {
                                OutlinedButton(onClick = onResetDefaultDownloadFolder) {
                                    Text(stringResource(R.string.browser_reset_default_folder))
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.browser_settings_wifi_only),
                            subtitle = stringResource(R.string.browser_settings_wifi_only_desc),
                            checked = settings.wifiOnlyDownloads,
                            onCheckedChange = onSetWifiOnlyDownloads,
                            testTag = "browser_switch_wifi_only"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.browser_settings_show_speed),
                            subtitle = stringResource(R.string.browser_settings_show_speed_desc),
                            checked = settings.showDownloadSpeed,
                            onCheckedChange = onSetShowDownloadSpeed,
                            testTag = "browser_switch_show_speed"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.browser_settings_show_eta),
                            subtitle = stringResource(R.string.browser_settings_show_eta_desc),
                            checked = settings.showRemainingTime,
                            onCheckedChange = onSetShowRemainingTime,
                            testTag = "browser_switch_show_eta"
                        )
                    }
                }

                item(key = "settings_browsing_preferences") {
                    SettingsSectionCard(title = stringResource(R.string.browser_settings_preferences)) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.browser_settings_javascript),
                            subtitle = stringResource(R.string.browser_settings_javascript_desc),
                            checked = settings.javaScriptEnabled,
                            onCheckedChange = onSetJavaScriptEnabled,
                            testTag = "browser_switch_javascript"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.browser_settings_desktop_default),
                            subtitle = stringResource(R.string.browser_settings_desktop_default_desc),
                            checked = settings.desktopSiteDefault,
                            onCheckedChange = onSetDesktopSiteDefault,
                            testTag = "browser_switch_desktop_default"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.browser_settings_https_first),
                            subtitle = stringResource(R.string.browser_settings_https_first_desc),
                            checked = settings.httpsFirstEnabled,
                            onCheckedChange = onSetHttpsFirstEnabled,
                            testTag = "browser_switch_https_first"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.browser_settings_safe_browsing),
                            subtitle = stringResource(R.string.browser_settings_safe_browsing_desc),
                            checked = settings.safeBrowsingEnabled,
                            onCheckedChange = onSetSafeBrowsingEnabled,
                            testTag = "browser_switch_safe_browsing"
                        )
                    }
                }

                item(key = "settings_ads_block") {
                    SettingsSectionCard(title = stringResource(R.string.browser_adblock_section_title)) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.browser_adblock_toggle_title),
                            subtitle = stringResource(R.string.browser_adblock_toggle_desc),
                            checked = settings.adBlockEnabled,
                            onCheckedChange = onSetAdBlockEnabled,
                            testTag = "browser_switch_ad_block"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Surface(
                            onClick = onOpenCustomBlock,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("browser_open_custom_block")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.browser_adblock_custom_block_title),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.browser_adblock_custom_block_subtitle,
                                            customBlockRuleCount
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item(key = "settings_ad_block_stats") {
                    SettingsSectionCard(title = stringResource(R.string.browser_adblock_stats_title)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdBlockStatTile(
                                    label = stringResource(R.string.browser_adblock_stat_ads),
                                    value = adBlockStats.totalAdsBlocked.toString(),
                                    testTag = "browser_stat_ads_blocked",
                                    modifier = Modifier.weight(1f)
                                )
                                AdBlockStatTile(
                                    label = stringResource(R.string.browser_adblock_stat_trackers),
                                    value = adBlockStats.trackersBlocked.toString(),
                                    testTag = "browser_stat_trackers_blocked",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdBlockStatTile(
                                    label = stringResource(R.string.browser_adblock_stat_popups),
                                    value = adBlockStats.popupsBlocked.toString(),
                                    testTag = "browser_stat_popups_blocked",
                                    modifier = Modifier.weight(1f)
                                )
                                AdBlockStatTile(
                                    label = stringResource(R.string.browser_adblock_stat_data_saved),
                                    value = BrowserUrlHelper.formatBytes(adBlockStats.estimatedDataSavedBytes),
                                    testTag = "browser_stat_data_saved",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        val hasAnyStats = adBlockStats.totalAdsBlocked > 0L ||
                            adBlockStats.trackersBlocked > 0L ||
                            adBlockStats.popupsBlocked > 0L ||
                            adBlockStats.estimatedDataSavedBytes > 0L
                        OutlinedButton(
                            onClick = onResetAdBlockStats,
                            enabled = hasAnyStats,
                            modifier = Modifier.testTag("browser_ad_block_reset_stats")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(stringResource(R.string.browser_adblock_reset_stats))
                        }
                    }
                }

                item(key = "settings_clear_data") {
                    SettingsSectionCard(title = stringResource(R.string.browser_settings_privacy_data)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onClearHistory,
                                modifier = Modifier.testTag("browser_settings_clear_history_btn")
                            ) {
                                Text(stringResource(R.string.browser_settings_clear_history))
                            }
                            OutlinedButton(
                                onClick = onClearCacheAndCookies,
                                modifier = Modifier.testTag("browser_settings_clear_cache_btn")
                            ) {
                                Text(stringResource(R.string.browser_settings_clear_cache_cookies))
                            }
                            Button(
                                onClick = onClearAllData,
                                modifier = Modifier.testTag("browser_settings_clear_all_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.browser_menu_clear_data))
                            }
                        }
                    }
                }

                item(key = "settings_safe_browsing_info") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.browser_privacy_info_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.browser_privacy_info_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun AdBlockStatTile(
    label: String,
    value: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
