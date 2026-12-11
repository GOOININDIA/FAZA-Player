package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playback_history")
data class PlaybackHistoryEntity(
    @PrimaryKey val uriString: String,
    val title: String,
    val displayName: String,
    val folderName: String,
    val durationMs: Long,
    val lastPositionMs: Long,
    val lastPlayedAtMs: Long,
    val playCount: Int = 1,
    val sizeBytes: Long = 0L
)
