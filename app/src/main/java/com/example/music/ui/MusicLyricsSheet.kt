package com.example.music.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.music.data.LrcLibLyrics
import com.example.music.data.LrcLibRepository
import com.example.music.data.LyricsUiState

@Composable
fun MusicLyricsScreen(
    trackTitle: String,
    trackArtist: String,
    lyricsState: LyricsUiState,
    currentPositionMs: Long,
    searchResults: List<LrcLibLyrics>,
    isSearching: Boolean,
    searchError: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSearch: (String) -> Unit,
    onSelectResult: (LrcLibLyrics) -> Unit,
    onClearSearch: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showSearchPanel by remember { mutableStateOf(false) }

    BackHandler {
        if (showSearchPanel) {
            showSearchPanel = false
            searchQuery = ""
            onClearSearch()
        } else {
            onBack()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("lyrics_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to player",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trackTitle.ifBlank { "Lyrics" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = trackArtist.ifBlank { "LRCLIB Synced Lyrics" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        showSearchPanel = !showSearchPanel
                        if (!showSearchPanel) {
                            searchQuery = ""
                            onClearSearch()
                        } else if (searchQuery.isBlank() && trackTitle.isNotBlank()) {
                            searchQuery = "$trackTitle $trackArtist".trim()
                            onSearch(searchQuery)
                        }
                    },
                    modifier = Modifier.testTag("lyrics_search_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (showSearchPanel) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (showSearchPanel) "Close lyrics search" else "Search LRCLIB lyrics",
                        tint = if (showSearchPanel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("lyrics_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh lyrics",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Inline LRCLIB search box when toggled
            if (showSearchPanel) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            onSearch(it)
                        },
                        placeholder = { Text("Search song or artist on LRCLIB…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    onClearSearch()
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lyrics_search_input")
                    )

                    if (isSearching) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    } else if (!searchError.isNullOrBlank()) {
                        Text(
                            text = searchError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    } else if (searchResults.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            items(searchResults, key = { it.id }) { item ->
                                Surface(
                                    onClick = {
                                        onSelectResult(item)
                                        showSearchPanel = false
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (item.hasSyncedLyrics) Icons.Rounded.Lyrics else Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = if (item.hasSyncedLyrics) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.trackName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = listOfNotNull(
                                                    item.artistName.takeIf { it.isNotBlank() },
                                                    item.albumName.takeIf { it.isNotBlank() }
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (item.hasSyncedLyrics) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHighest
                                            }
                                        ) {
                                            Text(
                                                text = when {
                                                    item.instrumental -> "Instrumental"
                                                    item.hasSyncedLyrics -> "Synced"
                                                    else -> "Plain"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (item.hasSyncedLyrics) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (searchQuery.trim().length >= 2) {
                        Text(
                            text = "No lyrics matches found on LRCLIB.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            // Main lyrics content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (lyricsState) {
                    LyricsUiState.Idle, LyricsUiState.Loading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Finding synced lyrics on LRCLIB…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    is LyricsUiState.NotFound -> {
                        LyricsEmptyState(
                            title = "Lyrics Not Found",
                            message = lyricsState.message,
                            primaryActionLabel = "Search LRCLIB",
                            onPrimaryAction = {
                                showSearchPanel = true
                                if (searchQuery.isBlank() && trackTitle.isNotBlank()) {
                                    searchQuery = "$trackTitle $trackArtist".trim()
                                    onSearch(searchQuery)
                                }
                            },
                            onRetry = onRefresh
                        )
                    }

                    is LyricsUiState.Error -> {
                        LyricsEmptyState(
                            title = "Could Not Load Lyrics",
                            message = lyricsState.message,
                            primaryActionLabel = "Try Again",
                            onPrimaryAction = onRefresh,
                            onRetry = null
                        )
                    }

                    is LyricsUiState.Loaded -> {
                        val lyrics = lyricsState.lyrics
                        when {
                            lyrics.instrumental -> {
                                LyricsEmptyState(
                                    title = "Instrumental Track",
                                    message = "LRCLIB marks this track as instrumental with no vocals.",
                                    primaryActionLabel = "Search Another Version",
                                    onPrimaryAction = {
                                        showSearchPanel = true
                                        searchQuery = "$trackTitle $trackArtist".trim()
                                        onSearch(searchQuery)
                                    },
                                    onRetry = null
                                )
                            }

                            lyrics.hasSyncedLyrics -> {
                                val listState = rememberLazyListState()
                                val activeIndex = remember(lyrics.syncedLines, currentPositionMs) {
                                    LrcLibRepository.activeLineIndex(lyrics.syncedLines, currentPositionMs)
                                }

                                LaunchedEffect(activeIndex) {
                                    if (activeIndex >= 0) {
                                        val scrollTarget = (activeIndex - 3).coerceAtLeast(0)
                                        listState.animateScrollToItem(scrollTarget)
                                    }
                                }

                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 20.dp),
                                    contentPadding = PaddingValues(top = 16.dp, bottom = 36.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    itemsIndexed(lyrics.syncedLines) { index, line ->
                                        val isActive = index == activeIndex
                                        val isPast = activeIndex >= 0 && index < activeIndex
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onSeekTo(line.timeMs) }
                                                .heightIn(min = 48.dp)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = line.text,
                                                style = if (isActive) {
                                                    MaterialTheme.typography.titleLarge
                                                } else {
                                                    MaterialTheme.typography.titleMedium
                                                },
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isActive -> MaterialTheme.colorScheme.primary
                                                    isPast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                    else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isActive) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = formatMusicDuration(line.timeMs),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            lyrics.hasPlainLyrics -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 24.dp, vertical = 16.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier.padding(bottom = 16.dp)
                                    ) {
                                        Text(
                                            text = "Plain Lyrics (Unsynced)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = lyrics.plainLyrics.orEmpty(),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        lineHeight = MaterialTheme.typography.headlineSmall.lineHeight
                                    )
                                    Spacer(modifier = Modifier.height(28.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Attribution footer
            Text(
                text = "Lyrics powered by LRCLIB (lrclib.net)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun LyricsEmptyState(
    title: String,
    message: String,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    onRetry: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.Lyrics,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(onClick = onPrimaryAction) {
            Text(primaryActionLabel)
        }
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(6.dp))
            TextButton(onClick = onRetry) {
                Text("Retry Auto-Match")
            }
        }
    }
}
