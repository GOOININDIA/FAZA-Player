package com.example.music.data

import android.content.Context
import com.example.music.model.AudioQualityOption
import com.example.music.model.MusicEqPreset
import com.example.music.model.MusicMode
import com.example.music.model.MusicSettings
import com.example.music.model.MusicTrack
import org.json.JSONArray
import org.json.JSONObject

class FazaMusicPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadLastMode(): MusicMode {
        return MusicMode.fromKey(prefs.getString(KEY_LAST_MODE, MusicMode.ONLINE.storageKey))
    }

    fun saveLastMode(mode: MusicMode) {
        prefs.edit().putString(KEY_LAST_MODE, mode.storageKey).apply()
    }

    fun loadOnlineSource(): com.example.music.model.OnlineMusicSource {
        return com.example.music.model.OnlineMusicSource.fromKey(
            prefs.getString(KEY_ONLINE_SOURCE, com.example.music.model.OnlineMusicSource.OPEN_STREAM.storageKey)
        )
    }

    fun saveOnlineSource(source: com.example.music.model.OnlineMusicSource) {
        prefs.edit().putString(KEY_ONLINE_SOURCE, source.storageKey).apply()
    }

    fun loadSettings(): MusicSettings {
        val defaultMode = MusicMode.fromKey(prefs.getString(KEY_DEFAULT_MODE, MusicMode.ONLINE.storageKey))
        val countryCode = prefs.getString(KEY_COUNTRY_CODE, MusicCountries.DEFAULT_COUNTRY_CODE)
            ?: MusicCountries.DEFAULT_COUNTRY_CODE
        val qualityKey = prefs.getString(KEY_AUDIO_QUALITY, AudioQualityOption.AUTO.storageKey)
        val quality = AudioQualityOption.entries.firstOrNull { it.storageKey == qualityKey }
            ?: AudioQualityOption.AUTO
        val bgPlayback = prefs.getBoolean(KEY_BG_PLAYBACK, true)
        val eqEnabled = prefs.getBoolean(KEY_EQ_ENABLED, false)
        val eqPreset = MusicEqPreset.fromKey(prefs.getString(KEY_EQ_PRESET, MusicEqPreset.NORMAL.storageKey))
        val rawBands = prefs.getString(KEY_EQ_BANDS, null)
        val defaultTen = List(10) { 0 }
        val bandLevels = if (rawBands.isNullOrBlank()) {
            defaultTen
        } else {
            runCatching {
                val arr = JSONArray(rawBands)
                val parsed = List(arr.length()) { arr.optInt(it, 0).coerceIn(-1200, 1200) }
                when {
                    parsed.size == 10 -> parsed
                    parsed.size == 5 -> listOf(
                        parsed[0], parsed[0],
                        parsed[1], parsed[1],
                        parsed[2], parsed[2],
                        parsed[3], parsed[3],
                        parsed[4], parsed[4]
                    )
                    else -> List(10) { idx -> parsed.getOrElse(idx) { 0 } }
                }
            }.getOrDefault(defaultTen)
        }
        val bassBoost = prefs.getInt(KEY_EQ_BASS_BOOST, 0).coerceIn(0, 1000)
        val virtualizer = prefs.getInt(KEY_EQ_VIRTUALIZER, 0).coerceIn(0, 1000)
        val balance = prefs.getFloat(KEY_EQ_BALANCE, 0f).coerceIn(-1f, 1f)
        val preampDb = prefs.getFloat(KEY_EQ_PREAMP_DB, 0f).coerceIn(-12f, 12f)
        return MusicSettings(
            defaultMode = defaultMode,
            countryCode = countryCode,
            audioQuality = quality,
            backgroundPlaybackEnabled = bgPlayback,
            eqEnabled = eqEnabled,
            eqPreset = eqPreset,
            eqBandLevels = bandLevels,
            eqBassBoostStrength = bassBoost,
            eqVirtualizerStrength = virtualizer,
            eqBalance = balance,
            eqPreampDb = preampDb
        )
    }

    fun saveSettings(settings: MusicSettings) {
        val normalizedBands = List(10) { idx -> settings.eqBandLevels.getOrElse(idx) { 0 }.coerceIn(-1200, 1200) }
        val bandArray = JSONArray().apply { normalizedBands.forEach { put(it) } }
        prefs.edit()
            .putString(KEY_DEFAULT_MODE, settings.defaultMode.storageKey)
            .putString(KEY_COUNTRY_CODE, settings.countryCode)
            .putString(KEY_AUDIO_QUALITY, settings.audioQuality.storageKey)
            .putBoolean(KEY_BG_PLAYBACK, settings.backgroundPlaybackEnabled)
            .putBoolean(KEY_EQ_ENABLED, settings.eqEnabled)
            .putString(KEY_EQ_PRESET, settings.eqPreset.storageKey)
            .putString(KEY_EQ_BANDS, bandArray.toString())
            .putInt(KEY_EQ_BASS_BOOST, settings.eqBassBoostStrength.coerceIn(0, 1000))
            .putInt(KEY_EQ_VIRTUALIZER, settings.eqVirtualizerStrength.coerceIn(0, 1000))
            .putFloat(KEY_EQ_BALANCE, settings.eqBalance.coerceIn(-1f, 1f))
            .putFloat(KEY_EQ_PREAMP_DB, settings.eqPreampDb.coerceIn(-12f, 12f))
            .apply()
    }

    fun resetSettings(): MusicSettings {
        val defaults = MusicSettings()
        saveSettings(defaults)
        saveLastMode(defaults.defaultMode)
        return defaults
    }

    fun loadFavoriteIds(): Set<String> {
        return prefs.getStringSet(KEY_FAVORITE_IDS, emptySet())?.toSet() ?: emptySet()
    }

    fun saveFavoriteIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_FAVORITE_IDS, ids.toSet()).apply()
    }

    fun loadSafFolderUris(): Set<String> {
        return prefs.getStringSet(KEY_SAF_FOLDER_URIS, emptySet())?.toSet() ?: emptySet()
    }

    fun saveSafFolderUris(uris: Set<String>) {
        prefs.edit().putStringSet(KEY_SAF_FOLDER_URIS, uris.toSet()).apply()
    }

    fun loadPlayCounts(): Map<String, Int> {
        val raw = prefs.getString(KEY_PLAY_COUNTS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Int>()
            obj.keys().forEach { key ->
                result[key] = obj.optInt(key, 0)
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun savePlayCounts(counts: Map<String, Int>) {
        val obj = JSONObject()
        counts.entries.take(500).forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_PLAY_COUNTS, obj.toString()).apply()
    }

    fun loadRecentlyPlayed(): List<MusicTrack> {
        val raw = prefs.getString(KEY_RECENTLY_PLAYED, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        MusicTrack(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            artist = o.optString("artist"),
                            album = o.optString("album"),
                            uriString = o.optString("uriString"),
                            durationMs = o.optLong("durationMs", 0L),
                            artworkUri = o.optString("artworkUri").takeIf { it.isNotBlank() },
                            isOnline = o.optBoolean("isOnline", false),
                            dateAddedSec = o.optLong("dateAddedSec", 0L),
                            folderPath = o.optString("folderPath"),
                            folderName = o.optString("folderName"),
                            albumId = o.optString("albumId"),
                            artistId = o.optString("artistId"),
                            isPreview = o.optBoolean("isPreview", false),
                            externalYtMusicUrl = o.optString("externalYtMusicUrl").takeIf { it.isNotBlank() },
                            releaseDate = o.optString("releaseDate").takeIf { it.isNotBlank() },
                            genre = o.optString("genre").takeIf { it.isNotBlank() },
                            playCount = o.optInt("playCount", 1),
                            lastPlayedAtMs = o.optLong("lastPlayedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveRecentlyPlayed(tracks: List<MusicTrack>) {
        val arr = JSONArray()
        tracks.take(MAX_RECENTLY_PLAYED).forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("artist", t.artist)
                    put("album", t.album)
                    put("uriString", t.uriString)
                    put("durationMs", t.durationMs)
                    put("artworkUri", t.artworkUri ?: "")
                    put("isOnline", t.isOnline)
                    put("dateAddedSec", t.dateAddedSec)
                    put("folderPath", t.folderPath)
                    put("folderName", t.folderName)
                    put("albumId", t.albumId)
                    put("artistId", t.artistId)
                    put("isPreview", t.isPreview)
                    put("externalYtMusicUrl", t.externalYtMusicUrl ?: "")
                    put("releaseDate", t.releaseDate ?: "")
                    put("genre", t.genre ?: "")
                    put("playCount", t.playCount)
                    put("lastPlayedAtMs", t.lastPlayedAtMs)
                }
            )
        }
        prefs.edit().putString(KEY_RECENTLY_PLAYED, arr.toString()).apply()
    }

    fun clearHistory() {
        prefs.edit()
            .remove(KEY_RECENTLY_PLAYED)
            .remove(KEY_PLAY_COUNTS)
            .apply()
    }

    fun loadUserPlaylists(): List<com.example.music.model.MusicPlaylist> {
        val raw = prefs.getString(KEY_USER_PLAYLISTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val tracksArr = o.optJSONArray("tracks") ?: JSONArray()
                    val tracks = buildList {
                        for (j in 0 until tracksArr.length()) {
                            val t = tracksArr.optJSONObject(j) ?: continue
                            add(
                                MusicTrack(
                                    id = t.optString("id"),
                                    title = t.optString("title"),
                                    artist = t.optString("artist"),
                                    album = t.optString("album"),
                                    uriString = t.optString("uriString"),
                                    durationMs = t.optLong("durationMs", 0L),
                                    artworkUri = t.optString("artworkUri").takeIf { it.isNotBlank() },
                                    isOnline = t.optBoolean("isOnline", false),
                                    isPreview = t.optBoolean("isPreview", false),
                                    artistId = t.optString("artistId"),
                                    externalYtMusicUrl = t.optString("externalYtMusicUrl").takeIf { it.isNotBlank() },
                                    releaseDate = t.optString("releaseDate").takeIf { it.isNotBlank() },
                                    genre = t.optString("genre").takeIf { it.isNotBlank() }
                                )
                            )
                        }
                    }
                    add(
                        com.example.music.model.MusicPlaylist(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            subtitle = "${tracks.size} song${if (tracks.size == 1) "" else "s"}",
                            coverEmoji = o.optString("coverEmoji", "♪"),
                            artworkUri = tracks.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                            tracks = tracks
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveUserPlaylists(playlists: List<com.example.music.model.MusicPlaylist>) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            val tracksArr = JSONArray()
            pl.tracks.forEach { t ->
                tracksArr.put(
                    JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("artist", t.artist)
                        put("album", t.album)
                        put("uriString", t.uriString)
                        put("durationMs", t.durationMs)
                        put("artworkUri", t.artworkUri ?: "")
                        put("isOnline", t.isOnline)
                        put("isPreview", t.isPreview)
                        put("artistId", t.artistId)
                        put("externalYtMusicUrl", t.externalYtMusicUrl ?: "")
                        put("releaseDate", t.releaseDate ?: "")
                        put("genre", t.genre ?: "")
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", pl.id)
                    put("name", pl.name)
                    put("coverEmoji", pl.coverEmoji)
                    put("tracks", tracksArr)
                }
            )
        }
        prefs.edit().putString(KEY_USER_PLAYLISTS, arr.toString()).apply()
    }

    fun loadOnlineCache(countryCode: String): String? {
        return prefs.getString("${KEY_ONLINE_CACHE_PREFIX}_${countryCode.uppercase()}", null)
    }

    fun saveOnlineCache(countryCode: String, json: String) {
        prefs.edit().putString("${KEY_ONLINE_CACHE_PREFIX}_${countryCode.uppercase()}", json).apply()
    }

    companion object {
        private const val PREFS_NAME = "faza_music_prefs"
        private const val KEY_LAST_MODE = "last_mode"
        private const val KEY_DEFAULT_MODE = "default_mode"
        private const val KEY_COUNTRY_CODE = "country_code"
        private const val KEY_AUDIO_QUALITY = "audio_quality"
        private const val KEY_BG_PLAYBACK = "bg_playback"
        private const val KEY_EQ_ENABLED = "eq_enabled"
        private const val KEY_EQ_PRESET = "eq_preset"
        private const val KEY_EQ_BANDS = "eq_bands"
        private const val KEY_EQ_BASS_BOOST = "eq_bass_boost"
        private const val KEY_EQ_VIRTUALIZER = "eq_virtualizer"
        private const val KEY_EQ_BALANCE = "eq_balance"
        private const val KEY_EQ_PREAMP_DB = "eq_preamp_db"
        private const val KEY_FAVORITE_IDS = "favorite_ids"
        private const val KEY_SAF_FOLDER_URIS = "saf_folder_uris"
        private const val KEY_PLAY_COUNTS = "play_counts"
        private const val KEY_RECENTLY_PLAYED = "recently_played"
        private const val KEY_USER_PLAYLISTS = "user_playlists_v1"
        private const val KEY_ONLINE_SOURCE = "online_source_v1"
        private const val KEY_ONLINE_CACHE_PREFIX = "online_cache_v2_audius"
        private const val MAX_RECENTLY_PLAYED = 50
    }
}
