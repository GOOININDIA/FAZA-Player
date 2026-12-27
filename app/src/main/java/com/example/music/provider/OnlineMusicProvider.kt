package com.example.music.provider

import com.example.music.data.OnlineFetchResult
import com.example.music.model.MusicArtist
import com.example.music.model.MusicSearchResults
import com.example.music.model.MusicTrack
import com.example.music.model.OnlineHomeContent

/**
 * Describes whether an [OnlineMusicProvider] is legally and technically ready for requests.
 */
sealed interface ProviderAvailability {
    data object Ready : ProviderAvailability
    data class Unavailable(
        val reason: String,
        val documentationUrl: String? = null
    ) : ProviderAvailability
}

/**
 * Paginated search response returned by an [OnlineMusicProvider].
 */
data class ProviderSearchPage(
    val results: MusicSearchResults,
    val page: Int,
    val hasMore: Boolean
)

/**
 * Provider contract separating online music backends from FAZA Music repositories,
 * Media3 playback, and Jetpack Compose UI.
 *
 * New authorized streaming providers can implement this interface and register with
 * [OnlineMusicDataManager] without modifying player or UI code.
 */
interface OnlineMusicProvider {
    val id: String
    val displayName: String
    val supportsRegionalDiscovery: Boolean
    val availability: ProviderAvailability

    suspend fun fetchHomeContent(
        countryCode: String,
        forceRefresh: Boolean = false
    ): OnlineFetchResult<OnlineHomeContent>

    suspend fun search(
        query: String,
        countryCode: String,
        page: Int = 1,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): ProviderSearchPage

    suspend fun fetchAlbumTracks(
        albumId: String,
        countryCode: String
    ): OnlineFetchResult<List<MusicTrack>>

    suspend fun fetchArtistDetails(
        artist: MusicArtist,
        countryCode: String
    ): OnlineFetchResult<MusicArtist>

    suspend fun resolveStreamTrack(track: MusicTrack): MusicTrack? = null

    companion object {
        const val DEFAULT_PAGE_SIZE = 25
    }
}
