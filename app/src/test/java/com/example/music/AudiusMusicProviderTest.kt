package com.example.music

import com.example.music.data.OnlineFetchResult
import com.example.music.model.MusicArtist
import com.example.music.model.MusicSearchResults
import com.example.music.model.MusicTrack
import com.example.music.model.OnlineHomeContent
import com.example.music.provider.AudiusMusicProvider
import com.example.music.provider.OnlineMusicDataManager
import com.example.music.provider.OnlineMusicProvider
import com.example.music.provider.ProviderAvailability
import com.example.music.provider.ProviderSearchPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AudiusMusicProviderTest {

    @Test
    fun parseTracksResponse_mapsValidTrackAndSkipsNonStreamable() {
        val json = """
            {
              "data": [
                {
                  "id": "abc123",
                  "title": "Midnight Pulse",
                  "duration": 215,
                  "genre": "Electronic",
                  "mood": "Chill",
                  "release_date": "2025-02-10",
                  "is_streamable": true,
                  "play_count": 4200,
                  "artwork": {
                    "150x150": "http://cdn.audius.test/art-150.jpg",
                    "480x480": "http://cdn.audius.test/art-480.jpg",
                    "1000x1000": "https://cdn.audius.test/art-1000.jpg"
                  },
                  "user": {
                    "id": "u1",
                    "name": "Nova Waves",
                    "handle": "novawaves"
                  }
                },
                {
                  "id": "locked1",
                  "title": "Gated Track",
                  "duration": 180,
                  "is_streamable": false,
                  "user": { "id": "u2", "name": "Locked Artist" }
                },
                {
                  "id": "",
                  "title": "Missing Id"
                },
                {
                  "id": "noTitle",
                  "title": "   "
                }
              ]
            }
        """.trimIndent()

        val tracks = AudiusMusicProvider.parseTracksResponse(json)
        assertEquals(1, tracks.size)

        val track = tracks.first()
        assertEquals("abc123", track.id)
        assertEquals("Midnight Pulse", track.title)
        assertEquals("Nova Waves", track.artist)
        assertEquals("u1", track.artistId)
        assertEquals("Chill", track.album)
        assertEquals(215_000L, track.durationMs)
        assertEquals("https://cdn.audius.test/art-480.jpg", track.artworkUri)
        assertEquals(
            "https://api.audius.co/v1/tracks/abc123/stream?app_name=FAZA_Music",
            track.uriString
        )
        assertEquals("Electronic", track.genre)
        assertEquals(4200, track.playCount)
        assertEquals(AudiusMusicProvider.PROVIDER_ID, track.sourceProviderId)
        assertTrue(track.isOnline)
        assertFalse(track.isPreview)
        assertFalse(track.isDownloadable)
    }

    @Test
    fun parsePlaylistsResponse_handlesPlaylistNameFallbackAndCounts() {
        val json = """
            {
              "data": [
                {
                  "id": "pl1",
                  "playlist_name": "Late Night Lo-Fi",
                  "track_count": 12,
                  "mood": "Relaxed",
                  "artwork": {
                    "1000x1000": "https://cdn.audius.test/pl-1000.jpg"
                  },
                  "user": {
                    "id": "c1",
                    "name": "FAZA Curator"
                  }
                },
                {
                  "id": "pl2",
                  "name": "Indie Discovery",
                  "user": {
                    "id": "c2",
                    "handle": "indiehandle"
                  },
                  "tracks": [
                    {
                      "id": "t9",
                      "title": "Open Road",
                      "duration": 180,
                      "is_streamable": true,
                      "user": { "id": "u9", "name": "Wanderer" }
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val albums = AudiusMusicProvider.parsePlaylistsResponse(json)
        assertEquals(2, albums.size)

        assertEquals("pl1", albums[0].id)
        assertEquals("Late Night Lo-Fi", albums[0].title)
        assertEquals("FAZA Curator", albums[0].artist)
        assertEquals(12, albums[0].trackCount)
        assertEquals("https://cdn.audius.test/pl-1000.jpg", albums[0].artworkUri)

        assertEquals("pl2", albums[1].id)
        assertEquals("Indie Discovery", albums[1].title)
        assertEquals("indiehandle", albums[1].artist)
        assertEquals(1, albums[1].trackCount)
        assertEquals(1, albums[1].tracks.size)
    }

    @Test
    fun deriveArtistsFromTracksResponse_deduplicatesByUserId() {
        val json = """
            {
              "data": [
                {
                  "id": "t1",
                  "title": "Track One",
                  "genre": "House",
                  "user": {
                    "id": "artistA",
                    "name": "Artist A",
                    "track_count": 5,
                    "album_count": 1,
                    "playlist_count": 2,
                    "profile_picture": {
                      "480x480": "https://cdn.audius.test/a.jpg"
                    }
                  }
                },
                {
                  "id": "t2",
                  "title": "Track Two",
                  "genre": "House",
                  "user": {
                    "id": "artistA",
                    "name": "Artist A"
                  }
                },
                {
                  "id": "t3",
                  "title": "Track Three",
                  "genre": "Ambient",
                  "user": {
                    "id": "artistB",
                    "handle": "artist_b",
                    "track_count": 8,
                    "album_count": 0,
                    "playlist_count": 3
                  }
                }
              ]
            }
        """.trimIndent()

        val artists = AudiusMusicProvider.deriveArtistsFromTracksResponse(json)
        assertEquals(2, artists.size)
        assertEquals("artistA", artists[0].id)
        assertEquals("Artist A", artists[0].name)
        assertEquals(5, artists[0].trackCount)
        assertEquals(3, artists[0].albumCount)
        assertEquals("House", artists[0].genre)
        assertEquals("https://cdn.audius.test/a.jpg", artists[0].artworkUri)
        assertEquals("artistB", artists[1].id)
        assertEquals("artist_b", artists[1].name)
    }

    @Test
    fun parsers_returnEmptyListForMalformedOrBlankJson() {
        assertTrue(AudiusMusicProvider.parseTracksResponse("").isEmpty())
        assertTrue(AudiusMusicProvider.parseTracksResponse("{invalid").isEmpty())
        assertTrue(AudiusMusicProvider.parsePlaylistsResponse("{}").isEmpty())
        assertTrue(AudiusMusicProvider.parseUsersResponse("null").isEmpty())
    }

    @Test
    fun sanitizeHttpsUrl_upgradesHttpAndRejectsUnsafeSchemes() {
        assertEquals("https://example.com/a.jpg", AudiusMusicProvider.sanitizeHttpsUrl("http://example.com/a.jpg"))
        assertEquals("https://example.com/b.jpg", AudiusMusicProvider.sanitizeHttpsUrl("https://example.com/b.jpg"))
        assertNull(AudiusMusicProvider.sanitizeHttpsUrl("javascript:alert(1)"))
        assertNull(AudiusMusicProvider.sanitizeHttpsUrl("file:///sdcard/song.mp3"))
        assertNull(AudiusMusicProvider.sanitizeHttpsUrl("   "))
    }

    @Test
    fun dataManager_usesRegisteredProviderAndDeduplicatesTracks() = runBlocking {
        val dupA = MusicTrack(
            id = "t1",
            title = "Echo",
            artist = "Sky",
            album = "Single",
            uriString = "https://api.audius.co/v1/tracks/t1/stream?app_name=FAZA_Music",
            durationMs = 120_000L,
            isOnline = true,
            sourceProviderId = "fake"
        )
        val dupB = dupA.copy(id = "t2")
        val unique = dupA.copy(id = "t3", title = "Horizon")

        val fakeProvider = object : OnlineMusicProvider {
            override val id: String = "fake"
            override val displayName: String = "Audius (Open Source)"
            override val supportsRegionalDiscovery: Boolean = false
            override val availability: ProviderAvailability = ProviderAvailability.Ready

            override suspend fun fetchHomeContent(
                countryCode: String,
                forceRefresh: Boolean
            ): OnlineFetchResult<OnlineHomeContent> = OnlineFetchResult.Success(
                OnlineHomeContent(
                    countryCode = countryCode,
                    trendingSongs = listOf(dupA, dupB, unique)
                )
            )

            override suspend fun search(
                query: String,
                countryCode: String,
                page: Int,
                pageSize: Int
            ): ProviderSearchPage = ProviderSearchPage(
                results = MusicSearchResults(query = query, songs = listOf(dupA, dupB, unique)),
                page = page,
                hasMore = false
            )

            override suspend fun fetchAlbumTracks(
                albumId: String,
                countryCode: String
            ): OnlineFetchResult<List<MusicTrack>> = OnlineFetchResult.Success(listOf(dupA))

            override suspend fun fetchArtistDetails(
                artist: MusicArtist,
                countryCode: String
            ): OnlineFetchResult<MusicArtist> = OnlineFetchResult.Success(artist.copy(tracks = listOf(dupA)))
        }

        val manager = OnlineMusicDataManager(providers = listOf(fakeProvider))
        assertEquals("Audius (Open Source)", manager.activeProvider?.displayName)

        val home = manager.fetchHomeContent("IN") as OnlineFetchResult.Success
        assertEquals(2, home.data.trendingSongs.size)

        val search = manager.search("Echo", "IN")
        assertEquals(2, search.songs.size)
    }
}
