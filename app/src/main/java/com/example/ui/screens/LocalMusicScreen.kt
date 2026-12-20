package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.music.MusicAlbumGroup
import com.example.music.MusicFolderGroup
import com.example.music.MusicLibraryTab
import com.example.music.MusicPlaybackState
import com.example.music.MusicPlayerSettings
import com.example.music.MusicPlaylistWithTracks
import com.example.music.MusicSortOption
import com.example.music.MusicTrack
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.AutoFitText
import com.example.ui.components.BentoOrganicShape
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveEmptyStateCard
import com.example.ui.components.FazaLoadingScanScreen
import com.example.ui.components.FazaScanContext
import com.example.ui.components.FreshSelectionActionBar
import com.example.ui.components.FreshSelectionTopBar
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.MultiSelectMediaHelper
import com.example.ui.components.MusicArtworkThumb
import com.example.ui.components.MusicMiniPlayerBar
import com.example.ui.components.SelectionBarAction
import com.example.ui.components.SelectionCheckBadge
import com.example.ui.components.TabPopUpContent
import com.example.ui.components.formatDuration
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.tabPopScale
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.util.AndroidCompatHelper
import com.example.widget.LocalMusicWidgetProvider

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun LocalMusicScreen(
    songs: List<MusicTrack>,
    albums: List<MusicAlbumGroup>,
    folders: List<MusicFolderGroup>,
    totalSongCount: Int,
    recentSongs: List<MusicTrack>,
    playlists: List<MusicPlaylistWithTracks>,
    isScanning: Boolean,
    hasAudioPermission: Boolean,
    searchQuery: String,
    sortOption: MusicSortOption,
    musicSettings: MusicPlayerSettings,
    sleepTimerRemainingSeconds: Int,
    playbackState: MusicPlaybackState,
    onRefreshScan: () -> Unit,
    onPickAudioFile: (Uri) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortOption: (MusicSortOption) -> Unit,
    onUpdateMusicSettings: (MusicPlayerSettings) -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onResetMusicSettings: () -> Unit,
    onPlayQueue: (List<MusicTrack>, Int) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onCloseMiniPlayer: () -> Unit,
    onExpandNowPlaying: () -> Unit,
    onClearRecentSongs: () -> Unit,
    onCreatePlaylist: (String, MusicTrack?) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddSongToPlaylist: (Long, MusicTrack) -> Unit,
    onRemoveSongFromPlaylist: (Long, String) -> Unit,
    onPlayNextTracks: (List<MusicTrack>) -> Unit = { tracks -> tracks.asReversed().forEach(onPlayNext) },
    onAddSongsToPlaylist: (Long, List<MusicTrack>) -> Unit = { playlistId, tracks -> tracks.forEach { onAddSongToPlaylist(playlistId, it) } },
    onCreatePlaylistWithTracks: (String, List<MusicTrack>) -> Unit = { name, tracks -> onCreatePlaylist(name, tracks.firstOrNull()) },
    onRemoveSongsFromPlaylist: (Long, Set<String>) -> Unit = { playlistId, uris -> uris.forEach { onRemoveSongFromPlaylist(playlistId, it) } },
    onDeletePlaylists: (Set<Long>) -> Unit = { ids -> ids.forEach(onDeletePlaylist) },
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var selectedTab by remember { mutableStateOf(MusicLibraryTab.SONGS) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var selectedAlbumId by remember { mutableStateOf<String?>(null) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var showSearchBar by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var tracksForPlaylistSheet by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    var pendingTracksForNewPlaylist by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }

    // Multi-selection state
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedTrackUris by remember { mutableStateOf(emptySet<String>()) }
    var selectedAlbumIds by remember { mutableStateOf(emptySet<String>()) }
    var selectedFolderIds by remember { mutableStateOf(emptySet<String>()) }
    var selectedPlaylistIds by remember { mutableStateOf(emptySet<Long>()) }
    var showDeletePlaylistsConfirm by remember { mutableStateOf(false) }

    fun exitSelectionMode() {
        isSelectionMode = false
        selectedTrackUris = emptySet()
        selectedAlbumIds = emptySet()
        selectedFolderIds = emptySet()
        selectedPlaylistIds = emptySet()
    }

    fun toggleTrackSelection(track: MusicTrack) {
        selectedTrackUris = if (track.uriString in selectedTrackUris) {
            selectedTrackUris - track.uriString
        } else {
            selectedTrackUris + track.uriString
        }
    }

    fun startTrackSelection(track: MusicTrack) {
        isSelectionMode = true
        selectedTrackUris = selectedTrackUris + track.uriString
    }

    fun toggleAlbumSelection(album: MusicAlbumGroup) {
        selectedAlbumIds = if (album.id in selectedAlbumIds) {
            selectedAlbumIds - album.id
        } else {
            selectedAlbumIds + album.id
        }
    }

    fun startAlbumSelection(album: MusicAlbumGroup) {
        isSelectionMode = true
        selectedAlbumIds = selectedAlbumIds + album.id
    }

    fun toggleFolderSelection(folder: MusicFolderGroup) {
        selectedFolderIds = if (folder.id in selectedFolderIds) {
            selectedFolderIds - folder.id
        } else {
            selectedFolderIds + folder.id
        }
    }

    fun startFolderSelection(folder: MusicFolderGroup) {
        isSelectionMode = true
        selectedFolderIds = selectedFolderIds + folder.id
    }

    fun togglePlaylistSelection(playlist: MusicPlaylistWithTracks) {
        selectedPlaylistIds = if (playlist.id in selectedPlaylistIds) {
            selectedPlaylistIds - playlist.id
        } else {
            selectedPlaylistIds + playlist.id
        }
    }

    fun startPlaylistSelection(playlist: MusicPlaylistWithTracks) {
        isSelectionMode = true
        selectedPlaylistIds = selectedPlaylistIds + playlist.id
    }

    val selectedPlaylist = remember(playlists, selectedPlaylistId) {
        playlists.firstOrNull { it.id == selectedPlaylistId }
    }
    val selectedAlbum = remember(albums, selectedAlbumId) {
        albums.firstOrNull { it.id == selectedAlbumId }
    }
    val selectedFolder = remember(folders, selectedFolderId) {
        folders.firstOrNull { it.id == selectedFolderId }
    }
    val isInDetailView = selectedPlaylist != null || selectedAlbum != null || selectedFolder != null

    LaunchedEffect(selectedTab, selectedPlaylistId, selectedAlbumId, selectedFolderId) {
        if (isSelectionMode) {
            exitSelectionMode()
        }
    }

    val activeTrackList: List<MusicTrack>? = when {
        selectedPlaylist != null -> selectedPlaylist.tracks
        selectedAlbum != null -> selectedAlbum.tracks
        selectedFolder != null -> selectedFolder.tracks
        selectedTab == MusicLibraryTab.SONGS -> songs
        selectedTab == MusicLibraryTab.RECENT -> recentSongs
        else -> null
    }

    // Keep selection sets synced if underlying data changes
    LaunchedEffect(activeTrackList, albums, folders, playlists) {
        if (activeTrackList != null && selectedTrackUris.isNotEmpty()) {
            val valid = activeTrackList.mapTo(HashSet()) { it.uriString }
            val pruned = selectedTrackUris.filterTo(HashSet()) { it in valid }
            if (pruned.size != selectedTrackUris.size) selectedTrackUris = pruned
        }
        if (selectedAlbumIds.isNotEmpty()) {
            val valid = albums.mapTo(HashSet()) { it.id }
            val pruned = selectedAlbumIds.filterTo(HashSet()) { it in valid }
            if (pruned.size != selectedAlbumIds.size) selectedAlbumIds = pruned
        }
        if (selectedFolderIds.isNotEmpty()) {
            val valid = folders.mapTo(HashSet()) { it.id }
            val pruned = selectedFolderIds.filterTo(HashSet()) { it in valid }
            if (pruned.size != selectedFolderIds.size) selectedFolderIds = pruned
        }
        if (selectedPlaylistIds.isNotEmpty()) {
            val valid = playlists.mapTo(HashSet()) { it.id }
            val pruned = selectedPlaylistIds.filterTo(HashSet()) { it in valid }
            if (pruned.size != selectedPlaylistIds.size) selectedPlaylistIds = pruned
        }
    }

    val currentScopeTotalCount: Int = when {
        activeTrackList != null -> activeTrackList.size
        selectedTab == MusicLibraryTab.ALBUMS -> albums.size
        selectedTab == MusicLibraryTab.FOLDER -> folders.size
        selectedTab == MusicLibraryTab.PLAYLISTS -> playlists.size
        else -> 0
    }

    val currentSelectedCount: Int = when {
        activeTrackList != null -> selectedTrackUris.size
        selectedTab == MusicLibraryTab.ALBUMS -> selectedAlbumIds.size
        selectedTab == MusicLibraryTab.FOLDER -> selectedFolderIds.size
        selectedTab == MusicLibraryTab.PLAYLISTS -> selectedPlaylistIds.size
        else -> 0
    }

    val allCurrentSelected = currentScopeTotalCount > 0 && currentSelectedCount >= currentScopeTotalCount

    fun toggleSelectAllCurrent() {
        when {
            activeTrackList != null -> {
                selectedTrackUris = if (allCurrentSelected) {
                    emptySet()
                } else {
                    activeTrackList.mapTo(LinkedHashSet()) { it.uriString }
                }
            }
            selectedTab == MusicLibraryTab.ALBUMS -> {
                selectedAlbumIds = if (allCurrentSelected) {
                    emptySet()
                } else {
                    albums.mapTo(LinkedHashSet()) { it.id }
                }
            }
            selectedTab == MusicLibraryTab.FOLDER -> {
                selectedFolderIds = if (allCurrentSelected) {
                    emptySet()
                } else {
                    folders.mapTo(LinkedHashSet()) { it.id }
                }
            }
            selectedTab == MusicLibraryTab.PLAYLISTS -> {
                selectedPlaylistIds = if (allCurrentSelected) {
                    emptySet()
                } else {
                    playlists.mapTo(LinkedHashSet()) { it.id }
                }
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        onRefreshScan()
    }

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickAudioFile(uri)
    }

    BackHandler {
        when {
            isSelectionMode -> exitSelectionMode()
            selectedPlaylist != null -> selectedPlaylistId = null
            selectedAlbum != null -> selectedAlbumId = null
            selectedFolder != null -> selectedFolderId = null
            selectedTab == MusicLibraryTab.SETTINGS -> selectedTab = MusicLibraryTab.SONGS
            showSearchBar -> {
                onSearchQueryChange("")
                showSearchBar = false
            }
            else -> onBack()
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .imePadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
        ) {
            // Fresh & Clean Top Header / Selection Top Bar
            if (isSelectionMode) {
                FreshSelectionTopBar(
                    selectedCount = currentSelectedCount,
                    totalCount = currentScopeTotalCount,
                    allSelected = allCurrentSelected,
                    onClearSelection = ::exitSelectionMode,
                    onToggleSelectAll = ::toggleSelectAllCurrent,
                    testTagPrefix = "local_music",
                    includeStatusBarsPadding = false
                )
            } else {
                FreshSubScreenHeader(
                    title = when {
                        selectedPlaylist != null -> selectedPlaylist.name
                        selectedAlbum != null -> selectedAlbum.name
                        selectedFolder != null -> selectedFolder.name
                        else -> stringResource(R.string.music_local_title)
                    },
                    subtitle = when {
                        selectedPlaylist != null -> "${selectedPlaylist.tracks.size} song(s)"
                        selectedAlbum != null -> "${selectedAlbum.artist} • ${selectedAlbum.tracks.size} song(s)"
                        selectedFolder != null -> "${selectedFolder.path} • ${selectedFolder.tracks.size} song(s)"
                        else -> {
                            val base = if (totalSongCount == 0) "Device Storage Audio" else "$totalSongCount songs • ${sortOption.label}"
                            val extras = buildList {
                                if (musicSettings.crossfadeSeconds > 0) add("${musicSettings.crossfadeSeconds}s Fade")
                                if (musicSettings.equalizerEnabled) add("EQ ${musicSettings.equalizerPreset.label}")
                            }
                            if (extras.isEmpty()) base else "$base • ${extras.joinToString(" • ")}"
                        }
                    },
                    onBack = {
                        when {
                            selectedPlaylist != null -> selectedPlaylistId = null
                            selectedAlbum != null -> selectedAlbumId = null
                            selectedFolder != null -> selectedFolderId = null
                            else -> onBack()
                        }
                    },
                    backTestTag = "local_music_back_button",
                    trailingContent = if (currentScopeTotalCount > 0 || (!isInDetailView && selectedTab != MusicLibraryTab.SETTINGS)) {
                        {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (currentScopeTotalCount > 0) {
                                    IconButton(
                                        onClick = { isSelectionMode = true },
                                        modifier = Modifier.testTag("local_music_enter_selection_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Checklist,
                                            contentDescription = stringResource(R.string.multi_select_enter_desc),
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                if (!isInDetailView && selectedTab != MusicLibraryTab.SETTINGS) {
                                    IconButton(
                                        onClick = {
                                            showSearchBar = !showSearchBar
                                            if (!showSearchBar) onSearchQueryChange("")
                                        },
                                        modifier = Modifier.testTag("local_music_search_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                            contentDescription = stringResource(R.string.slide_bar_music_search_title),
                                            tint = if (showSearchBar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    IconButton(
                                        onClick = { if (!isScanning) onRefreshScan() },
                                        enabled = !isScanning,
                                        modifier = Modifier.testTag("local_music_refresh_button")
                                    ) {
                                        if (isScanning) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = stringResource(R.string.slide_bar_music_rescan_title),
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        null
                    }
                )
            }

            // Expandable Search Input
            AnimatedVisibility(visible = showSearchBar && !isInDetailView && !isSelectionMode && selectedTab != MusicLibraryTab.SETTINGS) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(stringResource(R.string.music_search_hint)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Clear Search")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding)
                        .padding(bottom = 10.dp)
                        .testTag("local_music_search_input")
                )
            }

            // Horizontally Scrollable Pill Tabs (Songs / Albums / Folder / Recent / Playlists)
            if (!isInDetailView) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentPadding = PaddingValues(horizontal = metrics.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(MusicLibraryTab.entries, key = { it.name }) { tab ->
                        val isSelected = selectedTab == tab
                        Surface(
                            onClick = { selectedTab = tab },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            shadowElevation = if (isSelected) 0.dp else 1.dp,
                            border = if (isSelected) null else BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .tabPopScale(selected = isSelected)
                                .testTag("music_tab_${tab.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AutoFitText(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    minVisualSizeDp = 8.dp
                                )
                            }
                        }
                    }
                }
                if (selectedTab != MusicLibraryTab.SETTINGS && !isSelectionMode) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        contentPadding = PaddingValues(horizontal = metrics.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "open_file") {
                            Surface(
                                onClick = { runCatching { pickAudioLauncher.launch(arrayOf("audio/*")) } },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("local_music_slide_pick_audio")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AudioFile,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    AutoFitText(
                                        text = stringResource(R.string.slide_bar_music_pick_file_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        minVisualSizeDp = 8.dp
                                    )
                                }
                            }
                        }
                        item(key = "sort") {
                            Box {
                                Surface(
                                    onClick = { showSortMenu = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("local_music_sort_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        AutoFitText(
                                            text = sortOption.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            minVisualSizeDp = 8.dp
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false }
                                ) {
                                    MusicSortOption.entries.forEach { option ->
                                        val isSelected = sortOption == option
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = option.label,
                                                    fontFamily = OutfitFontFamily,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (isSelected) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.Sort,
                                                    contentDescription = null,
                                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = {
                                                onSelectSortOption(option)
                                                showSortMenu = false
                                            },
                                            modifier = Modifier.testTag("local_music_sort_${option.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                        item(key = "widget") {
                            Surface(
                                onClick = {
                                    val pinned = LocalMusicWidgetProvider.requestPinWidget(context)
                                    if (!pinned) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.widget_pin_unsupported),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("local_music_add_widget_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Widgets,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    AutoFitText(
                                        text = stringResource(R.string.slide_bar_music_widget_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        minVisualSizeDp = 8.dp
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            val bottomListPadding = if (isSelectionMode || playbackState.hasActiveTrack) 118.dp else 28.dp

            // Main Content
            when {
                selectedPlaylist != null -> {
                    PlaylistDetailContent(
                        playlist = selectedPlaylist,
                        playbackState = playbackState,
                        bottomPadding = bottomListPadding,
                        onPlayAll = { onPlayQueue(selectedPlaylist.tracks, 0) },
                        onShufflePlay = {
                            if (selectedPlaylist.tracks.isNotEmpty()) {
                                onPlayQueue(selectedPlaylist.tracks.shuffled(), 0)
                            }
                        },
                        onPlayTrack = { idx -> onPlayQueue(selectedPlaylist.tracks, idx) },
                        onRemoveTrack = { uri -> onRemoveSongFromPlaylist(selectedPlaylist.id, uri) },
                        onDeletePlaylist = {
                            onDeletePlaylist(selectedPlaylist.id)
                            selectedPlaylistId = null
                        },
                        isSelectionMode = isSelectionMode,
                        selectedTrackUris = selectedTrackUris,
                        onToggleTrackSelection = ::toggleTrackSelection,
                        onLongPressTrack = ::startTrackSelection
                    )
                }

                selectedAlbum != null -> {
                    MusicCollectionDetailContent(
                        headerArtworkUri = selectedAlbum.artworkUriString,
                        headerTitle = selectedAlbum.name,
                        headerSubtitle = "${selectedAlbum.artist} • ${selectedAlbum.tracks.size} song(s)",
                        tracks = selectedAlbum.tracks,
                        playbackState = playbackState,
                        bottomPadding = bottomListPadding,
                        onPlayAll = { onPlayQueue(selectedAlbum.tracks, 0) },
                        onShufflePlay = {
                            if (selectedAlbum.tracks.isNotEmpty()) {
                                onPlayQueue(selectedAlbum.tracks.shuffled(), 0)
                            }
                        },
                        onPlayTrack = { idx -> onPlayQueue(selectedAlbum.tracks, idx) },
                        onPlayFilteredQueue = { list, shuffle ->
                            if (list.isNotEmpty()) onPlayQueue(if (shuffle) list.shuffled() else list, 0)
                        },
                        onAddToPlaylist = { tracksForPlaylistSheet = listOf(it) },
                        onPlayNext = onPlayNext,
                        isSelectionMode = isSelectionMode,
                        selectedTrackUris = selectedTrackUris,
                        onToggleTrackSelection = ::toggleTrackSelection,
                        onLongPressTrack = ::startTrackSelection
                    )
                }

                selectedFolder != null -> {
                    MusicCollectionDetailContent(
                        headerArtworkUri = selectedFolder.tracks.firstNotNullOfOrNull { it.artworkUriString },
                        headerTitle = selectedFolder.name,
                        headerSubtitle = "${selectedFolder.path} • ${selectedFolder.tracks.size} song(s)",
                        tracks = selectedFolder.tracks,
                        playbackState = playbackState,
                        bottomPadding = bottomListPadding,
                        onPlayAll = { onPlayQueue(selectedFolder.tracks, 0) },
                        onShufflePlay = {
                            if (selectedFolder.tracks.isNotEmpty()) {
                                onPlayQueue(selectedFolder.tracks.shuffled(), 0)
                            }
                        },
                        onPlayTrack = { idx -> onPlayQueue(selectedFolder.tracks, idx) },
                        onPlayFilteredQueue = { list, shuffle ->
                            if (list.isNotEmpty()) onPlayQueue(if (shuffle) list.shuffled() else list, 0)
                        },
                        onAddToPlaylist = { tracksForPlaylistSheet = listOf(it) },
                        onPlayNext = onPlayNext,
                        isSelectionMode = isSelectionMode,
                        selectedTrackUris = selectedTrackUris,
                        onToggleTrackSelection = ::toggleTrackSelection,
                        onLongPressTrack = ::startTrackSelection
                    )
                }

                else -> {
                    TabPopUpContent(
                        targetState = selectedTab,
                        modifier = Modifier.weight(1f),
                        label = "local_music_tab_pop_up"
                    ) { activeMusicTab ->
                    when (activeMusicTab) {
                    MusicLibraryTab.SONGS -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = metrics.horizontalPadding,
                                end = metrics.horizontalPadding,
                                top = 6.dp,
                                bottom = bottomListPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!hasAudioPermission) {
                                item(key = "audio_permission_card") {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.music_permission_title),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(R.string.music_permission_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            AdaptiveSplitOrStack(
                                                shouldStack = metrics.isNarrowPhone || metrics.isLargeFont,
                                                spacing = 10.dp,
                                                first = { itemModifier ->
                                                    Button(
                                                        onClick = {
                                                            audioPermissionLauncher.launch(
                                                                AndroidCompatHelper.requiredAudioPermissions()
                                                            )
                                                        },
                                                        shape = RoundedCornerShape(999.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                        modifier = itemModifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("music_grant_permission_button")
                                                    ) {
                                                        AutoFitText(
                                                            text = "Grant Access",
                                                            textAlign = TextAlign.Center,
                                                            minVisualSizeDp = 8.dp,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                },
                                                second = { itemModifier ->
                                                    OutlinedButton(
                                                        onClick = {
                                                            runCatching { pickAudioLauncher.launch(arrayOf("audio/*")) }
                                                        },
                                                        shape = RoundedCornerShape(999.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                        modifier = itemModifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("music_pick_audio_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AudioFile,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        AutoFitText(
                                                            text = "Pick File",
                                                            textAlign = TextAlign.Center,
                                                            minVisualSizeDp = 8.dp
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if (songs.isNotEmpty()) {
                                if (!isSelectionMode) {
                                    item(key = "songs_quick_actions") {
                                        AdaptiveSplitOrStack(
                                            shouldStack = metrics.isNarrowPhone || metrics.isLargeFont,
                                            spacing = 10.dp,
                                            first = { itemModifier ->
                                                Button(
                                                    onClick = { onPlayQueue(songs, 0) },
                                                    shape = RoundedCornerShape(999.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                    modifier = itemModifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("music_play_all_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PlayArrow,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    AutoFitText(
                                                        text = "Play All",
                                                        fontFamily = OutfitFontFamily,
                                                        textAlign = TextAlign.Center,
                                                        minVisualSizeDp = 8.dp
                                                    )
                                                }
                                            },
                                            second = { itemModifier ->
                                                OutlinedButton(
                                                    onClick = { onPlayQueue(songs.shuffled(), 0) },
                                                    shape = RoundedCornerShape(999.dp),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                    modifier = itemModifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("music_shuffle_all_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Shuffle,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    AutoFitText(
                                                        text = "Shuffle",
                                                        fontFamily = OutfitFontFamily,
                                                        textAlign = TextAlign.Center,
                                                        minVisualSizeDp = 8.dp
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }

                                itemsIndexed(songs, key = { _, track -> track.uriString }) { index, track ->
                                    val isSelected = track.uriString in selectedTrackUris
                                    MusicTrackRow(
                                        track = track,
                                        isCurrentTrack = playbackState.currentTrack?.uriString == track.uriString,
                                        isPlaying = playbackState.isPlaying,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = isSelected,
                                        onClick = {
                                            if (isSelectionMode) toggleTrackSelection(track) else onPlayQueue(songs, index)
                                        },
                                        onLongClick = { startTrackSelection(track) },
                                        onAddToPlaylist = { tracksForPlaylistSheet = listOf(track) },
                                        onPlayNext = { onPlayNext(track) }
                                    )
                                }
                            } else if (isScanning) {
                                item(key = "scanning_music") {
                                    FazaLoadingScanScreen(
                                        scanContext = FazaScanContext.MUSIC,
                                        fullScreen = false,
                                        testTag = "music_scanning_state"
                                    )
                                }
                            } else {
                                item(key = "empty_music") {
                                    MusicEmptyStateCard(
                                        icon = Icons.Rounded.LibraryMusic,
                                        title = if (searchQuery.isNotBlank()) "No Matching Songs" else "No Audio Files Found",
                                        subtitle = if (searchQuery.isNotBlank()) {
                                            "Try searching with a different song title, artist, or album."
                                        } else {
                                            "Scan your device storage or pick an audio file directly to start listening."
                                        },
                                        actionLabel = "Pick Audio File",
                                        onAction = { runCatching { pickAudioLauncher.launch(arrayOf("audio/*")) } }
                                    )
                                }
                            }
                        }
                    }

                    MusicLibraryTab.ALBUMS -> {
                        MusicAlbumsTabContent(
                            albums = albums,
                            searchQuery = searchQuery,
                            bottomPadding = bottomListPadding,
                            onSelectAlbum = { selectedAlbumId = it.id },
                            onPlayAlbum = { album ->
                                if (album.tracks.isNotEmpty()) onPlayQueue(album.tracks, 0)
                            },
                            isSelectionMode = isSelectionMode,
                            selectedAlbumIds = selectedAlbumIds,
                            onToggleAlbumSelection = ::toggleAlbumSelection,
                            onLongPressAlbum = ::startAlbumSelection
                        )
                    }

                    MusicLibraryTab.FOLDER -> {
                        MusicFoldersTabContent(
                            folders = folders,
                            searchQuery = searchQuery,
                            onSearchQueryChange = onSearchQueryChange,
                            bottomPadding = bottomListPadding,
                            onSelectFolder = { selectedFolderId = it.id },
                            onPlayFolder = { folder ->
                                if (folder.tracks.isNotEmpty()) onPlayQueue(folder.tracks, 0)
                            },
                            isSelectionMode = isSelectionMode,
                            selectedFolderIds = selectedFolderIds,
                            onToggleFolderSelection = ::toggleFolderSelection,
                            onLongPressFolder = ::startFolderSelection
                        )
                    }

                    MusicLibraryTab.RECENT -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = metrics.horizontalPadding,
                                end = metrics.horizontalPadding,
                                top = 6.dp,
                                bottom = bottomListPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (recentSongs.isEmpty()) {
                                item(key = "empty_recent_music") {
                                    MusicEmptyStateCard(
                                        icon = Icons.Rounded.History,
                                        title = "No Recently Played Songs",
                                        subtitle = "Songs you play in FAZA Local Music will appear here for quick replay.",
                                        actionLabel = null,
                                        onAction = null
                                    )
                                }
                            } else {
                                if (!isSelectionMode) {
                                    item(key = "recent_header_actions") {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${recentSongs.size} recently played",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.align(Alignment.CenterVertically)
                                            )
                                            TextButton(
                                                onClick = onClearRecentSongs,
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                AutoFitText(text = "Clear History", minVisualSizeDp = 8.dp)
                                            }
                                        }
                                    }
                                }

                                itemsIndexed(recentSongs, key = { _, t -> "recent_${t.uriString}" }) { index, track ->
                                    val isSelected = track.uriString in selectedTrackUris
                                    MusicTrackRow(
                                        track = track,
                                        isCurrentTrack = playbackState.currentTrack?.uriString == track.uriString,
                                        isPlaying = playbackState.isPlaying,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = isSelected,
                                        onClick = {
                                            if (isSelectionMode) toggleTrackSelection(track) else onPlayQueue(recentSongs, index)
                                        },
                                        onLongClick = { startTrackSelection(track) },
                                        onAddToPlaylist = { tracksForPlaylistSheet = listOf(track) },
                                        onPlayNext = { onPlayNext(track) }
                                    )
                                }
                            }
                        }
                    }

                    MusicLibraryTab.PLAYLISTS -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = metrics.horizontalPadding,
                                end = metrics.horizontalPadding,
                                top = 6.dp,
                                bottom = bottomListPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!isSelectionMode) {
                                item(key = "create_playlist_btn") {
                                    Button(
                                        onClick = {
                                            pendingTracksForNewPlaylist = emptyList()
                                            showCreatePlaylistDialog = true
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("music_create_playlist_button")
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        AutoFitText(
                                            text = stringResource(R.string.music_create_playlist),
                                            fontFamily = OutfitFontFamily,
                                            textAlign = TextAlign.Center,
                                            minVisualSizeDp = 8.dp
                                        )
                                    }
                                }
                            }

                            if (playlists.isEmpty()) {
                                item(key = "empty_playlists") {
                                    MusicEmptyStateCard(
                                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                        title = "No Playlists Yet",
                                        subtitle = "Create custom playlists and add your favourite local songs.",
                                        actionLabel = null,
                                        onAction = null
                                    )
                                }
                            } else {
                                items(playlists, key = { it.id }) { playlist ->
                                    val isSelected = playlist.id in selectedPlaylistIds
                                    val cardShape = RoundedCornerShape(14.dp)
                                    Surface(
                                        shape = cardShape,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(cardShape)
                                            .combinedClickable(
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        togglePlaylistSelection(playlist)
                                                    } else {
                                                        selectedPlaylistId = playlist.id
                                                    }
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    startPlaylistSelection(playlist)
                                                }
                                            )
                                            .testTag("music_playlist_card_${playlist.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            MusicArtworkThumb(
                                                artworkUriString = playlist.tracks.firstOrNull()?.artworkUriString,
                                                title = playlist.name,
                                                size = 50.dp,
                                                cornerRadius = 10.dp
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = playlist.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontFamily = OutfitFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${playlist.tracks.size} song(s)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (isSelectionMode) {
                                                Spacer(modifier = Modifier.width(10.dp))
                                                SelectionCheckBadge(selected = isSelected)
                                            } else {
                                                if (playlist.tracks.isNotEmpty()) {
                                                    IconButton(onClick = { onPlayQueue(playlist.tracks, 0) }) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.PlayArrow,
                                                            contentDescription = "Play Playlist",
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                                IconButton(onClick = { onDeletePlaylist(playlist.id) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete Playlist",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    MusicLibraryTab.SETTINGS -> {
                        LocalMusicSettingsTabContent(
                            musicSettings = musicSettings,
                            sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
                            bottomPadding = bottomListPadding,
                            onUpdateMusicSettings = onUpdateMusicSettings,
                            onSetSleepTimerMinutes = onSetSleepTimerMinutes,
                            onResetMusicSettings = onResetMusicSettings
                        )
                    }
                    }
                    }
                }
            }
        }

        // Persistent Mini-Player docked cleanly at bottom of Local Music Screen (hidden during selection mode)
        if (!isSelectionMode) {
            MusicMiniPlayerBar(
                playbackState = playbackState,
                onExpand = onExpandNowPlaying,
                onTogglePlayPause = onTogglePlayPause,
                onSkipNext = onSkipNext,
                onClose = onCloseMiniPlayer,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            )
        }

        // Floating Multi-Selection Action Bar
        val selectionBarActions = remember(
            isSelectionMode,
            activeTrackList,
            selectedTrackUris,
            selectedAlbumIds,
            selectedFolderIds,
            selectedPlaylistIds,
            selectedTab,
            selectedPlaylist,
            albums,
            folders,
            playlists
        ) {
            if (!isSelectionMode) {
                emptyList()
            } else {
                when {
                    activeTrackList != null -> {
                        val chosenTracks = activeTrackList.filter { it.uriString in selectedTrackUris }
                        val hasSelection = chosenTracks.isNotEmpty()
                        buildList {
                            add(
                                SelectionBarAction(
                                    id = "play",
                                    label = context.getString(R.string.multi_select_action_play),
                                    icon = Icons.Rounded.PlayArrow,
                                    enabled = hasSelection,
                                    onClick = {
                                        onPlayQueue(chosenTracks, 0)
                                        exitSelectionMode()
                                    }
                                )
                            )
                            add(
                                SelectionBarAction(
                                    id = "play_next",
                                    label = context.getString(R.string.multi_select_action_play_next),
                                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                    enabled = hasSelection,
                                    onClick = {
                                        onPlayNextTracks(chosenTracks)
                                        Toast.makeText(
                                            context,
                                            "Added ${chosenTracks.size} song(s) to Play Next",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        exitSelectionMode()
                                    }
                                )
                            )
                            if (selectedPlaylist == null) {
                                add(
                                    SelectionBarAction(
                                        id = "playlist",
                                        label = context.getString(R.string.multi_select_action_playlist),
                                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                        enabled = hasSelection,
                                        onClick = {
                                            tracksForPlaylistSheet = chosenTracks
                                            exitSelectionMode()
                                        }
                                    )
                                )
                            }
                            add(
                                SelectionBarAction(
                                    id = "share",
                                    label = context.getString(R.string.multi_select_action_share),
                                    icon = Icons.Rounded.Share,
                                    enabled = hasSelection,
                                    onClick = {
                                        MultiSelectMediaHelper.shareUris(
                                            context = context,
                                            uris = chosenTracks.map { Uri.parse(it.uriString) },
                                            mimeType = "audio/*",
                                            chooserTitle = "Share Audio"
                                        )
                                        exitSelectionMode()
                                    }
                                )
                            )
                            if (selectedPlaylist != null) {
                                add(
                                    SelectionBarAction(
                                        id = "remove",
                                        label = context.getString(R.string.multi_select_action_remove),
                                        icon = Icons.Rounded.DeleteOutline,
                                        isDestructive = true,
                                        enabled = hasSelection,
                                        onClick = {
                                            onRemoveSongsFromPlaylist(selectedPlaylist.id, selectedTrackUris)
                                            exitSelectionMode()
                                        }
                                    )
                                )
                            }
                        }
                    }

                    selectedTab == MusicLibraryTab.ALBUMS || selectedTab == MusicLibraryTab.FOLDER -> {
                        val chosenTracks = if (selectedTab == MusicLibraryTab.ALBUMS) {
                            albums.filter { it.id in selectedAlbumIds }
                                .flatMap { it.tracks }
                                .distinctBy { it.uriString }
                        } else {
                            folders.filter { it.id in selectedFolderIds }
                                .flatMap { it.tracks }
                                .distinctBy { it.uriString }
                        }
                        val hasSelection = chosenTracks.isNotEmpty()
                        listOf(
                            SelectionBarAction(
                                id = "play",
                                label = context.getString(R.string.multi_select_action_play),
                                icon = Icons.Rounded.PlayArrow,
                                enabled = hasSelection,
                                onClick = {
                                    onPlayQueue(chosenTracks, 0)
                                    exitSelectionMode()
                                }
                            ),
                            SelectionBarAction(
                                id = "play_next",
                                label = context.getString(R.string.multi_select_action_play_next),
                                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                enabled = hasSelection,
                                onClick = {
                                    onPlayNextTracks(chosenTracks)
                                    Toast.makeText(
                                        context,
                                        "Added ${chosenTracks.size} song(s) to Play Next",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    exitSelectionMode()
                                }
                            ),
                            SelectionBarAction(
                                id = "playlist",
                                label = context.getString(R.string.multi_select_action_playlist),
                                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                enabled = hasSelection,
                                onClick = {
                                    tracksForPlaylistSheet = chosenTracks
                                    exitSelectionMode()
                                }
                            ),
                            SelectionBarAction(
                                id = "share",
                                label = context.getString(R.string.multi_select_action_share),
                                icon = Icons.Rounded.Share,
                                enabled = hasSelection,
                                onClick = {
                                    MultiSelectMediaHelper.shareUris(
                                        context = context,
                                        uris = chosenTracks.map { Uri.parse(it.uriString) },
                                        mimeType = "audio/*",
                                        chooserTitle = "Share Audio"
                                    )
                                    exitSelectionMode()
                                }
                            )
                        )
                    }

                    selectedTab == MusicLibraryTab.PLAYLISTS -> {
                        val chosenPlaylists = playlists.filter { it.id in selectedPlaylistIds }
                        val chosenTracks = chosenPlaylists.flatMap { it.tracks }.distinctBy { it.uriString }
                        listOf(
                            SelectionBarAction(
                                id = "play",
                                label = context.getString(R.string.multi_select_action_play),
                                icon = Icons.Rounded.PlayArrow,
                                enabled = chosenTracks.isNotEmpty(),
                                onClick = {
                                    onPlayQueue(chosenTracks, 0)
                                    exitSelectionMode()
                                }
                            ),
                            SelectionBarAction(
                                id = "play_next",
                                label = context.getString(R.string.multi_select_action_play_next),
                                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                enabled = chosenTracks.isNotEmpty(),
                                onClick = {
                                    onPlayNextTracks(chosenTracks)
                                    Toast.makeText(
                                        context,
                                        "Added ${chosenTracks.size} song(s) to Play Next",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    exitSelectionMode()
                                }
                            ),
                            SelectionBarAction(
                                id = "delete",
                                label = context.getString(R.string.multi_select_action_delete),
                                icon = Icons.Rounded.DeleteOutline,
                                isDestructive = true,
                                enabled = chosenPlaylists.isNotEmpty(),
                                onClick = { showDeletePlaylistsConfirm = true }
                            )
                        )
                    }

                    else -> emptyList()
                }
            }
        }

        FreshSelectionActionBar(
            visible = isSelectionMode,
            actions = selectionBarActions,
            testTagPrefix = "local_music",
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    // Create Playlist Dialog (supports 0, 1, or multiple initial tracks)
    if (showCreatePlaylistDialog) {
        var playlistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text(stringResource(R.string.music_create_playlist), fontFamily = OutfitFontFamily) },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pendingTracksForNewPlaylist.size > 1) {
                        Text(
                            text = "${pendingTracksForNewPlaylist.size} selected songs will be added to this playlist.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = playlistName,
                        onValueChange = { playlistName = it },
                        placeholder = { Text("e.g. Evening Chill") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_playlist_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (playlistName.isNotBlank()) {
                            if (pendingTracksForNewPlaylist.size > 1) {
                                onCreatePlaylistWithTracks(playlistName, pendingTracksForNewPlaylist)
                            } else {
                                onCreatePlaylist(playlistName, pendingTracksForNewPlaylist.firstOrNull())
                            }
                            pendingTracksForNewPlaylist = emptyList()
                            showCreatePlaylistDialog = false
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("music_playlist_create_confirm")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreatePlaylistDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Batch Delete Playlists Confirmation Dialog
    if (showDeletePlaylistsConfirm && selectedPlaylistIds.isNotEmpty()) {
        val count = selectedPlaylistIds.size
        AlertDialog(
            onDismissRequest = { showDeletePlaylistsConfirm = false },
            title = {
                Text(
                    text = stringResource(R.string.multi_select_delete_title, count),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Delete $count selected playlist(s)? Your audio files on device storage will not be deleted."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePlaylists(selectedPlaylistIds)
                        showDeletePlaylistsConfirm = false
                        exitSelectionMode()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("local_music_confirm_delete_playlists")
                ) {
                    Text(stringResource(R.string.multi_select_action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePlaylistsConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Song(s) to Playlist Bottom Sheet
    if (tracksForPlaylistSheet.isNotEmpty()) {
        val targetTracks = tracksForPlaylistSheet
        ModalBottomSheet(
            onDismissRequest = { tracksForPlaylistSheet = emptyList() },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.music_add_to_playlist),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (targetTracks.size == 1) {
                        targetTracks.first().title
                    } else {
                        "${targetTracks.size} selected songs"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        pendingTracksForNewPlaylist = targetTracks
                        tracksForPlaylistSheet = emptyList()
                        showCreatePlaylistDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoFitText(text = "New Playlist", minVisualSizeDp = 8.dp)
                }

                playlists.forEach { playlist ->
                    Surface(
                        onClick = {
                            if (targetTracks.size == 1) {
                                onAddSongToPlaylist(playlist.id, targetTracks.first())
                            } else {
                                onAddSongsToPlaylist(playlist.id, targetTracks)
                            }
                            Toast.makeText(
                                context,
                                "Added ${targetTracks.size} song(s) to ${playlist.name}",
                                Toast.LENGTH_SHORT
                            ).show()
                            tracksForPlaylistSheet = emptyList()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AutoFitText(
                                text = playlist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                minVisualSizeDp = 8.5.dp,
                                modifier = Modifier.weight(1f)
                            )
                            AutoFitText(
                                text = "${playlist.tracks.size} songs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                minVisualSizeDp = 7.5.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetailContent(
    playlist: MusicPlaylistWithTracks,
    playbackState: MusicPlaybackState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onPlayTrack: (Int) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onDeletePlaylist: () -> Unit,
    isSelectionMode: Boolean = false,
    selectedTrackUris: Set<String> = emptySet(),
    onToggleTrackSelection: (MusicTrack) -> Unit = {},
    onLongPressTrack: (MusicTrack) -> Unit = {}
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = metrics.horizontalPadding, end = metrics.horizontalPadding, top = 6.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isSelectionMode) {
                item(key = "playlist_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            AdaptiveSplitOrStack(
                                shouldStack = metrics.isNarrowPhone || metrics.isLargeFont,
                                spacing = 8.dp,
                                first = { itemModifier ->
                                    Button(
                                        onClick = onPlayAll,
                                        enabled = playlist.tracks.isNotEmpty(),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = itemModifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        AutoFitText(text = "Play All", textAlign = TextAlign.Center, minVisualSizeDp = 8.dp)
                                    }
                                },
                                second = { itemModifier ->
                                    FilledTonalButton(
                                        onClick = onShufflePlay,
                                        enabled = playlist.tracks.isNotEmpty(),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = itemModifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        AutoFitText(text = "Shuffle", textAlign = TextAlign.Center, minVisualSizeDp = 8.dp)
                                    }
                                }
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onDeletePlaylist,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = "Delete Playlist")
                        }
                    }
                }
            }

        if (playlist.tracks.isEmpty()) {
            item(key = "empty_playlist_detail") {
                MusicEmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    title = "Playlist Is Empty",
                    subtitle = "Open the menu on any song in the Songs tab to add it here.",
                    actionLabel = null,
                    onAction = null
                )
            }
        } else {
            itemsIndexed(playlist.tracks, key = { _, t -> "pl_${playlist.id}_${t.uriString}" }) { index, track ->
                val isSelected = track.uriString in selectedTrackUris
                MusicTrackRow(
                    track = track,
                    isCurrentTrack = playbackState.currentTrack?.uriString == track.uriString,
                    isPlaying = playbackState.isPlaying,
                    isSelectionMode = isSelectionMode,
                    isSelected = isSelected,
                    onClick = {
                        if (isSelectionMode) onToggleTrackSelection(track) else onPlayTrack(index)
                    },
                    onLongClick = { onLongPressTrack(track) },
                    onAddToPlaylist = null,
                    onPlayNext = null,
                    onRemoveFromPlaylist = { onRemoveTrack(track.uriString) }
                )
            }
        }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MusicTrackRow(
    track: MusicTrack,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onAddToPlaylist: (() -> Unit)?,
    onPlayNext: (() -> Unit)?,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val rowShape = RoundedCornerShape(16.dp)

    Surface(
        shape = rowShape,
        color = when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            isCurrentTrack -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isCurrentTrack -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = if (onLongClick != null) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                } else {
                    null
                }
            )
            .testTag("music_track_row_${track.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = if (isSelectionMode) 12.dp else 4.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MusicArtworkThumb(
                artworkUriString = track.artworkUriString,
                title = track.title,
                size = 48.dp,
                cornerRadius = 12.dp,
                isPlayingIndicator = isCurrentTrack && isPlaying
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = OutfitFontFamily,
                    fontWeight = if (isCurrentTrack) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isCurrentTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${track.artist} • ${track.album}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            AutoFitText(
                text = formatDuration(track.durationMs),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minVisualSizeDp = 7.5.dp
            )

            if (isSelectionMode) {
                Spacer(modifier = Modifier.width(10.dp))
                SelectionCheckBadge(selected = isSelected)
            } else {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Song Options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (onPlayNext != null) {
                            DropdownMenuItem(
                                text = { Text("Play Next") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onPlayNext()
                                }
                            )
                        }
                        if (onAddToPlaylist != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.music_add_to_playlist)) },
                                leadingIcon = {
                                    Icon(imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onAddToPlaylist()
                                }
                            )
                        }
                        if (onRemoveFromPlaylist != null) {
                            DropdownMenuItem(
                                text = { Text("Remove from Playlist") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onRemoveFromPlaylist()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MusicEmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    ExpressiveEmptyStateCard(
        tone = BentoTone.SOFT_ORCHID,
        organicShape = BentoOrganicShape.SCALLOP_FLOWER,
        icon = icon,
        badgeLabel = "Offline Audio",
        title = title,
        description = subtitle,
        modifier = Modifier.padding(top = 12.dp)
    ) { palette ->
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.pillBg,
                    contentColor = palette.pillText
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                AutoFitText(
                    text = actionLabel,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    minVisualSizeDp = 8.dp
                )
            }
        }
    }
}
