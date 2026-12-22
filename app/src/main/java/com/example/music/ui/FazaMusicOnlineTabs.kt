package com.example.music.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.music.model.MusicAlbum
import com.example.music.model.MusicArtist
import com.example.music.model.MusicPlaylist
import com.example.music.model.MusicTrack
import com.example.music.model.OnlineLoadState
import com.example.music.model.OnlineMusicSource
import com.example.music.model.OnlineMusicTab
import com.example.music.viewmodel.FazaMusicUiState

@Composable
fun FazaMusicOnlineContent(
    state: FazaMusicUiState,
    selectedTab: OnlineMusicTab,
    bottomContentPadding: Dp,
    onSelectOnlineSource: (OnlineMusicSource) -> Unit,
    onOpenYouTubeMusicWeb: (String, OnlineMusicTab?) -> Unit,
    onClearYtMusicSession: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onCloseAlbum: () -> Unit,
    onOpenArtist: (MusicArtist) -> Unit,
    onCloseArtist: () -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    onAddToQueue: (MusicTrack) -> Unit,
    onAddToPlaylist: (MusicTrack) -> Unit,
    onOpenInYouTubeMusic: (String, String?) -> Unit,
    onOpenCountrySettings: () -> Unit,
    onRetry: () -> Unit,
    onSwitchOffline: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Online source switcher (YouTube Music official web vs Open Stream native player)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OnlineMusicSource.entries.forEach { source ->
                val selected = state.onlineSource == source
                FilterChip(
                    selected = selected,
                    onClick = { onSelectOnlineSource(source) },
                    label = {
                        Text(
                            text = source.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("online_source_chip_${source.storageKey}")
                )
            }
        }

        // Primary YouTube Music official web integration
        if (state.onlineSource == OnlineMusicSource.YOUTUBE_MUSIC) {
            YouTubeMusicWebView(
                targetUrl = state.ytMusicWebUrl,
                countryFlag = state.selectedCountry.flag,
                countryName = state.selectedCountry.name,
                onOpenInApp = { url -> onOpenInYouTubeMusic("YouTube Music", url) },
                onSwitchOffline = onSwitchOffline,
                onSwitchToOpenStream = { onSelectOnlineSource(OnlineMusicSource.OPEN_STREAM) },
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        // Detail: Selected online album
        val album = state.selectedOnlineAlbum
        if (album != null) {
            OnlineAlbumDetailView(
                album = album,
                tracks = state.selectedOnlineAlbumTracks,
                isLoading = state.isLoadingOnlineAlbum,
                error = state.onlineAlbumError,
                currentTrackId = state.currentTrack?.id,
                isPlaying = state.isPlaying,
                favoriteIds = state.favoriteIds,
                bottomContentPadding = bottomContentPadding,
                onBack = onCloseAlbum,
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = onAddToPlaylist,
                onOpenInYouTubeMusic = onOpenInYouTubeMusic
            )
            return@Column
        }

        // Detail: Selected online artist
        val artist = state.selectedOnlineArtist
        if (artist != null) {
            OnlineArtistDetailView(
                artist = artist,
                isLoading = state.isLoadingOnlineArtist,
                error = state.onlineArtistError,
                currentTrackId = state.currentTrack?.id,
                isPlaying = state.isPlaying,
                favoriteIds = state.favoriteIds,
                bottomContentPadding = bottomContentPadding,
                onBack = onCloseArtist,
                onOpenAlbum = {
                    onCloseArtist()
                    onOpenAlbum(it)
                },
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = onAddToPlaylist,
                onOpenInYouTubeMusic = onOpenInYouTubeMusic
            )
            return@Column
        }

        // Dedicated Library tab for Open Stream + YouTube Music account entry
        if (selectedTab == OnlineMusicTab.LIBRARY) {
            OnlineLibraryView(
                state = state,
                bottomContentPadding = bottomContentPadding,
                onOpenYouTubeMusicLibrary = {
                    onOpenYouTubeMusicWeb("https://music.youtube.com/library", OnlineMusicTab.LIBRARY)
                },
                onClearYtMusicSession = onClearYtMusicSession,
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = onAddToPlaylist,
                onOpenInYouTubeMusic = onOpenInYouTubeMusic
            )
            return@Column
        }

        // Dedicated Search tab
        if (selectedTab == OnlineMusicTab.SEARCH) {
            OnlineSearchTabView(
                state = state,
                bottomContentPadding = bottomContentPadding,
                onSearchQueryChange = onSearchQueryChange,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = onAddToPlaylist,
                onOpenInYouTubeMusic = onOpenInYouTubeMusic
            )
            return@Column
        }

        // Active top-bar search override when browsing other tabs
        if (state.searchQuery.trim().isNotEmpty()) {
            OnlineSearchResultsView(
                state = state,
                bottomContentPadding = bottomContentPadding,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = onAddToPlaylist,
                onOpenInYouTubeMusic = onOpenInYouTubeMusic
            )
            return@Column
        }

        val loadState = state.onlineLoadState
        val hasContent = state.onlineHome.trendingSongs.isNotEmpty() || state.onlineHome.popularAlbums.isNotEmpty()

        if (loadState is OnlineLoadState.Loading && !hasContent) {
            MusicLoadingState("Discovering music in ${state.selectedCountry.flag} ${state.selectedCountry.name}…")
            return@Column
        }

        if (loadState is OnlineLoadState.Error && !hasContent) {
            Box(modifier = Modifier.padding(16.dp)) {
                OnlineOfflineBanner(
                    message = loadState.message,
                    isOffline = loadState.isOffline,
                    onRetry = onRetry,
                    onSwitchOffline = onSwitchOffline
                )
            }
            return@Column
        }

        when (selectedTab) {
            OnlineMusicTab.HOME -> OnlineHomeView(
                state = state,
                bottomContentPadding = bottomContentPadding,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = onAddToPlaylist,
                onOpenInYouTubeMusic = onOpenInYouTubeMusic,
                onOpenCountrySettings = onOpenCountrySettings,
                onRetry = onRetry,
                onSwitchOffline = onSwitchOffline
            )
            OnlineMusicTab.ALBUM -> OnlineAlbumsGridView(
                state = state,
                bottomContentPadding = bottomContentPadding,
                onOpenAlbum = onOpenAlbum,
                onRetry = onRetry,
                onSwitchOffline = onSwitchOffline
            )
            OnlineMusicTab.ARTIST -> OnlineArtistsGridView(
                state = state,
                bottomContentPadding = bottomContentPadding,
                onOpenArtist = onOpenArtist,
                onRetry = onRetry,
                onSwitchOffline = onSwitchOffline
            )
            OnlineMusicTab.SEARCH, OnlineMusicTab.LIBRARY -> Unit // handled above
        }
    }
}

@Composable
private fun OnlineLibraryView(
    state: FazaMusicUiState,
    bottomContentPadding: Dp,
    onOpenYouTubeMusicLibrary: () -> Unit,
    onClearYtMusicSession: () -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    onAddToQueue: (MusicTrack) -> Unit,
    onAddToPlaylist: (MusicTrack) -> Unit,
    onOpenInYouTubeMusic: (String, String?) -> Unit
) {
    var selectedPlaylist by remember { mutableStateOf<MusicPlaylist?>(null) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign Out of YouTube Music Web?") },
            text = { Text("This clears the embedded YouTube Music web session cookies inside FAZA Music. Your saved FAZA playlists and local music are not affected.") },
            confirmButton = {
                TextButton(onClick = {
                    showSignOutConfirm = false
                    onClearYtMusicSession()
                }) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            }
        )
    }

    val openPlaylist = selectedPlaylist
    if (openPlaylist != null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedPlaylist = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Library")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = openPlaylist.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${openPlaylist.tracks.size} song${if (openPlaylist.tracks.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (openPlaylist.tracks.isNotEmpty()) {
                item {
                    Button(
                        onClick = { onPlayTrack(openPlaylist.tracks.first(), openPlaylist.tracks) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play Playlist")
                    }
                }
                items(openPlaylist.tracks, key = { "pl_${openPlaylist.id}_${it.id}" }) { track ->
                    MusicTrackRow(
                        track = track,
                        isCurrent = state.currentTrack?.id == track.id,
                        isPlaying = state.isPlaying,
                        isFavorite = track.id in state.favoriteIds,
                        onPlay = { onPlayTrack(track, openPlaylist.tracks) },
                        onToggleFavorite = { onToggleFavorite(track.id) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onOpenInYouTubeMusic = {
                            onOpenInYouTubeMusic("${track.title} ${track.artist}", track.externalYtMusicUrl)
                        }
                    )
                }
            } else {
                item {
                    MusicStateCard(
                        icon = Icons.Rounded.QueueMusic,
                        title = "Empty Playlist",
                        message = "Add tracks from Online or Offline music to build this playlist."
                    )
                }
            }
        }
        return
    }

    val onlineFavorites = remember(state.favoriteIds, state.onlineHome.trendingSongs, state.recentlyPlayed) {
        val pool = (state.onlineHome.trendingSongs + state.recentlyPlayedOnline).distinctBy { it.id }
        pool.filter { it.id in state.favoriteIds }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // YouTube Music Account & Library card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth().testTag("online_ytmusic_account_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = "YouTube Music Account",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "YouTube Music Account",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (state.hasYtMusicCookieSession) {
                                    "Web session active on music.youtube.com"
                                } else {
                                    "Sign in inside the official YouTube Music web player"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "Sign-in happens directly on Google's official page. FAZA never requests or stores your Google password, and keeps your FAZA Online and Offline libraries separate.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenYouTubeMusicLibrary,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Open YT Library", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (state.hasYtMusicCookieSession) {
                            OutlinedButton(
                                onClick = { showSignOutConfirm = true },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Logout, contentDescription = "Sign out", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // User-created custom playlists
        item {
            MusicSectionHeader(
                title = "Your FAZA Playlists",
                subtitle = "${state.userPlaylists.size} saved"
            )
        }
        if (state.userPlaylists.isEmpty()) {
            item {
                MusicStateCard(
                    icon = Icons.Rounded.QueueMusic,
                    title = "No Custom Playlists Yet",
                    message = "Tap the menu icon on any song and choose Add to Playlist to create one."
                )
            }
        } else {
            items(state.userPlaylists, key = { "lib_pl_${it.id}" }) { pl ->
                Surface(
                    onClick = { selectedPlaylist = pl },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MusicArtwork(
                            artworkUri = pl.artworkUri,
                            fallbackIcon = Icons.Rounded.LibraryMusic,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(48.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pl.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pl.tracks.size} song${if (pl.tracks.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Saved Online Favorites
        item {
            MusicSectionHeader(
                title = "Online Favorites",
                subtitle = "${onlineFavorites.size} liked"
            )
        }
        if (onlineFavorites.isEmpty()) {
            item {
                MusicStateCard(
                    icon = Icons.Rounded.Favorite,
                    title = "No Online Favorites Yet",
                    message = "Tap the heart icon on any Open Stream track to save it here."
                )
            }
        } else {
            items(onlineFavorites, key = { "lib_fav_${it.id}" }) { track ->
                MusicTrackRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying,
                    isFavorite = true,
                    onPlay = { onPlayTrack(track, onlineFavorites) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onOpenInYouTubeMusic = {
                        onOpenInYouTubeMusic("${track.title} ${track.artist}", track.externalYtMusicUrl)
                    }
                )
            }
        }
    }
}

@Composable
private fun OnlineHomeView(
    state: FazaMusicUiState,
    bottomContentPadding: Dp,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onOpenArtist: (MusicArtist) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    onAddToQueue: (MusicTrack) -> Unit,
    onAddToPlaylist: (MusicTrack) -> Unit,
    onOpenInYouTubeMusic: (String, String?) -> Unit,
    onOpenCountrySettings: () -> Unit,
    onRetry: () -> Unit,
    onSwitchOffline: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Discover hero card with region selector
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Discover Online Music",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Full-length streams • ${state.selectedCountry.flag} ${state.selectedCountry.name}" +
                                    if (state.onlineHome.isFromCache) " • Cached" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            onClick = onOpenCountrySettings,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(state.selectedCountry.flag, style = MaterialTheme.typography.titleMedium)
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = "Change music country",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Stream full-length songs free via the open Audius catalog directly inside FAZA Music, or open any title in YouTube Music.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (state.onlineLoadState is OnlineLoadState.Error) {
            item {
                OnlineOfflineBanner(
                    message = state.onlineLoadState.message,
                    isOffline = state.onlineLoadState.isOffline,
                    onRetry = onRetry,
                    onSwitchOffline = onSwitchOffline
                )
            }
        }

        // Recently played online music
        if (state.recentlyPlayedOnline.isNotEmpty()) {
            item {
                MusicSectionHeader(
                    title = "Recently Played",
                    subtitle = "Your recent online listens"
                )
            }
            items(state.recentlyPlayedOnline.take(4), key = { "on_rec_${it.id}" }) { track ->
                MusicTrackRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying,
                    isFavorite = track.id in state.favoriteIds,
                    onPlay = { onPlayTrack(track, state.recentlyPlayedOnline) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onOpenInYouTubeMusic = {
                        onOpenInYouTubeMusic("${track.title} ${track.artist}", track.externalYtMusicUrl)
                    }
                )
            }
        }

        // Popular Albums horizontal carousel
        if (state.onlineHome.popularAlbums.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MusicSectionHeader(
                        title = "Popular Albums & Collections",
                        subtitle = "Top picks for ${state.selectedCountry.name}"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.onlineHome.popularAlbums.take(12), key = { it.id }) { album ->
                            MusicAlbumCard(
                                album = album,
                                onClick = { onOpenAlbum(album) }
                            )
                        }
                    }
                }
            }
        }

        // Recommended Artists carousel
        if (state.onlineHome.recommendedArtists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MusicSectionHeader(
                        title = "Recommended Artists",
                        subtitle = "Streaming right now"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.onlineHome.recommendedArtists.take(12), key = { it.id }) { artist ->
                            MusicArtistCard(
                                artist = artist,
                                onClick = { onOpenArtist(artist) }
                            )
                        }
                    }
                }
            }
        }

        // Trending Songs list
        if (state.onlineHome.trendingSongs.isNotEmpty()) {
            item {
                MusicSectionHeader(
                    title = "Trending Songs",
                    subtitle = "Full-length streams • ${state.selectedCountry.flag} ${state.selectedCountry.name}",
                    actionLabel = "Play All",
                    onAction = {
                        val first = state.onlineHome.trendingSongs.firstOrNull { it.uriString.isNotBlank() }
                        if (first != null) onPlayTrack(first, state.onlineHome.trendingSongs)
                    }
                )
            }
            items(state.onlineHome.trendingSongs, key = { it.id }) { track ->
                MusicTrackRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying,
                    isFavorite = track.id in state.favoriteIds,
                    onPlay = { onPlayTrack(track, state.onlineHome.trendingSongs) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onOpenInYouTubeMusic = {
                        onOpenInYouTubeMusic("${track.title} ${track.artist}", track.externalYtMusicUrl)
                    }
                )
            }
        }
    }
}

@Composable
private fun OnlineSearchTabView(
    state: FazaMusicUiState,
    bottomContentPadding: Dp,
    onSearchQueryChange: (String) -> Unit,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onOpenArtist: (MusicArtist) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    onAddToQueue: (MusicTrack) -> Unit,
    onAddToPlaylist: (MusicTrack) -> Unit,
    onOpenInYouTubeMusic: (String, String?) -> Unit
) {
    val quickTags = listOf("Bollywood", "Punjabi", "Hindi", "Lofi", "Pop", "Hip-Hop", "Chill", "Electronic")

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search songs, albums, artists…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = if (state.searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("music_online_search_tab_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickTags.forEach { tag ->
                FilterChip(
                    selected = state.searchQuery.equals(tag, ignoreCase = true),
                    onClick = { onSearchQueryChange(tag) },
                    label = { Text(tag) }
                )
            }
        }

        if (state.searchQuery.trim().isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MusicStateCard(
                        icon = Icons.Rounded.Search,
                        title = "Search Online Music",
                        message = "Find full-length songs, collections, and artists across the open Audius catalog, or tap a quick category above."
                    )
                }
            }
        } else {
            OnlineSearchResultsView(
                state = state,
                bottomContentPadding = bottomContentPadding,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = onAddToPlaylist,
                onOpenInYouTubeMusic = onOpenInYouTubeMusic
            )
        }
    }
}

@Composable
private fun OnlineAlbumsGridView(
    state: FazaMusicUiState,
    bottomContentPadding: Dp,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onRetry: () -> Unit,
    onSwitchOffline: () -> Unit
) {
    if (state.onlineHome.popularAlbums.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
            OnlineOfflineBanner(
                message = "No online albums loaded yet for ${state.selectedCountry.name}.",
                isOffline = state.onlineLoadState is OnlineLoadState.Error && state.onlineLoadState.isOffline,
                onRetry = onRetry,
                onSwitchOffline = onSwitchOffline
            )
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomContentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(state.onlineHome.popularAlbums, key = { it.id }) { album ->
            MusicAlbumCard(
                album = album,
                width = null,
                onClick = { onOpenAlbum(album) }
            )
        }
    }
}

@Composable
private fun OnlineArtistsGridView(
    state: FazaMusicUiState,
    bottomContentPadding: Dp,
    onOpenArtist: (MusicArtist) -> Unit,
    onRetry: () -> Unit,
    onSwitchOffline: () -> Unit
) {
    if (state.onlineHome.recommendedArtists.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
            OnlineOfflineBanner(
                message = "No online artists loaded yet for ${state.selectedCountry.name}.",
                isOffline = state.onlineLoadState is OnlineLoadState.Error && state.onlineLoadState.isOffline,
                onRetry = onRetry,
                onSwitchOffline = onSwitchOffline
            )
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 128.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomContentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(state.onlineHome.recommendedArtists, key = { it.id }) { artist ->
            MusicArtistCard(
                artist = artist,
                width = null,
                onClick = { onOpenArtist(artist) }
            )
        }
    }
}

@Composable
private fun OnlineSearchResultsView(
    state: FazaMusicUiState,
    bottomContentPadding: Dp,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onOpenArtist: (MusicArtist) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    onAddToQueue: (MusicTrack) -> Unit,
    onAddToPlaylist: (MusicTrack) -> Unit,
    onOpenInYouTubeMusic: (String, String?) -> Unit
) {
    val results = state.onlineSearchResults
    if (results.isLoading) {
        MusicLoadingState("Searching \"${state.searchQuery}\"…")
        return
    }
    if (!results.error.isNullOrBlank()) {
        Box(modifier = Modifier.padding(16.dp)) {
            MusicStateCard(
                icon = Icons.Rounded.Search,
                title = "Search Unavailable",
                message = results.error,
                primaryActionLabel = "Search in YouTube Music",
                onPrimaryAction = { onOpenInYouTubeMusic(state.searchQuery, null) }
            )
        }
        return
    }
    if (results.songs.isEmpty() && results.albums.isEmpty() && results.artists.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
            MusicStateCard(
                icon = Icons.Rounded.Search,
                title = "No Online Matches",
                message = "Try a different song, album, or artist name — or search directly in YouTube Music.",
                primaryActionLabel = "Search in YouTube Music",
                onPrimaryAction = { onOpenInYouTubeMusic(state.searchQuery, null) }
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (results.artists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MusicSectionHeader(title = "Artists")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(results.artists, key = { it.id }) { artist ->
                            MusicArtistCard(artist = artist, onClick = { onOpenArtist(artist) })
                        }
                    }
                }
            }
        }
        if (results.albums.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MusicSectionHeader(title = "Albums & Collections")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(results.albums, key = { it.id }) { album ->
                            MusicAlbumCard(album = album, onClick = { onOpenAlbum(album) })
                        }
                    }
                }
            }
        }
        if (results.songs.isNotEmpty()) {
            item {
                MusicSectionHeader(
                    title = "Songs",
                    subtitle = "${results.songs.size} full-length tracks"
                )
            }
            items(results.songs, key = { it.id }) { track ->
                MusicTrackRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying,
                    isFavorite = track.id in state.favoriteIds,
                    onPlay = { onPlayTrack(track, results.songs) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onOpenInYouTubeMusic = {
                        onOpenInYouTubeMusic("${track.title} ${track.artist}", track.externalYtMusicUrl)
                    }
                )
            }
        }
    }
}

@Composable
private fun OnlineAlbumDetailView(
    album: MusicAlbum,
    tracks: List<MusicTrack>,
    isLoading: Boolean,
    error: String?,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    onAddToQueue: (MusicTrack) -> Unit,
    onAddToPlaylist: (MusicTrack) -> Unit,
    onOpenInYouTubeMusic: (String, String?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                MusicArtwork(
                    artworkUri = album.artworkUri,
                    fallbackIcon = Icons.Rounded.Album,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = album.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(album.artist)
                            if (!album.genre.isNullOrBlank()) append(" • ${album.genre}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tracks.any { it.uriString.isNotBlank() }) {
                    Button(
                        onClick = {
                            tracks.firstOrNull { it.uriString.isNotBlank() }?.let { onPlayTrack(it, tracks) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play All")
                    }
                }
                OutlinedButton(
                    onClick = {
                        onOpenInYouTubeMusic("${album.title} ${album.artist} album", album.externalYtMusicUrl)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("YouTube Music", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (isLoading) {
            item { MusicLoadingState("Loading album tracks…") }
        } else if (!error.isNullOrBlank() && tracks.isEmpty()) {
            item {
                MusicStateCard(
                    icon = Icons.Rounded.Album,
                    title = "Tracks Unavailable",
                    message = error,
                    primaryActionLabel = "Open in YouTube Music",
                    onPrimaryAction = {
                        onOpenInYouTubeMusic("${album.title} ${album.artist}", album.externalYtMusicUrl)
                    }
                )
            }
        } else {
            items(tracks, key = { it.id }) { track ->
                MusicTrackRow(
                    track = track,
                    isCurrent = currentTrackId == track.id,
                    isPlaying = isPlaying,
                    isFavorite = track.id in favoriteIds,
                    onPlay = { onPlayTrack(track, tracks) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onOpenInYouTubeMusic = {
                        onOpenInYouTubeMusic("${track.title} ${track.artist}", track.externalYtMusicUrl)
                    }
                )
            }
        }
    }
}

@Composable
private fun OnlineArtistDetailView(
    artist: MusicArtist,
    isLoading: Boolean,
    error: String?,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    onAddToQueue: (MusicTrack) -> Unit,
    onAddToPlaylist: (MusicTrack) -> Unit,
    onOpenInYouTubeMusic: (String, String?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                MusicArtwork(
                    artworkUri = artist.artworkUri,
                    fallbackIcon = Icons.Rounded.Person,
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist.genre ?: "Online Artist",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = {
                    onOpenInYouTubeMusic("${artist.name} artist", artist.externalYtMusicUrl)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Artist in YouTube Music")
            }
        }

        if (isLoading && artist.tracks.isEmpty()) {
            item { MusicLoadingState("Loading artist tracks & albums…") }
        } else if (!error.isNullOrBlank() && artist.tracks.isEmpty() && artist.albums.isEmpty()) {
            item {
                MusicStateCard(
                    icon = Icons.Rounded.Person,
                    title = "Couldn't Load Artist",
                    message = error,
                    primaryActionLabel = "Open in YouTube Music",
                    onPrimaryAction = {
                        onOpenInYouTubeMusic(artist.name, artist.externalYtMusicUrl)
                    }
                )
            }
        }

        if (artist.albums.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MusicSectionHeader(title = "Albums & Collections")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(artist.albums, key = { it.id }) { album ->
                            MusicAlbumCard(album = album, onClick = { onOpenAlbum(album) })
                        }
                    }
                }
            }
        }

        if (artist.tracks.isNotEmpty()) {
            item { MusicSectionHeader(title = "Popular Tracks") }
            items(artist.tracks, key = { it.id }) { track ->
                MusicTrackRow(
                    track = track,
                    isCurrent = currentTrackId == track.id,
                    isPlaying = isPlaying,
                    isFavorite = track.id in favoriteIds,
                    onPlay = { onPlayTrack(track, artist.tracks) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onOpenInYouTubeMusic = {
                        onOpenInYouTubeMusic("${track.title} ${track.artist}", track.externalYtMusicUrl)
                    }
                )
            }
        }
    }
}
