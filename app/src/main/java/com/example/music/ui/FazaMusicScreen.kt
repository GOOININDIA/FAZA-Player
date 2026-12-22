package com.example.music.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.music.model.MusicAlbum
import com.example.music.model.MusicArtist
import com.example.music.model.MusicFolder
import com.example.music.model.MusicMode
import com.example.music.model.MusicPlaylist
import com.example.music.model.OfflineMusicTab
import com.example.music.model.OnlineMusicSource
import com.example.music.model.OnlineMusicTab
import com.example.music.viewmodel.FazaMusicViewModel

@Composable
fun FazaMusicScreen(
    viewModel: FazaMusicViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var selectedOfflineAlbum by remember { mutableStateOf<MusicAlbum?>(null) }
    var selectedOfflineArtist by remember { mutableStateOf<MusicArtist?>(null) }
    var selectedOfflineFolder by remember { mutableStateOf<MusicFolder?>(null) }
    var selectedOfflinePlaylist by remember { mutableStateOf<MusicPlaylist?>(null) }

    // Do not eagerly call CookieManager.getInstance() before a WebView is actually opened by the user.

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.scanLocalMusic()
    }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.addSafFolder(uri)
        }
    }

    // Back stack priority: Equalizer -> Settings -> Search -> Detail view -> Exit FAZA Music
    BackHandler {
        when {
            showEqualizer -> showEqualizer = false
            showSettings -> showSettings = false
            state.isSearchActive -> viewModel.setSearchActive(false)
            state.activeMode == MusicMode.ONLINE && state.selectedOnlineAlbum != null -> viewModel.closeOnlineAlbum()
            state.activeMode == MusicMode.ONLINE && state.selectedOnlineArtist != null -> viewModel.closeOnlineArtist()
            state.activeMode == MusicMode.OFFLINE && selectedOfflineAlbum != null -> selectedOfflineAlbum = null
            state.activeMode == MusicMode.OFFLINE && selectedOfflineArtist != null -> selectedOfflineArtist = null
            state.activeMode == MusicMode.OFFLINE && selectedOfflineFolder != null -> selectedOfflineFolder = null
            state.activeMode == MusicMode.OFFLINE && selectedOfflinePlaylist != null -> selectedOfflinePlaylist = null
            else -> onBack()
        }
    }

    if (showEqualizer) {
        FazaMusicEqualizerScreen(
            settings = state.settings,
            bands = state.eqBands,
            support = state.audioEffectsSupport,
            onBack = { showEqualizer = false },
            onToggleEnabled = viewModel::updateEqEnabled,
            onSelectPreset = viewModel::updateEqPreset,
            onChangeBand = viewModel::updateEqBand,
            onChangeBassBoost = viewModel::updateBassBoost,
            onChangeVirtualizer = viewModel::updateVirtualizer,
            onChangeBalance = viewModel::updateBalance,
            onChangePreamp = viewModel::updatePreamp,
            onReset = viewModel::resetEqualizer
        )
        return
    }

    if (showSettings) {
        FazaMusicSettingsScreen(
            settings = state.settings,
            selectedCountry = state.selectedCountry,
            eqBands = state.eqBands,
            eqSupported = state.eqSupported,
            hasAudioPermission = state.hasAudioPermission,
            hasYtMusicSession = state.hasYtMusicCookieSession,
            onBack = { showSettings = false },
            onUpdateDefaultMode = viewModel::updateDefaultMode,
            onUpdateCountry = viewModel::updateCountry,
            onUpdateAudioQuality = viewModel::updateAudioQuality,
            onUpdateBackgroundPlayback = viewModel::updateBackgroundPlayback,
            onOpenEqualizer = { showEqualizer = true },
            onPickSafFolder = { safFolderLauncher.launch(null) },
            onRequestAudioPermission = {
                audioPermissionLauncher.launch(viewModel.requiredAudioPermission())
            },
            onOpenYouTubeMusicLibrary = {
                showSettings = false
                viewModel.openYouTubeMusicWeb("https://music.youtube.com/library", OnlineMusicTab.LIBRARY)
            },
            onClearYtMusicSession = viewModel::clearYouTubeMusicWebSession,
            onClearHistory = viewModel::clearHistory,
            onResetSettings = viewModel::resetSettings
        )
        return
    }

    val playlistTarget = state.playlistTargetTrack
    if (playlistTarget != null) {
        MusicAddToPlaylistSheet(
            track = playlistTarget,
            userPlaylists = state.userPlaylists,
            onDismiss = viewModel::dismissPlaylistSheet,
            onAddToPlaylist = viewModel::addTrackToPlaylist,
            onCreateAndAdd = viewModel::createPlaylistAndAddTrack
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("music_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FAZA Music",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.activeMode == MusicMode.ONLINE) {
                                "Online • ${state.onlineSource.label} • ${state.selectedCountry.flag} ${state.selectedCountry.name}"
                            } else {
                                "Offline • Device Library"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val showNativeSearchAndRefresh = !(state.activeMode == MusicMode.ONLINE &&
                        state.onlineSource == OnlineMusicSource.YOUTUBE_MUSIC)
                    if (showNativeSearchAndRefresh) {
                        IconButton(
                            onClick = { viewModel.setSearchActive(!state.isSearchActive) },
                            modifier = Modifier.testTag("music_search_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (state.isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = if (state.isSearchActive) "Close search" else "Search music",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = {
                                if (state.activeMode == MusicMode.ONLINE) {
                                    viewModel.refreshOnlineMusic(force = true)
                                } else {
                                    viewModel.scanLocalMusic()
                                }
                            },
                            modifier = Modifier.testTag("music_refresh_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh music",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSettings = true },
                        modifier = Modifier.testTag("music_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "FAZA Music Settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                // Online / Offline primary mode switcher
                MusicModeSwitcher(
                    activeMode = state.activeMode,
                    onSelectMode = { mode ->
                        selectedOfflineAlbum = null
                        selectedOfflineArtist = null
                        selectedOfflineFolder = null
                        selectedOfflinePlaylist = null
                        viewModel.closeOnlineAlbum()
                        viewModel.closeOnlineArtist()
                        viewModel.setActiveMode(mode)
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )

                if (state.isSearchActive) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        placeholder = {
                            Text(
                                if (state.activeMode == MusicMode.ONLINE) {
                                    "Search online songs, albums, artists…"
                                } else {
                                    "Filter local songs, albums, artists…"
                                }
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (state.searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("music_search_input")
                    )
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                MusicMiniPlayerBar(
                    currentTrack = state.currentTrack,
                    isPlaying = state.isPlaying,
                    currentPositionMs = state.currentPositionMs,
                    durationMs = state.durationMs,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSkipNext = viewModel::playNext,
                    onClickBar = { viewModel.setShowNowPlayingSheet(true) },
                    onClose = viewModel::clearMiniPlayer
                )
                Surface(
                    tonalElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    if (state.activeMode == MusicMode.ONLINE) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            val items = listOf(
                                Triple(OnlineMusicTab.HOME, "Home", Icons.Rounded.Home),
                                Triple(OnlineMusicTab.ALBUM, "Album", Icons.Rounded.Album),
                                Triple(OnlineMusicTab.ARTIST, "Artist", Icons.Rounded.Person),
                                Triple(OnlineMusicTab.SEARCH, "Search", Icons.Rounded.Search),
                                Triple(OnlineMusicTab.LIBRARY, "Library", Icons.Rounded.LibraryMusic)
                            )
                            items.forEach { (tab, label, icon) ->
                                NavigationBarItem(
                                    selected = state.onlineTab == tab,
                                    onClick = {
                                        viewModel.closeOnlineAlbum()
                                        viewModel.closeOnlineArtist()
                                        viewModel.setOnlineTab(tab)
                                    },
                                    icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                                    label = { Text(label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("music_online_tab_${label.lowercase()}")
                                )
                            }
                        }
                    } else {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            val items = listOf(
                                Triple(OfflineMusicTab.HOME, "Home", Icons.Rounded.Home),
                                Triple(OfflineMusicTab.ALBUM, "Album", Icons.Rounded.Album),
                                Triple(OfflineMusicTab.ARTIST, "Artist", Icons.Rounded.Person),
                                Triple(OfflineMusicTab.FOLDER, "Folder", Icons.Rounded.Folder)
                            )
                            items.forEach { (tab, label, icon) ->
                                NavigationBarItem(
                                    selected = state.offlineTab == tab,
                                    onClick = {
                                        selectedOfflineAlbum = null
                                        selectedOfflineArtist = null
                                        selectedOfflineFolder = null
                                        selectedOfflinePlaylist = null
                                        viewModel.setOfflineTab(tab)
                                    },
                                    icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                                    label = { Text(label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("music_offline_tab_${label.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = state.activeMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "music_mode_transition"
            ) { mode ->
                when (mode) {
                    MusicMode.ONLINE -> FazaMusicOnlineContent(
                        state = state,
                        selectedTab = state.onlineTab,
                        bottomContentPadding = 24.dp,
                        onSelectOnlineSource = viewModel::setOnlineSource,
                        onOpenYouTubeMusicWeb = viewModel::openYouTubeMusicWeb,
                        onClearYtMusicSession = viewModel::clearYouTubeMusicWebSession,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        onOpenAlbum = viewModel::openOnlineAlbum,
                        onCloseAlbum = viewModel::closeOnlineAlbum,
                        onOpenArtist = viewModel::openOnlineArtist,
                        onCloseArtist = viewModel::closeOnlineArtist,
                        onPlayTrack = viewModel::playTrack,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onPlayNext = viewModel::playNextInQueue,
                        onAddToQueue = viewModel::addToQueue,
                        onAddToPlaylist = viewModel::requestAddToPlaylist,
                        onOpenInYouTubeMusic = viewModel::openInYouTubeMusic,
                        onOpenCountrySettings = { showSettings = true },
                        onRetry = { viewModel.refreshOnlineMusic(force = true) },
                        onSwitchOffline = { viewModel.setActiveMode(MusicMode.OFFLINE) }
                    )
                    MusicMode.OFFLINE -> FazaMusicOfflineContent(
                        state = state,
                        selectedTab = state.offlineTab,
                        selectedAlbum = selectedOfflineAlbum,
                        selectedArtist = selectedOfflineArtist,
                        selectedFolder = selectedOfflineFolder,
                        selectedPlaylist = selectedOfflinePlaylist,
                        bottomContentPadding = 24.dp,
                        onSelectAlbum = { selectedOfflineAlbum = it },
                        onSelectArtist = { selectedOfflineArtist = it },
                        onSelectFolder = { selectedOfflineFolder = it },
                        onSelectPlaylist = { selectedOfflinePlaylist = it },
                        onPlayTrack = viewModel::playTrack,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onPlayNext = viewModel::playNextInQueue,
                        onAddToQueue = viewModel::addToQueue,
                        onAddToPlaylist = viewModel::requestAddToPlaylist,
                        onRequestPermission = {
                            audioPermissionLauncher.launch(viewModel.requiredAudioPermission())
                        },
                        onPickSafFolder = { safFolderLauncher.launch(null) },
                        onRemoveSafFolder = viewModel::removeSafFolder,
                        onRescan = viewModel::scanLocalMusic
                    )
                }
            }
        }
    }
}
