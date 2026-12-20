package com.example.calendar

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

/**
 * Fetches live online calendar data & public/regional holidays from keyless HTTPS endpoints:
 * 1. AlAdhan API (live Gregorian-to-Hijri monthly calendar + Islamic holidays)
 * 2. India Calendar API (India & West Bengal / Bangla holidays)
 * 3. Nager.Date API (International English holidays)
 *
 * Results are cached per year-month in app-private storage so synced dates & holidays
 * load instantly and remain available offline.
 */
class OnlineCalendarRepository(private val context: Context) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private sealed interface FetchOutcome {
        data class Ok(val body: String) : FetchOutcome
        data class Error(val message: String) : FetchOutcome
    }

    private fun cacheFile(year: Int, month: Int): File {
        val dir = File(context.filesDir, "calendar_online_cache")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, String.format(Locale.US, "cal_%04d_%02d.json", year, month))
    }

    suspend fun loadCachedSnapshot(year: Int, month: Int): OnlineCalendarSyncSnapshot? =
        withContext(Dispatchers.IO) {
            val file = cacheFile(year, month)
            if (!file.exists()) return@withContext null
            runCatching {
                val root = JSONObject(file.readText())
                val eventsMap = mutableMapOf<String, MutableList<OnlineCalendarEvent>>()
                val eventsArr = root.optJSONArray("events") ?: JSONArray()
                for (i in 0 until eventsArr.length()) {
                    val obj = eventsArr.optJSONObject(i) ?: continue
                    val dateIso = obj.optString("dateIso")
                    val title = obj.optString("title")
                    if (dateIso.isBlank() || title.isBlank()) continue
                    val calType = runCatching {
                        CalendarFilterType.valueOf(obj.optString("calendarType"))
                    }.getOrDefault(CalendarFilterType.ENGLISH)
                    val category = obj.optString("category", "Holiday")
                    eventsMap.getOrPut(dateIso) { mutableListOf() }.add(
                        OnlineCalendarEvent(dateIso, title, calType, category)
                    )
                }

                val hijriMap = mutableMapOf<String, HijriDate>()
                val hijriArr = root.optJSONArray("hijri") ?: JSONArray()
                for (i in 0 until hijriArr.length()) {
                    val obj = hijriArr.optJSONObject(i) ?: continue
                    val dateIso = obj.optString("dateIso")
                    if (dateIso.isBlank()) continue
                    hijriMap[dateIso] = HijriDate(
                        day = obj.optInt("day", 1).coerceIn(1, 30),
                        monthIndex = obj.optInt("monthIndex", 0).coerceIn(0, 11),
                        year = obj.optInt("year", 1448),
                        monthEnglish = obj.optString("monthEnglish"),
                        monthArabic = obj.optString("monthArabic"),
                        isOnlineVerified = true
                    )
                }

                val sources = mutableListOf<String>()
                val sourcesArr = root.optJSONArray("sources") ?: JSONArray()
                for (i in 0 until sourcesArr.length()) {
                    sourcesArr.optString(i).takeIf { it.isNotBlank() }?.let { sources.add(it) }
                }

                OnlineCalendarSyncSnapshot(
                    year = root.optInt("year", year),
                    month = root.optInt("month", month),
                    lastSyncedEpochMs = root.optLong("lastSyncedEpochMs", 0L),
                    eventsByDate = eventsMap.mapValues { it.value.toList() },
                    hijriByDate = hijriMap.toMap(),
                    syncedSources = sources
                )
            }.getOrNull()
        }

    suspend fun syncMonthOnline(year: Int, month: Int): Result<OnlineCalendarSyncSnapshot> =
        withContext(Dispatchers.IO) {
            try {
                val monthPrefix = String.format(Locale.US, "%04d-%02d-", year, month)
                val mergedEvents = mutableListOf<OnlineCalendarEvent>()
                val hijriMap = mutableMapOf<String, HijriDate>()
                val succeededSources = mutableListOf<String>()

                var lastError: String? = null
                coroutineScope {
                    val alAdhanJob = async { fetchAlAdhanMonth(year, month) }
                    val indiaWbJob = async { fetchIndiaHolidays(year, monthPrefix) }
                    val nagerGlobalJob = async { fetchNagerHolidays(year, monthPrefix) }

                    alAdhanJob.await().let { (data, err) ->
                        if (data != null) {
                            hijriMap.putAll(data.first)
                            mergedEvents.addAll(data.second)
                            succeededSources.add("AlAdhan Hijri")
                        } else if (err != null) {
                            lastError = lastError ?: err
                        }
                    }

                    indiaWbJob.await().let { (data, err) ->
                        if (data != null) {
                            mergedEvents.addAll(data)
                            succeededSources.add("India & Bangla Holidays")
                        } else if (err != null) {
                            lastError = lastError ?: err
                        }
                    }

                    nagerGlobalJob.await().let { (data, err) ->
                        if (data != null) {
                            mergedEvents.addAll(data)
                            succeededSources.add("Global Calendar")
                        } else if (err != null) {
                            lastError = lastError ?: err
                        }
                    }
                }

                if (succeededSources.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            lastError ?: "Could not reach online calendar servers. Check your internet connection."
                        )
                    )
                }

                // Deduplicate by (dateIso + normalized title)
                val grouped = linkedMapOf<String, MutableList<OnlineCalendarEvent>>()
                val seenKeys = mutableSetOf<String>()
                mergedEvents.sortedBy { it.dateIso }.forEach { event ->
                    val dedupKey = "${event.dateIso}|${event.title.trim().lowercase(Locale.US)}"
                    if (seenKeys.add(dedupKey)) {
                        grouped.getOrPut(event.dateIso) { mutableListOf() }.add(event)
                    }
                }

                val snapshot = OnlineCalendarSyncSnapshot(
                    year = year,
                    month = month,
                    lastSyncedEpochMs = System.currentTimeMillis(),
                    eventsByDate = grouped.mapValues { it.value.toList() },
                    hijriByDate = hijriMap.toMap(),
                    syncedSources = succeededSources
                )
                saveCachedSnapshot(snapshot)
                Result.success(snapshot)
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    private fun executeGet(url: String): FetchOutcome {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "FAZA-Player-Android")
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when {
                    response.isSuccessful && body.isNotBlank() -> FetchOutcome.Ok(body)
                    response.code == 429 -> FetchOutcome.Error("Calendar server rate limit reached. Please retry shortly.")
                    response.code in 500..599 -> FetchOutcome.Error("Calendar server temporarily unavailable (HTTP ${response.code}).")
                    !response.isSuccessful -> FetchOutcome.Error("Calendar request failed (HTTP ${response.code}).")
                    else -> FetchOutcome.Error("Empty response from calendar server.")
                }
            }
        } catch (_: SocketTimeoutException) {
            FetchOutcome.Error("Calendar sync timed out. Check your connection and try again.")
        } catch (_: UnknownHostException) {
            FetchOutcome.Error("No internet connection or calendar servers unreachable.")
        } catch (_: SSLException) {
            FetchOutcome.Error("Secure connection (SSL) failed while syncing calendar.")
        } catch (_: IOException) {
            FetchOutcome.Error("Network error while syncing online calendar.")
        } catch (c: CancellationException) {
            throw c
        } catch (_: Throwable) {
            FetchOutcome.Error("Could not reach online calendar servers.")
        }
    }

    private fun fetchAlAdhanMonth(
        year: Int,
        month: Int
    ): Pair<Pair<Map<String, HijriDate>, List<OnlineCalendarEvent>>?, String?> {
        val outcome = executeGet("https://api.aladhan.com/v1/gToHCalendar/$month/$year")
        val body = when (outcome) {
            is FetchOutcome.Ok -> outcome.body
            is FetchOutcome.Error -> return null to outcome.message
        }
        val parsed = runCatching {
            val root = JSONObject(body)
            if (root.optInt("code", 200) != 200) return@runCatching null
            val data = root.optJSONArray("data") ?: return@runCatching null
            val hijriMap = mutableMapOf<String, HijriDate>()
            val events = mutableListOf<OnlineCalendarEvent>()

            for (i in 0 until data.length()) {
                val entry = data.optJSONObject(i) ?: continue
                val greg = entry.optJSONObject("gregorian") ?: continue
                val hijri = entry.optJSONObject("hijri") ?: continue

                val gDay = greg.optString("day").toIntOrNull() ?: continue
                val gMonth = greg.optJSONObject("month")?.optInt("number") ?: month
                val gYear = greg.optString("year").toIntOrNull() ?: year
                val dateIso = String.format(Locale.US, "%04d-%02d-%02d", gYear, gMonth, gDay)

                val hDay = hijri.optString("day").toIntOrNull()?.coerceIn(1, 30) ?: 1
                val hMonthObj = hijri.optJSONObject("month")
                val hMonthNum = ((hMonthObj?.optInt("number") ?: 1) - 1).coerceIn(0, 11)
                val hMonthEn = hMonthObj?.optString("en").orEmpty().ifBlank { "Hijri" }
                val hMonthAr = hMonthObj?.optString("ar").orEmpty()
                val hYear = hijri.optString("year").toIntOrNull() ?: (year - 579)

                hijriMap[dateIso] = HijriDate(
                    day = hDay,
                    monthIndex = hMonthNum,
                    year = hYear,
                    monthEnglish = hMonthEn,
                    monthArabic = hMonthAr,
                    isOnlineVerified = true
                )

                val holidaysArr = hijri.optJSONArray("holidays")
                if (holidaysArr != null) {
                    for (j in 0 until holidaysArr.length()) {
                        val holidayName = holidaysArr.optString(j).trim()
                        if (holidayName.isNotEmpty()) {
                            events.add(
                                OnlineCalendarEvent(
                                    dateIso = dateIso,
                                    title = holidayName,
                                    calendarType = CalendarFilterType.ISLAMIC_HIJRI,
                                    category = "Hijri"
                                )
                            )
                        }
                    }
                }
            }
            hijriMap to events
        }.getOrNull()
        return parsed to if (parsed == null) "Could not parse AlAdhan calendar response." else null
    }

    private fun fetchIndiaHolidays(
        year: Int,
        monthPrefix: String
    ): Pair<List<OnlineCalendarEvent>?, String?> {
        val outcome = executeGet(
            "https://calendar-api-web.vercel.app/v1/holidays?country=IN&year=$year&region=WB"
        )
        val body = when (outcome) {
            is FetchOutcome.Ok -> outcome.body
            is FetchOutcome.Error -> return null to outcome.message
        }

        val parsed = runCatching {
            val root = JSONObject(body)
            val holidays = root.optJSONArray("holidays") ?: return@runCatching null
            val result = mutableListOf<OnlineCalendarEvent>()
            for (i in 0 until holidays.length()) {
                val item = holidays.optJSONObject(i) ?: continue
                val dateIso = item.optString("date").trim()
                val name = item.optString("name").trim()
                if (!dateIso.startsWith(monthPrefix) || name.isEmpty()) continue
                val scope = item.optString("scope", "Holiday").replaceFirstChar { it.uppercase() }
                val lower = name.lowercase(Locale.US)
                val type = when {
                    lower.contains("bengal") || lower.contains("pohela") || lower.contains("boishakh") ||
                        lower.contains("durga") || lower.contains("kali") || lower.contains("rabindra") ||
                        lower.contains("dol") || lower.contains("nababarsha") || lower.contains("saraswati") ->
                        CalendarFilterType.BANGLA
                    lower.contains("eid") || lower.contains("id-ul") || lower.contains("muharram") ||
                        lower.contains("milad") || lower.contains("ramzan") ->
                        CalendarFilterType.ISLAMIC_HIJRI
                    lower.contains("republic") || lower.contains("independence") ||
                        lower.contains("christmas") || lower.contains("new year") || lower.contains("good friday") ->
                        CalendarFilterType.ENGLISH
                    else -> CalendarFilterType.HINDI_SAKA
                }
                result.add(
                    OnlineCalendarEvent(
                        dateIso = dateIso,
                        title = name,
                        calendarType = type,
                        category = scope
                    )
                )
            }
            result
        }.getOrNull()
        return parsed to if (parsed == null) "Could not parse India holiday response." else null
    }

    private fun fetchNagerHolidays(
        year: Int,
        monthPrefix: String
    ): Pair<List<OnlineCalendarEvent>?, String?> {
        val outcome = executeGet("https://date.nager.at/api/v3/PublicHolidays/$year/US")
        val body = when (outcome) {
            is FetchOutcome.Ok -> outcome.body
            is FetchOutcome.Error -> return null to outcome.message
        }
        val parsed = runCatching {
            val arr = JSONArray(body)
            val result = mutableListOf<OnlineCalendarEvent>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val dateIso = obj.optString("date").trim()
                val name = obj.optString("name").trim()
                if (!dateIso.startsWith(monthPrefix) || name.isEmpty()) continue
                result.add(
                    OnlineCalendarEvent(
                        dateIso = dateIso,
                        title = name,
                        calendarType = CalendarFilterType.ENGLISH,
                        category = "Global"
                    )
                )
            }
            result
        }.getOrNull()
        return parsed to if (parsed == null) "Could not parse global holiday response." else null
    }

    private fun saveCachedSnapshot(snapshot: OnlineCalendarSyncSnapshot) {
        runCatching {
            val root = JSONObject()
            root.put("year", snapshot.year)
            root.put("month", snapshot.month)
            root.put("lastSyncedEpochMs", snapshot.lastSyncedEpochMs)

            val sourcesArr = JSONArray()
            snapshot.syncedSources.forEach { sourcesArr.put(it) }
            root.put("sources", sourcesArr)

            val eventsArr = JSONArray()
            snapshot.eventsByDate.values.flatten().forEach { ev ->
                eventsArr.put(
                    JSONObject().apply {
                        put("dateIso", ev.dateIso)
                        put("title", ev.title)
                        put("calendarType", ev.calendarType.name)
                        put("category", ev.category)
                    }
                )
            }
            root.put("events", eventsArr)

            val hijriArr = JSONArray()
            snapshot.hijriByDate.forEach { (dateIso, h) ->
                hijriArr.put(
                    JSONObject().apply {
                        put("dateIso", dateIso)
                        put("day", h.day)
                        put("monthIndex", h.monthIndex)
                        put("year", h.year)
                        put("monthEnglish", h.monthEnglish)
                        put("monthArabic", h.monthArabic)
                    }
                )
            }
            root.put("hijri", hijriArr)

            cacheFile(snapshot.year, snapshot.month).writeText(root.toString())
        }
    }
}
