package com.example.music.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast
import com.example.music.model.MusicAlbum
import com.example.music.model.MusicArtist
import com.example.music.model.MusicSearchResults
import com.example.music.model.MusicTrack
import com.example.music.model.OnlineHomeContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class OnlineFetchResult<out T> {
    data class Success<T>(val data: T, val isFromCache: Boolean = false) : OnlineFetchResult<T>()
    data class Failure(val message: String, val isOffline: Boolean = false) : OnlineFetchResult<Nothing>()
}

class OnlineMusicRepository(
    private val context: Context,
    private val preferences: FazaMusicPreferences
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val memoryHomeCache = mutableMapOf<String, OnlineHomeContent>()

    @Volatile
    private var cachedHost: String? = null

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun resolveHost(): String {
        cachedHost?.let { return it }
        val discovered = runCatching {
            val request = Request.Builder()
                .url("https://api.audius.co")
                .header("Accept", "application/json")
                .header("User-Agent", "FAZA-Player/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                val arr = JSONObject(body).optJSONArray("data") ?: return@use null
                if (arr.length() > 0) arr.optString(0).trimEnd('/').takeIf { it.startsWith("https://") } else null
            }
        }.getOrNull()
        val host = discovered ?: DEFAULT_AUDIUS_HOST
        cachedHost = host
        return host
    }

    private fun fetchJson(pathAndQuery: String): String {
        val primaryHost = resolveHost()
        val firstAttempt = runCatching { executeGet("$primaryHost$pathAndQuery") }
        if (firstAttempt.isSuccess) return firstAttempt.getOrThrow()

        // Retry against the official managed host if a discovery node failed
        if (primaryHost != DEFAULT_AUDIUS_HOST) {
            cachedHost = DEFAULT_AUDIUS_HOST
            return executeGet("$DEFAULT_AUDIUS_HOST$pathAndQuery")
        }
        throw firstAttempt.exceptionOrNull() ?: IllegalStateException("Network error")
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "FAZA-Player/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}")
            }
            return response.body?.string() ?: throw IllegalStateException("Empty response")
        }
    }

    suspend fun fetchHomeContent(
        countryCode: String,
        forceRefresh: Boolean = false
    ): OnlineFetchResult<OnlineHomeContent> = withContext(Dispatchers.IO) {
        val cc = countryCode.uppercase()
        val now = System.currentTimeMillis()

        if (!forceRefresh) {
            memoryHomeCache[cc]?.let { cached ->
                if (now - cached.fetchedAtMs < CACHE_TTL_MS && cached.trendingSongs.isNotEmpty()) {
                    return@withContext OnlineFetchResult.Success(cached.copy(isFromCache = true), isFromCache = true)
                }
            }
        }

        if (!isNetworkAvailable()) {
            loadDiskHomeCache(cc)?.let { cached ->
                memoryHomeCache[cc] = cached
                return@withContext OnlineFetchResult.Success(cached.copy(isFromCache = true), isFromCache = true)
            }
            return@withContext OnlineFetchResult.Failure(
                message = "No internet connection. Connect to the internet or switch to Offline Music.",
                isOffline = true
            )
        }

        runCatching {
            val host = resolveHost()
            val regionalQuery = regionalQueryForCountry(cc)

            val regionalSongs = if (regionalQuery != null) {
                val enc = URLEncoder.encode(regionalQuery, "UTF-8")
                runCatching {
                    val raw = fetchJson("/v1/tracks/search?query=$enc&app_name=$APP_NAME")
                    parseAudiusTracks(raw, host)
                }.getOrDefault(emptyList())
            } else emptyList()

            val trendingGlobalRaw = runCatching {
                fetchJson("/v1/tracks/trending?time=week&app_name=$APP_NAME")
            }.getOrNull()
            val globalSongs = trendingGlobalRaw?.let { parseAudiusTracks(it, host) }.orEmpty()

            val trendingSongs = (regionalSongs.take(20) + globalSongs)
                .distinctBy { it.id }
                .take(35)

            if (trendingSongs.isEmpty()) {
                throw IllegalStateException("No playable full tracks returned right now.")
            }

            // Albums / Curated Collections (Audius playlists & albums)
            val regionalAlbums = if (regionalQuery != null) {
                val enc = URLEncoder.encode(regionalQuery, "UTF-8")
                runCatching {
                    val raw = fetchJson("/v1/playlists/search?query=$enc&app_name=$APP_NAME")
                    parseAudiusPlaylists(raw)
                }.getOrDefault(emptyList())
            } else emptyList()

            val globalAlbumsRaw = runCatching {
                fetchJson("/v1/playlists/trending?time=week&app_name=$APP_NAME")
            }.getOrNull()
            val globalAlbums = globalAlbumsRaw?.let { parseAudiusPlaylists(it) }.orEmpty()

            val popularAlbums = (regionalAlbums.take(10) + globalAlbums)
                .distinctBy { it.id }
                .take(20)

            val recommendedArtists = buildArtistsFromSongs(trendingSongs)

            val content = OnlineHomeContent(
                countryCode = cc,
                trendingSongs = trendingSongs,
                popularAlbums = popularAlbums,
                recommendedArtists = recommendedArtists,
                fetchedAtMs = now,
                isFromCache = false
            )

            memoryHomeCache[cc] = content
            saveDiskHomeCache(cc, content)
            OnlineFetchResult.Success(content, isFromCache = false)
        }.getOrElse { error ->
            loadDiskHomeCache(cc)?.let { cached ->
                return@withContext OnlineFetchResult.Success(cached.copy(isFromCache = true), isFromCache = true)
            }
            OnlineFetchResult.Failure(
                message = error.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not load online music right now. Please try again.",
                isOffline = !isNetworkAvailable()
            )
        }
    }

    suspend fun searchOnline(query: String, countryCode: String): MusicSearchResults =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext MusicSearchResults()

            if (!isNetworkAvailable()) {
                return@withContext MusicSearchResults(
                    query = trimmed,
                    error = "You appear to be offline. Connect to the internet to search online music."
                )
            }

            runCatching {
                val host = resolveHost()
                val encoded = URLEncoder.encode(trimmed, "UTF-8")

                val songsRaw = fetchJson("/v1/tracks/search?query=$encoded&app_name=$APP_NAME")
                val playlistsRaw = runCatching {
                    fetchJson("/v1/playlists/search?query=$encoded&app_name=$APP_NAME")
                }.getOrNull()
                val usersRaw = runCatching {
                    fetchJson("/v1/users/search?query=$encoded&app_name=$APP_NAME")
                }.getOrNull()

                val songs = parseAudiusTracks(songsRaw, host).distinctBy { it.id }
                val albums = playlistsRaw?.let { parseAudiusPlaylists(it).distinctBy { a -> a.id } }.orEmpty()
                val artists = usersRaw?.let { parseAudiusUsers(it).distinctBy { a -> a.id } }
                    ?.ifEmpty { buildArtistsFromSongs(songs) }
                    ?: buildArtistsFromSongs(songs)

                MusicSearchResults(
                    query = trimmed,
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    isLoading = false,
                    error = null
                )
            }.getOrElse { error ->
                MusicSearchResults(
                    query = trimmed,
                    isLoading = false,
                    error = error.localizedMessage ?: "Search failed. Please try again."
                )
            }
        }

    suspend fun fetchAlbumTracks(albumId: String, countryCode: String): OnlineFetchResult<List<MusicTrack>> =
        withContext(Dispatchers.IO) {
            val cleanId = albumId.removePrefix("audius_pl_")
            if (cleanId.isBlank()) {
                return@withContext OnlineFetchResult.Failure("Tracklist unavailable for this album.")
            }
            if (!isNetworkAvailable()) {
                return@withContext OnlineFetchResult.Failure(
                    "Connect to the internet to load album tracks.",
                    isOffline = true
                )
            }
            runCatching {
                val host = resolveHost()
                val raw = fetchJson("/v1/playlists/$cleanId/tracks?app_name=$APP_NAME")
                val tracks = parseAudiusTracks(raw, host)
                if (tracks.isEmpty()) {
                    OnlineFetchResult.Failure("No playable full tracks found in this collection.")
                } else {
                    OnlineFetchResult.Success(tracks)
                }
            }.getOrElse {
                OnlineFetchResult.Failure(it.localizedMessage ?: "Failed to load album tracks.")
            }
        }

    suspend fun fetchArtistDetail(
        artist: MusicArtist,
        countryCode: String
    ): OnlineFetchResult<MusicArtist> = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            return@withContext OnlineFetchResult.Failure(
                "Connect to the internet to load artist details.",
                isOffline = true
            )
        }
        runCatching {
            val host = resolveHost()
            val cleanId = artist.id.removePrefix("audius_usr_")
            val songs = runCatching {
                val raw = fetchJson("/v1/users/$cleanId/tracks?limit=30&app_name=$APP_NAME")
                parseAudiusTracks(raw, host).distinctBy { it.id }
            }.getOrDefault(artist.tracks)

            val albums = runCatching {
                val raw = fetchJson("/v1/users/$cleanId/playlists?limit=20&app_name=$APP_NAME")
                parseAudiusPlaylists(raw).distinctBy { it.id }
            }.getOrDefault(artist.albums)

            OnlineFetchResult.Success(
                artist.copy(
                    artworkUri = artist.artworkUri ?: songs.firstOrNull()?.artworkUri ?: albums.firstOrNull()?.artworkUri,
                    trackCount = songs.size,
                    albumCount = albums.size,
                    tracks = songs,
                    albums = albums,
                    genre = artist.genre ?: songs.firstOrNull()?.genre
                )
            )
        }.getOrElse {
            OnlineFetchResult.Failure(it.localizedMessage ?: "Failed to load artist details.")
        }
    }

    private fun parseAudiusTracks(raw: String, host: String): List<MusicTrack> {
        return runCatching {
            val data = JSONObject(raw).optJSONArray("data") ?: return emptyList()
            buildList {
                for (i in 0 until data.length()) {
                    val o = data.optJSONObject(i) ?: continue
                    if (o.optBoolean("is_stream_gated", false)) continue
                    val id = o.optString("id").trim()
                    if (id.isEmpty()) continue
                    val title = o.optString("title").trim().ifBlank { continue }
                    val durationSec = o.optLong("duration", 0L)
                    if (durationSec < 15L) continue

                    val userObj = o.optJSONObject("user")
                    val artistName = userObj?.optString("name")?.trim()?.takeIf { it.isNotBlank() }
                        ?: userObj?.optString("handle")?.trim()?.takeIf { it.isNotBlank() }
                        ?: "Unknown Artist"
                    val artistId = userObj?.optString("id")?.trim().orEmpty()
                    val artworkObj = o.optJSONObject("artwork")
                    val artworkUrl = artworkObj?.optString("480x480")?.takeIf { it.isNotBlank() }
                        ?: artworkObj?.optString("1000x1000")?.takeIf { it.isNotBlank() }
                        ?: artworkObj?.optString("150x150")?.takeIf { it.isNotBlank() }

                    val genre = o.optString("genre").takeIf { it.isNotBlank() }
                    val streamUrl = "$host/v1/tracks/$id/stream?app_name=$APP_NAME"
                    val release = o.optString("release_date").take(10).takeIf { it.isNotBlank() }

                    add(
                        MusicTrack(
                            id = "audius_trk_$id",
                            title = title,
                            artist = artistName,
                            album = genre ?: "Single",
                            uriString = streamUrl,
                            durationMs = durationSec * 1000L,
                            artworkUri = artworkUrl,
                            isOnline = true,
                            isPreview = false,
                            artistId = if (artistId.isNotBlank()) "audius_usr_$artistId" else "",
                            externalYtMusicUrl = buildYouTubeMusicSearchUrl("$title $artistName"),
                            releaseDate = release,
                            genre = genre
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseAudiusPlaylists(raw: String): List<MusicAlbum> {
        return runCatching {
            val data = JSONObject(raw).optJSONArray("data") ?: return emptyList()
            buildList {
                for (i in 0 until data.length()) {
                    val o = data.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    if (id.isEmpty()) continue
                    val title = o.optString("playlist_name").trim().ifBlank { continue }
                    val userObj = o.optJSONObject("user")
                    val artistName = userObj?.optString("name")?.trim()?.takeIf { it.isNotBlank() }
                        ?: "Curated Collection"
                    val artworkObj = o.optJSONObject("artwork")
                    val artworkUrl = artworkObj?.optString("480x480")?.takeIf { it.isNotBlank() }
                        ?: artworkObj?.optString("1000x1000")?.takeIf { it.isNotBlank() }
                        ?: artworkObj?.optString("150x150")?.takeIf { it.isNotBlank() }
                    val isAlbum = o.optBoolean("is_album", false)
                    val trackCount = o.optJSONArray("playlist_contents")?.length()
                        ?: o.optInt("track_count", 0)

                    add(
                        MusicAlbum(
                            id = "audius_pl_$id",
                            title = title,
                            artist = artistName,
                            artworkUri = artworkUrl,
                            trackCount = trackCount,
                            isOnline = true,
                            genre = if (isAlbum) "Album" else "Playlist",
                            releaseDate = o.optString("release_date").take(10).takeIf { it.isNotBlank() },
                            externalYtMusicUrl = buildYouTubeMusicSearchUrl("$title $artistName")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseAudiusUsers(raw: String): List<MusicArtist> {
        return runCatching {
            val data = JSONObject(raw).optJSONArray("data") ?: return emptyList()
            buildList {
                for (i in 0 until data.length()) {
                    val o = data.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    if (id.isEmpty()) continue
                    val name = o.optString("name").trim().ifBlank {
                        o.optString("handle").trim().ifBlank { continue }
                    }
                    val picObj = o.optJSONObject("profile_picture")
                    val picUrl = picObj?.optString("480x480")?.takeIf { it.isNotBlank() }
                        ?: picObj?.optString("1000x1000")?.takeIf { it.isNotBlank() }
                        ?: picObj?.optString("150x150")?.takeIf { it.isNotBlank() }
                    val loc = o.optString("location").takeIf { it.isNotBlank() }

                    add(
                        MusicArtist(
                            id = "audius_usr_$id",
                            name = name,
                            artworkUri = picUrl,
                            trackCount = o.optInt("track_count", 0),
                            albumCount = o.optInt("album_count", 0),
                            genre = loc ?: "Artist",
                            isOnline = true,
                            externalYtMusicUrl = buildYouTubeMusicSearchUrl("$name artist")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun buildArtistsFromSongs(songs: List<MusicTrack>): List<MusicArtist> {
        val map = linkedMapOf<String, MusicArtist>()
        songs.forEach { song ->
            val key = song.artistId.ifBlank { song.artist.lowercase() }
            if (key !in map) {
                map[key] = MusicArtist(
                    id = song.artistId.ifBlank { "audius_usr_${song.artist.hashCode()}" },
                    name = song.artist,
                    artworkUri = song.artworkUri,
                    genre = song.genre,
                    isOnline = true,
                    tracks = songs.filter { it.artist.equals(song.artist, ignoreCase = true) },
                    externalYtMusicUrl = buildYouTubeMusicSearchUrl(song.artist)
                )
            }
        }
        return map.values.take(20)
    }

    private fun regionalQueryForCountry(countryCode: String): String? = when (countryCode.uppercase()) {
        "IN" -> "bollywood hindi punjabi"
        "BD" -> "bangla bengali"
        "PK" -> "urdu pakistan sufi"
        "NP" -> "nepali"
        "LK" -> "sinhala sri lanka"
        "AE", "SA", "EG" -> "arabic"
        "JP" -> "jpop anime japan"
        "KR" -> "kpop korea"
        "PH" -> "opm philippines"
        "ID" -> "indonesia"
        "BR" -> "brazil funk"
        "MX", "AR", "CO", "CL", "ES" -> "latin reggaeton"
        "FR" -> "french"
        "DE" -> "german"
        "IT" -> "italian"
        "TR" -> "turkish"
        "NG", "KE", "ZA" -> "afrobeats"
        "GB" -> "uk grime"
        else -> null
    }

    private fun saveDiskHomeCache(countryCode: String, content: OnlineHomeContent) {
        runCatching {
            val obj = JSONObject().apply {
                put("countryCode", content.countryCode)
                put("fetchedAtMs", content.fetchedAtMs)
                put("songs", JSONArray().apply {
                    content.trendingSongs.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("title", t.title)
                            put("artist", t.artist)
                            put("album", t.album)
                            put("uriString", t.uriString)
                            put("durationMs", t.durationMs)
                            put("artworkUri", t.artworkUri ?: "")
                            put("isPreview", false)
                            put("artistId", t.artistId)
                            put("externalYtMusicUrl", t.externalYtMusicUrl ?: "")
                            put("releaseDate", t.releaseDate ?: "")
                            put("genre", t.genre ?: "")
                        })
                    }
                })
                put("albums", JSONArray().apply {
                    content.popularAlbums.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("title", a.title)
                            put("artist", a.artist)
                            put("artworkUri", a.artworkUri ?: "")
                            put("trackCount", a.trackCount)
                            put("releaseDate", a.releaseDate ?: "")
                            put("genre", a.genre ?: "")
                            put("externalYtMusicUrl", a.externalYtMusicUrl ?: "")
                        })
                    }
                })
            }
            preferences.saveOnlineCache(countryCode, obj.toString())
        }
    }

    private fun loadDiskHomeCache(countryCode: String): OnlineHomeContent? {
        val raw = preferences.loadOnlineCache(countryCode) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val songsArr = obj.optJSONArray("songs") ?: JSONArray()
            val songs = buildList {
                for (i in 0 until songsArr.length()) {
                    val o = songsArr.optJSONObject(i) ?: continue
                    add(
                        MusicTrack(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            artist = o.optString("artist"),
                            album = o.optString("album"),
                            uriString = o.optString("uriString"),
                            durationMs = o.optLong("durationMs", 0L),
                            artworkUri = o.optString("artworkUri").takeIf { it.isNotBlank() },
                            isOnline = true,
                            isPreview = false,
                            artistId = o.optString("artistId"),
                            externalYtMusicUrl = o.optString("externalYtMusicUrl").takeIf { it.isNotBlank() },
                            releaseDate = o.optString("releaseDate").takeIf { it.isNotBlank() },
                            genre = o.optString("genre").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
            val albArr = obj.optJSONArray("albums") ?: JSONArray()
            val albums = buildList {
                for (i in 0 until albArr.length()) {
                    val o = albArr.optJSONObject(i) ?: continue
                    add(
                        MusicAlbum(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            artist = o.optString("artist"),
                            artworkUri = o.optString("artworkUri").takeIf { it.isNotBlank() },
                            trackCount = o.optInt("trackCount", 0),
                            isOnline = true,
                            releaseDate = o.optString("releaseDate").takeIf { it.isNotBlank() },
                            genre = o.optString("genre").takeIf { it.isNotBlank() },
                            externalYtMusicUrl = o.optString("externalYtMusicUrl").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
            if (songs.isEmpty() && albums.isEmpty()) return null
            OnlineHomeContent(
                countryCode = obj.optString("countryCode", countryCode),
                trendingSongs = songs,
                popularAlbums = albums,
                recommendedArtists = buildArtistsFromSongs(songs),
                fetchedAtMs = obj.optLong("fetchedAtMs", 0L),
                isFromCache = true
            )
        }.getOrNull()
    }

    companion object {
        private const val DEFAULT_AUDIUS_HOST = "https://api.audius.co"
        private const val APP_NAME = "FAZA_Player"
        private const val CACHE_TTL_MS = 30 * 60 * 1000L
        private const val YT_MUSIC_PACKAGE = "com.google.android.apps.youtube.music"

        fun buildYouTubeMusicSearchUrl(query: String): String {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            return "https://music.youtube.com/search?q=$encoded"
        }

        fun openInYouTubeMusic(context: Context, query: String, directUrl: String? = null) {
            val targetUrl = directUrl?.takeIf { it.startsWith("https://music.youtube.com") }
                ?: buildYouTubeMusicSearchUrl(query)
            val uri = Uri.parse(targetUrl)

            val appIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(YT_MUSIC_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val startedApp = runCatching {
                context.startActivity(appIntent)
                true
            }.getOrDefault(false)

            if (!startedApp) {
                val browserIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(browserIntent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(
                        context,
                        "No browser or YouTube Music app available",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}
