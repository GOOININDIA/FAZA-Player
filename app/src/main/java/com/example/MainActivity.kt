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
import com.example.appcheck.configureAppCheck
import com.example.data.model.MainTab
import com.example.music.MusicPlaybackService
import com.example.ui.components.FazaImageLoader
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.LaunchIntroOverlay
import com.example.ui.components.MusicMiniPlayerBar
import com.example.ui.components.MusicNowPlayingSheet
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
import com.example.ui.screens.LocalMusicScreen
import com.example.ui.screens.LookAndFeelScreen
import com.example.ui.screens.MeScreen
import com.example.ui.screens.PhotoResizeScreen
import com.example.ui.screens.PhotosScreen
import com.example.ui.screens.PlayerUiSettingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsUtilitiesScreen
import com.example.ui.screens.UpdateAvailablePopupDialog
import com.example.ui.screens.UtilityTool
import com.example.ui.screens.WelcomePermissionScreen
import com.example.ui.screens.WhatsNewDialog
import com.example.ui.screens.WorkScreen
import com.example.ui.theme.FazaPlayerTheme
import com.example.doc.FazaDocViewModel
import com.example.editor.FazaEditorViewModel
import com.example.statussaver.StatusSaverViewModel
import com.example.train.FazaTrainViewModel
import com.example.ui.doc.FazaDocScreen
import com.example.ui.editor.FazaEditorHostScreen
import com.example.ui.statussaver.StatusSaverScreen
import com.example.ui.statussaver.WhatsAppStatusGreen
import com.example.ui.statussaver.WhatsAppStatusRingIcon
import com.example.ui.train.FazaTrainScreen
import com.example.ui.vault.PrivateVaultScreen
import com.example.util.ApkDownloadState
import com.example.util.AppLocaleManager
import com.example.util.AppUpdateDownloader
import com.example.viewmodel.FazaViewModel
import com.example.viewmodel.MusicViewModel
import com.example.viewmodel.PrivateVaultViewModel
import com.example.widget.ToolsUtilitiesWidgetProvider

private enum class SettingsSubPage {
    NONE,
    LOCAL_MUSIC,
    PHOTOS,
    PHOTO_RESIZE,
    FAZA_EDITOR,
    STATUS_SAVER,
    FAZA_DOC,
    FAZA_TRAIN,
    PRIVATE_VAULT,
    TOOLS_UTILITIES,
    LOOK_AND_FEEL,
    HW_ENGINE,
    PLAYER_UI,
    APP_SETTINGS,
    APP_SOUNDS,
    ABOUT,
    BUY_ME_COFFEE,
    CHECK_UPDATE
}

class MainActivity : ComponentActivity() {

    companion object {
        @Volatile
        private var hasShownLaunchIntroInProcess = false
    }

    private val fazaViewModel: FazaViewModel by viewModels()
    private val musicViewModel: MusicViewModel by viewModels()
    private val privateVaultViewModel: PrivateVaultViewModel by viewModels()
    private val fazaDocViewModel: FazaDocViewModel by viewModels()
    private val fazaEditorViewModel: FazaEditorViewModel by viewModels()
    private val statusSaverViewModel: StatusSaverViewModel by viewModels()
    private val fazaTrainViewModel: FazaTrainViewModel by viewModels()
    private var openLocalMusicTrigger by mutableStateOf(0)
    private var openUtilityToolKey by mutableStateOf<String?>(null)
    private var openUtilityToolTrigger by mutableStateOf(0)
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
        AppLocaleManager.syncDefaultLocale(this)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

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
                musicViewModel = musicViewModel,
                privateVaultViewModel = privateVaultViewModel,
                fazaDocViewModel = fazaDocViewModel,
                fazaEditorViewModel = fazaEditorViewModel,
                statusSaverViewModel = statusSaverViewModel,
                fazaTrainViewModel = fazaTrainViewModel,
                openLocalMusicTrigger = openLocalMusicTrigger,
                openUtilityToolKey = openUtilityToolKey,
                openUtilityToolTrigger = openUtilityToolTrigger,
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
                        fazaViewModel.playExternalVideoUri(uri)
                    }
                }
                MusicPlaybackService.ACTION_OPEN_LOCAL_MUSIC -> {
                    openLocalMusicTrigger++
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
    musicViewModel: MusicViewModel,
    privateVaultViewModel: PrivateVaultViewModel,
    fazaDocViewModel: FazaDocViewModel,
    fazaEditorViewModel: FazaEditorViewModel,
    statusSaverViewModel: StatusSaverViewModel,
    fazaTrainViewModel: FazaTrainViewModel,
    openLocalMusicTrigger: Int,
    openUtilityToolKey: String?,
    openUtilityToolTrigger: Int,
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

    val musicTotalCount by musicViewModel.totalSongCount.collectAsStateWithLifecycle()
    val hasActiveMusicTrack by musicViewModel.hasActiveTrack.collectAsStateWithLifecycle()
    val isMusicPlaying by musicViewModel.isMusicPlaying.collectAsStateWithLifecycle()
    val fazaDocState by fazaDocViewModel.uiState.collectAsStateWithLifecycle()
    val editorProjects by fazaEditorViewModel.savedProjects.collectAsStateWithLifecycle()
    val statusSaverState by statusSaverViewModel.uiState.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(settings.defaultStartTab) }
    var appliedInitialStartTab by rememberSaveable { mutableStateOf(false) }
    var activeSubPage by rememberSaveable { mutableStateOf(SettingsSubPage.NONE) }
    var checkUpdateReturnPage by rememberSaveable { mutableStateOf(SettingsSubPage.ABOUT) }
    var activeUtilityToolName by rememberSaveable { mutableStateOf<String?>(null) }
    var playerUiInitialTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showMusicNowPlayingSheet by rememberSaveable { mutableStateOf(false) }
    var isVideoMiniPlayer by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(settings.defaultStartTab) {
        if (!appliedInitialStartTab && activeSubPage == SettingsSubPage.NONE && settings.defaultStartTab != MainTab.HOME) {
            selectedTab = settings.defaultStartTab
            appliedInitialStartTab = true
        }
    }

    LaunchedEffect(activeSession) {
        isVideoMiniPlayer = false
    }

    LaunchedEffect(openLocalMusicTrigger) {
        if (openLocalMusicTrigger > 0) {
            activeSubPage = SettingsSubPage.LOCAL_MUSIC
        }
    }

    LaunchedEffect(openUtilityToolTrigger) {
        if (openUtilityToolTrigger > 0) {
            activeUtilityToolName = (UtilityTool.fromWidgetKey(openUtilityToolKey) ?: UtilityTool.CALENDAR).name
            activeSubPage = SettingsSubPage.TOOLS_UTILITIES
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

                        // Settings, Local Music & About Sub-Screens
                        currentSubPage != SettingsSubPage.NONE -> {
                            when (currentSubPage) {
                        SettingsSubPage.LOCAL_MUSIC -> LocalMusicScreenHost(
                            musicViewModel = musicViewModel,
                            onExpandNowPlaying = { showMusicNowPlayingSheet = true },
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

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
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.STATUS_SAVER -> StatusSaverScreen(
                            viewModel = statusSaverViewModel,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.PHOTO_RESIZE -> PhotoResizeScreen(
                            initialPhotoUri = null,
                            onPhotoSaved = { fazaViewModel.refreshPhotoPermissionAndScan() },
                            onClose = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.FAZA_EDITOR -> FazaEditorHostScreen(
                            editorViewModel = fazaEditorViewModel,
                            albums = photoAlbums,
                            isScanningPhotos = isScanningPhotos,
                            photoAccessLevel = photoAccessLevel,
                            onRefreshPhotoScan = fazaViewModel::refreshPhotoPermissionAndScan,
                            onPhotoExported = { fazaViewModel.refreshPhotoPermissionAndScan() },
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.FAZA_DOC -> FazaDocScreen(
                            viewModel = fazaDocViewModel,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.FAZA_TRAIN -> FazaTrainScreen(
                            viewModel = fazaTrainViewModel,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.PRIVATE_VAULT -> PrivateVaultScreen(
                            viewModel = privateVaultViewModel,
                            onPublicMediaChanged = {
                                fazaViewModel.refreshPermissionAndScan()
                                musicViewModel.refreshPermissionAndScan(force = true)
                            },
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.TOOLS_UTILITIES -> ToolsUtilitiesScreen(
                            initialTool = activeUtilityToolName?.let { name ->
                                UtilityTool.entries.firstOrNull { it.name == name }
                            },
                            calendarFilter = settings.profileCalendarFilter,
                            isOnline = isOnline,
                            onSelectCalendarFilter = fazaViewModel::setProfileCalendarFilter,
                            onBack = {
                                activeUtilityToolName = null
                                activeSubPage = SettingsSubPage.NONE
                            }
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
                            continueAudioDuringCall = settings.continueAudioDuringCall,
                            onSetContinueVideoDuringCall = fazaViewModel::setContinueVideoDuringCall,
                            onSetContinueAudioDuringCall = fazaViewModel::setContinueAudioDuringCall,
                            onBack = { activeSubPage = SettingsSubPage.NONE }
                        )

                        SettingsSubPage.APP_SETTINGS -> {
                            val recentMusicSongs by musicViewModel.recentSongs.collectAsStateWithLifecycle()
                            AppSettingsScreen(
                                settings = settings,
                                recentVideoCount = recentVideos.size,
                                recentMusicCount = recentMusicSongs.size,
                                onSetAutoCheckUpdates = fazaViewModel::setAutoCheckUpdates,
                                onSetDefaultStartTab = fazaViewModel::setDefaultStartTab,
                                onSetNewTagPeriodDays = fazaViewModel::setNewTagPeriodDays,
                                onSetContinueVideoPlaying = fazaViewModel::setContinueVideoPlaying,
                                onSetContinueAudioPlaying = fazaViewModel::setContinueAudioPlaying,
                                onRescanAllLibraries = {
                                    fazaViewModel.refreshPermissionAndScan()
                                    fazaViewModel.refreshPhotoPermissionAndScan()
                                    musicViewModel.refreshPermissionAndScan(force = true)
                                },
                                onClearVideoHistory = fazaViewModel::clearPlaybackHistory,
                                onClearMusicHistory = musicViewModel::clearRecentSongs,
                                onResetAppSettings = fazaViewModel::resetGeneralAppSettings,
                                onOpenSoundsSettings = { activeSubPage = SettingsSubPage.APP_SOUNDS },
                                onBack = { activeSubPage = SettingsSubPage.NONE }
                            )
                        }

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
                        val baseNavReserve = if (hasActiveMusicTrack) 148.dp else 76.dp
                        val bottomPadding = remember(hasActiveMusicTrack, navBarBottom, fontScaleExtraDp) {
                            PaddingValues(bottom = navBarBottom + baseNavReserve + fontScaleExtraDp)
                        }
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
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
                                    onOpenLocalMusic = {
                                        musicViewModel.refreshPermissionAndScan(force = false)
                                        activeSubPage = SettingsSubPage.LOCAL_MUSIC
                                    },
                                    onOpenPhotos = {
                                        fazaViewModel.syncPhotosIfNeeded()
                                        activeSubPage = SettingsSubPage.PHOTOS
                                    },
                                    onOpenPrivateVault = {
                                        activeSubPage = SettingsSubPage.PRIVATE_VAULT
                                    },
                                    musicCount = musicTotalCount,
                                    photoCount = totalPhotoCount,
                                    isMusicPlaying = isMusicPlaying,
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
                                    musicCount = musicTotalCount,
                                    isMusicPlaying = isMusicPlaying,
                                    photoCount = totalPhotoCount,
                                    statusCount = statusSaverState.items.size,
                                    editorProjectCount = editorProjects.size,
                                    isOnline = isOnline,
                                    calendarFilter = settings.profileCalendarFilter,
                                    onOpenFazaEditor = {
                                        fazaViewModel.syncPhotosIfNeeded()
                                        activeSubPage = SettingsSubPage.FAZA_EDITOR
                                    },
                                    onOpenFazaDoc = {
                                        fazaDocViewModel.openLibrary()
                                        activeSubPage = SettingsSubPage.FAZA_DOC
                                    },
                                    onOpenFazaTrain = {
                                        activeSubPage = SettingsSubPage.FAZA_TRAIN
                                    },
                                    onOpenResizePhoto = {
                                        activeSubPage = SettingsSubPage.PHOTO_RESIZE
                                    },
                                    onOpenLocalMusic = {
                                        musicViewModel.refreshPermissionAndScan(force = false)
                                        activeSubPage = SettingsSubPage.LOCAL_MUSIC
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
                                        activeUtilityToolName = tool.name
                                        activeSubPage = SettingsSubPage.TOOLS_UTILITIES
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
                                    onOpenAbout = { activeSubPage = SettingsSubPage.ABOUT },
                                    bottomContentPadding = bottomPadding
                                )
                            }
                        }

                        // Persistent Mini-Player isolated in its own leaf composable so 500ms position updates never recompose tabs
                        if (hasActiveMusicTrack) {
                            val miniPlayerBottomClearance = (68f + ((density.fontScale - 1f).coerceAtLeast(0f) * 16f)).dp
                            MusicMiniPlayerHost(
                                musicViewModel = musicViewModel,
                                onExpand = { showMusicNowPlayingSheet = true },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = miniPlayerBottomClearance)
                            )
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
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
                }

                // Active Media3 Video Player (Fullscreen OR Draggable Floating Corner Mini-Player)
                if (activeSession != null) {
                    VideoPlayerHost(
                        fazaViewModel = fazaViewModel,
                        session = activeSession!!,
                        settings = settings,
                        isMiniPlayer = isVideoMiniPlayer,
                        onSetMiniPlayer = { isVideoMiniPlayer = it },
                        onClose = {
                            isVideoMiniPlayer = false
                            fazaViewModel.closePlayer()
                        }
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

            // Expanded Local Music Now Playing Sheet (isolated leaf host)
            if (showMusicNowPlayingSheet && hasActiveMusicTrack && (activeSession == null || isVideoMiniPlayer)) {
                MusicNowPlayingHost(
                    musicViewModel = musicViewModel,
                    onDismiss = { showMusicNowPlayingSheet = false },
                    onAddToPlaylist = {
                        showMusicNowPlayingSheet = false
                        activeSubPage = SettingsSubPage.LOCAL_MUSIC
                    }
                )
            }

            // One-time Launch Intro Animation shown only when the user opens the application
            if (showLaunchIntro) {
                LaunchIntroOverlay(onFinished = onLaunchIntroFinished)
            }
        }
    }
}

@Composable
private fun LocalMusicScreenHost(
    musicViewModel: MusicViewModel,
    onExpandNowPlaying: () -> Unit,
    onBack: () -> Unit
) {
    val musicSongs by musicViewModel.songs.collectAsStateWithLifecycle()
    val musicAlbums by musicViewModel.albums.collectAsStateWithLifecycle()
    val musicFolders by musicViewModel.folders.collectAsStateWithLifecycle()
    val musicTotalCount by musicViewModel.totalSongCount.collectAsStateWithLifecycle()
    val musicRecentSongs by musicViewModel.recentSongs.collectAsStateWithLifecycle()
    val musicPlaylists by musicViewModel.playlists.collectAsStateWithLifecycle()
    val musicIsScanning by musicViewModel.isScanning.collectAsStateWithLifecycle()
    val musicHasPermission by musicViewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val musicSearchQuery by musicViewModel.searchQuery.collectAsStateWithLifecycle()
    val musicSortOption by musicViewModel.sortOption.collectAsStateWithLifecycle()
    val musicSettings by musicViewModel.musicSettings.collectAsStateWithLifecycle()
    val musicSleepTimerRemainingSec by musicViewModel.sleepTimerRemainingSeconds.collectAsStateWithLifecycle()
    val musicPlaybackState by musicViewModel.playbackState.collectAsStateWithLifecycle()

    LocalMusicScreen(
        songs = musicSongs,
        albums = musicAlbums,
        folders = musicFolders,
        totalSongCount = musicTotalCount,
        recentSongs = musicRecentSongs,
        playlists = musicPlaylists,
        isScanning = musicIsScanning,
        hasAudioPermission = musicHasPermission,
        searchQuery = musicSearchQuery,
        sortOption = musicSortOption,
        musicSettings = musicSettings,
        sleepTimerRemainingSeconds = musicSleepTimerRemainingSec,
        playbackState = musicPlaybackState,
        onRefreshScan = { musicViewModel.refreshPermissionAndScan(force = true) },
        onPickAudioFile = musicViewModel::addPickedAudioFile,
        onSearchQueryChange = musicViewModel::updateSearchQuery,
        onSelectSortOption = musicViewModel::setSortOption,
        onUpdateMusicSettings = musicViewModel::updateMusicSettings,
        onSetSleepTimerMinutes = musicViewModel::setSleepTimerMinutes,
        onResetMusicSettings = musicViewModel::resetMusicSettings,
        onPlayQueue = musicViewModel::playQueue,
        onPlayNext = musicViewModel::playNextInQueue,
        onTogglePlayPause = musicViewModel::togglePlayPause,
        onSkipNext = musicViewModel::skipNext,
        onCloseMiniPlayer = musicViewModel::stopAndClearMiniPlayer,
        onExpandNowPlaying = onExpandNowPlaying,
        onClearRecentSongs = musicViewModel::clearRecentSongs,
        onCreatePlaylist = musicViewModel::createPlaylist,
        onDeletePlaylist = musicViewModel::deletePlaylist,
        onAddSongToPlaylist = musicViewModel::addSongToPlaylist,
        onRemoveSongFromPlaylist = musicViewModel::removeSongFromPlaylist,
        onPlayNextTracks = musicViewModel::playNextTracks,
        onAddSongsToPlaylist = musicViewModel::addSongsToPlaylist,
        onCreatePlaylistWithTracks = musicViewModel::createPlaylistWithTracks,
        onRemoveSongsFromPlaylist = musicViewModel::removeSongsFromPlaylist,
        onDeletePlaylists = musicViewModel::deletePlaylists,
        onBack = onBack
    )
}

@Composable
private fun MeScreenHost(
    fazaViewModel: FazaViewModel,
    profile: com.example.data.model.UserProfile,
    folderCount: Int,
    bottomContentPadding: PaddingValues
) {
    val watchedCount by fazaViewModel.watchedCount.collectAsStateWithLifecycle()
    val totalWatchedMs by fazaViewModel.totalWatchedMs.collectAsStateWithLifecycle()
    MeScreen(
        profile = profile,
        watchedCount = watchedCount,
        folderCount = folderCount,
        totalWatchedMs = totalWatchedMs,
        onSaveProfileName = fazaViewModel::setProfileName,
        onSelectProfilePhoto = fazaViewModel::saveProfilePhoto,
        onRemoveProfilePhoto = fazaViewModel::removeProfilePhoto,
        onSelectProfileEmoji = fazaViewModel::selectProfileEmoji,
        onSelectProfileEmojiTone = fazaViewModel::selectProfileEmojiTone,
        bottomContentPadding = bottomContentPadding
    )
}

@Composable
private fun MusicMiniPlayerHost(
    musicViewModel: MusicViewModel,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val musicPlaybackState by musicViewModel.playbackState.collectAsStateWithLifecycle()
    MusicMiniPlayerBar(
        playbackState = musicPlaybackState,
        onExpand = onExpand,
        onTogglePlayPause = musicViewModel::togglePlayPause,
        onSkipNext = musicViewModel::skipNext,
        onClose = musicViewModel::stopAndClearMiniPlayer,
        modifier = modifier
    )
}

@Composable
private fun MusicNowPlayingHost(
    musicViewModel: MusicViewModel,
    onDismiss: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    val musicPlaybackState by musicViewModel.playbackState.collectAsStateWithLifecycle()
    MusicNowPlayingSheet(
        playbackState = musicPlaybackState,
        onDismiss = onDismiss,
        onTogglePlayPause = musicViewModel::togglePlayPause,
        onSkipPrevious = musicViewModel::skipPrevious,
        onSkipNext = musicViewModel::skipNext,
        onSeekTo = musicViewModel::seekTo,
        onToggleShuffle = musicViewModel::toggleShuffle,
        onCycleRepeat = musicViewModel::cycleRepeatMode,
        onAddToPlaylist = { onAddToPlaylist() }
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
