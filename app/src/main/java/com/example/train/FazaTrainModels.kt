package com.example.train

import org.json.JSONArray
import org.json.JSONObject

/**
 * Clearly distinguishes confirmed live telemetry, estimated values,
 * official static schedule data, and offline cached snapshots.
 */
enum class DataSourceTrust {
    CONFIRMED_LIVE,
    ESTIMATED,
    SCHEDULED,
    CACHED_OFFLINE
}

enum class StationStopState {
    COMPLETED,
    CURRENT,
    UPCOMING
}

enum class TrainSearchMode {
    TRAIN_NAME_OR_NUMBER,
    SOURCE_TO_DESTINATION
}

data class StationDirectoryEntry(
    val code: String,
    val name: String,
    val city: String,
    val state: String,
    val lat: Double,
    val lng: Double
)

data class TrainStationStop(
    val sequence: Int,
    val stationCode: String,
    val stationName: String,
    val day: Int = 1,
    val distanceKm: Double = 0.0,
    val scheduledArrival: String = "--:--",
    val scheduledDeparture: String = "--:--",
    val haltMinutes: Int = 0,
    val platform: String = "",
    val expectedArrival: String = "--:--",
    val expectedDeparture: String = "--:--",
    val delayMinutes: Int = 0,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val stopState: StationStopState = StationStopState.UPCOMING,
    val arrivalSource: DataSourceTrust = DataSourceTrust.SCHEDULED
)

data class TrainSchedule(
    val trainNumber: String,
    val trainName: String,
    val trainType: String,
    val sourceCode: String,
    val sourceName: String,
    val destinationCode: String,
    val destinationName: String,
    val runningDays: List<Boolean> = List(7) { true }, // Mon..Sun
    val classes: List<String> = emptyList(),
    val totalDistanceKm: Double = 0.0,
    val durationText: String = "",
    val stops: List<TrainStationStop> = emptyList(),
    val isDownloadedOffline: Boolean = false,
    val isFavourite: Boolean = false,
    val downloadedAtMillis: Long = 0L
) {
    fun runsOnText(): String {
        val labels = listOf("M", "T", "W", "T", "F", "S", "S")
        if (runningDays.size == 7 && runningDays.all { it }) return "Daily"
        return labels.mapIndexedNotNull { idx, day ->
            if (runningDays.getOrNull(idx) == true) day else null
        }.joinToString(" ").ifEmpty { "Daily" }
    }
}

data class TrainSummaryResult(
    val trainNumber: String,
    val trainName: String,
    val trainType: String,
    val sourceCode: String,
    val sourceName: String,
    val destinationCode: String,
    val destinationName: String,
    val departureTime: String,
    val arrivalTime: String,
    val durationText: String,
    val runningDays: List<Boolean> = List(7) { true },
    val isDownloaded: Boolean = false,
    val isFavourite: Boolean = false,
    val isFromOfflineStorage: Boolean = false
)

data class TrainSearchHistoryItem(
    val id: Long = 0L,
    val query: String,
    val trainNumber: String,
    val trainName: String,
    val trainType: String,
    val sourceCode: String,
    val destinationCode: String,
    val searchedAtMillis: Long
)

data class LiveTrainTracking(
    val trainNumber: String,
    val trainName: String,
    val journeyStartDayOffset: Int = 0,
    val statusSummary: String,
    val positionDescription: String,
    val previousStationCode: String? = null,
    val previousStationName: String? = null,
    val currentStationCode: String,
    val currentStationName: String,
    val nextStationCode: String? = null,
    val nextStationName: String? = null,
    val delayMinutes: Int = 0,
    val speedKmh: Int? = null,
    val platformNumber: String? = null,
    val coveredDistanceKm: Double = 0.0,
    val totalDistanceKm: Double = 0.0,
    val remainingDistanceKm: Double = 0.0,
    val routeProgress: Float = 0f,
    val currentLat: Double? = null,
    val currentLng: Double? = null,
    val trustLevel: DataSourceTrust = DataSourceTrust.CONFIRMED_LIVE,
    val coordinateTrust: DataSourceTrust = DataSourceTrust.ESTIMATED,
    val stops: List<TrainStationStop> = emptyList(),
    val lastUpdatedMillis: Long = 0L,
    val apiNotice: String? = null
)

sealed interface TrainTrackingUiState {
    data object Idle : TrainTrackingUiState
    data object Loading : TrainTrackingUiState
    data class Ready(
        val schedule: TrainSchedule,
        val tracking: LiveTrainTracking?,
        val noticeMessage: String? = null
    ) : TrainTrackingUiState

    data class Error(
        val message: String,
        val canRetry: Boolean = true
    ) : TrainTrackingUiState
}

object TrainJsonCodec {

    fun encodeSchedule(schedule: TrainSchedule): String {
        val root = JSONObject()
        root.put("trainNumber", schedule.trainNumber)
        root.put("trainName", schedule.trainName)
        root.put("trainType", schedule.trainType)
        root.put("sourceCode", schedule.sourceCode)
        root.put("sourceName", schedule.sourceName)
        root.put("destinationCode", schedule.destinationCode)
        root.put("destinationName", schedule.destinationName)
        root.put("totalDistanceKm", schedule.totalDistanceKm)
        root.put("durationText", schedule.durationText)
        val daysArr = JSONArray()
        schedule.runningDays.forEach { daysArr.put(it) }
        root.put("runningDays", daysArr)
        val classesArr = JSONArray()
        schedule.classes.forEach { classesArr.put(it) }
        root.put("classes", classesArr)
        val stopsArr = JSONArray()
        schedule.stops.forEach { stop ->
            stopsArr.put(JSONObject().apply {
                put("seq", stop.sequence)
                put("code", stop.stationCode)
                put("name", stop.stationName)
                put("day", stop.day)
                put("dist", stop.distanceKm)
                put("sa", stop.scheduledArrival)
                put("sd", stop.scheduledDeparture)
                put("halt", stop.haltMinutes)
                put("pf", stop.platform)
                put("lat", stop.lat)
                put("lng", stop.lng)
            })
        }
        root.put("stops", stopsArr)
        return root.toString()
    }

    fun decodeSchedule(
        json: String,
        isDownloadedOffline: Boolean = false,
        isFavourite: Boolean = false,
        downloadedAtMillis: Long = 0L
    ): TrainSchedule? = runCatching {
        val root = JSONObject(json)
        val daysArr = root.optJSONArray("runningDays")
        val days = if (daysArr != null && daysArr.length() == 7) {
            List(7) { idx -> daysArr.optBoolean(idx, true) }
        } else {
            List(7) { true }
        }
        val classesArr = root.optJSONArray("classes")
        val classes = if (classesArr != null) {
            List(classesArr.length()) { idx -> classesArr.optString(idx) }.filter { it.isNotBlank() }
        } else {
            emptyList()
        }
        val stopsArr = root.optJSONArray("stops") ?: JSONArray()
        val stops = List(stopsArr.length()) { idx ->
            val obj = stopsArr.getJSONObject(idx)
            val sa = obj.optString("sa", "--:--")
            val sd = obj.optString("sd", "--:--")
            TrainStationStop(
                sequence = obj.optInt("seq", idx + 1),
                stationCode = obj.optString("code"),
                stationName = obj.optString("name"),
                day = obj.optInt("day", 1),
                distanceKm = obj.optDouble("dist", 0.0),
                scheduledArrival = sa,
                scheduledDeparture = sd,
                haltMinutes = obj.optInt("halt", 0),
                platform = obj.optString("pf", ""),
                expectedArrival = sa,
                expectedDeparture = sd,
                delayMinutes = 0,
                lat = obj.optDouble("lat", 0.0),
                lng = obj.optDouble("lng", 0.0),
                stopState = StationStopState.UPCOMING,
                arrivalSource = DataSourceTrust.SCHEDULED
            )
        }
        TrainSchedule(
            trainNumber = root.getString("trainNumber"),
            trainName = root.getString("trainName"),
            trainType = root.optString("trainType", "Express"),
            sourceCode = root.optString("sourceCode"),
            sourceName = root.optString("sourceName"),
            destinationCode = root.optString("destinationCode"),
            destinationName = root.optString("destinationName"),
            runningDays = days,
            classes = classes,
            totalDistanceKm = root.optDouble("totalDistanceKm", 0.0),
            durationText = root.optString("durationText", ""),
            stops = stops,
            isDownloadedOffline = isDownloadedOffline,
            isFavourite = isFavourite,
            downloadedAtMillis = downloadedAtMillis
        )
    }.getOrNull()

    fun encodeTracking(tracking: LiveTrainTracking): String {
        val root = JSONObject()
        root.put("trainNumber", tracking.trainNumber)
        root.put("trainName", tracking.trainName)
        root.put("offset", tracking.journeyStartDayOffset)
        root.put("statusSummary", tracking.statusSummary)
        root.put("positionDescription", tracking.positionDescription)
        root.put("prevCode", tracking.previousStationCode ?: "")
        root.put("prevName", tracking.previousStationName ?: "")
        root.put("currCode", tracking.currentStationCode)
        root.put("currName", tracking.currentStationName)
        root.put("nextCode", tracking.nextStationCode ?: "")
        root.put("nextName", tracking.nextStationName ?: "")
        root.put("delayMinutes", tracking.delayMinutes)
        if (tracking.speedKmh != null) root.put("speedKmh", tracking.speedKmh)
        root.put("platformNumber", tracking.platformNumber ?: "")
        root.put("coveredDistanceKm", tracking.coveredDistanceKm)
        root.put("totalDistanceKm", tracking.totalDistanceKm)
        root.put("remainingDistanceKm", tracking.remainingDistanceKm)
        root.put("routeProgress", tracking.routeProgress.toDouble())
        if (tracking.currentLat != null) root.put("lat", tracking.currentLat)
        if (tracking.currentLng != null) root.put("lng", tracking.currentLng)
        root.put("trustLevel", tracking.trustLevel.name)
        root.put("coordTrust", tracking.coordinateTrust.name)
        root.put("lastUpdatedMillis", tracking.lastUpdatedMillis)
        val stopsArr = JSONArray()
        tracking.stops.forEach { stop ->
            stopsArr.put(JSONObject().apply {
                put("seq", stop.sequence)
                put("code", stop.stationCode)
                put("name", stop.stationName)
                put("day", stop.day)
                put("dist", stop.distanceKm)
                put("sa", stop.scheduledArrival)
                put("sd", stop.scheduledDeparture)
                put("halt", stop.haltMinutes)
                put("pf", stop.platform)
                put("ea", stop.expectedArrival)
                put("ed", stop.expectedDeparture)
                put("delay", stop.delayMinutes)
                put("lat", stop.lat)
                put("lng", stop.lng)
                put("state", stop.stopState.name)
                put("src", stop.arrivalSource.name)
            })
        }
        root.put("stops", stopsArr)
        return root.toString()
    }

    fun decodeCachedTracking(json: String): LiveTrainTracking? = runCatching {
        val root = JSONObject(json)
        val stopsArr = root.optJSONArray("stops") ?: JSONArray()
        val stops = List(stopsArr.length()) { idx ->
            val obj = stopsArr.getJSONObject(idx)
            TrainStationStop(
                sequence = obj.optInt("seq", idx + 1),
                stationCode = obj.optString("code"),
                stationName = obj.optString("name"),
                day = obj.optInt("day", 1),
                distanceKm = obj.optDouble("dist", 0.0),
                scheduledArrival = obj.optString("sa", "--:--"),
                scheduledDeparture = obj.optString("sd", "--:--"),
                haltMinutes = obj.optInt("halt", 0),
                platform = obj.optString("pf", ""),
                expectedArrival = obj.optString("ea", obj.optString("sa", "--:--")),
                expectedDeparture = obj.optString("ed", obj.optString("sd", "--:--")),
                delayMinutes = obj.optInt("delay", 0),
                lat = obj.optDouble("lat", 0.0),
                lng = obj.optDouble("lng", 0.0),
                stopState = runCatching {
                    StationStopState.valueOf(obj.optString("state"))
                }.getOrDefault(StationStopState.UPCOMING),
                arrivalSource = DataSourceTrust.CACHED_OFFLINE
            )
        }
        LiveTrainTracking(
            trainNumber = root.getString("trainNumber"),
            trainName = root.getString("trainName"),
            journeyStartDayOffset = root.optInt("offset", 0),
            statusSummary = root.optString("statusSummary"),
            positionDescription = root.optString("positionDescription"),
            previousStationCode = root.optString("prevCode").ifBlank { null },
            previousStationName = root.optString("prevName").ifBlank { null },
            currentStationCode = root.optString("currCode"),
            currentStationName = root.optString("currName"),
            nextStationCode = root.optString("nextCode").ifBlank { null },
            nextStationName = root.optString("nextName").ifBlank { null },
            delayMinutes = root.optInt("delayMinutes", 0),
            speedKmh = if (root.has("speedKmh")) root.optInt("speedKmh") else null,
            platformNumber = root.optString("platformNumber").ifBlank { null },
            coveredDistanceKm = root.optDouble("coveredDistanceKm", 0.0),
            totalDistanceKm = root.optDouble("totalDistanceKm", 0.0),
            remainingDistanceKm = root.optDouble("remainingDistanceKm", 0.0),
            routeProgress = root.optDouble("routeProgress", 0.0).toFloat().coerceIn(0f, 1f),
            currentLat = if (root.has("lat")) root.optDouble("lat") else null,
            currentLng = if (root.has("lng")) root.optDouble("lng") else null,
            trustLevel = DataSourceTrust.CACHED_OFFLINE,
            coordinateTrust = DataSourceTrust.CACHED_OFFLINE,
            stops = stops,
            lastUpdatedMillis = root.optLong("lastUpdatedMillis", 0L),
            apiNotice = "Offline mode: showing cached status from last online sync (not live tracking)."
        )
    }.getOrNull()
}
