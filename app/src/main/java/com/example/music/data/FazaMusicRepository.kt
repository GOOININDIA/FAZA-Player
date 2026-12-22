package com.example.music.data

import android.content.Context
import com.example.music.model.MusicTrack

/**
 * Legacy facade delegating to [OfflineMusicRepository].
 * Kept to avoid breaking any external callers while Online & Offline logic stay strictly separated.
 */
class FazaMusicRepository(context: Context) {
    private val offlineRepository = OfflineMusicRepository(context)

    suspend fun scanLocalTracks(): List<MusicTrack> {
        return offlineRepository.scanOfflineLibrary(emptySet()).tracks
    }
}
