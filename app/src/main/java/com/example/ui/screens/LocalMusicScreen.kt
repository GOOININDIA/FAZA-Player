package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.example.ui.components.MusicArtworkThumb
import com.example.ui.components.MusicMiniPlayerBar
import com.example.ui.components.RightSlideBarDrawer
import com.example.ui.components.SlideBarOptionRow
import com.example.ui.components.SlideBarSectionHeader
import com.example.ui.components.TopRightSlideBarButton
import com.example.ui.components.formatDuration
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.util.AndroidCompatHelper
import com.example.widget.LocalMusicWidgetProvider

@OptIn(ExperimentalMaterial3Api::class)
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
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(MusicLibraryTab.SONGS) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var selectedAlbumId by remember { mutableStateOf<String?>(null) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var showSearchBar by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var showMusicSlideBar by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var trackForPlaylistSheet by remember { mutableStateOf<MusicTrack?>(null) }
    var pendingTrackForNewPlaylist by remember { mutableStateOf<MusicTrack?>(null) }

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

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        when {
                            selectedPlaylist != null -> selectedPlaylistId = null
                            selectedAlbum != null -> selectedAlbumId = null
                            selectedFolder != null -> selectedFolderId = null
                            else -> onBack()
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("local_music_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            selectedPlaylist != null -> selectedPlaylist.name
                            selectedAlbum != null -> selectedAlbum.name
                            selectedFolder != null -> selectedFolder.name
                            else -> stringResource(R.string.music_local_title)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = when {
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
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isInDetailView && selectedTab != MusicLibraryTab.SETTINGS) {
                    TopRightSlideBarButton(
                        onClick = { showMusicSlideBar = true },
                        showActivityDot = showSearchBar || isScanning,
                        testTag = "local_music_slide_bar_button"
                    )
                }
            }

            // Expandable Search Input
            AnimatedVisibility(visible = showSearchBar && !isInDetailView && selectedTab != MusicLibraryTab.SETTINGS) {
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
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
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
                    contentPadding = PaddingValues(horizontal = 16.dp),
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
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = if (isSelected) null else BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.testTag("music_tab_${tab.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            val bottomListPadding = if (playbackState.hasActiveTrack) 112.dp else 28.dp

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
                        }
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
                        onAddToPlaylist = { trackForPlaylistSheet = it },
                        onPlayNext = onPlayNext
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
                        onAddToPlaylist = { trackForPlaylistSheet = it },
                        onPlayNext = onPlayNext
                    )
                }

                else -> {
                    when (selectedTab) {
                    MusicLibraryTab.SONGS -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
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
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        audioPermissionLauncher.launch(
                                                            AndroidCompatHelper.requiredAudioPermissions()
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(999.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("music_grant_permission_button")
                                                ) {
                                                    Text("Grant Access", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        runCatching { pickAudioLauncher.launch(arrayOf("audio/*")) }
                                                    },
                                                    shape = RoundedCornerShape(999.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("music_pick_audio_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AudioFile,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Pick File", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (songs.isNotEmpty()) {
                                item(key = "songs_quick_actions") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { onPlayQueue(songs, 0) },
                                            shape = RoundedCornerShape(999.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("music_play_all_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Play All", fontFamily = OutfitFontFamily, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = { onPlayQueue(songs.shuffled(), 0) },
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("music_shuffle_all_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shuffle,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Shuffle", fontFamily = OutfitFontFamily, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }

                                itemsIndexed(songs, key = { _, track -> track.uriString }) { index, track ->
                                    MusicTrackRow(
                                        track = track,
                                        isCurrentTrack = playbackState.currentTrack?.uriString == track.uriString,
                                        isPlaying = playbackState.isPlaying,
                                        onClick = { onPlayQueue(songs, index) },
                                        onAddToPlaylist = { trackForPlaylistSheet = track },
                                        onPlayNext = { onPlayNext(track) }
                                    )
                                }
                            } else if (!isScanning) {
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
                            }
                        )
                    }

                    MusicLibraryTab.FOLDER -> {
                        MusicFoldersTabContent(
                            folders = folders,
                            searchQuery = searchQuery,
                            bottomPadding = bottomListPadding,
                            onSelectFolder = { selectedFolderId = it.id },
                            onPlayFolder = { folder ->
                                if (folder.tracks.isNotEmpty()) onPlayQueue(folder.tracks, 0)
                            }
                        )
                    }

                    MusicLibraryTab.RECENT -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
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
                                item(key = "recent_header_actions") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${recentSongs.size} recently played",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = onClearRecentSongs) {
                                            Text("Clear History", maxLines = 1, softWrap = false)
                                        }
                                    }
                                }

                                itemsIndexed(recentSongs, key = { _, t -> "recent_${t.uriString}" }) { index, track ->
                                    MusicTrackRow(
                                        track = track,
                                        isCurrentTrack = playbackState.currentTrack?.uriString == track.uriString,
                                        isPlaying = playbackState.isPlaying,
                                        onClick = { onPlayQueue(recentSongs, index) },
                                        onAddToPlaylist = { trackForPlaylistSheet = track },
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
                                start = 16.dp,
                                end = 16.dp,
                                top = 6.dp,
                                bottom = bottomListPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "create_playlist_btn") {
                                Button(
                                    onClick = {
                                        pendingTrackForNewPlaylist = null
                                        showCreatePlaylistDialog = true
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("music_create_playlist_button")
                                ) {
                                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.music_create_playlist), fontFamily = OutfitFontFamily)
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
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedPlaylistId = playlist.id }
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

        // Persistent Mini-Player docked cleanly at bottom of Local Music Screen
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

        // Clean Top-Right Slide Bar Drawer for Local Music Options
        RightSlideBarDrawer(
            visible = showMusicSlideBar,
            title = stringResource(R.string.slide_bar_local_music_title),
            subtitle = stringResource(R.string.slide_bar_local_music_subtitle),
            onDismiss = { showMusicSlideBar = false },
            drawerTestTag = "local_music_slide_bar_drawer"
        ) {
            SlideBarOptionRow(
                title = stringResource(R.string.slide_bar_music_search_title),
                subtitle = stringResource(R.string.slide_bar_music_search_subtitle),
                icon = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                badgeText = if (showSearchBar) "Open" else null,
                highlighted = showSearchBar,
                onClick = {
                    showSearchBar = !showSearchBar
                    if (!showSearchBar) onSearchQueryChange("")
                    showMusicSlideBar = false
                },
                testTag = "local_music_search_toggle"
            )

            SlideBarOptionRow(
                title = stringResource(R.string.slide_bar_music_pick_file_title),
                subtitle = stringResource(R.string.slide_bar_music_pick_file_subtitle),
                icon = Icons.Rounded.AudioFile,
                onClick = {
                    showMusicSlideBar = false
                    runCatching { pickAudioLauncher.launch(arrayOf("audio/*")) }
                },
                testTag = "local_music_slide_pick_audio"
            )

            SlideBarOptionRow(
                title = stringResource(R.string.slide_bar_music_rescan_title),
                subtitle = stringResource(R.string.slide_bar_music_rescan_subtitle),
                icon = Icons.Rounded.Refresh,
                isLoading = isScanning,
                onClick = {
                    showMusicSlideBar = false
                    onRefreshScan()
                },
                testTag = "local_music_refresh_button"
            )

            SlideBarOptionRow(
                title = stringResource(R.string.slide_bar_music_widget_title),
                subtitle = stringResource(R.string.slide_bar_music_widget_subtitle),
                icon = Icons.Rounded.Widgets,
                onClick = {
                    showMusicSlideBar = false
                    val pinned = LocalMusicWidgetProvider.requestPinWidget(context)
                    if (!pinned) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.widget_pin_unsupported),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                testTag = "local_music_add_widget_button"
            )

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            SlideBarSectionHeader(title = stringResource(R.string.slide_bar_music_sort_section))

            MusicSortOption.entries.forEach { option ->
                val isSelected = sortOption == option
                SlideBarOptionRow(
                    title = option.label,
                    subtitle = if (isSelected) "Currently active sort order" else "Tap to sort songs",
                    icon = if (isSelected) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.Sort,
                    badgeText = if (isSelected) "Active" else null,
                    highlighted = isSelected,
                    onClick = {
                        onSelectSortOption(option)
                        showMusicSlideBar = false
                    },
                    testTag = "local_music_sort_${option.name.lowercase()}"
                )
            }
        }
    }

    // Create Playlist Dialog
    if (showCreatePlaylistDialog) {
        var playlistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text(stringResource(R.string.music_create_playlist), fontFamily = OutfitFontFamily) },
            text = {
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
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (playlistName.isNotBlank()) {
                            onCreatePlaylist(playlistName, pendingTrackForNewPlaylist)
                            pendingTrackForNewPlaylist = null
                            showCreatePlaylistDialog = false
                        }
                    },
                    modifier = Modifier.testTag("music_playlist_create_confirm")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Song to Playlist Bottom Sheet
    val targetTrack = trackForPlaylistSheet
    if (targetTrack != null) {
        ModalBottomSheet(
            onDismissRequest = { trackForPlaylistSheet = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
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
                    text = targetTrack.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        pendingTrackForNewPlaylist = targetTrack
                        trackForPlaylistSheet = null
                        showCreatePlaylistDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Playlist")
                }

                playlists.forEach { playlist ->
                    Surface(
                        onClick = {
                            onAddSongToPlaylist(playlist.id, targetTrack)
                            trackForPlaylistSheet = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${playlist.tracks.size} songs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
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
    onDeletePlaylist: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "playlist_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPlayAll,
                    enabled = playlist.tracks.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play All", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onShufflePlay,
                    enabled = playlist.tracks.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shuffle", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalIconButton(onClick = onDeletePlaylist) {
                    Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = "Delete Playlist")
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
                MusicTrackRow(
                    track = track,
                    isCurrentTrack = playbackState.currentTrack?.uriString == track.uriString,
                    isPlaying = playbackState.isPlaying,
                    onClick = { onPlayTrack(index) },
                    onAddToPlaylist = null,
                    onPlayNext = null,
                    onRemoveFromPlaylist = { onRemoveTrack(track.uriString) }
                )
            }
        }
    }
}

@Composable
internal fun MusicTrackRow(
    track: MusicTrack,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onAddToPlaylist: (() -> Unit)?,
    onPlayNext: (() -> Unit)?,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrentTrack) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isCurrentTrack) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_track_row_${track.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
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

            Text(
                text = formatDuration(track.durationMs),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )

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

@Composable
internal fun MusicEmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onAction, shape = RoundedCornerShape(14.dp)) {
                    Text(actionLabel)
                }
            }
        }
    }
}
