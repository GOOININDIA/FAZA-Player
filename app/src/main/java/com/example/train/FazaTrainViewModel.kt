package com.example.train

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FazaDatabase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class FazaTrainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val dao = FazaDatabase.getInstance(appContext).fazaTrainDao()
    private val repository = FazaTrainRepository(dao)

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    val favouriteTrains: StateFlow<List<TrainSummaryResult>> =
        repository.observeFavouriteTrains()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedTrains: StateFlow<List<TrainSummaryResult>> =
        repository.observeDownloadedTrains()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSearches: StateFlow<List<TrainSearchHistoryItem>> =
        repository.observeRecentSearches()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchMode = MutableStateFlow(TrainSearchMode.TRAIN_NAME_OR_NUMBER)
    val searchMode: StateFlow<TrainSearchMode> = _searchMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _fromStationQuery = MutableStateFlow("")
    val fromStationQuery: StateFlow<String> = _fromStationQuery.asStateFlow()

    private val _toStationQuery = MutableStateFlow("")
    val toStationQuery: StateFlow<String> = _toStationQuery.asStateFlow()

    private val _trainAutoSuggestions = MutableStateFlow(IndianRailwaysCatalog.searchTrains("", limit = 6))
    val trainAutoSuggestions: StateFlow<List<TrainSummaryResult>> = _trainAutoSuggestions.asStateFlow()

    private val _fromStationSuggestions = MutableStateFlow<List<StationDirectoryEntry>>(emptyList())
    val fromStationSuggestions: StateFlow<List<StationDirectoryEntry>> = _fromStationSuggestions.asStateFlow()

    private val _toStationSuggestions = MutableStateFlow<List<StationDirectoryEntry>>(emptyList())
    val toStationSuggestions: StateFlow<List<StationDirectoryEntry>> = _toStationSuggestions.asStateFlow()

    private val _searchResults = MutableStateFlow(IndianRailwaysCatalog.searchTrains("", limit = 10))
    val searchResults: StateFlow<List<TrainSummaryResult>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _searchNotice = MutableStateFlow<String?>(null)
    val searchNotice: StateFlow<String?> = _searchNotice.asStateFlow()

    private val _trackingState = MutableStateFlow<TrainTrackingUiState>(TrainTrackingUiState.Idle)
    val trackingState: StateFlow<TrainTrackingUiState> = _trackingState.asStateFlow()

    private val _selectedStartDayOffset = MutableStateFlow(0) // 0=Today, -1=Yesterday
    val selectedStartDayOffset: StateFlow<Int> = _selectedStartDayOffset.asStateFlow()

    private val _isRefreshingLive = MutableStateFlow(false)
    val isRefreshingLive: StateFlow<Boolean> = _isRefreshingLive.asStateFlow()

    private val _autoRefreshEnabled = MutableStateFlow(true)
    val autoRefreshEnabled: StateFlow<Boolean> = _autoRefreshEnabled.asStateFlow()

    private val _liveAlertsEnabled = MutableStateFlow(false)
    val liveAlertsEnabled: StateFlow<Boolean> = _liveAlertsEnabled.asStateFlow()

    private val _isScreenActive = MutableStateFlow(false)

    private var searchJob: Job? = null
    private var autoRefreshJob: Job? = null
    private var activeTrainNumber: String? = null
    private var lastNotifiedSignature: String? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val online = connectivityManager?.getNetworkCapabilities(network)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                ?: true
            onConnectivityChanged(online)
        }

        override fun onLost(network: Network) {
            onConnectivityChanged(checkCurrentConnectivity())
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val online = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            onConnectivityChanged(online)
        }
    }

    init {
        val cm = connectivityManager
        if (cm != null) {
            runCatching {
                cm.registerDefaultNetworkCallback(networkCallback)
            }.onFailure {
                runCatching {
                    val request = NetworkRequest.Builder()
                        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        .build()
                    cm.registerNetworkCallback(request, networkCallback)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        autoRefreshJob?.cancel()
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
    }

    fun setScreenActive(active: Boolean) {
        _isScreenActive.value = active
        if (active) {
            _isOnline.value = checkCurrentConnectivity()
            restartAutoRefreshLoopIfNeeded()
        } else {
            autoRefreshJob?.cancel()
        }
    }

    fun setSearchMode(mode: TrainSearchMode) {
        _searchMode.value = mode
        _searchNotice.value = null
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        _trainAutoSuggestions.value = IndianRailwaysCatalog.searchTrains(query, limit = 6)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(220L)
            executeSearch()
        }
    }

    fun onFromStationChanged(value: String) {
        _fromStationQuery.value = value
        _fromStationSuggestions.value = if (value.isBlank()) {
            emptyList()
        } else {
            IndianRailwaysCatalog.searchStations(value, limit = 6)
        }
    }

    fun onToStationChanged(value: String) {
        _toStationQuery.value = value
        _toStationSuggestions.value = if (value.isBlank()) {
            emptyList()
        } else {
            IndianRailwaysCatalog.searchStations(value, limit = 6)
        }
    }

    fun selectFromStation(entry: StationDirectoryEntry) {
        _fromStationQuery.value = "${entry.code} - ${entry.name}"
        _fromStationSuggestions.value = emptyList()
    }

    fun selectToStation(entry: StationDirectoryEntry) {
        _toStationQuery.value = "${entry.code} - ${entry.name}"
        _toStationSuggestions.value = emptyList()
    }

    fun swapStations() {
        val f = _fromStationQuery.value
        _fromStationQuery.value = _toStationQuery.value
        _toStationQuery.value = f
        _fromStationSuggestions.value = emptyList()
        _toStationSuggestions.value = emptyList()
    }

    fun executeSearch() {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _isSearching.value = true
            val online = checkCurrentConnectivity()
            _isOnline.value = online
            val outcome = if (_searchMode.value == TrainSearchMode.TRAIN_NAME_OR_NUMBER) {
                repository.searchTrains(_searchQuery.value, online)
            } else {
                repository.searchTrainsBetweenStations(_fromStationQuery.value, _toStationQuery.value, online)
            }
            _searchResults.value = outcome.results
            _searchNotice.value = outcome.notice
            _isSearching.value = false
        }
    }

    fun openTrain(trainNumber: String, recordQuery: String? = null) {
        val cleanNo = trainNumber.trim()
        if (cleanNo.isEmpty()) return
        activeTrainNumber = cleanNo
        _trainAutoSuggestions.value = emptyList()
        viewModelScope.launch {
            _trackingState.value = TrainTrackingUiState.Loading
            val state = repository.loadTrainDashboard(
                trainNumber = cleanNo,
                startDayOffset = _selectedStartDayOffset.value,
                isOnline = _isOnline.value,
                recordSearchQuery = recordQuery ?: cleanNo
            )
            _trackingState.value = state
            restartAutoRefreshLoopIfNeeded()
        }
    }

    fun closeTrainDashboard() {
        activeTrainNumber = null
        autoRefreshJob?.cancel()
        _trackingState.value = TrainTrackingUiState.Idle
    }

    fun setStartDayOffset(offset: Int) {
        val clamped = offset.coerceIn(-2, 0)
        if (_selectedStartDayOffset.value == clamped) return
        _selectedStartDayOffset.value = clamped
        refreshActiveTrain(manual = true)
    }

    fun refreshActiveTrain(manual: Boolean = true) {
        val trainNo = activeTrainNumber ?: return
        if (manual) _isRefreshingLive.value = true
        viewModelScope.launch {
            val online = checkCurrentConnectivity()
            _isOnline.value = online
            val prevTracking = (_trackingState.value as? TrainTrackingUiState.Ready)?.tracking
            val nextState = repository.loadTrainDashboard(
                trainNumber = trainNo,
                startDayOffset = _selectedStartDayOffset.value,
                isOnline = online
            )
            _trackingState.value = nextState
            _isRefreshingLive.value = false

            if (nextState is TrainTrackingUiState.Ready && nextState.tracking != null) {
                evaluateLiveAlerts(prevTracking, nextState.tracking)
            }
        }
    }

    fun toggleAutoRefresh() {
        _autoRefreshEnabled.value = !_autoRefreshEnabled.value
        restartAutoRefreshLoopIfNeeded()
    }

    fun toggleLiveAlerts(enabled: Boolean) {
        _liveAlertsEnabled.value = enabled
    }

    fun toggleFavouriteForActiveTrain() {
        val ready = _trackingState.value as? TrainTrackingUiState.Ready ?: return
        viewModelScope.launch {
            val updated = repository.toggleFavourite(ready.schedule)
            _trackingState.value = ready.copy(schedule = updated)
        }
    }

    fun toggleOfflineDownloadForActiveTrain() {
        val ready = _trackingState.value as? TrainTrackingUiState.Ready ?: return
        viewModelScope.launch {
            val updated = repository.toggleDownloadedOffline(ready.schedule)
            _trackingState.value = ready.copy(schedule = updated)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            repository.clearRecentSearches()
        }
    }

    fun buildShareStatusText(): String? {
        val ready = _trackingState.value as? TrainTrackingUiState.Ready ?: return null
        val sched = ready.schedule
        val live = ready.tracking
        val df = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        return if (live != null) {
            val sourceTag = when (live.trustLevel) {
                DataSourceTrust.CONFIRMED_LIVE -> "Confirmed Live"
                DataSourceTrust.ESTIMATED -> "Estimated Live"
                DataSourceTrust.CACHED_OFFLINE -> "Cached Offline"
                DataSourceTrust.SCHEDULED -> "Scheduled"
            }
            val delayStr = if (live.delayMinutes > 0) "Delayed by ${live.delayMinutes} min" else "On Time"
            val updatedAt = if (live.lastUpdatedMillis > 0L) df.format(Date(live.lastUpdatedMillis)) else "N/A"
            buildString {
                append("${sched.trainNumber} - ${sched.trainName}\n")
                append("Status ($sourceTag): ${live.statusSummary}\n")
                append("Current Station: ${live.currentStationName} (${live.currentStationCode})\n")
                if (!live.nextStationName.isNullOrBlank()) {
                    append("Next Station: ${live.nextStationName} (${live.nextStationCode})\n")
                }
                append("Punctuality: $delayStr\n")
                append("Updated: $updatedAt\n")
                append("Shared via FAZA Train")
            }
        } else {
            buildString {
                append("${sched.trainNumber} - ${sched.trainName} (${sched.trainType})\n")
                append("Route: ${sched.sourceName} (${sched.sourceCode}) → ${sched.destinationName} (${sched.destinationCode})\n")
                append("Runs: ${sched.runsOnText()} • Official Scheduled Timetable\n")
                append("Shared via FAZA Train")
            }
        }
    }

    private fun onConnectivityChanged(online: Boolean) {
        val wasOffline = !_isOnline.value
        _isOnline.value = online
        if (online && wasOffline) {
            // Automatically restore live tracking when connectivity returns
            if (activeTrainNumber != null && _isScreenActive.value) {
                refreshActiveTrain(manual = false)
                restartAutoRefreshLoopIfNeeded()
            }
        } else if (!online) {
            autoRefreshJob?.cancel()
            if (activeTrainNumber != null) {
                refreshActiveTrain(manual = false)
            }
        }
    }

    private fun restartAutoRefreshLoopIfNeeded() {
        autoRefreshJob?.cancel()
        if (!_isScreenActive.value || !_autoRefreshEnabled.value || !_isOnline.value || activeTrainNumber == null) {
            return
        }
        autoRefreshJob = viewModelScope.launch {
            while (_isScreenActive.value && _autoRefreshEnabled.value && _isOnline.value && activeTrainNumber != null) {
                delay(45_000L)
                if (_isScreenActive.value && _autoRefreshEnabled.value && _isOnline.value && activeTrainNumber != null) {
                    refreshActiveTrain(manual = false)
                }
            }
        }
    }

    private fun evaluateLiveAlerts(prev: LiveTrainTracking?, curr: LiveTrainTracking) {
        if (!_liveAlertsEnabled.value) return
        if (curr.trustLevel == DataSourceTrust.CACHED_OFFLINE || curr.trustLevel == DataSourceTrust.SCHEDULED) return
        if (prev == null || prev.trainNumber != curr.trainNumber) return

        val messages = mutableListOf<String>()
        if (prev.currentStationCode.isNotBlank() &&
            curr.currentStationCode.isNotBlank() &&
            !prev.currentStationCode.equals(curr.currentStationCode, ignoreCase = true)
        ) {
            messages.add("Arrived/near ${curr.currentStationName} (${curr.currentStationCode})")
        }
        if (!curr.platformNumber.isNullOrBlank() && curr.platformNumber != prev.platformNumber) {
            messages.add("Platform ${curr.platformNumber}")
        }
        if (abs(curr.delayMinutes - prev.delayMinutes) >= 5) {
            messages.add(
                if (curr.delayMinutes > 0) "Delay updated to ${curr.delayMinutes} min"
                else "Back on time"
            )
        }

        if (messages.isEmpty()) return
        val signature = "${curr.trainNumber}:${curr.currentStationCode}:${curr.platformNumber}:${curr.delayMinutes}"
        if (signature == lastNotifiedSignature) return
        lastNotifiedSignature = signature

        FazaTrainNotificationHelper.notifyLiveUpdate(
            context = appContext,
            trainNumber = curr.trainNumber,
            title = "${curr.trainNumber} ${curr.trainName}",
            body = messages.joinToString(" • ")
        )
    }

    private fun checkCurrentConnectivity(): Boolean {
        val cm = connectivityManager ?: return false
        return runCatching {
            val activeNetwork = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }
}
