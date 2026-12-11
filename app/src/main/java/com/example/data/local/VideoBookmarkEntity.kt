package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "video_bookmarks",
    indices = [Index(value = ["uriString"])]
)
data class VideoBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uriString: String,
    val videoTitle: String,
    val displayName: String,
    val folderName: String,
    val positionMs: Long,
    val durationMs: Long,
    val label: String,
    val createdAtMs: Long = System.currentTimeMillis()
)
