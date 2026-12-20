package com.example.train

import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import kotlin.math.abs

sealed interface TrainApiResult<out T> {
    data class Success<T>(val data: T) : TrainApiResult<T>
    data object MissingApiKey : TrainApiResult<Nothing>
    data class RateLimited(val message: String = "API rate limit reached. Please retry shortly.") : TrainApiResult<Nothing>
    data class AuthFailed(val message: String = "Train API authentication failed. Verify FAZA_TRAIN_API_KEY.") : TrainApiResult<Nothing>
    data class NotFound(val message: String = "Train or live run not found for today.") : TrainApiResult<Nothing>
    data class NetworkError(val message: String = "No internet connection or request timed out.") : TrainApiResult<Nothing>
    data class ServerError(val message: String) : TrainApiResult<Nothing>
}

class FazaTrainApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build(),
    private val apiKeyProvider: () -> String = { BuildConfig.FAZA_TRAIN_API_KEY },
    private val baseUrl: String = BuildConfig.FAZA_TRAIN_API_BASE_URL,
    private val apiHost: String = BuildConfig.FAZA_TRAIN_API_HOST
) {

    fun isApiKeyConfigured(): Boolean {
        val key = apiKeyProvider().trim()
        return key.isNotEmpty() && key != "FAZA_TRAIN_API_KEY_DEFAULT_VALUE"
    }

    suspend fun fetchLiveTrainStatus(
        trainNumber: String,
        startDayOffset: Int = 0,
        baseSchedule: TrainSchedule? = null
    ): TrainApiResult<LiveTrainTracking> {
        val url = buildUrl(
            path = "/api/v1/liveTrainStatus",
            params = mapOf(
                "trainNo" to trainNumber.trim(),
                "startDay" to startDayOffset.toString()
            )
        ) ?: return TrainApiResult.ServerError("Invalid live status endpoint URL.")

        return when (val raw = executeGet(url)) {
            is TrainApiResult.Success -> parseLiveTrainStatus(
                body = raw.data,
                fallbackTrainNumber = trainNumber.trim(),
                startDayOffset = startDayOffset,
                baseSchedule = baseSchedule
            )
            is TrainApiResult.MissingApiKey -> TrainApiResult.MissingApiKey
            is TrainApiResult.RateLimited -> raw
            is TrainApiResult.AuthFailed -> raw
            is TrainApiResult.NotFound -> raw
            is TrainApiResult.NetworkError -> raw
            is TrainApiResult.ServerError -> raw
        }
    }

    suspend fun fetchTrainSchedule(trainNumber: String): TrainApiResult<TrainSchedule> {
        val url = buildUrl(
            path = "/api/v2/getTrainSchedule",
            params = mapOf("trainNo" to trainNumber.trim())
        ) ?: return TrainApiResult.ServerError("Invalid schedule endpoint URL.")

        return when (val raw = executeGet(url)) {
            is TrainApiResult.Success -> parseTrainSchedule(raw.data, trainNumber.trim())
            is TrainApiResult.MissingApiKey -> TrainApiResult.MissingApiKey
            is TrainApiResult.RateLimited -> raw
            is TrainApiResult.AuthFailed -> raw
            is TrainApiResult.NotFound -> raw
            is TrainApiResult.NetworkError -> raw
            is TrainApiResult.ServerError -> raw
        }
    }

    suspend fun searchTrains(query: String): TrainApiResult<List<TrainSummaryResult>> {
        val url = buildUrl(
            path = "/api/v1/searchTrain",
            params = mapOf("query" to query.trim())
        ) ?: return TrainApiResult.ServerError("Invalid search endpoint URL.")

        return when (val raw = executeGet(url)) {
            is TrainApiResult.Success -> parseTrainSearchList(raw.data)
            is TrainApiResult.MissingApiKey -> TrainApiResult.MissingApiKey
            is TrainApiResult.RateLimited -> raw
            is TrainApiResult.AuthFailed -> raw
            is TrainApiResult.NotFound -> raw
            is TrainApiResult.NetworkError -> raw
            is TrainApiResult.ServerError -> raw
        }
    }

    suspend fun searchTrainsBetweenStations(
        fromCode: String,
        toCode: String,
        dateYyyyMmDd: String
    ): TrainApiResult<List<TrainSummaryResult>> {
        val url = buildUrl(
            path = "/api/v3/trainBetweenStations",
            params = mapOf(
                "fromStationCode" to fromCode.trim().uppercase(),
                "toStationCode" to toCode.trim().uppercase(),
                "dateOfJourney" to dateYyyyMmDd
            )
        ) ?: return TrainApiResult.ServerError("Invalid station search endpoint URL.")

        return when (val raw = executeGet(url)) {
            is TrainApiResult.Success -> parseBetweenStationsList(raw.data)
            is TrainApiResult.MissingApiKey -> TrainApiResult.MissingApiKey
            is TrainApiResult.RateLimited -> raw
            is TrainApiResult.AuthFailed -> raw
            is TrainApiResult.NotFound -> raw
            is TrainApiResult.NetworkError -> raw
            is TrainApiResult.ServerError -> raw
        }
    }

    private fun buildUrl(path: String, params: Map<String, String>): String? {
        val cleanBase = baseUrl.trimEnd('/')
        val parsed = (cleanBase + path).toHttpUrlOrNull() ?: return null
        val builder = parsed.newBuilder()
        params.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    private suspend fun executeGet(url: String): TrainApiResult<String> = withContext(Dispatchers.IO) {
        val key = apiKeyProvider().trim()
        if (key.isEmpty() || key == "FAZA_TRAIN_API_KEY_DEFAULT_VALUE") {
            return@withContext TrainApiResult.MissingApiKey
        }

        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("X-RapidAPI-Key", key)
            .header("X-RapidAPI-Host", apiHost)
            .build()

        return@withContext try {
            client.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                when (response.code) {
                    in 200..299 -> {
                        if (bodyText.isBlank()) {
                            TrainApiResult.ServerError("Empty response from railway tracking API.")
                        } else {
                            TrainApiResult.Success(bodyText)
                        }
                    }
                    401, 403 -> TrainApiResult.AuthFailed()
                    404 -> TrainApiResult.NotFound()
                    429 -> TrainApiResult.RateLimited()
                    else -> TrainApiResult.ServerError("Railway API error (HTTP ${response.code}).")
                }
            }
        } catch (_: SocketTimeoutException) {
            TrainApiResult.NetworkError("Connection timed out while contacting railway tracking server.")
        } catch (_: UnknownHostException) {
            TrainApiResult.NetworkError("No internet connection or railway server unreachable.")
        } catch (_: SSLException) {
            TrainApiResult.NetworkError("Secure connection (SSL) failed. Check device date/time or network.")
        } catch (_: ConnectException) {
            TrainApiResult.NetworkError("Unable to connect to the railway tracking server.")
        } catch (_: IOException) {
            TrainApiResult.NetworkError()
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            TrainApiResult.ServerError(t.message ?: "Unexpected railway tracking error.")
        }
    }

    internal fun parseLiveTrainStatus(
        body: String,
        fallbackTrainNumber: String,
        startDayOffset: Int,
        baseSchedule: TrainSchedule?
    ): TrainApiResult<LiveTrainTracking> {
        return try {
            val root = JSONObject(body)
            val ok = root.optBoolean("status", true)
            val data = root.optJSONObject("data")
            if (!ok || data == null) {
                val msg = root.optString("message", "Live running status is not available for this train today.")
                return TrainApiResult.NotFound(msg.ifBlank { "Live running status unavailable." })
            }

            val trainNumber = data.optString("train_number", fallbackTrainNumber).ifBlank { fallbackTrainNumber }
            val trainName = data.optString("train_name", baseSchedule?.trainName ?: "Train $trainNumber")
                .ifBlank { baseSchedule?.trainName ?: "Train $trainNumber" }

            val currCode = data.optString("current_station_code", "").trim().uppercase()
            val currName = data.optString("current_station_name", "").trim()
            val statusSummary = data.optString("status_as_of", data.optString("current_location_info", "")).trim()
            val positionDesc = data.optString("position", statusSummary).trim()
            val delayMinutes = parseIntFlexible(data, "delay", "delay_in_mins", "late_min")
            val speedKmh = parseOptionalInt(data, "speed", "current_speed")
            val platformNumber = data.optString("platform_number", data.optString("platform", "")).trim().ifBlank { null }

            val prevArr = data.optJSONArray("previous_stations")
            val upcomingArr = data.optJSONArray("upcoming_stations")

            val liveByCode = linkedMapOf<String, JSONObject>()
            val passedCodes = linkedSetOf<String>()
            if (prevArr != null) {
                for (i in 0 until prevArr.length()) {
                    val obj = prevArr.optJSONObject(i) ?: continue
                    val code = obj.optString("station_code", "").trim().uppercase()
                    if (code.isNotEmpty()) {
                        liveByCode[code] = obj
                        passedCodes.add(code)
                    }
                }
            }
            if (upcomingArr != null) {
                for (i in 0 until upcomingArr.length()) {
                    val obj = upcomingArr.optJSONObject(i) ?: continue
                    val code = obj.optString("station_code", "").trim().uppercase()
                    if (code.isNotEmpty()) {
                        liveByCode[code] = obj
                    }
                }
            }

            val baseStops = baseSchedule?.stops?.takeIf { it.isNotEmpty() }
                ?: buildStopsFromLiveArrays(prevArr, currCode, currName, upcomingArr)

            if (baseStops.isEmpty() && currCode.isEmpty()) {
                return TrainApiResult.NotFound("No live station position reported for train $trainNumber.")
            }

            val currentIdx = when {
                currCode.isNotEmpty() -> baseStops.indexOfFirst { it.stationCode.equals(currCode, ignoreCase = true) }
                else -> -1
            }.let { idx ->
                if (idx >= 0) idx else (passedCodes.size - 1).coerceIn(0, (baseStops.size - 1).coerceAtLeast(0))
            }

            val mergedStops = baseStops.mapIndexed { index, stop ->
                val liveObj = liveByCode[stop.stationCode.uppercase()]
                val state = when {
                    index < currentIdx -> StationStopState.COMPLETED
                    index == currentIdx -> StationStopState.CURRENT
                    else -> StationStopState.UPCOMING
                }
                val pf = liveObj?.optString("platform_number", liveObj.optString("platform", ""))
                    ?.trim()?.takeIf { it.isNotEmpty() }
                    ?: if (index == currentIdx && !platformNumber.isNullOrEmpty()) platformNumber else stop.platform

                val etaArrival = liveObj?.optString("eta", liveObj.optString("expected_arrival", ""))
                    ?.trim()?.takeIf { it.isNotEmpty() }
                    ?: if (delayMinutes != 0 && stop.scheduledArrival != "Source") {
                        shiftHhMm(stop.scheduledArrival, delayMinutes)
                    } else {
                        stop.scheduledArrival
                    }

                val etdDeparture = liveObj?.optString("etd", liveObj.optString("expected_departure", ""))
                    ?.trim()?.takeIf { it.isNotEmpty() }
                    ?: if (delayMinutes != 0 && stop.scheduledDeparture != "Dest") {
                        shiftHhMm(stop.scheduledDeparture, delayMinutes)
                    } else {
                        stop.scheduledDeparture
                    }

                val stopDelay = liveObj?.let { parseIntFlexible(it, "delay", "arrival_delay") } ?: delayMinutes
                val trust = when (state) {
                    StationStopState.COMPLETED, StationStopState.CURRENT -> DataSourceTrust.CONFIRMED_LIVE
                    StationStopState.UPCOMING -> DataSourceTrust.ESTIMATED
                }
                val catalogStation = IndianRailwaysCatalog.findStation(stop.stationCode)
                stop.copy(
                    platform = pf,
                    expectedArrival = etaArrival,
                    expectedDeparture = etdDeparture,
                    delayMinutes = stopDelay,
                    lat = if (stop.lat != 0.0) stop.lat else catalogStation?.lat ?: 22.5,
                    lng = if (stop.lng != 0.0) stop.lng else catalogStation?.lng ?: 79.0,
                    stopState = state,
                    arrivalSource = trust
                )
            }

            val currentStop = mergedStops.getOrNull(currentIdx)
            val prevStop = mergedStops.getOrNull(currentIdx - 1)
            val nextStop = mergedStops.getOrNull(currentIdx + 1)

            val totalDistanceKm = parseDoubleFlexible(data, "total_distance")
                .takeIf { it > 0.0 }
                ?: mergedStops.lastOrNull()?.distanceKm
                ?: baseSchedule?.totalDistanceKm
                ?: 0.0

            val coveredDistanceKm = parseDoubleFlexible(data, "distance_from_source", "covered_distance")
                .takeIf { it > 0.0 }
                ?: currentStop?.distanceKm
                ?: 0.0

            val remainingDistanceKm = (totalDistanceKm - coveredDistanceKm).coerceAtLeast(0.0)
            val routeProgress = if (totalDistanceKm > 0.0) {
                (coveredDistanceKm / totalDistanceKm).toFloat().coerceIn(0f, 1f)
            } else if (mergedStops.size > 1) {
                (currentIdx.toFloat() / (mergedStops.size - 1).toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

            val rawLat = data.optDouble("lat", Double.NaN)
            val rawLng = data.optDouble("lng", Double.NaN)
            val hasRawCoords = !rawLat.isNaN() && !rawLng.isNaN() && abs(rawLat) > 0.1 && abs(rawLng) > 0.1

            val resolvedLat = if (hasRawCoords) rawLat else currentStop?.lat
            val resolvedLng = if (hasRawCoords) rawLng else currentStop?.lng

            val isConfirmedPosition = currCode.isNotEmpty() || hasRawCoords
            val tracking = LiveTrainTracking(
                trainNumber = trainNumber,
                trainName = trainName,
                journeyStartDayOffset = startDayOffset,
                statusSummary = statusSummary.ifBlank {
                    val cName = currentStop?.stationName ?: currName.ifBlank { currCode }
                    if (delayMinutes <= 0) "Running on time near $cName" else "Delayed by $delayMinutes min near $cName"
                },
                positionDescription = positionDesc.ifBlank { statusSummary },
                previousStationCode = prevStop?.stationCode,
                previousStationName = prevStop?.stationName,
                currentStationCode = currentStop?.stationCode ?: currCode,
                currentStationName = currentStop?.stationName ?: currName.ifBlank { currCode },
                nextStationCode = nextStop?.stationCode,
                nextStationName = nextStop?.stationName,
                delayMinutes = delayMinutes,
                speedKmh = speedKmh,
                platformNumber = platformNumber ?: currentStop?.platform?.ifBlank { null },
                coveredDistanceKm = coveredDistanceKm,
                totalDistanceKm = totalDistanceKm,
                remainingDistanceKm = remainingDistanceKm,
                routeProgress = routeProgress,
                currentLat = resolvedLat,
                currentLng = resolvedLng,
                trustLevel = if (isConfirmedPosition) DataSourceTrust.CONFIRMED_LIVE else DataSourceTrust.ESTIMATED,
                coordinateTrust = if (hasRawCoords) DataSourceTrust.CONFIRMED_LIVE else DataSourceTrust.ESTIMATED,
                stops = mergedStops,
                lastUpdatedMillis = System.currentTimeMillis()
            )
            TrainApiResult.Success(tracking)
        } catch (t: Throwable) {
            TrainApiResult.ServerError("Unable to parse live railway telemetry: ${t.message}")
        }
    }

    internal fun parseTrainSchedule(
        body: String,
        fallbackTrainNumber: String
    ): TrainApiResult<TrainSchedule> {
        return try {
            val root = JSONObject(body)
            val ok = root.optBoolean("status", true)
            val data = root.optJSONObject("data")
            if (!ok || data == null) {
                val msg = root.optString("message", "Schedule not found.")
                return TrainApiResult.NotFound(msg.ifBlank { "Schedule not found." })
            }

            val trainNumber = data.optString("train_number", fallbackTrainNumber).ifBlank { fallbackTrainNumber }
            val trainName = data.optString("train_name", "Train $trainNumber").ifBlank { "Train $trainNumber" }
            val trainType = data.optString("train_type", inferTrainType(trainName))
            val runningDays = parseRunningDays(data.optJSONArray("running_days"))
            val classesArr = data.optJSONArray("classes") ?: data.optJSONArray("classes_available")
            val classes = if (classesArr != null) {
                List(classesArr.length()) { idx -> classesArr.optString(idx) }.filter { it.isNotBlank() }
            } else {
                emptyList()
            }

            val scheduleArr = data.optJSONArray("schedule") ?: data.optJSONArray("route") ?: JSONArray()
            val stops = mutableListOf<TrainStationStop>()
            for (i in 0 until scheduleArr.length()) {
                val obj = scheduleArr.optJSONObject(i) ?: continue
                val code = obj.optString("station_code", "").trim().uppercase()
                val name = obj.optString("station_name", code).trim()
                val sa = obj.optString("arrival_time", "--:--").ifBlank { "--:--" }
                val sd = obj.optString("departure_time", "--:--").ifBlank { "--:--" }
                val day = obj.optInt("day", 1).coerceAtLeast(1)
                val dist = parseDoubleFlexible(obj, "distance", "distance_from_source")
                val halt = parseHaltMinutes(obj.opt("halt"))
                val pf = obj.optString("platform", obj.optString("platform_number", "")).trim()
                val catalogStation = IndianRailwaysCatalog.findStation(code)
                val lat = obj.optDouble("lat", Double.NaN).takeIf { !it.isNaN() && abs(it) > 0.1 }
                    ?: catalogStation?.lat ?: 22.5
                val lng = obj.optDouble("lng", Double.NaN).takeIf { !it.isNaN() && abs(it) > 0.1 }
                    ?: catalogStation?.lng ?: 79.0

                stops.add(
                    TrainStationStop(
                        sequence = i + 1,
                        stationCode = code,
                        stationName = name,
                        day = day,
                        distanceKm = dist,
                        scheduledArrival = sa,
                        scheduledDeparture = sd,
                        haltMinutes = halt,
                        platform = pf,
                        expectedArrival = sa,
                        expectedDeparture = sd,
                        lat = lat,
                        lng = lng,
                        stopState = StationStopState.UPCOMING,
                        arrivalSource = DataSourceTrust.SCHEDULED
                    )
                )
            }

            if (stops.isEmpty()) {
                return TrainApiResult.NotFound("No station route returned for train $trainNumber.")
            }

            val first = stops.first()
            val last = stops.last()
            val schedule = TrainSchedule(
                trainNumber = trainNumber,
                trainName = trainName,
                trainType = trainType,
                sourceCode = first.stationCode,
                sourceName = first.stationName,
                destinationCode = last.stationCode,
                destinationName = last.stationName,
                runningDays = runningDays,
                classes = classes,
                totalDistanceKm = last.distanceKm,
                durationText = data.optString("duration", ""),
                stops = stops
            )
            TrainApiResult.Success(schedule)
        } catch (t: Throwable) {
            TrainApiResult.ServerError("Unable to parse train schedule: ${t.message}")
        }
    }

    private fun parseTrainSearchList(body: String): TrainApiResult<List<TrainSummaryResult>> {
        return try {
            val root = JSONObject(body)
            if (!root.optBoolean("status", true)) {
                val msg = root.optString("message", "").trim()
                val lower = msg.lowercase()
                return when {
                    "rate" in lower || "limit" in lower || "quota" in lower ->
                        TrainApiResult.RateLimited(msg.ifBlank { "API rate limit reached. Please retry shortly." })
                    "key" in lower || "auth" in lower || "unauthorized" in lower || "subscribed" in lower ->
                        TrainApiResult.AuthFailed(msg.ifBlank { "Train API authentication failed. Verify FAZA_TRAIN_API_KEY." })
                    else ->
                        TrainApiResult.ServerError(msg.ifBlank { "Railway search API returned an error." })
                }
            }
            val dataArr = root.optJSONArray("data") ?: return TrainApiResult.Success(emptyList())
            val results = mutableListOf<TrainSummaryResult>()
            for (i in 0 until dataArr.length()) {
                val obj = dataArr.optJSONObject(i) ?: continue
                val num = obj.optString("train_number", "").trim()
                val name = obj.optString("train_name", "").trim()
                if (num.isNotEmpty() && name.isNotEmpty()) {
                    results.add(
                        TrainSummaryResult(
                            trainNumber = num,
                            trainName = name,
                            trainType = obj.optString("train_type", inferTrainType(name)),
                            sourceCode = obj.optString("from_station_code", obj.optString("src", "")),
                            sourceName = obj.optString("from_station_name", ""),
                            destinationCode = obj.optString("to_station_code", obj.optString("dst", "")),
                            destinationName = obj.optString("to_station_name", ""),
                            departureTime = obj.optString("departure_time", "--:--"),
                            arrivalTime = obj.optString("arrival_time", "--:--"),
                            durationText = obj.optString("duration", ""),
                            runningDays = parseRunningDays(obj.optJSONArray("running_days")),
                            isFromOfflineStorage = false
                        )
                    )
                }
            }
            TrainApiResult.Success(results)
        } catch (t: Throwable) {
            TrainApiResult.ServerError("Unable to parse train search response: ${t.message}")
        }
    }

    private fun parseBetweenStationsList(body: String): TrainApiResult<List<TrainSummaryResult>> {
        return parseTrainSearchList(body)
    }

    private fun buildStopsFromLiveArrays(
        prevArr: JSONArray?,
        currCode: String,
        currName: String,
        upcomingArr: JSONArray?
    ): List<TrainStationStop> {
        val list = mutableListOf<TrainStationStop>()
        var seq = 1
        fun appendFrom(arr: JSONArray?, state: StationStopState) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val code = obj.optString("station_code", "").trim().uppercase()
                if (code.isEmpty()) continue
                val name = obj.optString("station_name", code).trim()
                val catalog = IndianRailwaysCatalog.findStation(code)
                val sa = obj.optString("scheduled_arrival", "--:--")
                val sd = obj.optString("scheduled_departure", "--:--")
                list.add(
                    TrainStationStop(
                        sequence = seq++,
                        stationCode = code,
                        stationName = name,
                        distanceKm = parseDoubleFlexible(obj, "distance", "distance_from_source"),
                        scheduledArrival = sa,
                        scheduledDeparture = sd,
                        expectedArrival = obj.optString("expected_arrival", sa),
                        expectedDeparture = obj.optString("expected_departure", sd),
                        platform = obj.optString("platform_number", ""),
                        lat = catalog?.lat ?: 22.5,
                        lng = catalog?.lng ?: 79.0,
                        stopState = state,
                        arrivalSource = if (state == StationStopState.UPCOMING) DataSourceTrust.ESTIMATED else DataSourceTrust.CONFIRMED_LIVE
                    )
                )
            }
        }
        appendFrom(prevArr, StationStopState.COMPLETED)
        if (currCode.isNotEmpty() && list.none { it.stationCode == currCode }) {
            val catalog = IndianRailwaysCatalog.findStation(currCode)
            list.add(
                TrainStationStop(
                    sequence = seq++,
                    stationCode = currCode,
                    stationName = currName.ifBlank { catalog?.name ?: currCode },
                    lat = catalog?.lat ?: 22.5,
                    lng = catalog?.lng ?: 79.0,
                    stopState = StationStopState.CURRENT,
                    arrivalSource = DataSourceTrust.CONFIRMED_LIVE
                )
            )
        }
        appendFrom(upcomingArr, StationStopState.UPCOMING)
        return list
    }

    private fun parseRunningDays(arr: JSONArray?): List<Boolean> {
        if (arr == null || arr.length() != 7) return List(7) { true }
        return List(7) { idx ->
            val v = arr.optString(idx, "1").trim()
            v == "1" || v.equals("true", ignoreCase = true) || v.equals("y", ignoreCase = true) ||
                (v.length == 1 && v[0].isLetter() && !v.equals("N", ignoreCase = true))
        }
    }

    private fun parseIntFlexible(obj: JSONObject, vararg keys: String): Int {
        for (k in keys) {
            if (!obj.has(k)) continue
            val raw = obj.opt(k)
            when (raw) {
                is Number -> return raw.toInt()
                is String -> raw.filter { it.isDigit() || it == '-' }.toIntOrNull()?.let { return it }
            }
        }
        return 0
    }

    private fun parseOptionalInt(obj: JSONObject, vararg keys: String): Int? {
        for (k in keys) {
            if (!obj.has(k)) continue
            val raw = obj.opt(k)
            when (raw) {
                is Number -> return raw.toInt()
                is String -> raw.filter { it.isDigit() }.toIntOrNull()?.let { return it }
            }
        }
        return null
    }

    private fun parseDoubleFlexible(obj: JSONObject, vararg keys: String): Double {
        for (k in keys) {
            if (!obj.has(k)) continue
            val raw = obj.opt(k)
            when (raw) {
                is Number -> return raw.toDouble()
                is String -> {
                    val cleaned = raw.replace("km", "", ignoreCase = true).trim()
                    cleaned.toDoubleOrNull()?.let { return it }
                }
            }
        }
        return 0.0
    }

    private fun parseHaltMinutes(raw: Any?): Int = when (raw) {
        is Number -> raw.toInt()
        is String -> raw.filter { it.isDigit() }.toIntOrNull() ?: 0
        else -> 0
    }

    private fun inferTrainType(name: String): String {
        val lower = name.lowercase()
        return when {
            "vande bharat" in lower -> "Vande Bharat"
            "rajdhani" in lower -> "Rajdhani"
            "shatabdi" in lower -> "Shatabdi"
            "duronto" in lower -> "Duronto"
            "tejas" in lower -> "Tejas"
            "garib rath" in lower -> "Garib Rath"
            "mail" in lower -> "Mail"
            "superfast" in lower || "sf" in lower -> "Superfast"
            else -> "Express"
        }
    }

    private fun shiftHhMm(hhmm: String, deltaMinutes: Int): String {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return hhmm
        val h = parts[0].toIntOrNull() ?: return hhmm
        val m = parts[1].toIntOrNull() ?: return hhmm
        val total = ((h * 60 + m + deltaMinutes) % 1440 + 1440) % 1440
        val nh = total / 60
        val nm = total % 60
        return "%02d:%02d".format(nh, nm)
    }
}
