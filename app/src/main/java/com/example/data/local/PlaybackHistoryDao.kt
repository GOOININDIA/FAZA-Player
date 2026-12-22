package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaybackHistoryDao {
    @Query("SELECT * FROM playback_history ORDER BY lastPlayedAtMs DESC LIMIT 30")
    fun observeRecentVideos(): Flow<List<PlaybackHistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE uriString = :uriString LIMIT 1")
    suspend fun getByUri(uriString: String): PlaybackHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PlaybackHistoryEntity)

    @Query("DELETE FROM playback_history WHERE uriString = :uriString")
    suspend fun deleteByUri(uriString: String)

    @Query("DELETE FROM playback_history")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM playback_history")
    fun observeWatchedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM playback_history WHERE lastPlayedAtMs >= :dayStartMs")
    fun observeWatchedCountSince(dayStartMs: Long): Flow<Int>

    @Query("SELECT COALESCE(SUM(lastPositionMs), 0) FROM playback_history")
    fun observeTotalWatchedMs(): Flow<Long>
}
