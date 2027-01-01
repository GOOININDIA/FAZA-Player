package com.example

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.birthday.BirthdayCelebrationOverlay
import com.example.birthday.BirthdayLogic
import com.example.data.model.MainTab
import com.example.ui.components.FazaImageLoader
import com.example.ui.components.FazaQuickActionsSheet
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.LaunchIntroOverlay
import com.example.ui.components.ScreenPopUpContent
import com.example.ui.components.openExternalUrl
import com.example.ui.player.VideoPlayerScreen
import com.example.audio.FazaUiSoundEngine
import com.example.audio.UiSoundCue
import com.example.ui.screens.AboutUpdateScreen
import com.example.ui.screens.AppSettingsScreen
import com.example.ui.screens.AppSoundsSettingsScreen
import com.example.ui.screens.BuyMeACoffeeScreen
import com.example.ui.screens.CheckUpdateScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HwEngineScreen
import com.example.ui.screens.LookAndFeelScreen
import com.example.ui.screens.MeScreen
import com.example.ui.screens.PhotoResizeScreen
import com.example.ui.screens.PhotosScreen
import com.example.ui.screens.PlayerUiSettingsScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsUtilitiesScreen
import com.example.ui.screens.UpdateAvailablePopupDialog
import com.example.ui.screens.UtilityTool
import com.example.ui.screens.UtilityToolScreen
import com.example.ui.screens.WelcomePermissionScreen
import com.example.ui.screens.WhatsNewDialog
import com.example.ui.screens.WorkScreen
import com.example.ui.theme.FazaPlayerTheme
import com.example.doc.FazaDocViewModel
import com.example.statussaver.StatusSaverViewModel
import com.example.ui.doc.FazaDocScreen
import com.example.ui.statussaver.StatusSaverScreen
import com.example.ui.vault.PrivateVaultScreen
import com.example.util.ApkDownloadState
import com.example.util.AppLocaleManager
import com.example.util.AppUpdateDownloader
import com.example.viewmodel.FazaViewModel
import com.example.viewmodel.PrivateVaultViewModel
import com.example.editz.ui.FazaEditzHost
import com.example.editz.viewmodel.EditzEditorViewModel
import com.example.editz.viewmodel.EditzExportViewModel
import com.example.browser.engine.DefaultBrowserHelper
import com.example.browser.ui.FazaBrowserScreen
import com.example.browser.viewmodel.BrowserViewModel
import com.example.qr.ui.FazaQrScreen
import com.example.qr.viewmodel.QrViewModel
import com.example.music.viewmodel.FazaMusicViewModel
import com.example.music.ui.FazaMusicScreen
import com.example.music.ui.MusicMiniPlayerBar
import com.example.music.ui.MusicNowPlayingScreen
import com.example.extra.ui.FazaExtraHost
import com.example.extra.viewmodel.FazaExtraViewModel
import com.example.gprs.ui.FazaGprsHost
import com.example.gprs.viewmodel.FazaGprsViewModel
import com.example.emi.ui.FazaEmiCalculatorHost
import com.example.emi.viewmodel.EmiCalculatorViewModel
import com.example.ai.ui.FazaAiScreen
import com.example.ai.viewmodel.FazaAiViewModel
import com.example.widget.ToolsUtilitiesWidgetProvider
import dagger.hilt.android.AndroidEntryPoint

private enum class SettingsSubPage {
    NONE,
    PHOTOS,
    PHOTO_RESIZE,
    FAZA_EDITZ,
    FAZA_QR,
    FAZA_BROWSER,
    FAZA_MUSIC,
    FAZA_EXTRA,
    FAZA_GPRS,
    FAZA_EMI,
    FAZA_AI,
    STATUS_SAVER,
    FAZA_DOC,
    PRIVATE_VAULT,
    TOOLS_UTILITIES,
    UTILITY_CALENDAR,
    UTILITY_NORMAL_CALCULATOR,
    UTILITY_GST_CALCULATOR,
    UTILITY_AGE_CALCULATOR,
    LOOK_AND_FEEL,
    HW_ENGINE,
    PLAYER_UI,
    APP_SETTINGS,
    PROFILE_SETTINGS,
    APP_SOUNDS,
    ABOUT,
    BUY_ME_COFFEE,
    CHECK_UPDATE
}

private fun UtilityTool.toSubPage(): SettingsSubPage = when (this) {
    UtilityTool.CALENDAR -> SettingsSubPage.UTILITY_CALENDAR
    UtilityTool.NORMAL_CALCULATOR -> SettingsSubPage.UTILITY_NORMAL_CALCULATOR
    UtilityTool.GST_CALCULATOR -> SettingsSubPage.UTILITY_GST_CALCULATOR
    UtilityTool.AGE_CALCULATOR -> SettingsSubPage.UTILITY_AGE_CALCULATOR
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    companion object {
        @Volatile
        private var hasShownLaunchIntroInProcess = false
    }

    private val fazaViewModel: FazaViewModel by viewModels()
    private val privateVaultViewModel: PrivateVaultViewModel by viewModels()
    private val fazaDocViewModel: FazaDocViewModel by viewModels()
    private val statusSaverViewModel: StatusSaverViewModel by viewModels()
    private val editzEditorViewModel: EditzEditorViewModel by viewModels()
    private val editzExportViewModel: EditzExportViewModel by viewModels()
    private val qrViewModel: QrViewModel by viewModels()
    private val browserViewModel: BrowserViewModel by viewModels()
    private val musicViewModel: FazaMusicViewModel by viewModels()
    private val fazaExtraViewModel: FazaExtraViewModel by viewModels()
    private val fazaGprsViewModel: FazaGprsViewModel by viewModels()
    private val emiCalculatorViewModel: EmiCalculatorViewModel by viewModels()
    private val fazaAiViewModel: FazaAiViewModel by viewModels()
    private var openUtilityToolKey by mutableStateOf<String?>(null)
    private var openUtilityToolTrigger by mutableStateOf(0)
    private var pendingBrowserUrl by mutableStateOf<String?>(null)
    private var openBrowserTrigger by mutableStateOf(0)
    private var showLaunchIntro by mutableStateOf(false)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLocaleManager.syncDefaultLocale(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppLocaleManager.syncDefaultLocale(this)

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        if (!hasShownLaunchIntroInProcess && savedInstanceState == null && intent?.action != Intent.ACTION_VIEW) {
            hasShownLaunchIntroInProcess = true
            showLaunchIntro = true
        }

        setContent {
            FazaPlayerRoot(
                fazaViewModel = fazaViewModel,
                privateVaultViewModel = privateVaultViewModel,
                fazaDocViewModel = fazaDocViewModel,
                statusSaverViewModel = statusSaverViewModel,
                editzEditorViewModel = editzEditorViewModel,
                editzExportViewModel = editzExportViewModel,
                qrViewModel = qrViewModel,
                browserViewModel = browserViewModel,
                musicViewModel = musicViewModel,
                fazaExtraViewModel = fazaExtraViewModel,
                fazaGprsViewModel = fazaGprsViewModel,
                emiCalculatorViewModel = emiCalculatorViewModel,
                fazaAiViewModel = fazaAiViewModel,
                openUtilityToolKey = openUtilityToolKey,
                openUtilityToolTrigger = openUtilityToolTrigger,
                pendingBrowserUrl = pendingBrowserUrl,
                openBrowserTrigger = openBrowserTrigger,
                showLaunchIntro = showLaunchIntro,
                onLaunchIntroFinished = { showLaunchIntro = false }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        runCatching { fazaViewModel.syncDailyPlayTimeDate() }
        runCatching { fazaViewModel.checkForUpdatesIfStale() }
        runCatching { statusSaverViewModel.onAppForegrounded() }
    }

    override fun onStop() {
        super.onStop()
        runCatching { musicViewModel.onAppBackgrounded() }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        FazaImageLoader.trimMemory(level)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        runCatching {
            when (intent?.action) {
                Intent.ACTION_VIEW -> {
                    intent.data?.let { uri ->
                        if (DefaultBrowserHelper.isSafeIncomingWebUri(uri)) {
                            val forceFaza = intent.getBooleanExtra(DefaultBrowserHelper.EXTRA_FORCE_FAZA_BROWSER, false)
                            val preferred = DefaultBrowserHelper.getPreferredMode(this)
                            val isDefault = DefaultBrowserHelper.isFazaSystemDefaultBrowser(this)
                            if (forceFaza || preferred == com.example.browser.engine.FazaBrowserLinkMode.USE_FAZA_BROWSER || isDefault) {
                                pendingBrowserUrl = uri.toString()
                                openBrowserTrigger++
                            } else {
                                DefaultBrowserHelper.openUrl(this, uri.toString())
                            }
                        } else {
                            fazaViewModel.playExternalVideoUri(uri)
                        }
                    }
                }
                ToolsUtilitiesWidgetProvider.ACTION_OPEN_UTILITY_TOOL -> {
                    openUtilityToolKey = intent.getStringExtra(ToolsUtilitiesWidgetProvider.EXTRA_UTILITY_TOOL)
                        ?: ToolsUtilitiesWidgetProvider.TOOL_CALENDAR
                    openUtilityToolTrigger++
                }
            }
        }
    }
}

@Composable
private fun FazaPlayerRoot(
    fazaViewModel: FazaViewModel,
    privateVaultViewModel: PrivateVaultViewModel,
    fazaDocViewModel: FazaDocViewModel,
    statusSaverViewModel: StatusSaverViewModel,
    editzEditorViewModel: EditzEditorViewModel,
    editzExportViewModel: EditzExportViewModel,
    qrViewModel: QrViewModel,
    browserViewModel: BrowserViewModel,
    musicViewModel: FazaMusicViewModel,
    fazaExtraViewModel: FazaExtraViewModel,
    fazaGprsViewModel: FazaGprsViewModel,
    emiCalculatorViewModel: EmiCalculatorViewModel,
    fazaAiViewModel: FazaAiViewModel,
    openUtilityToolKey: String?,
    openUtilityToolTrigger: Int,
    pendingBrowserUrl: String?,
    openBrowserTrigger: Int,
    showLaunchIntro: Boolean,
    onLaunchIntroFinished: () -> Unit
) {
    val context = LocalContext.current
    val settings by fazaViewModel.settings.collectAsStateWithLifecycle()
    val folders by fazaViewModel.folders.collectAsStateWithLifecycle()
    val recentVideos by fazaViewModel.recentVideos.collectAsStateWithLifecycle()
    val isScanning by fazaViewModel.isScanning.collectAsStateWithLifecycle()
    val photoAlbums by fazaViewModel.photoAlbums.collectAsStateWithLifecycle()
    val isScanningPhotos by fazaViewModel.isScanningPhotos.collectAsStateWithLifecycle()
    val totalPhotoCount = remember(photoAlbums) { photoAlbums.sumOf { it.photoCount } }
    val hasVideoPermission by fazaViewModel.hasVideoPermission.collectAsStateWithLifecycle()
    val hasPhotoPermission by fazaViewModel.hasPhotoPermission.collectAsStateWithLifecycle()
    val photoAccessLevel by fazaViewModel.photoAccessLevel.collectAsStateWithLifecycle()
    val hasAutoRequestedPhotoPermission by fazaViewModel.hasAutoRequestedPhotoPermission.collectAsStateWithLifecycle()
    val activeSession by fazaViewModel.activeSession.collectAsStateWithLifecycle()
    val isOnline by fazaViewModel.isOnline.collectAsStateWithLifecycle()
    val updateInfo by fazaViewModel.updateInfo.collectAsStateWithLifecycle()
    val isCheckingUpdate by fazaViewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val showUpdatePopup by fazaViewModel.showUpdatePopup.collectAsStateWithLifecycle()
    val apkDownloadState by fazaViewModel.apkDownloadState.collectAsStateWithLifecycle()
    val showWhatsNewDialog by fazaViewModel.showWhatsNewDialog.collectAsStateWithLifecycle()
    var showBirthdayReplay by remember { mutableStateOf(false) }
    val shouldAutoShowBirthday = remember(
        settings.profile.dobIso,
        settings.profile.lastBirthdayCelebratedYear
    ) {
        BirthdayLogic.shouldAutoShowBirthday(
            dobIso = settings.profile.dobIso,
            lastCelebratedYear = settings.profile.lastBirthdayCelebratedYear
        )
    }
    val showBirthdayOverlay = showBirthdayReplay || (settings.onboardingCompleted && shouldAutoShowBirthday)

    val fazaDocState by fazaDocViewModel.uiState.collectAsStateWithLifecycle()
    val statusSaverState by statusSaverViewModel.uiState.collectAsStateWithLifecycle()
    val musicState by musicViewModel.uiState.collectAsStateWithLifecycle()
    val fazaAiState by fazaAiViewModel.uiState.collectAsStateWithLifecycle()

    val mainTabSaver = remember {
        Saver<MainTab, String>(
            save = { it.name },
            restore = { saved -> MainTab.entries.firstOrNull { it.name == saved } ?: MainTab.HOME }
        )
    }
    val subPageSaver = remember {
        Saver<SettingsSubPage, String>(
            save = { it.name },
            restore = { saved -> SettingsSubPage.entries.firstOrNull { it.name == saved } ?: SettingsSubPage.NONE }
        )
    }
    val aboutReturnSaver = remember {
        Saver<SettingsSubPage, String>(
            save = { it.name },
            restore = { saved -> SettingsSubPage.entries.firstOrNull { it.name == saved } ?: SettingsSubPage.ABOUT }
        )
    }

    var selectedTab by rememberSaveable(stateSaver = mainTabSaver) { mutableStateOf(settings.defaultStartTab) }
    var appliedInitialStartTab by rememberSaveable { mutableStateOf(false) }
    var activeSubPage by rememberSaveable(stateSaver = subPageSaver) { mutableStateOf(SettingsSubPage.NONE) }
    var checkUpdateReturnPage by rememberSaveable(stateSaver = aboutReturnSaver) { mutableStateOf(SettingsSubPage.ABOUT) }
    var utilityToolReturnPage by rememberSaveable(stateSaver = subPageSaver) { mutableStateOf(SettingsSubPage.NONE) }
    var showQuickActionsSheet by rememberSaveable { mutableStateOf(false) }
    var playerUiInitialTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var isVideoMiniPlayer by rememberSaveable { mutableStateOf(false) }
    var initialResizePhotoUri by rememberSaveable { mutableStateOf<String?>(null) }
    var initialResizePhotoUris by rememberSaveable { mutableStateOf<ArrayList<String>>(arrayListOf()) }

    LaunchedEffect(settings.defaultStartTab) {
        if (!appliedInitialStartTab && activeSubPage == SettingsSubPage.NONE && settings.defaultStartTab != MainTab.HOME) {
            selectedTab = settings.defaultStartTab
            appliedInitialStartTab = true
        }
    }

    LaunchedEffect(activeSession) {
        isVideoMiniPlayer = false
    }

    LaunchedEffect(openUtilityToolTrigger) {
        if (openUtilityToolTrigger > 0) {
            val targetTool = UtilityTool.fromWidgetKey(openUtilityToolKey) ?: UtilityTool.CALENDAR
            utilityToolReturnPage = SettingsSubPage.NONE
            activeSubPage = targetTool.toSubPage()
        }
    }

    LaunchedEffect(openBrowserTrigger) {
        val url = pendingBrowserUrl
        if (openBrowserTrigger > 0 && !url.isNullOrBlank()) {
            activeSubPage = SettingsSubPage.FAZA_BROWSER
            browserViewModel.openIncomingWebUrl(url)
        }
    }

    LaunchedEffect(apkDownloadState) {
        when (val state = apkDownloadState) {
            is ApkDownloadState.Completed -> {
                Toast.makeText(
                    context,
                    context.getString(R.string.github_update_complete_toast),
                    Toast.LENGTH_LONG
                ).show()
            }
            is ApkDownloadState.Failed -> {
                Toast.makeText(
                    context,
                    state.errorMessage,
                    Toast.LENGTH_LONG
                ).show()
            }
            else -> Unit
        }
    }

    FazaPlayerTheme(
        themeMode = settings.themeMode,
        accentPreset = settings.accentPreset,
        accentColorSource = settings.accentColorSource,
        customAccentArgb = settings.customAccentArgb
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val rootDestinationKey = if (!settings.onboardingCompleted) {
                    "ONBOARDING"
                } else {
                    activeSubPage.name
                }
                ScreenPopUpContent(
                    targetState = rootDestinationKey,
                    modifier = Modifier.fillMaxSize(),
                    label = "root_screen_pop_up"
                ) { destinationKey ->
                    val currentSubPage = remember(destinationKey) {
                        SettingsSubPage.entries.firstOrNull { it.name == destinationKey }
                            ?: SettingsSubPage.NONE
                    }
                    when {
                        // First-time Welcome & Permission Flow
                        destinationKey == "ONBOARDING" -> {
                            WelcomePermissionScreen(
                                hasVideoPermission = hasVideoPermission,
                                onPermissionResult = fazaViewModel::refreshPermissionAndScan,
                                onAddSafFolder = fazaViewModel::addSafFolder,
                                onFinishOnboarding = fazaViewModel::completeOnboarding
                            )
                        }

                        // Settings, Photos & Tool Sub-Screens
                        currentSubPage != SettingsSubPage.NONE -> {
                            when (currentSubPage) {
                        SettingsSubPage.PHOTOS -> PhotosScreen(
                            albums = photoAlbums,
                            isScanning = isScanningPhotos,
                            hasPhotoPermission = hasPhotoPermission,
                            photoAccessLevel = photoAccessLevel,
                            photosSettings = settings.photosSettings,
                            hasAutoRequestedPermission = hasAutoRequestedPhotoPermission,
                            onMarkAutoRequestedPermission = fazaViewModel::markAutoRequestedPhotoPermission,
                            onUpdatePhotosSettings = fazaViewModel::updatePhotosSettings,
                            onSyncIfNeeded = fazaViewModel::syncPhotosIfNeeded,
                            onRefreshScan = fazaViewModel::refreshPhotoPermissionAndScan,
                            onPickPhotos = fazaViewModel::addPickedPhotos,
                            onRemovePickedPhoto = fazaViewModel::removePickedPhoto,
                            onRemovePickedPhotos = fazaViewModel::removePickedPhotos,
                            onAddSafFolder = fazaViewModel::addPhotoSafFolder,
                            onRemoveSafFolder = fazaViewModel::removePhotoSafFolder,
                            onRemoveSafFolders = fazaViewModel::removePhotoSafFolders,
                            onOpenVideos = {
                                selectedTab = MainTab.HOME
                                activeSubPage = SettingsSubPage.NONE
                            },
                            onEditPhoto = { uriString ->
                                initialResizePhotoUri = uriString
                                initialResizePhotoUris = arrayListOf(uriString)
                                activeSubPage = SettingsSubPage.PHOTO_RESIZE
                            },
                            onEditPhotos = { uriStrings ->
                                initialResizePhotoUri = uriStrings.firstOrNull()
                                initialResizePhotoUris = ArrayList(uriStrings)
                                activeSubPage = SettingsSubPage.PHOTO_RESIZE
                            },
                            onHidePhoto = { photo ->
                                val parsedUri = runCatching { android.net.Uri.parse(photo.uriString) }.getOrNull()
                                if (parsedUri != null && privateVaultViewModel.uiState.value.lockState == com.example.vault.VaultLockState.UNLOCKED) {
                                    privateVaultViewModel.importUris(listOf(parsedUri)) {
                                        fazaViewModel.refreshPhotoPermissionAndScan()
                                    }
                                    android.widget.Toast.makeText(context, "Hiding photo in Private Vault…", android.widget.Toast.LENGTH_SHORT).show()
                                } else {
                                    android.widget.Toast.makeText(context, "Unlock Private Vault to hide photos", android.widget.Toast.LENGTH_SHORT).show()
                                    activeSubPage = SettingsSubPage.PRIVATE_VAULT
                                }
                            },
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.STATUS_SAVER -> StatusSaverScreen(
                            viewModel = statusSaverViewModel,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.PHOTO_RESIZE -> PhotoResizeScreen(
                            initialPhotoUri = initialResizePhotoUri?.let { runCatching { android.net.Uri.parse(it) }.getOrNull() },
                            initialPhotoUris = initialResizePhotoUris.mapNotNull { runCatching { android.net.Uri.parse(it) }.getOrNull() },
                            onPhotoSaved = { fazaViewModel.refreshPhotoPermissionAndScan() },
                            onClose = {
                                initialResizePhotoUri = null
                                initialResizePhotoUris = arrayListOf()
                                activeSubPage = SettingsSubPage.NONE
                            }
                        )

                        SettingsSubPage.FAZA_EDITZ -> FazaEditzHost(
                            editorViewModel = editzEditorViewModel,
                            exportViewModel = editzExportViewModel,
                            onBackToWork = {
                                fazaViewModel.refreshPhotoPermissionAndScan()
                                activeSubPage = SettingsSubPage.NONE
                            }
                        )

                        SettingsSubPage.FAZA_QR -> FazaQrScreen(
                            viewModel = qrViewModel,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.FAZA_BROWSER -> FazaBrowserScreen(
                            viewModel = browserViewModel,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.FAZA_MUSIC -> FazaMusicScreen(
                            viewModel = musicViewModel,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.FAZA_EXTRA -> FazaExtraHost(
                            viewModel = fazaExtraViewModel,
                            onBackToWork = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.FAZA_GPRS -> FazaGprsHost(
                            viewModel = fazaGprsViewModel,
                            onBackToWork = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.FAZA_EMI -> FazaEmiCalculatorHost(
                            viewModel = emiCalculatorViewModel,
                            onBackToWork = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.FAZA_AI -> FazaAiScreen(
                            uiState = fazaAiState,
                            onSaveApiConfig = fazaAiViewModel::saveApiConfiguration,
                            onClearApiKey = fazaAiViewModel::clearApiKey,
                            onSelectMode = fazaAiViewModel::selectMode,
                            onSendMessage = fazaAiViewModel::sendMessage,
                            onStopGeneration = fazaAiViewModel::stopGeneration,
                            onRetry = fazaAiViewModel::retryLastPrompt,
                            onDismissError = fazaAiViewModel::dismissError,
                            onNewChat = fazaAiViewModel::startNewChat,
                            onClearConversation = fazaAiViewModel::clearConversation,
                            onSelectSession = fazaAiViewModel::selectSession,
                            onDeleteSession = fazaAiViewModel::deleteSession,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.FAZA_DOC -> FazaDocScreen(
                            viewModel = fazaDocViewModel,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.PRIVATE_VAULT -> PrivateVaultScreen(
                            viewModel = privateVaultViewModel,
                            onPublicMediaChanged = {
                                fazaViewModel.refreshPermissionAndScan()
                            },
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.TOOLS_UTILITIES -> ToolsUtilitiesScreen(
                            initialTool = null,
                            calendarFilter = settings.profileCalendarFilter,
                            isOnline = isOnline,
                            onSelectCalendarFilter = fazaViewModel::setProfileCalendarFilter,
                            onOpenTool = { tool ->
                                utilityToolReturnPage = SettingsSubPage.TOOLS_UTILITIES
                                activeSubPage = tool.toSubPage()
                            },
                            onBack = {
                                utilityToolReturnPage = SettingsSubPage.NONE
                                activeSubPage = SettingsSubPage.NONE
                            }
                        )

                        SettingsSubPage.UTILITY_CALENDAR -> UtilityToolScreen(
                            tool = UtilityTool.CALENDAR,
                            calendarFilter = settings.profileCalendarFilter,
                            isOnline = isOnline,
                            onSelectCalendarFilter = fazaViewModel::setProfileCalendarFilter,
                            onBack = { activeSubPage = utilityToolReturnPage }
                        )

                        SettingsSubPage.UTILITY_NORMAL_CALCULATOR -> UtilityToolScreen(
                            tool = UtilityTool.NORMAL_CALCULATOR,
                            calendarFilter = settings.profileCalendarFilter,
                            isOnline = isOnline,
                            onSelectCalendarFilter = fazaViewModel::setProfileCalendarFilter,
                            onBack = { activeSubPage = utilityToolReturnPage }
                        )

                        SettingsSubPage.UTILITY_GST_CALCULATOR -> UtilityToolScreen(
                            tool = UtilityTool.GST_CALCULATOR,
                            calendarFilter = settings.profileCalendarFilter,
                            isOnline = isOnline,
                            onSelectCalendarFilter = fazaViewModel::setProfileCalendarFilter,
                            onBack = { activeSubPage = utilityToolReturnPage }
                        )

                        SettingsSubPage.UTILITY_AGE_CALCULATOR -> UtilityToolScreen(
                            tool = UtilityTool.AGE_CALCULATOR,
                            calendarFilter = settings.profileCalendarFilter,
                            isOnline = isOnline,
                            onSelectCalendarFilter = fazaViewModel::setProfileCalendarFilter,
                            onBack = { activeSubPage = utilityToolReturnPage }
                        )

                        SettingsSubPage.LOOK_AND_FEEL -> LookAndFeelScreen(
                            settings = settings,
                            onSetThemeMode = fazaViewModel::setThemeMode,
                            onSetAccentPreset = fazaViewModel::setAccentPreset,
                            onSetDynamicWallpaperAccent = fazaViewModel::setDynamicWallpaperAccent,
                            onSetCustomAccentColor = fazaViewModel::setCustomAccentColor,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.HW_ENGINE -> HwEngineScreen(
                            hwSettings = settings.hwSettings,
                            onUpdateHwSettings = fazaViewModel::updateHwSettings,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.PLAYER_UI -> PlayerUiSettingsScreen(
                            playerUi = settings.playerUi,
                            breakSettings = settings.breakSettings,
                            initialTabIndex = playerUiInitialTabIndex,
                            onUpdatePlayerUi = fazaViewModel::updatePlayerUi,
                            onUpdateBreakSettings = fazaViewModel::updateBreakSettings,
                            onSelectChannelIconPng = fazaViewModel::saveChannelIconPng,
                            onResetChannelIcon = fazaViewModel::resetChannelIcon,
                            continueVideoPlaying = settings.continueVideoPlaying,
                            onSetContinueVideoPlaying = fazaViewModel::setContinueVideoPlaying,
                            continueVideoDuringCall = settings.continueVideoDuringCall,
                            onSetContinueVideoDuringCall = fazaViewModel::setContinueVideoDuringCall,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.APP_SETTINGS -> {
                            AppSettingsScreen(
                                settings = settings,
                                recentVideoCount = recentVideos.size,
                                onSetAutoCheckUpdates = fazaViewModel::setAutoCheckUpdates,
                                onSetDefaultStartTab = fazaViewModel::setDefaultStartTab,
                                onSetNewTagPeriodDays = fazaViewModel::setNewTagPeriodDays,
                                onSetContinueVideoPlaying = fazaViewModel::setContinueVideoPlaying,
                                onRescanAllLibraries = {
                                    fazaViewModel.refreshPermissionAndScan()
                                    fazaViewModel.refreshPhotoPermissionAndScan()
                                },
                                onClearVideoHistory = fazaViewModel::clearPlaybackHistory,
                                onResetAppSettings = fazaViewModel::resetGeneralAppSettings,
                                onOpenSoundsSettings = { activeSubPage = SettingsSubPage.APP_SOUNDS },
                                onBack = { activeSubPage = SettingsSubPage.NONE }
                            )
                        }

                        SettingsSubPage.PROFILE_SETTINGS -> ProfileSettingsScreen(
                            profile = settings.profile,
                            onSaveProfileName = fazaViewModel::setProfileName,
                            onSaveDob = fazaViewModel::saveProfileDob,
                            onOpenBirthdayCelebration = {
                                showBirthdayReplay = true
                            },
                            onExportProfileBackup = fazaViewModel::exportDobBackup,
                            onRestoreProfileBackup = fazaViewModel::restoreDobBackup,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.APP_SOUNDS -> AppSoundsSettingsScreen(
                            settings = settings,
                            onSetSoundEffectsEnabled = fazaViewModel::setSoundEffectsEnabled,
                            onSetMuteInSilentAndDnd = fazaViewModel::setMuteSoundEffectsInSilentOrDnd,
                            onSetSoundEffectsVolume = fazaViewModel::setSoundEffectsVolume,
                            onBack = { activeSubPage = SettingsSubPage.APP_SETTINGS }
                        )

                        SettingsSubPage.ABOUT -> AboutUpdateScreen(
                            onOpenBuyMeCoffee = { activeSubPage = SettingsSubPage.BUY_ME_COFFEE },
                            onOpenCheckUpdate = {
                                checkUpdateReturnPage = SettingsSubPage.ABOUT
                                activeSubPage = SettingsSubPage.CHECK_UPDATE
                            },
                            onOpenWhatsNew = fazaViewModel::openWhatsNewManually,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.BUY_ME_COFFEE -> BuyMeACoffeeScreen(
                            onBack = { activeSubPage = SettingsSubPage.ABOUT }
                        )

                        SettingsSubPage.CHECK_UPDATE -> CheckUpdateScreen(
                            updateInfo = updateInfo,
                            isChecking = isCheckingUpdate,
                            apkDownloadState = apkDownloadState,
                            onCheckUpdates = { fazaViewModel.checkForUpdates(showPopupIfAvailable = false) },
                            onStartDirectDownload = { url, fileName, version ->
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.github_update_started_toast),
                                    Toast.LENGTH_SHORT
                                ).show()
                                fazaViewModel.startDirectApkDownload(url, fileName, version)
                            },
                            onCancelDirectDownload = fazaViewModel::cancelApkDownload,
                            onOpenDownloads = {
                                if (!AppUpdateDownloader.openDownloadsFolder(context)) {
                                    openExternalUrl(
                                        context,
                                        updateInfo?.releaseUrl ?: com.example.data.repository.UpdateRepository.OFFICIAL_GITHUB_LATEST_RELEASE
                                    )
                                }
                            },
                            onBack = { activeSubPage = checkUpdateReturnPage }
                        )

                        SettingsSubPage.NONE -> Unit
                    }
                }

                // Main 4-Tab Experience with Swipeable HorizontalPager & Sliding Floating Bottom Navigation Bar
                else -> {
                    val tabs = MainTab.entries
                    val pagerState = rememberPagerState(
                        initialPage = selectedTab.ordinal,
                        pageCount = { tabs.size }
                    )
                    val coroutineScope = rememberCoroutineScope()

                    LaunchedEffect(pagerState.settledPage) {
                        val pageTab = tabs[pagerState.settledPage]
                        if (selectedTab != pageTab) {
                            selectedTab = pageTab
                            appliedInitialStartTab = true
                        }
                    }

                    LaunchedEffect(selectedTab) {
                        if (!pagerState.isScrollInProgress && pagerState.currentPage != selectedTab.ordinal) {
                            pagerState.scrollToPage(selectedTab.ordinal)
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        val density = LocalDensity.current
                        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        val fontScaleExtraDp = ((density.fontScale - 1f).coerceAtLeast(0f) * 20f).dp
                        val bottomPadding = remember(navBarBottom, fontScaleExtraDp) {
                            PaddingValues(bottom = navBarBottom + 86.dp + fontScaleExtraDp)
                        }
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 0,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            when (tabs[page]) {
                                MainTab.HOME -> HomeScreen(
                                    folders = folders,
                                    isScanning = isScanning,
                                    hasVideoPermission = hasVideoPermission,
                                    onRefreshScan = fazaViewModel::refreshPermissionAndScan,
                                    onAddSafFolder = fazaViewModel::addSafFolder,
                                    onRemoveSafFolder = fazaViewModel::removeSafFolder,
                                    onRemoveSafFolders = fazaViewModel::removeSafFolders,
                                    onPlayFolderVideo = { folder, index ->
                                        isVideoMiniPlayer = false
                                        fazaViewModel.playVideoFromFolder(folder, index)
                                    },
                                    onPlaySelectedVideos = { selectedVideos ->
                                        isVideoMiniPlayer = false
                                        fazaViewModel.playSelectedVideos(selectedVideos)
                                    },
                                    onPickSingleVideo = { uri ->
                                        isVideoMiniPlayer = false
                                        fazaViewModel.playExternalVideoUri(uri)
                                    },
                                    onOpenPhotos = {
                                        fazaViewModel.syncPhotosIfNeeded()
                                        activeSubPage = SettingsSubPage.PHOTOS
                                    },
                                    onOpenPrivateVault = {
                                        activeSubPage = SettingsSubPage.PRIVATE_VAULT
                                    },
                                    photoCount = totalPhotoCount,
                                    hasActiveVideoSession = activeSession != null,
                                    continueVideoPlaying = settings.continueVideoPlaying,
                                    onContinuePlaying = {
                                        when {
                                            activeSession != null -> {
                                                isVideoMiniPlayer = false
                                            }
                                            recentVideos.isNotEmpty() -> {
                                                isVideoMiniPlayer = false
                                                fazaViewModel.playRecentVideo(recentVideos.first())
                                            }
                                            else -> {
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.home_no_recent_video),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                    newTagPeriodDays = settings.newTagPeriodDays,
                                    seenNewVideoKeys = settings.seenNewVideoKeys,
                                    seenNewFolderKeys = settings.seenNewFolderKeys,
                                    onMarkFolderOpened = fazaViewModel::markFolderOpened,
                                    onSetNewTagPeriodDays = fazaViewModel::setNewTagPeriodDays,
                                    bottomContentPadding = bottomPadding
                                )

                                MainTab.WORK -> WorkScreen(
                                    docCount = fazaDocState.documents.size,
                                    photoCount = totalPhotoCount,
                                    statusCount = statusSaverState.items.size,
                                    calendarFilter = settings.profileCalendarFilter,
                                    onOpenFazaDoc = {
                                        fazaDocViewModel.openLibrary()
                                        activeSubPage = SettingsSubPage.FAZA_DOC
                                    },
                                    onOpenResizePhoto = {
                                        activeSubPage = SettingsSubPage.PHOTO_RESIZE
                                    },
                                    onOpenPrivateVault = {
                                        activeSubPage = SettingsSubPage.PRIVATE_VAULT
                                    },
                                    onOpenPhotos = {
                                        fazaViewModel.syncPhotosIfNeeded()
                                        activeSubPage = SettingsSubPage.PHOTOS
                                    },
                                    onOpenStatusSaver = {
                                        activeSubPage = SettingsSubPage.STATUS_SAVER
                                    },
                                    onOpenUtilityTool = { tool ->
                                        utilityToolReturnPage = SettingsSubPage.NONE
                                        activeSubPage = tool.toSubPage()
                                    },
                                    onOpenFazaEditz = {
                                        activeSubPage = SettingsSubPage.FAZA_EDITZ
                                    },
                                    onOpenFazaQr = {
                                        activeSubPage = SettingsSubPage.FAZA_QR
                                    },
                                    onOpenFazaBrowser = {
                                        activeSubPage = SettingsSubPage.FAZA_BROWSER
                                    },
                                    onOpenFazaMusic = {
                                        activeSubPage = SettingsSubPage.FAZA_MUSIC
                                    },
                                    onOpenFazaExtra = {
                                        activeSubPage = SettingsSubPage.FAZA_EXTRA
                                    },
                                    onOpenFazaGprs = {
                                        activeSubPage = SettingsSubPage.FAZA_GPRS
                                    },
                                    onOpenEmiCalculator = {
                                        activeSubPage = SettingsSubPage.FAZA_EMI
                                    },
                                    fazaAiUiState = fazaAiState,
                                    onFazaAiSaveConfig = fazaAiViewModel::saveApiConfiguration,
                                    onFazaAiClearKey = fazaAiViewModel::clearApiKey,
                                    onFazaAiSelectMode = fazaAiViewModel::selectMode,
                                    onFazaAiSendMessage = fazaAiViewModel::sendMessage,
                                    onFazaAiStopGeneration = fazaAiViewModel::stopGeneration,
                                    onFazaAiRetry = fazaAiViewModel::retryLastPrompt,
                                    onFazaAiDismissError = fazaAiViewModel::dismissError,
                                    onFazaAiNewChat = fazaAiViewModel::startNewChat,
                                    onFazaAiClearConversation = fazaAiViewModel::clearConversation,
                                    onFazaAiSelectSession = fazaAiViewModel::selectSession,
                                    onFazaAiDeleteSession = fazaAiViewModel::deleteSession,
                                    onOpenFazaAiFullScreen = {
                                        activeSubPage = SettingsSubPage.FAZA_AI
                                    },
                                    bottomContentPadding = bottomPadding
                                )

                                MainTab.ME -> MeScreenHost(
                                    fazaViewModel = fazaViewModel,
                                    profile = settings.profile,
                                    folderCount = folders.size,
                                    bottomContentPadding = bottomPadding
                                )

                                MainTab.SETTING -> SettingsScreen(
                                    settings = settings,
                                    onOpenLookAndFeel = {
                                        activeSubPage = SettingsSubPage.LOOK_AND_FEEL
                                    },
                                    onOpenHwEngine = {
                                        activeSubPage = SettingsSubPage.HW_ENGINE
                                    },
                                    onOpenPlayerUiSettings = {
                                        playerUiInitialTabIndex = 0
                                        activeSubPage = SettingsSubPage.PLAYER_UI
                                    },
                                    onOpenAppSettings = {
                                        activeSubPage = SettingsSubPage.APP_SETTINGS
                                    },
                                    onOpenProfileSettings = {
                                        activeSubPage = SettingsSubPage.PROFILE_SETTINGS
                                    },
                                    onOpenAbout = { activeSubPage = SettingsSubPage.ABOUT },
                                    bottomContentPadding = bottomPadding
                                )
                            }
                        }

                        if (activeSubPage == SettingsSubPage.NONE) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 78.dp)
                            ) {
                                MusicMiniPlayerBar(
                                    currentTrack = musicState.currentTrack,
                                    isPlaying = musicState.isPlaying,
                                    currentPositionMs = musicState.currentPositionMs,
                                    durationMs = musicState.durationMs,
                                    onTogglePlayPause = musicViewModel::togglePlayPause,
                                    onSkipNext = musicViewModel::playNext,
                                    onClickBar = { musicViewModel.setShowNowPlayingSheet(true) },
                                    onClose = musicViewModel::clearMiniPlayer
                                )
                            }
                        }

                        val currentTargetTab by remember(tabs) {
                            derivedStateOf { tabs[pagerState.targetPage] }
                        }
                        FloatingBottomNavBar(
                            selectedTab = currentTargetTab,
                            onSelectTab = { tab ->
                                if (tab != currentTargetTab) {
                                    FazaUiSoundEngine.play(context, settings, UiSoundCue.TAP)
                                }
                                appliedInitialStartTab = true
                                selectedTab = tab
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        page = tab.ordinal,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            },
                            onQuickActionClick = {
                                FazaUiSoundEngine.play(context, settings, UiSoundCue.TAP)
                                showQuickActionsSheet = true
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )

                        if (showQuickActionsSheet && activeSubPage == SettingsSubPage.NONE) {
                            FazaQuickActionsSheet(
                                onDismiss = { showQuickActionsSheet = false },
                                onOpenFazaDoc = { activeSubPage = SettingsSubPage.FAZA_DOC },
                                onOpenResizePhoto = { activeSubPage = SettingsSubPage.PHOTO_RESIZE },
                                onOpenFazaEditz = { activeSubPage = SettingsSubPage.FAZA_EDITZ },
                                onOpenFazaMusic = { activeSubPage = SettingsSubPage.FAZA_MUSIC },
                                onOpenEmiCalculator = { activeSubPage = SettingsSubPage.FAZA_EMI },
                                onOpenLookAndFeel = { activeSubPage = SettingsSubPage.LOOK_AND_FEEL }
                            )
                        }
                    }
                }
            }
                }

                // Active Media3 Video Player (Fullscreen OR Draggable Floating Corner Mini-Player)
                val currentSession = activeSession
                if (currentSession != null) {
                    VideoPlayerHost(
                        fazaViewModel = fazaViewModel,
                        session = currentSession,
                        settings = settings,
                        isMiniPlayer = isVideoMiniPlayer,
                        onSetMiniPlayer = { isVideoMiniPlayer = it },
                        onClose = {
                            isVideoMiniPlayer = false
                            fazaViewModel.closePlayer()
                        }
                    )
                }

                if (musicState.showNowPlayingSheet) {
                    MusicNowPlayingScreen(
                        viewModel = musicViewModel,
                        onDismiss = { musicViewModel.setShowNowPlayingSheet(false) }
                    )
                }
            }

            // Automatic Update Available Notification Popup
            val availableUpdate = updateInfo
            if (showUpdatePopup && availableUpdate != null && availableUpdate.isUpdateAvailable) {
                UpdateAvailablePopupDialog(
                    updateInfo = availableUpdate,
                    apkDownloadState = apkDownloadState,
                    onDownloadNow = {
                        val directUrl = availableUpdate.apkDownloadUrl
                        if (directUrl != null) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.github_update_started_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                            fazaViewModel.startDirectApkDownload(
                                downloadUrl = directUrl,
                                fileName = availableUpdate.apkAssetName,
                                versionName = availableUpdate.latestVersionName
                            )
                        } else {
                            fazaViewModel.dismissUpdatePopup()
                            openExternalUrl(context, availableUpdate.releaseUrl)
                        }
                    },
                    onCancelDownload = fazaViewModel::cancelApkDownload,
                    onOpenDownloads = {
                        if (!AppUpdateDownloader.openDownloadsFolder(context)) {
                            openExternalUrl(context, availableUpdate.releaseUrl)
                        }
                    },
                    onLater = fazaViewModel::dismissUpdatePopup
                )
            }

            // Post-Update What's New Screen / Dialog (shown once per version upgrade)
            if (showWhatsNewDialog) {
                WhatsNewDialog(onDismiss = fazaViewModel::dismissWhatsNew)
            }

            // One-time Launch Intro Animation shown only when the user opens the application
            if (showLaunchIntro) {
                LaunchIntroOverlay(onFinished = onLaunchIntroFinished)
            }

            // Automatic once-per-year Birthday Celebration (or manual replay on birthday)
            if (showBirthdayOverlay && !showLaunchIntro && !showWhatsNewDialog) {
                val todayDob = remember { BirthdayLogic.currentToday() }
                val turningAge = remember(settings.profile.dobIso, todayDob) {
                    BirthdayLogic.ageOnDate(settings.profile.dobIso, todayDob)
                }
                BirthdayCelebrationOverlay(
                    userName = settings.profile.displayName,
                    turningAge = turningAge,
                    onDismiss = {
                        showBirthdayReplay = false
                        fazaViewModel.markBirthdayCelebrated(todayDob.year)
                    }
                )
            }
        }
    }
}

@Composable
private fun MeScreenHost(
    fazaViewModel: FazaViewModel,
    profile: com.example.data.model.UserProfile,
    folderCount: Int,
    bottomContentPadding: PaddingValues
) {
    LaunchedEffect(Unit) {
        fazaViewModel.syncDailyPlayTimeDate()
    }
    val watchedCount by fazaViewModel.watchedCount.collectAsStateWithLifecycle()
    val totalWatchedMs by fazaViewModel.totalWatchedMs.collectAsStateWithLifecycle()
    MeScreen(
        profile = profile,
        watchedCount = watchedCount,
        folderCount = folderCount,
        totalWatchedMs = totalWatchedMs,
        onSelectProfilePhoto = fazaViewModel::saveProfilePhoto,
        onRemoveProfilePhoto = fazaViewModel::removeProfilePhoto,
        onSelectProfileEmoji = fazaViewModel::selectProfileEmoji,
        onSelectProfileEmojiTone = fazaViewModel::selectProfileEmojiTone,
        bottomContentPadding = bottomContentPadding
    )
}

@Composable
private fun VideoPlayerHost(
    fazaViewModel: FazaViewModel,
    session: com.example.viewmodel.PlaybackSession,
    settings: com.example.data.model.AppSettings,
    isMiniPlayer: Boolean,
    onSetMiniPlayer: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    VideoPlayerScreen(
        session = session,
        playerUi = settings.playerUi,
        breakSettings = settings.breakSettings,
        hwSettings = settings.hwSettings,
        isMiniPlayer = isMiniPlayer,
        onSetMiniPlayer = onSetMiniPlayer,
        gestureTutorialCompleted = settings.gestureTutorialCompleted,
        onCompleteGestureTutorial = fazaViewModel::completeGestureTutorial,
        videoEqualizer = settings.videoEqualizer,
        onUpdateVideoEqualizer = fazaViewModel::updateVideoEqualizer,
        continueVideoPlaying = settings.continueVideoPlaying,
        continueVideoDuringCall = settings.continueVideoDuringCall,
        onAddPlayTime = fazaViewModel::addDailyPlayTime,
        onRecordProgress = fazaViewModel::recordPlaybackProgress,
        onSelectSubtitleStyle = fazaViewModel::setSubtitleStyle,
        onClose = onClose
    )
}
