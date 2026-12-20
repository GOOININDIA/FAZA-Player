package com.example.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.train.FazaTrainViewModel
import com.example.train.StationDirectoryEntry
import com.example.train.TrainSearchHistoryItem
import com.example.train.TrainSearchMode
import com.example.train.TrainSummaryResult
import com.example.train.TrainTrackingUiState
import com.example.ui.components.AutoFitText
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.LiveStatusGreen
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily

@Composable
fun FazaTrainScreen(
    viewModel: FazaTrainViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val searchMode by viewModel.searchMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val fromStationQuery by viewModel.fromStationQuery.collectAsStateWithLifecycle()
    val toStationQuery by viewModel.toStationQuery.collectAsStateWithLifecycle()
    val trainAutoSuggestions by viewModel.trainAutoSuggestions.collectAsStateWithLifecycle()
    val fromSuggestions by viewModel.fromStationSuggestions.collectAsStateWithLifecycle()
    val toSuggestions by viewModel.toStationSuggestions.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val searchNotice by viewModel.searchNotice.collectAsStateWithLifecycle()
    val trackingState by viewModel.trackingState.collectAsStateWithLifecycle()
    val selectedStartDayOffset by viewModel.selectedStartDayOffset.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshingLive.collectAsStateWithLifecycle()
    val autoRefreshEnabled by viewModel.autoRefreshEnabled.collectAsStateWithLifecycle()
    val liveAlertsEnabled by viewModel.liveAlertsEnabled.collectAsStateWithLifecycle()
    val favouriteTrains by viewModel.favouriteTrains.collectAsStateWithLifecycle()
    val downloadedTrains by viewModel.downloadedTrains.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()

    DisposableEffect(viewModel) {
        viewModel.setScreenActive(true)
        onDispose { viewModel.setScreenActive(false) }
    }

    BackHandler {
        if (trackingState !is TrainTrackingUiState.Idle) {
            viewModel.closeTrainDashboard()
        } else {
            onBack()
        }
    }

    AnimatedContent(
        targetState = trackingState,
        label = "faza_train_root_state"
    ) { state ->
        when (state) {
            is TrainTrackingUiState.Ready -> {
                FazaTrainDashboard(
                    state = state,
                    isOnline = isOnline,
                    isRefreshing = isRefreshing,
                    selectedStartDayOffset = selectedStartDayOffset,
                    autoRefreshEnabled = autoRefreshEnabled,
                    liveAlertsEnabled = liveAlertsEnabled,
                    onSelectStartDayOffset = viewModel::setStartDayOffset,
                    onRefresh = { viewModel.refreshActiveTrain(manual = true) },
                    onToggleFavourite = viewModel::toggleFavouriteForActiveTrain,
                    onToggleDownloadOffline = viewModel::toggleOfflineDownloadForActiveTrain,
                    onToggleAutoRefresh = viewModel::toggleAutoRefresh,
                    onToggleLiveAlerts = viewModel::toggleLiveAlerts,
                    onShareText = viewModel::buildShareStatusText,
                    onBackToSearch = viewModel::closeTrainDashboard
                )
            }

            TrainTrackingUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = if (isOnline) "Fetching live running status & route..." else "Loading offline train schedule...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is TrainTrackingUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier.widthIn(max = 460.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Unable to Open Train",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = viewModel::closeTrainDashboard,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Back")
                                }
                                if (state.canRetry) {
                                    Button(
                                        onClick = { viewModel.refreshActiveTrain(manual = true) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TrainTrackingUiState.Idle -> {
                FazaTrainSearchHub(
                    isOnline = isOnline,
                    searchMode = searchMode,
                    searchQuery = searchQuery,
                    fromStationQuery = fromStationQuery,
                    toStationQuery = toStationQuery,
                    trainAutoSuggestions = trainAutoSuggestions,
                    fromSuggestions = fromSuggestions,
                    toSuggestions = toSuggestions,
                    searchResults = searchResults,
                    isSearching = isSearching,
                    searchNotice = searchNotice,
                    favouriteTrains = favouriteTrains,
                    downloadedTrains = downloadedTrains,
                    recentSearches = recentSearches,
                    onBack = onBack,
                    onSelectSearchMode = viewModel::setSearchMode,
                    onSearchQueryChanged = viewModel::onSearchQueryChanged,
                    onFromChanged = viewModel::onFromStationChanged,
                    onToChanged = viewModel::onToStationChanged,
                    onPickFromStation = viewModel::selectFromStation,
                    onPickToStation = viewModel::selectToStation,
                    onSwapStations = viewModel::swapStations,
                    onSubmitSearch = viewModel::executeSearch,
                    onSelectTrain = { number, q -> viewModel.openTrain(number, q) },
                    onClearRecents = viewModel::clearRecentSearches
                )
            }
        }
    }
}

@Composable
private fun FazaTrainSearchHub(
    isOnline: Boolean,
    searchMode: TrainSearchMode,
    searchQuery: String,
    fromStationQuery: String,
    toStationQuery: String,
    trainAutoSuggestions: List<TrainSummaryResult>,
    fromSuggestions: List<StationDirectoryEntry>,
    toSuggestions: List<StationDirectoryEntry>,
    searchResults: List<TrainSummaryResult>,
    isSearching: Boolean,
    searchNotice: String?,
    favouriteTrains: List<TrainSummaryResult>,
    downloadedTrains: List<TrainSummaryResult>,
    recentSearches: List<TrainSearchHistoryItem>,
    onBack: () -> Unit,
    onSelectSearchMode: (TrainSearchMode) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onFromChanged: (String) -> Unit,
    onToChanged: (String) -> Unit,
    onPickFromStation: (StationDirectoryEntry) -> Unit,
    onPickToStation: (StationDirectoryEntry) -> Unit,
    onSwapStations: () -> Unit,
    onSubmitSearch: () -> Unit,
    onSelectTrain: (String, String?) -> Unit,
    onClearRecents: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        ExpressiveAmbientHeaderBackdrop(
            tone = BentoTone.SKY_BLUE,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding,
                top = 8.dp,
                bottom = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("faza_train_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Train,
                                contentDescription = "FAZA Train",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AutoFitText(
                            text = "FAZA Train",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            minVisualSizeDp = 11.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Indian Railways Companion",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    ConnectivityStatusPill(isOnline = isOnline)
                }
            }

            // Search Card
            item(key = "search_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ModeSelectorChip(
                                label = "Train No / Name",
                                selected = searchMode == TrainSearchMode.TRAIN_NAME_OR_NUMBER,
                                onClick = { onSelectSearchMode(TrainSearchMode.TRAIN_NAME_OR_NUMBER) },
                                modifier = Modifier.weight(1f),
                                testTag = "faza_train_mode_number"
                            )
                            ModeSelectorChip(
                                label = "From → To Station",
                                selected = searchMode == TrainSearchMode.SOURCE_TO_DESTINATION,
                                onClick = { onSelectSearchMode(TrainSearchMode.SOURCE_TO_DESTINATION) },
                                modifier = Modifier.weight(1f),
                                testTag = "faza_train_mode_station"
                            )
                        }

                        if (searchMode == TrainSearchMode.TRAIN_NAME_OR_NUMBER) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChanged,
                                singleLine = true,
                                label = { Text("Train number or name (e.g. 12301, Rajdhani)") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchQueryChanged("") }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("faza_train_search_input")
                            )

                            // Auto-suggestions while typing
                            AnimatedVisibility(visible = searchQuery.isNotBlank() && trainAutoSuggestions.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Quick suggestions",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(trainAutoSuggestions, key = { "sug_${it.trainNumber}" }) { item ->
                                            Surface(
                                                onClick = { onSelectTrain(item.trainNumber, searchQuery) },
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .heightIn(min = 40.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = item.trainNumber,
                                                        fontFamily = SplineSansMonoFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    AutoFitText(
                                                        text = item.trainName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        minVisualSizeDp = 7.5.dp,
                                                        modifier = Modifier.widthIn(max = 170.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Source -> Destination Search
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = fromStationQuery,
                                        onValueChange = onFromChanged,
                                        singleLine = true,
                                        label = { Text("From station (e.g. NDLS)") },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("faza_train_from_input")
                                    )
                                    OutlinedTextField(
                                        value = toStationQuery,
                                        onValueChange = onToChanged,
                                        singleLine = true,
                                        label = { Text("To station (e.g. HWH)") },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("faza_train_to_input")
                                    )
                                }
                                IconButton(
                                    onClick = onSwapStations,
                                    modifier = Modifier.testTag("faza_train_swap_stations")
                                ) {
                                    Icon(Icons.Rounded.SwapVert, contentDescription = "Swap stations")
                                }
                            }

                            AnimatedVisibility(visible = fromSuggestions.isNotEmpty() || toSuggestions.isNotEmpty()) {
                                val pickingFrom = fromSuggestions.isNotEmpty()
                                val suggestions = if (pickingFrom) fromSuggestions else toSuggestions
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (pickingFrom) "Select Source Station" else "Select Destination Station",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(suggestions, key = { it.code }) { st ->
                                            Surface(
                                                onClick = {
                                                    if (pickingFrom) onPickFromStation(st) else onPickToStation(st)
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .heightIn(min = 40.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                ) {
                                                    Text(
                                                        text = "${st.code} • ${st.name}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = onSubmitSearch,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("faza_train_find_between_btn")
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Find Trains", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            if (!searchNotice.isNullOrBlank()) {
                item(key = "search_notice") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = searchNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Favourite Trains Section
            if (favouriteTrains.isNotEmpty()) {
                item(key = "favourites_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitleRow(
                            icon = Icons.Rounded.Favorite,
                            title = "Favourite Trains (${favouriteTrains.size})",
                            tint = Color(0xFFEF4444)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(favouriteTrains, key = { "fav_${it.trainNumber}" }) { train ->
                                SavedTrainCard(
                                    train = train,
                                    onClick = { onSelectTrain(train.trainNumber, train.trainNumber) }
                                )
                            }
                        }
                    }
                }
            }

            // Downloaded Offline Schedules Section
            if (downloadedTrains.isNotEmpty()) {
                item(key = "downloaded_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitleRow(
                            icon = Icons.Rounded.Bookmark,
                            title = "Offline Schedules (${downloadedTrains.size})",
                            tint = LiveStatusGreen
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(downloadedTrains, key = { "dl_${it.trainNumber}" }) { train ->
                                SavedTrainCard(
                                    train = train,
                                    onClick = { onSelectTrain(train.trainNumber, train.trainNumber) }
                                )
                            }
                        }
                    }
                }
            }

            // Recent Searches Section
            if (recentSearches.isNotEmpty()) {
                item(key = "recent_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionTitleRow(
                                icon = Icons.Rounded.History,
                                title = "Recent Searches",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = onClearRecents,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Clear")
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recentSearches, key = { "rec_${it.trainNumber}" }) { rec ->
                                Surface(
                                    onClick = { onSelectTrain(rec.trainNumber, rec.trainNumber) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 40.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = rec.trainNumber,
                                            fontFamily = SplineSansMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${rec.sourceCode} → ${rec.destinationCode}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Search Results Section
            item(key = "results_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isOnline) "Trains & Live Directory" else "Offline Timetable Directory",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (isSearching) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
            }

            if (searchResults.isEmpty() && !isSearching) {
                item(key = "empty_results") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Train,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No matching trains found",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isOnline) {
                                    "Try another 5-digit train number, train name, or station code."
                                } else {
                                    "You are offline. Search downloaded schedules or connect to internet for all Indian trains."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(searchResults, key = { "res_${it.trainNumber}" }) { item ->
                    TrainSearchResultCard(
                        train = item,
                        onClick = {
                            val queryTag = if (searchMode == TrainSearchMode.TRAIN_NAME_OR_NUMBER) {
                                searchQuery.ifBlank { item.trainNumber }
                            } else {
                                "${item.sourceCode} → ${item.destinationCode}"
                            }
                            onSelectTrain(item.trainNumber, queryTag)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeSelectorChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            AutoFitText(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                minVisualSizeDp = 8.dp
            )
        }
    }
}

@Composable
private fun SectionTitleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SavedTrainCard(
    train: TrainSummaryResult,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .widthIn(min = 200.dp, max = 250.dp)
            .heightIn(min = 48.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = train.trainNumber,
                    fontFamily = SplineSansMonoFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = train.trainType,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AutoFitText(
                text = train.trainName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                minVisualSizeDp = 8.5.dp,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "${train.sourceCode} → ${train.destinationCode}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TrainSearchResultCard(
    train: TrainSummaryResult,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("faza_train_result_${train.trainNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = train.trainNumber,
                        fontFamily = SplineSansMonoFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = train.trainType,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                AutoFitText(
                    text = train.trainName,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyLarge,
                    minVisualSizeDp = 9.5.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "${train.sourceCode} (${train.departureTime}) → ${train.destinationCode} (${train.arrivalTime})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                if (train.isDownloaded || train.isFavourite) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (train.isFavourite) {
                            Text(
                                text = "Favourite",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFEF4444)
                            )
                        }
                        if (train.isDownloaded) {
                            Text(
                                text = "Offline Saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = LiveStatusGreen
                            )
                        }
                    }
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open train",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
