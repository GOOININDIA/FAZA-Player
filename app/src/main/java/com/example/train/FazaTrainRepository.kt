package com.example.train

import com.example.data.local.FazaTrainDao
import com.example.data.local.TrainLiveCacheEntity
import com.example.data.local.TrainScheduleEntity
import com.example.data.local.TrainSearchHistoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TrainSearchOutcome(
    val results: List<TrainSummaryResult>,
    val notice: String? = null
)

class FazaTrainRepository(
    private val dao: FazaTrainDao,
    private val apiClient: FazaTrainApiClient = FazaTrainApiClient()
) {

    fun observeFavouriteTrains(): Flow<List<TrainSummaryResult>> =
        dao.observeFavouriteTrains().map { list -> list.mapNotNull { it.toSummaryOrNull() } }

    fun observeDownloadedTrains(): Flow<List<TrainSummaryResult>> =
        dao.observeDownloadedTrains().map { list -> list.mapNotNull { it.toSummaryOrNull() } }

    fun observeRecentSearches(): Flow<List<TrainSearchHistoryItem>> =
        dao.observeRecentSearches().map { rows ->
            rows.map {
                TrainSearchHistoryItem(
                    id = it.id,
                    query = it.query,
                    trainNumber = it.trainNumber,
                    trainName = it.trainName,
                    trainType = it.trainType,
                    sourceCode = it.sourceCode,
                    destinationCode = it.destinationCode,
                    searchedAtMillis = it.searchedAtMillis
                )
            }
        }

    fun isApiKeyConfigured(): Boolean = apiClient.isApiKeyConfigured()

    suspend fun searchTrains(query: String, isOnline: Boolean): TrainSearchOutcome {
        val trimmed = query.trim()
        val offlineSaved = if (trimmed.isEmpty()) {
            emptyList()
        } else {
            dao.searchOfflineSchedules(trimmed).mapNotNull { it.toSummaryOrNull(isFromOffline = true) }
        }
        val catalogMatches = IndianRailwaysCatalog.searchTrains(trimmed, limit = 12)

        if (!isOnline) {
            val mergedOffline = mergeSummaries(offlineSaved, catalogMatches.filter { cat ->
                offlineSaved.any { it.trainNumber == cat.trainNumber }
            }.ifEmpty { catalogMatches })
            return TrainSearchOutcome(
                results = mergedOffline,
                notice = if (mergedOffline.isEmpty()) {
                    "No downloaded schedules match \"$trimmed\" offline."
                } else {
                    "Offline mode: showing saved schedules & local Indian Railways timetable."
                }
            )
        }

        if (trimmed.length < 2) {
            val merged = mergeSummaries(offlineSaved, catalogMatches)
            return TrainSearchOutcome(results = merged)
        }

        return when (val remote = apiClient.searchTrains(trimmed)) {
            is TrainApiResult.Success -> {
                val enriched = enrichSavedFlags(remote.data)
                val merged = mergeSummaries(enriched, mergeSummaries(offlineSaved, catalogMatches))
                TrainSearchOutcome(results = merged)
            }
            is TrainApiResult.MissingApiKey -> {
                val merged = mergeSummaries(offlineSaved, catalogMatches)
                TrainSearchOutcome(
                    results = merged,
                    notice = "Live search API key not configured. Showing local railway directory — add FAZA_TRAIN_API_KEY in AI Studio Secrets for full online search."
                )
            }
            is TrainApiResult.RateLimited -> {
                TrainSearchOutcome(
                    results = mergeSummaries(offlineSaved, catalogMatches),
                    notice = remote.message
                )
            }
            is TrainApiResult.AuthFailed -> {
                TrainSearchOutcome(
                    results = mergeSummaries(offlineSaved, catalogMatches),
                    notice = remote.message
                )
            }
            is TrainApiResult.NetworkError, is TrainApiResult.NotFound, is TrainApiResult.ServerError -> {
                val msg = when (remote) {
                    is TrainApiResult.NetworkError -> remote.message
                    is TrainApiResult.NotFound -> remote.message
                    is TrainApiResult.ServerError -> remote.message
                    else -> null
                }
                TrainSearchOutcome(
                    results = mergeSummaries(offlineSaved, catalogMatches),
                    notice = msg
                )
            }
        }
    }

    suspend fun searchTrainsBetweenStations(
        fromInput: String,
        toInput: String,
        isOnline: Boolean
    ): TrainSearchOutcome {
        val fromCode = resolveStationCode(fromInput)
        val toCode = resolveStationCode(toInput)
        if (fromCode.isBlank() || toCode.isBlank()) {
            return TrainSearchOutcome(emptyList(), "Select both source and destination stations.")
        }

        val offlineCatalog = IndianRailwaysCatalog.searchBetweenStations(fromCode, toCode)
        val savedMatches = dao.searchOfflineSchedules(fromCode).mapNotNull { entity ->
            val sched = TrainJsonCodec.decodeSchedule(
                entity.scheduleJson,
                isDownloadedOffline = entity.isDownloaded,
                isFavourite = entity.isFavourite,
                downloadedAtMillis = entity.downloadedAtMillis
            ) ?: return@mapNotNull null
            val fIdx = sched.stops.indexOfFirst { it.stationCode.equals(fromCode, ignoreCase = true) }
            val tIdx = sched.stops.indexOfFirst { it.stationCode.equals(toCode, ignoreCase = true) }
            if (fIdx >= 0 && tIdx > fIdx) {
                TrainSummaryResult(
                    trainNumber = sched.trainNumber,
                    trainName = sched.trainName,
                    trainType = sched.trainType,
                    sourceCode = sched.stops[fIdx].stationCode,
                    sourceName = sched.stops[fIdx].stationName,
                    destinationCode = sched.stops[tIdx].stationCode,
                    destinationName = sched.stops[tIdx].stationName,
                    departureTime = sched.stops[fIdx].scheduledDeparture,
                    arrivalTime = sched.stops[tIdx].scheduledArrival,
                    durationText = sched.durationText,
                    runningDays = sched.runningDays,
                    isDownloaded = entity.isDownloaded,
                    isFavourite = entity.isFavourite,
                    isFromOfflineStorage = true
                )
            } else {
                null
            }
        }

        if (!isOnline) {
            return TrainSearchOutcome(
                results = mergeSummaries(savedMatches, offlineCatalog),
                notice = "Offline mode: showing saved & local timetables between $fromCode and $toCode."
            )
        }

        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return when (val remote = apiClient.searchTrainsBetweenStations(fromCode, toCode, todayStr)) {
            is TrainApiResult.Success -> {
                val enriched = enrichSavedFlags(remote.data)
                TrainSearchOutcome(results = mergeSummaries(enriched, mergeSummaries(savedMatches, offlineCatalog)))
            }
            is TrainApiResult.MissingApiKey -> {
                TrainSearchOutcome(
                    results = mergeSummaries(savedMatches, offlineCatalog),
                    notice = "Live station search key not configured. Showing local timetable directory between $fromCode and $toCode."
                )
            }
            is TrainApiResult.RateLimited -> {
                TrainSearchOutcome(results = mergeSummaries(savedMatches, offlineCatalog), notice = remote.message)
            }
            is TrainApiResult.AuthFailed -> {
                TrainSearchOutcome(results = mergeSummaries(savedMatches, offlineCatalog), notice = remote.message)
            }
            is TrainApiResult.NetworkError, is TrainApiResult.NotFound, is TrainApiResult.ServerError -> {
                val msg = when (remote) {
                    is TrainApiResult.NetworkError -> remote.message
                    is TrainApiResult.NotFound -> remote.message
                    is TrainApiResult.ServerError -> remote.message
                    else -> null
                }
                TrainSearchOutcome(
                    results = mergeSummaries(savedMatches, offlineCatalog),
                    notice = msg
                )
            }
        }
    }

    suspend fun loadTrainDashboard(
        trainNumber: String,
        startDayOffset: Int = 0,
        isOnline: Boolean,
        recordSearchQuery: String? = null
    ): TrainTrackingUiState {
        val cleanNo = trainNumber.trim()
        val existingEntity = dao.getSchedule(cleanNo)
        val localSchedule = existingEntity?.let {
            TrainJsonCodec.decodeSchedule(
                json = it.scheduleJson,
                isDownloadedOffline = it.isDownloaded,
                isFavourite = it.isFavourite,
                downloadedAtMillis = it.downloadedAtMillis
            )
        } ?: IndianRailwaysCatalog.findSchedule(cleanNo)

        val resolvedSchedule: TrainSchedule? = if (localSchedule != null) {
            if (isOnline && existingEntity == null && apiClient.isApiKeyConfigured()) {
                when (val remoteSched = apiClient.fetchTrainSchedule(cleanNo)) {
                    is TrainApiResult.Success -> remoteSched.data.copy(
                        isDownloadedOffline = false,
                        isFavourite = false
                    )
                    else -> localSchedule
                }
            } else {
                localSchedule
            }
        } else if (isOnline) {
            when (val remoteSched = apiClient.fetchTrainSchedule(cleanNo)) {
                is TrainApiResult.Success -> remoteSched.data
                is TrainApiResult.MissingApiKey -> {
                    return TrainTrackingUiState.Error(
                        "Schedule for train $cleanNo is not downloaded locally and FAZA_TRAIN_API_KEY is not configured."
                    )
                }
                is TrainApiResult.AuthFailed -> return TrainTrackingUiState.Error(remoteSched.message)
                is TrainApiResult.RateLimited -> return TrainTrackingUiState.Error(remoteSched.message)
                is TrainApiResult.NotFound -> return TrainTrackingUiState.Error(remoteSched.message)
                is TrainApiResult.NetworkError -> return TrainTrackingUiState.Error(remoteSched.message)
                is TrainApiResult.ServerError -> return TrainTrackingUiState.Error(remoteSched.message)
            }
        } else {
            return TrainTrackingUiState.Error(
                "Offline mode: Train $cleanNo has not been downloaded yet. Connect to the internet to fetch its schedule."
            )
        }

        val schedule = resolvedSchedule ?: return TrainTrackingUiState.Error("Train $cleanNo not found.")

        // Persist view timestamp & record search history
        persistViewedSchedule(schedule, existingEntity)
        if (!recordSearchQuery.isNullOrBlank()) {
            dao.deleteSearchHistoryByTrain(schedule.trainNumber)
            dao.insertSearchHistory(
                TrainSearchHistoryEntity(
                    query = recordSearchQuery.trim(),
                    trainNumber = schedule.trainNumber,
                    trainName = schedule.trainName,
                    trainType = schedule.trainType,
                    sourceCode = schedule.sourceCode,
                    destinationCode = schedule.destinationCode,
                    searchedAtMillis = System.currentTimeMillis()
                )
            )
        }

        if (!isOnline) {
            val cached = dao.getLiveCache(cleanNo)?.let { TrainJsonCodec.decodeCachedTracking(it.trackingJson) }
            val notice = if (cached != null) {
                "Offline mode: showing cached status from last update (not live tracking)."
            } else {
                "Offline mode: showing saved official schedule. Live tracking resumes automatically when online."
            }
            return TrainTrackingUiState.Ready(
                schedule = schedule,
                tracking = cached,
                noticeMessage = notice
            )
        }

        return when (val liveResult = apiClient.fetchLiveTrainStatus(cleanNo, startDayOffset, schedule)) {
            is TrainApiResult.Success -> {
                val live = liveResult.data
                dao.upsertLiveCache(
                    TrainLiveCacheEntity(
                        trainNumber = cleanNo,
                        trainName = live.trainName,
                        trackingJson = TrainJsonCodec.encodeTracking(live),
                        trustLevel = live.trustLevel.name,
                        lastUpdatedMillis = live.lastUpdatedMillis
                    )
                )
                TrainTrackingUiState.Ready(
                    schedule = schedule,
                    tracking = live,
                    noticeMessage = null
                )
            }
            is TrainApiResult.MissingApiKey -> {
                val cached = dao.getLiveCache(cleanNo)?.let { TrainJsonCodec.decodeCachedTracking(it.trackingJson) }
                TrainTrackingUiState.Ready(
                    schedule = schedule,
                    tracking = cached,
                    noticeMessage = "Live API key not configured. Showing official scheduled timetable — set FAZA_TRAIN_API_KEY in AI Studio Secrets for real-time tracking."
                )
            }
            is TrainApiResult.RateLimited -> {
                val cached = dao.getLiveCache(cleanNo)?.let { TrainJsonCodec.decodeCachedTracking(it.trackingJson) }
                TrainTrackingUiState.Ready(
                    schedule = schedule,
                    tracking = cached,
                    noticeMessage = "${liveResult.message} Showing scheduled / cached data."
                )
            }
            is TrainApiResult.AuthFailed -> {
                val cached = dao.getLiveCache(cleanNo)?.let { TrainJsonCodec.decodeCachedTracking(it.trackingJson) }
                TrainTrackingUiState.Ready(
                    schedule = schedule,
                    tracking = cached,
                    noticeMessage = liveResult.message
                )
            }
            is TrainApiResult.NotFound -> {
                val cached = dao.getLiveCache(cleanNo)?.let { TrainJsonCodec.decodeCachedTracking(it.trackingJson) }
                TrainTrackingUiState.Ready(
                    schedule = schedule,
                    tracking = cached,
                    noticeMessage = "${liveResult.message} Showing official scheduled route."
                )
            }
            is TrainApiResult.NetworkError, is TrainApiResult.ServerError -> {
                val cached = dao.getLiveCache(cleanNo)?.let { TrainJsonCodec.decodeCachedTracking(it.trackingJson) }
                val errMsg = when (liveResult) {
                    is TrainApiResult.NetworkError -> liveResult.message
                    is TrainApiResult.ServerError -> liveResult.message
                    else -> "Live update unavailable."
                }
                TrainTrackingUiState.Ready(
                    schedule = schedule,
                    tracking = cached,
                    noticeMessage = "$errMsg Showing scheduled / cached data."
                )
            }
        }
    }

    suspend fun toggleFavourite(schedule: TrainSchedule): TrainSchedule {
        val nextFav = !schedule.isFavourite
        val existing = dao.getSchedule(schedule.trainNumber)
        if (existing == null) {
            dao.upsertSchedule(
                schedule.toEntity(
                    isFavourite = nextFav,
                    isDownloaded = schedule.isDownloadedOffline
                )
            )
        } else {
            dao.updateFavourite(schedule.trainNumber, nextFav)
        }
        return schedule.copy(isFavourite = nextFav)
    }

    suspend fun toggleDownloadedOffline(schedule: TrainSchedule): TrainSchedule {
        val nextDownloaded = !schedule.isDownloadedOffline
        val downloadedAt = if (nextDownloaded) System.currentTimeMillis() else 0L
        val existing = dao.getSchedule(schedule.trainNumber)
        if (existing == null) {
            dao.upsertSchedule(
                schedule.toEntity(
                    isFavourite = schedule.isFavourite,
                    isDownloaded = nextDownloaded,
                    downloadedAtMillis = downloadedAt
                )
            )
        } else {
            dao.updateDownloaded(schedule.trainNumber, nextDownloaded, downloadedAt)
        }
        return schedule.copy(
            isDownloadedOffline = nextDownloaded,
            downloadedAtMillis = downloadedAt
        )
    }

    suspend fun clearRecentSearches() = dao.clearSearchHistory()

    private suspend fun persistViewedSchedule(
        schedule: TrainSchedule,
        existing: TrainScheduleEntity?
    ) {
        dao.upsertSchedule(
            schedule.toEntity(
                isFavourite = existing?.isFavourite ?: schedule.isFavourite,
                isDownloaded = existing?.isDownloaded ?: schedule.isDownloadedOffline,
                downloadedAtMillis = existing?.downloadedAtMillis ?: schedule.downloadedAtMillis,
                lastViewedAtMillis = System.currentTimeMillis()
            )
        )
    }

    private suspend fun enrichSavedFlags(list: List<TrainSummaryResult>): List<TrainSummaryResult> {
        return list.map { item ->
            val saved = dao.getSchedule(item.trainNumber)
            if (saved != null) {
                item.copy(
                    isDownloaded = saved.isDownloaded,
                    isFavourite = saved.isFavourite
                )
            } else {
                item
            }
        }
    }

    private fun mergeSummaries(
        primary: List<TrainSummaryResult>,
        secondary: List<TrainSummaryResult>
    ): List<TrainSummaryResult> {
        val seen = linkedMapOf<String, TrainSummaryResult>()
        primary.forEach { seen[it.trainNumber] = it }
        secondary.forEach { item ->
            if (!seen.containsKey(item.trainNumber)) {
                seen[item.trainNumber] = item
            }
        }
        return seen.values.toList()
    }

    private fun resolveStationCode(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        val dashPrefix = trimmed.substringBefore(" - ").trim().uppercase()
        if (dashPrefix.length in 2..6 && IndianRailwaysCatalog.findStation(dashPrefix) != null) {
            return dashPrefix
        }
        val direct = IndianRailwaysCatalog.findStation(trimmed)
        if (direct != null) return direct.code
        val fuzzy = IndianRailwaysCatalog.searchStations(trimmed, limit = 1).firstOrNull()
        return fuzzy?.code ?: dashPrefix
    }

    private fun TrainSchedule.toEntity(
        isFavourite: Boolean,
        isDownloaded: Boolean,
        downloadedAtMillis: Long = 0L,
        lastViewedAtMillis: Long = System.currentTimeMillis()
    ): TrainScheduleEntity {
        val tokens = stops.joinToString("|") { "${it.stationCode} ${it.stationName}" }
        return TrainScheduleEntity(
            trainNumber = trainNumber,
            trainName = trainName,
            trainType = trainType,
            sourceCode = sourceCode,
            sourceName = sourceName,
            destinationCode = destinationCode,
            destinationName = destinationName,
            routeStationTokens = tokens,
            scheduleJson = TrainJsonCodec.encodeSchedule(this),
            isFavourite = isFavourite,
            isDownloaded = isDownloaded,
            downloadedAtMillis = downloadedAtMillis,
            lastViewedAtMillis = lastViewedAtMillis
        )
    }

    private fun TrainScheduleEntity.toSummaryOrNull(isFromOffline: Boolean = true): TrainSummaryResult? {
        val decoded = TrainJsonCodec.decodeSchedule(
            json = scheduleJson,
            isDownloadedOffline = isDownloaded,
            isFavourite = isFavourite,
            downloadedAtMillis = downloadedAtMillis
        ) ?: return null
        return with(IndianRailwaysCatalog) {
            decoded.toSummary(
                isDownloaded = isDownloaded,
                isFavourite = isFavourite,
                isFromOffline = isFromOffline
            )
        }
    }
}
