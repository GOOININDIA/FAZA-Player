package com.example.data.repository

import com.example.data.local.VideoBookmarkDao
import com.example.data.local.VideoBookmarkEntity
import kotlinx.coroutines.flow.Flow

class VideoBookmarkRepository(
    private val bookmarkDao: VideoBookmarkDao
) {
    fun observeAllBookmarks(): Flow<List<VideoBookmarkEntity>> =
        bookmarkDao.observeAllBookmarks()

    fun observeBookmarksForVideo(uriString: String): Flow<List<VideoBookmarkEntity>> =
        bookmarkDao.observeBookmarksForVideo(uriString)

    suspend fun addBookmark(bookmark: VideoBookmarkEntity): Long =
        bookmarkDao.insert(bookmark)

    suspend fun renameBookmark(id: Long, newLabel: String) =
        bookmarkDao.updateLabel(id, newLabel)

    suspend fun deleteBookmark(id: Long) =
        bookmarkDao.deleteById(id)

    suspend fun deleteAllForVideo(uriString: String) =
        bookmarkDao.deleteAllForVideo(uriString)
}
