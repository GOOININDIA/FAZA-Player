package com.example.music.provider

import android.content.Context
import com.example.music.data.OnlineFetchResult
import com.example.music.data.OnlineNetworkHelper
import com.example.music.model.MusicAlbum
import com.example.music.model.MusicArtist
import com.example.music.model.MusicSearchResults
import com.example.music.model.MusicTrack
import com.example.music.model.OnlineHomeContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Open-source online music provider powered by the public Audius REST API v1.
 *
 * Requires no API key or user sign-in. Streams full-length independent tracks
 * directly over HTTPS and uses an in-memory TTL cache for home discovery.
 */
class AudiusMusicProvider(
    private val context: Context,
    private val httpClient: OkHttpClient = defaultHttpClient(),
    private val baseUrls: List<String> = DEFAULT_BASE_URLS
) : OnlineMusicProvider {

    override val id: String = PROVIDER_ID
    override val displayName: String = PROVIDER_DISPLAY_NAME
    override val supportsRegionalDiscovery: Boolean = false
    override val availability: ProviderAvailability = ProviderAvailability.Ready

    @Volatile
    private var cachedHome: OnlineHomeContent? = null

    @Volatile
    private var cachedHomeAtMs: Long = 0L

    override suspend fun fetchHomeContent(
        countryCode: String,
        forceRefresh: Boolean
    ): OnlineFetchResult<OnlineHomeContent> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = cachedHome
        if (!forceRefresh && cached != null && (now - cachedHomeAtMs) < HOME_CACHE_TTL_MS) {
            return@withContext OnlineFetchResult.Success(
                data = cached.copy(countryCode = countryCode, isFromCache = true),
                isFromCache = true
            )
        }

        if (!OnlineNetworkHelper.isNetworkAvailable(context)) {
            return@withContext if (cached != null) {
                OnlineFetchResult.Success(
                    data = cached.copy(countryCode = countryCode, isFromCache = true),
                    isFromCache = true
                )
            } else {
                OnlineFetchResult.Failure(
                    message = "You're offline. Connect to the internet to browse open-source music on Audius, or switch to Offline mode.",
                    isOffline = true
                )
            }
        }

        runCatching {
            coroutineScope {
                val tracksDeferred = async {
                    executeGetJson(
                        pathSegments = listOf("tracks", "trending"),
                        queryParams = mapOf("time" to "week", "limit" to "25")
                    )
                }
                val playlistsDeferred = async {
                    runCatching {
                        executeGetJson(
                            pathSegments = listOf("playlists", "trending"),
                            queryParams = mapOf("time" to "week", "limit" to "15")
                        )
                    }.getOrNull()
                }

                val trendingJson = tracksDeferred.await()
                val playlistsJson = playlistsDeferred.await()

                val tracks = parseTracksResponse(trendingJson)
                val albums = playlistsJson?.let { parsePlaylistsResponse(it) }.orEmpty()
                val artists = deriveArtistsFromTracksResponse(trendingJson)

                OnlineHomeContent(
                    countryCode = countryCode,
                    trendingSongs = tracks,
                    popularAlbums = albums,
                    recommendedArtists = artists,
                    fetchedAtMs = System.currentTimeMillis(),
                    isFromCache = false
                )
            }
        }.fold(
            onSuccess = { content ->
                if (content.trendingSongs.isEmpty() && content.popularAlbums.isEmpty()) {
                    return@fold cached?.let {
                        OnlineFetchResult.Success(
                            data = it.copy(countryCode = countryCode, isFromCache = true),
                            isFromCache = true
                        )
                    } ?: OnlineFetchResult.Failure(
                        message = "Audius didn't return any tracks right now. Please try again in a moment.",
                        isOffline = false
                    )
                }
                cachedHome = content
                cachedHomeAtMs = content.fetchedAtMs
                OnlineFetchResult.Success(data = content, isFromCache = false)
            },
            onFailure = { error ->
                cached?.let {
                    OnlineFetchResult.Success(
                        data = it.copy(countryCode = countryCode, isFromCache = true),
                        isFromCache = true
                    )
                } ?: OnlineFetchResult.Failure(
                    message = error.toUserMessage(),
                    isOffline = error is IOException
                )
            }
        )
    }

    override suspend fun search(
        query: String,
        countryCode: String,
        page: Int,
        pageSize: Int
    ): ProviderSearchPage = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return@withContext ProviderSearchPage(
                results = MusicSearchResults(query = ""),
                page = page,
                hasMore = false
            )
        }

        if (!OnlineNetworkHelper.isNetworkAvailable(context)) {
            return@withContext ProviderSearchPage(
                results = MusicSearchResults(
                    query = trimmed,
                    isLoading = false,
                    error = "You're offline. Connect to the internet to search Audius."
                ),
                page = page,
                hasMore = false
            )
        }

        val safePage = page.coerceAtLeast(1)
        val safePageSize = pageSize.coerceIn(1, 50)
        val offset = ((safePage - 1) * safePageSize).toString()

        runCatching {
            coroutineScope {
                val tracksDeferred = async {
                    executeGetJson(
                        pathSegments = listOf("tracks", "search"),
                        queryParams = mapOf(
                            "query" to trimmed,
                            "limit" to safePageSize.toString(),
                            "offset" to offset
                        )
                    )
                }
                val playlistsDeferred = async {
                    runCatching {
                        executeGetJson(
                            pathSegments = listOf("playlists", "search"),
                            queryParams = mapOf(
                                "query" to trimmed,
                                "limit" to "15",
                                "offset" to offset
                            )
                        )
                    }.getOrNull()
                }
                val usersDeferred = async {
                    runCatching {
                        executeGetJson(
                            pathSegments = listOf("users", "search"),
                            queryParams = mapOf(
                                "query" to trimmed,
                                "limit" to "15",
                                "offset" to offset
                            )
                        )
                    }.getOrNull()
                }

                val songs = parseTracksResponse(tracksDeferred.await())
                val albums = playlistsDeferred.await()?.let { parsePlaylistsResponse(it) }.orEmpty()
                val artists = usersDeferred.await()?.let { parseUsersResponse(it) }.orEmpty()

                ProviderSearchPage(
                    results = MusicSearchResults(
                        query = trimmed,
                        songs = songs,
                        albums = albums,
                        artists = artists,
                        isLoading = false,
                        error = null
                    ),
                    page = safePage,
                    hasMore = songs.size >= safePageSize
                )
            }
        }.getOrElse { error ->
            ProviderSearchPage(
                results = MusicSearchResults(
                    query = trimmed,
                    isLoading = false,
                    error = error.toUserMessage()
                ),
                page = safePage,
                hasMore = false
            )
        }
    }

    override suspend fun fetchAlbumTracks(
        albumId: String,
        countryCode: String
    ): OnlineFetchResult<List<MusicTrack>> = withContext(Dispatchers.IO) {
        val cleanId = albumId.trim()
        if (cleanId.isEmpty()) {
            return@withContext OnlineFetchResult.Failure("Invalid playlist ID.", isOffline = false)
        }
        if (!OnlineNetworkHelper.isNetworkAvailable(context)) {
            return@withContext OnlineFetchResult.Failure(
                message = "You're offline. Connect to load playlist tracks.",
                isOffline = true
            )
        }

        runCatching {
            val body = executeGetJson(
                pathSegments = listOf("playlists", cleanId, "tracks"),
                queryParams = emptyMap()
            )
            parseTracksResponse(body)
        }.fold(
            onSuccess = { tracks -> OnlineFetchResult.Success(data = tracks) },
            onFailure = { error ->
                OnlineFetchResult.Failure(
                    message = error.toUserMessage(),
                    isOffline = error is IOException
                )
            }
        )
    }

    override suspend fun fetchArtistDetails(
        artist: MusicArtist,
        countryCode: String
    ): OnlineFetchResult<MusicArtist> = withContext(Dispatchers.IO) {
        val cleanId = artist.id.trim()
        if (cleanId.isEmpty()) {
            return@withContext OnlineFetchResult.Failure("Invalid artist ID.", isOffline = false)
        }
        if (!OnlineNetworkHelper.isNetworkAvailable(context)) {
            return@withContext OnlineFetchResult.Failure(
                message = "You're offline. Connect to load artist details.",
                isOffline = true
            )
        }

        runCatching {
            coroutineScope {
                val tracksDeferred = async {
                    executeGetJson(
                        pathSegments = listOf("users", cleanId, "tracks"),
                        queryParams = mapOf("limit" to "30")
                    )
                }
                val playlistsDeferred = async {
                    runCatching {
                        executeGetJson(
                            pathSegments = listOf("users", cleanId, "playlists"),
                            queryParams = mapOf("limit" to "20")
                        )
                    }.getOrNull()
                }

                val tracks = parseTracksResponse(tracksDeferred.await())
                val albums = playlistsDeferred.await()?.let { parsePlaylistsResponse(it) }.orEmpty()

                artist.copy(
                    tracks = tracks,
                    albums = albums,
                    trackCount = maxOf(artist.trackCount, tracks.size),
                    albumCount = maxOf(artist.albumCount, albums.size),
                    isOnline = true
                )
            }
        }.fold(
            onSuccess = { updated -> OnlineFetchResult.Success(data = updated) },
            onFailure = { error ->
                OnlineFetchResult.Failure(
                    message = error.toUserMessage(),
                    isOffline = error is IOException
                )
            }
        )
    }

    override suspend fun resolveStreamTrack(track: MusicTrack): MusicTrack? = withContext(Dispatchers.IO) {
        val cleanId = track.id.trim()
        if (cleanId.isEmpty()) return@withContext null
        val fallbackUrl = buildStreamUrl(baseUrls.firstOrNull() ?: PRIMARY_BASE_URL, cleanId)

        val resolvedUrl = resolveRedirectUrl(fallbackUrl) ?: fallbackUrl
        track.copy(uriString = resolvedUrl)
    }

    private fun resolveRedirectUrl(streamUrl: String): String? {
        val noRedirectClient = httpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
        return runCatching {
            val request = Request.Builder()
                .url(streamUrl)
                .header("User-Agent", USER_AGENT)
                .head()
                .build()
            noRedirectClient.newCall(request).execute().use { response ->
                val location = response.header("Location")?.trim()
                when {
                    response.isRedirect && !location.isNullOrBlank() -> sanitizeHttpsUrl(location)
                    response.isSuccessful -> sanitizeHttpsUrl(streamUrl)
                    else -> null
                }
            }
        }.getOrNull()
    }

    private fun executeGetJson(
        pathSegments: List<String>,
        queryParams: Map<String, String>
    ): String {
        var lastError: Throwable? = null
        for (base in baseUrls) {
            val urlBuilder = base.toHttpUrl().newBuilder()
            for (segment in pathSegments) {
                urlBuilder.addPathSegment(segment)
            }
            for ((key, value) in queryParams) {
                urlBuilder.addQueryParameter(key, value)
            }
            urlBuilder.addQueryParameter("app_name", APP_NAME)

            val request = Request.Builder()
                .url(urlBuilder.build())
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .get()
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Audius returned HTTP ${response.code}")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) {
                        throw IOException("Empty response from Audius")
                    }
                    return body
                }
            } catch (e: Throwable) {
                lastError = e
            }
        }
        throw lastError ?: IOException("Unable to reach Audius.")
    }

    private fun Throwable.toUserMessage(): String = when {
        this is IOException -> "Could not reach Audius right now. Check your connection and try again."
        else -> localizedMessage?.takeIf { it.isNotBlank() } ?: "Unable to load music from Audius."
    }

    companion object {
        const val PROVIDER_ID = "audius"
        const val PROVIDER_DISPLAY_NAME = "Audius (Open Source)"
        const val PRIMARY_BASE_URL = "https://api.audius.co/v1"
        const val FALLBACK_BASE_URL = "https://discoveryprovider.audius.co/v1"
        const val APP_NAME = "FAZA_Music"
        private const val USER_AGENT = "FAZA-Music/1.9 (Android; Audius Open Music Client)"
        private const val HOME_CACHE_TTL_MS = 5 * 60 * 1000L

        val DEFAULT_BASE_URLS = listOf(PRIMARY_BASE_URL, FALLBACK_BASE_URL)

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12L, TimeUnit.SECONDS)
            .readTimeout(15L, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        internal fun buildStreamUrl(baseUrl: String, trackId: String): String =
            baseUrl.toHttpUrl().newBuilder()
                .addPathSegment("tracks")
                .addPathSegment(trackId)
                .addPathSegment("stream")
                .addQueryParameter("app_name", APP_NAME)
                .build()
                .toString()

        internal fun parseTracksResponse(
            rawJson: String,
            baseUrl: String = PRIMARY_BASE_URL
        ): List<MusicTrack> {
            val data = extractDataArray(rawJson) ?: return emptyList()
            val result = ArrayList<MusicTrack>(data.length())
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                parseTrackObject(obj, baseUrl)?.let(result::add)
            }
            return result
        }

        internal fun parseTrackObject(
            obj: JSONObject,
            baseUrl: String = PRIMARY_BASE_URL
        ): MusicTrack? {
            if (obj.has("is_streamable") && !obj.optBoolean("is_streamable", true)) {
                return null
            }
            val id = obj.optNonBlankString("id") ?: return null
            val title = obj.optNonBlankString("title") ?: return null
            val userObj = obj.optJSONObject("user")
            val artistName = userObj?.optNonBlankString("name")
                ?: userObj?.optNonBlankString("handle")
                ?: "Unknown Artist"
            val artistId = userObj?.optNonBlankString("id").orEmpty()
            val durationSec = obj.optLong("duration", 0L).coerceAtLeast(0L)
            val artwork = extractImageUrl(obj.optJSONObject("artwork"))
                ?: extractImageUrl(userObj?.optJSONObject("profile_picture"))

            return MusicTrack(
                id = id,
                title = title,
                artist = artistName,
                album = obj.optNonBlankString("mood") ?: obj.optNonBlankString("genre") ?: "Audius Single",
                uriString = buildStreamUrl(baseUrl, id),
                durationMs = durationSec * 1000L,
                artworkUri = artwork,
                isOnline = true,
                albumId = "",
                artistId = artistId,
                isPreview = false,
                releaseDate = obj.optNonBlankString("release_date"),
                genre = obj.optNonBlankString("genre"),
                playCount = obj.optInt("play_count", 0).coerceAtLeast(0),
                audioQualityLabel = "Open Stream",
                sourceProviderId = PROVIDER_ID,
                isDownloadable = false
            )
        }

        internal fun parsePlaylistsResponse(rawJson: String): List<MusicAlbum> {
            val data = extractDataArray(rawJson) ?: return emptyList()
            val result = ArrayList<MusicAlbum>(data.length())
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                parsePlaylistObject(obj)?.let(result::add)
            }
            return result
        }

        internal fun parsePlaylistObject(obj: JSONObject): MusicAlbum? {
            val id = obj.optNonBlankString("id") ?: return null
            val title = obj.optNonBlankString("playlist_name")
                ?: obj.optNonBlankString("name")
                ?: return null
            val userObj = obj.optJSONObject("user")
            val artistName = userObj?.optNonBlankString("name")
                ?: userObj?.optNonBlankString("handle")
                ?: "Audius Curator"
            val artwork = extractImageUrl(obj.optJSONObject("artwork"))
                ?: extractImageUrl(userObj?.optJSONObject("profile_picture"))
            val tracksArray = obj.optJSONArray("tracks")
            val embeddedTracks = if (tracksArray != null) {
                buildList {
                    for (i in 0 until tracksArray.length()) {
                        val tObj = tracksArray.optJSONObject(i) ?: continue
                        parseTrackObject(tObj)?.let(this::add)
                    }
                }
            } else {
                emptyList()
            }
            val count = maxOf(obj.optInt("track_count", 0), embeddedTracks.size)

            return MusicAlbum(
                id = id,
                title = title,
                artist = artistName,
                artworkUri = artwork,
                trackCount = count,
                isOnline = true,
                tracks = embeddedTracks,
                releaseDate = obj.optNonBlankString("release_date"),
                genre = obj.optNonBlankString("mood")
            )
        }

        internal fun parseUsersResponse(rawJson: String): List<MusicArtist> {
            val data = extractDataArray(rawJson) ?: return emptyList()
            val result = ArrayList<MusicArtist>(data.length())
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                parseUserObject(obj)?.let(result::add)
            }
            return result
        }

        internal fun parseUserObject(obj: JSONObject, fallbackGenre: String? = null): MusicArtist? {
            val id = obj.optNonBlankString("id") ?: return null
            val name = obj.optNonBlankString("name")
                ?: obj.optNonBlankString("handle")
                ?: return null
            val artwork = extractImageUrl(obj.optJSONObject("profile_picture"))
                ?: extractImageUrl(obj.optJSONObject("cover_photo"))

            return MusicArtist(
                id = id,
                name = name,
                artworkUri = artwork,
                trackCount = obj.optInt("track_count", 0).coerceAtLeast(0),
                albumCount = obj.optInt("album_count", 0).coerceAtLeast(0) +
                    obj.optInt("playlist_count", 0).coerceAtLeast(0),
                genre = fallbackGenre,
                isOnline = true
            )
        }

        internal fun deriveArtistsFromTracksResponse(rawJson: String): List<MusicArtist> {
            val data = extractDataArray(rawJson) ?: return emptyList()
            val seenIds = HashSet<String>()
            val result = ArrayList<MusicArtist>()
            for (i in 0 until data.length()) {
                val trackObj = data.optJSONObject(i) ?: continue
                val userObj = trackObj.optJSONObject("user") ?: continue
                val userId = userObj.optNonBlankString("id") ?: continue
                if (!seenIds.add(userId)) continue
                val genre = trackObj.optNonBlankString("genre")
                parseUserObject(userObj, fallbackGenre = genre)?.let(result::add)
                if (result.size >= 15) break
            }
            return result
        }

        internal fun extractImageUrl(imageObj: JSONObject?): String? {
            if (imageObj == null) return null
            val candidate = imageObj.optNonBlankString("480x480")
                ?: imageObj.optNonBlankString("1000x1000")
                ?: imageObj.optNonBlankString("150x150")
                ?: imageObj.optNonBlankString("640x")
                ?: return null
            return sanitizeHttpsUrl(candidate)
        }

        internal fun sanitizeHttpsUrl(rawUrl: String): String? {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return null
            return when {
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
                else -> null
            }
        }

        private fun extractDataArray(rawJson: String): JSONArray? {
            if (rawJson.isBlank()) return null
            return runCatching {
                JSONObject(rawJson).optJSONArray("data")
            }.getOrNull()
        }

        private fun JSONObject.optNonBlankString(key: String): String? {
            if (!has(key) || isNull(key)) return null
            val value = optString(key, "").trim()
            return value.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        }
    }
}
