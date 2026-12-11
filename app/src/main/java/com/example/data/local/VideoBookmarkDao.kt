package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoBookmarkDao {
    @Query("SELECT * FROM video_bookmarks ORDER BY createdAtMs DESC")
    fun observeAllBookmarks(): Flow<List<VideoBookmarkEntity>>

    @Query("SELECT * FROM video_bookmarks WHERE uriString = :uriString ORDER BY positionMs ASC")
    fun observeBookmarksForVideo(uriString: String): Flow<List<VideoBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: VideoBookmarkEntity): Long

    @Query("UPDATE video_bookmarks SET label = :label WHERE id = :id")
    suspend fun updateLabel(id: Long, label: String)

    @Query("DELETE FROM video_bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM video_bookmarks WHERE uriString = :uriString")
    suspend fun deleteAllForVideo(uriString: String)
}
