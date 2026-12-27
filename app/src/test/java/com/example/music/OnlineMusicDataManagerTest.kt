package com.example.music

import com.example.music.data.OnlineFetchResult
import com.example.music.model.MusicTrack
import com.example.music.provider.OnlineMusicDataManager
import com.example.music.provider.ProviderAvailability
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineMusicDataManagerTest {

    @Test
    fun defaultManager_hasNoRemovedProvidersRegistered() = runBlocking {
        val manager = OnlineMusicDataManager()
        assertTrue(manager.registeredProviders().isEmpty())
        assertNull(manager.activeProvider)
        assertNull(manager.providerById("youtube"))
        assertNull(manager.providerById("freefy"))
        assertNull(manager.providerById("mp3juice"))
        assertNull(manager.providerById("internet_archive"))
        assertTrue(manager.availabilityFor("youtube") is ProviderAvailability.Unavailable)

        val home = manager.fetchHomeContent("US")
        assertTrue(home is OnlineFetchResult.Failure)

        val search = manager.search("acoustic", "US")
        assertTrue(search.songs.isEmpty())
        assertEquals(OnlineMusicDataManager.NO_PROVIDER_MESSAGE, search.error)
    }

    @Test
    fun deduplicateTracks_removesDuplicateIdsAndTitleArtistPairs() {
        val tracks = listOf(
            MusicTrack(id = "1", title = "Song A", artist = "Artist 1", album = "Album", durationMs = 120_000L, uriString = "u1"),
            MusicTrack(id = "1", title = "Song A Copy", artist = "Artist 1", album = "Album", durationMs = 120_000L, uriString = "u2"),
            MusicTrack(id = "2", title = " song a ", artist = "artist 1", album = "Album", durationMs = 120_000L, uriString = "u3"),
            MusicTrack(id = "3", title = "Song B", artist = "Artist 2", album = "Album", durationMs = 180_000L, uriString = "u4")
        )
        val deduped = OnlineMusicDataManager.deduplicateTracks(tracks)
        assertEquals(listOf("1", "3"), deduped.map { it.id })
    }
}
