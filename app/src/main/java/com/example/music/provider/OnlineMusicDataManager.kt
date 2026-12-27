package com.example.music.provider

import com.example.music.data.OnlineFetchResult
import com.example.music.model.MusicArtist
import com.example.music.model.MusicSearchResults
import com.example.music.model.MusicTrack
import com.example.music.model.OnlineHomeContent
import java.util.Locale

/**
 * Centralized data manager coordinating registered [OnlineMusicProvider] implementations
 * (such as [AudiusMusicProvider]). When no providers are registered, calls return a clear
 * unavailable status prompting the user to use Offline mode for local playback.
 */
class OnlineMusicDataManager(
    private val providers: List<OnlineMusicProvider> = emptyList()
) {
    @Volatile
    var activeProvider: OnlineMusicProvider? = providers.firstOrNull()
        private set

    fun registeredProviders(): List<OnlineMusicProvider> = providers

    fun providerById(sourceId: String): OnlineMusicProvider? =
        providers.firstOrNull { it.id == sourceId } ?: activeProvider

    fun availabilityFor(sourceId: String): ProviderAvailability =
        providerById(sourceId)?.availability
            ?: ProviderAvailability.Unavailable(reason = NO_PROVIDER_MESSAGE)

    suspend fun fetchHomeContent(
        countryCode: String,
        forceRefresh: Boolean = false
    ): OnlineFetchResult<OnlineHomeContent> {
        val provider = activeProvider
            ?: return OnlineFetchResult.Failure(
                message = NO_PROVIDER_MESSAGE,
                isOffline = false
            )
        return when (val result = provider.fetchHomeContent(countryCode, forceRefresh)) {
            is OnlineFetchResult.Success -> OnlineFetchResult.Success(
                data = result.data.copy(
                    trendingSongs = deduplicateTracks(result.data.trendingSongs)
                ),
                isFromCache = result.isFromCache
            )
            is OnlineFetchResult.Failure -> result
        }
    }

    suspend fun search(
        query: String,
        countryCode: String,
        page: Int = 1,
        pageSize: Int = OnlineMusicProvider.DEFAULT_PAGE_SIZE
    ): MusicSearchResults {
        val provider = activeProvider
            ?: return MusicSearchResults(
                query = query.trim(),
                isLoading = false,
                error = NO_PROVIDER_MESSAGE
            )
        return searchBySource(provider.id, query, countryCode, page, pageSize)
    }

    suspend fun searchBySource(
        sourceId: String,
        query: String,
        countryCode: String,
        page: Int = 1,
        pageSize: Int = OnlineMusicProvider.DEFAULT_PAGE_SIZE
    ): MusicSearchResults {
        val provider = providerById(sourceId)
            ?: return MusicSearchResults(
                query = query.trim(),
                isLoading = false,
                error = NO_PROVIDER_MESSAGE
            )
        val pageResult = provider.search(query, countryCode, page, pageSize)
        return pageResult.results.copy(
            songs = deduplicateTracks(pageResult.results.songs)
        )
    }

    suspend fun fetchAlbumTracks(
        albumId: String,
        countryCode: String
    ): OnlineFetchResult<List<MusicTrack>> {
        val provider = activeProvider
            ?: return OnlineFetchResult.Failure(
                message = NO_PROVIDER_MESSAGE,
                isOffline = false
            )
        return when (val result = provider.fetchAlbumTracks(albumId, countryCode)) {
            is OnlineFetchResult.Success -> OnlineFetchResult.Success(
                data = deduplicateTracks(result.data),
                isFromCache = result.isFromCache
            )
            is OnlineFetchResult.Failure -> result
        }
    }

    suspend fun fetchArtistDetails(
        artist: MusicArtist,
        countryCode: String
    ): OnlineFetchResult<MusicArtist> {
        val provider = activeProvider
            ?: return OnlineFetchResult.Failure(
                message = NO_PROVIDER_MESSAGE,
                isOffline = false
            )
        return when (val result = provider.fetchArtistDetails(artist, countryCode)) {
            is OnlineFetchResult.Success -> OnlineFetchResult.Success(
                data = result.data.copy(
                    tracks = deduplicateTracks(result.data.tracks)
                ),
                isFromCache = result.isFromCache
            )
            is OnlineFetchResult.Failure -> result
        }
    }

    suspend fun resolveFreshTrack(track: MusicTrack): MusicTrack? {
        val provider = if (track.sourceProviderId.isNotBlank()) {
            providerById(track.sourceProviderId)
        } else {
            activeProvider
        }
        return provider?.resolveStreamTrack(track)
    }

    companion object {
        const val NO_PROVIDER_MESSAGE =
            "No online music provider is currently configured. Switch to Offline mode to play music stored on your device."

        /**
         * Removes duplicate tracks by ID first, then by normalized (title, artist) pair
         * while preserving original ordering.
         */
        fun deduplicateTracks(tracks: List<MusicTrack>): List<MusicTrack> {
            val seenIds = HashSet<String>(tracks.size)
            val seenKeys = HashSet<String>(tracks.size)
            val result = ArrayList<MusicTrack>(tracks.size)
            for (track in tracks) {
                val idOk = track.id.isBlank() || seenIds.add(track.id)
                val normalizedKey = "${track.title.trim().lowercase(Locale.ROOT)}|${track.artist.trim().lowercase(Locale.ROOT)}"
                val keyOk = track.title.isBlank() || seenKeys.add(normalizedKey)
                if (idOk && keyOk) {
                    result.add(track)
                }
            }
            return result
        }
    }
}
