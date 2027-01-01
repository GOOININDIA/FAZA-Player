package com.example.music.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class SyncedLyricLine(
    val timeMs: Long,
    val text: String
)

data class LrcLibLyrics(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val albumName: String,
    val durationSeconds: Int,
    val instrumental: Boolean,
    val plainLyrics: String?,
    val syncedLyrics: String?,
    val syncedLines: List<SyncedLyricLine>
) {
    val hasSyncedLyrics: Boolean get() = syncedLines.isNotEmpty()
    val hasPlainLyrics: Boolean get() = !plainLyrics.isNullOrBlank()
    val hasAnyLyrics: Boolean get() = hasSyncedLyrics || hasPlainLyrics || instrumental
}

sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data class Loaded(val lyrics: LrcLibLyrics) : LyricsUiState
    data class NotFound(val message: String) : LyricsUiState
    data class Error(val message: String) : LyricsUiState
}

/**
 * Client for the official free LRCLIB public lyrics API (`https://lrclib.net`).
 *
 * LRCLIB provides time-synchronized (LRC) and plain text lyrics ONLY — it does not host
 * or stream audio files. Audio playback uses local device files or any configured provider.
 * for online songs and local storage for offline songs.
 */
class LrcLibRepository(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10L, TimeUnit.SECONDS)
        .readTimeout(12L, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val cache = ConcurrentHashMap<String, LrcLibLyrics>()

    suspend fun fetchLyricsForTrack(
        title: String,
        artist: String,
        album: String,
        durationMs: Long
    ): LyricsUiState = withContext(Dispatchers.IO) {
        val cleanTitle = cleanQueryText(title)
        val cleanArtist = cleanQueryText(artist)
        if (cleanTitle.isBlank()) {
            return@withContext LyricsUiState.NotFound("No track title available to look up lyrics.")
        }

        val cacheKey = buildCacheKey(cleanTitle, cleanArtist, durationMs)
        cache[cacheKey]?.let { cached ->
            return@withContext LyricsUiState.Loaded(cached)
        }

        val durationSeconds = (durationMs / 1000L).toInt().takeIf { it > 0 }
        val cleanAlbum = album.trim().takeIf {
            it.isNotBlank() && !it.equals("Unknown Album", ignoreCase = true)
        }

        // 1. Exact match via GET /api/get when artist & duration are known
        if (cleanArtist.isNotBlank() && !cleanArtist.equals("Unknown Artist", ignoreCase = true)) {
            val exactResult = runCatching { fetchExactMatch(cleanTitle, cleanArtist, cleanAlbum, durationSeconds) }
                .getOrNull()
            if (exactResult != null && exactResult.hasAnyLyrics) {
                cache[cacheKey] = exactResult
                return@withContext LyricsUiState.Loaded(exactResult)
            }
        }

        // 2. Fallback to GET /api/search?q=<title> <artist>
        val query = buildString {
            append(cleanTitle)
            if (cleanArtist.isNotBlank() && !cleanArtist.equals("Unknown Artist", ignoreCase = true)) {
                append(' ')
                append(cleanArtist)
            }
        }
        return@withContext runCatching { executeSearch(query) }.fold(
            onSuccess = { matches ->
                val best = pickBestMatch(matches, cleanTitle, cleanArtist, durationSeconds)
                if (best != null && best.hasAnyLyrics) {
                    cache[cacheKey] = best
                    LyricsUiState.Loaded(best)
                } else {
                    LyricsUiState.NotFound("No lyrics found on LRCLIB for this song. Try searching manually below.")
                }
            },
            onFailure = { error ->
                LyricsUiState.Error(
                    error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not reach LRCLIB right now."
                )
            }
        )
    }

    suspend fun searchLyrics(query: String): Result<List<LrcLibLyrics>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext Result.success(emptyList())
        runCatching { executeSearch(trimmed) }
    }

    private fun fetchExactMatch(
        trackName: String,
        artistName: String,
        albumName: String?,
        durationSeconds: Int?
    ): LrcLibLyrics? {
        val urlBuilder = "$BASE_URL/api/get".toHttpUrl().newBuilder()
            .addQueryParameter("track_name", trackName)
            .addQueryParameter("artist_name", artistName)
        if (!albumName.isNullOrBlank()) {
            urlBuilder.addQueryParameter("album_name", albumName)
        }
        if (durationSeconds != null && durationSeconds > 0) {
            urlBuilder.addQueryParameter("duration", durationSeconds.toString())
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return null
            return parseLyricsObject(JSONObject(body))
        }
    }

    private fun executeSearch(query: String): List<LrcLibLyrics> {
        val url = "$BASE_URL/api/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("LRCLIB returned HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val array = JSONArray(body)
            return buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val parsed = parseLyricsObject(obj)
                    if (parsed.hasAnyLyrics) add(parsed)
                }
            }
        }
    }

    private fun parseLyricsObject(obj: JSONObject): LrcLibLyrics {
        val syncedRaw = obj.optString("syncedLyrics").takeIf {
            it.isNotBlank() && it != "null"
        }
        val plainRaw = obj.optString("plainLyrics").takeIf {
            it.isNotBlank() && it != "null"
        }
        return LrcLibLyrics(
            id = obj.optLong("id", 0L),
            trackName = obj.optString("trackName", obj.optString("name", "")),
            artistName = obj.optString("artistName", ""),
            albumName = obj.optString("albumName", ""),
            durationSeconds = obj.optDouble("duration", 0.0).toInt().coerceAtLeast(0),
            instrumental = obj.optBoolean("instrumental", false),
            plainLyrics = plainRaw,
            syncedLyrics = syncedRaw,
            syncedLines = parseLrc(syncedRaw)
        )
    }

    private fun pickBestMatch(
        candidates: List<LrcLibLyrics>,
        targetTitle: String,
        targetArtist: String,
        durationSeconds: Int?
    ): LrcLibLyrics? {
        if (candidates.isEmpty()) return null
        val normTitle = targetTitle.lowercase(Locale.ROOT)
        val normArtist = targetArtist.lowercase(Locale.ROOT)
        return candidates.maxByOrNull { item ->
            var score = 0
            if (item.hasSyncedLyrics) score += 50
            if (item.hasPlainLyrics) score += 10
            val itemTitle = item.trackName.lowercase(Locale.ROOT)
            val itemArtist = item.artistName.lowercase(Locale.ROOT)
            if (itemTitle == normTitle) score += 40
            else if (itemTitle.contains(normTitle) || normTitle.contains(itemTitle)) score += 20
            if (normArtist.isNotBlank() && itemArtist == normArtist) score += 30
            else if (normArtist.isNotBlank() && (itemArtist.contains(normArtist) || normArtist.contains(itemArtist))) score += 15
            if (durationSeconds != null && durationSeconds > 0 && item.durationSeconds > 0) {
                val diff = abs(item.durationSeconds - durationSeconds)
                when {
                    diff <= 2 -> score += 30
                    diff <= 5 -> score += 20
                    diff <= 15 -> score += 10
                    diff > 45 -> score -= 25
                }
            }
            score
        }
    }

    private fun cleanQueryText(input: String): String {
        return input
            .replace(Regex("\\s*\\((?:official|lyric|audio|video|hd|4k|feat\\.?|ft\\.?)[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\[(?:official|lyric|audio|video|hd|4k)[^]]*]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun buildCacheKey(title: String, artist: String, durationMs: Long): String {
        val sec = (durationMs / 1000L).toInt()
        return "${title.lowercase(Locale.ROOT)}|${artist.lowercase(Locale.ROOT)}|$sec"
    }

    companion object {
        const val BASE_URL = "https://lrclib.net"
        private const val USER_AGENT = "FAZA-Music/v1.0.0 (Android; LRCLIB synced lyrics client)"
        private val LRC_TIME_REGEX = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")

        fun parseLrc(rawLrc: String?): List<SyncedLyricLine> {
            if (rawLrc.isNullOrBlank()) return emptyList()
            val lines = ArrayList<SyncedLyricLine>()
            for (rawLine in rawLrc.lineSequence()) {
                val matches = LRC_TIME_REGEX.findAll(rawLine).toList()
                if (matches.isEmpty()) continue
                val text = rawLine.replace(LRC_TIME_REGEX, "").trim()
                if (text.isEmpty()) continue
                for (match in matches) {
                    val minutes = match.groupValues[1].toLongOrNull() ?: continue
                    val seconds = match.groupValues[2].toLongOrNull() ?: continue
                    val fractionRaw = match.groupValues.getOrNull(3).orEmpty()
                    val millis = when (fractionRaw.length) {
                        0 -> 0L
                        1 -> (fractionRaw.toLongOrNull() ?: 0L) * 100L
                        2 -> (fractionRaw.toLongOrNull() ?: 0L) * 10L
                        else -> fractionRaw.take(3).toLongOrNull() ?: 0L
                    }
                    val totalMs = minutes * 60_000L + seconds * 1_000L + millis
                    lines.add(SyncedLyricLine(timeMs = totalMs, text = text))
                }
            }
            return lines.sortedBy { it.timeMs }
        }

        fun activeLineIndex(lines: List<SyncedLyricLine>, positionMs: Long): Int {
            if (lines.isEmpty()) return -1
            var result = -1
            for (i in lines.indices) {
                if (lines[i].timeMs <= positionMs) {
                    result = i
                } else {
                    break
                }
            }
            return result
        }
    }
}
