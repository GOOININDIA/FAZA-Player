package com.example.browser.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BrowserBookmarkDao {

    @Query("SELECT * FROM browser_bookmarks ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<BrowserBookmarkEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM browser_bookmarks WHERE url = :url)")
    fun observeIsBookmarked(url: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BrowserBookmarkEntity)

    @Query("DELETE FROM browser_bookmarks WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("DELETE FROM browser_bookmarks")
    suspend fun clearAll()
}

@Dao
interface BrowserHistoryDao {

    @Query("SELECT * FROM browser_history ORDER BY visitedAtMs DESC LIMIT 250")
    fun observeAll(): Flow<List<BrowserHistoryEntity>>

    @Query(
        """
        SELECT h.* FROM browser_history h
        INNER JOIN (
            SELECT url, MAX(visitedAtMs) AS latestVisit
            FROM browser_history
            GROUP BY url
        ) grouped ON h.url = grouped.url AND h.visitedAtMs = grouped.latestVisit
        ORDER BY h.visitedAtMs DESC
        LIMIT :limit
        """
    )
    fun observeRecentSites(limit: Int = 8): Flow<List<BrowserHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BrowserHistoryEntity): Long

    @Query("DELETE FROM browser_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM browser_history")
    suspend fun clearAll()
}

@Dao
interface BrowserDownloadDao {

    @Query("SELECT * FROM browser_downloads ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<BrowserDownloadEntity>>

    @Query("SELECT * FROM browser_downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BrowserDownloadEntity?

    @Query("SELECT * FROM browser_downloads ORDER BY createdAtMs DESC")
    suspend fun getAllOnce(): List<BrowserDownloadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BrowserDownloadEntity)

    @Query("DELETE FROM browser_downloads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM browser_downloads WHERE statusName IN ('COMPLETED', 'CANCELLED', 'FAILED')")
    suspend fun clearFinished()
}

@Dao
interface BrowserAdBlockRuleDao {

    @Query("SELECT * FROM browser_ad_block_rules ORDER BY createdAtMs DESC, id DESC")
    fun observeAll(): Flow<List<BrowserAdBlockRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BrowserAdBlockRuleEntity): Long

    @Query("UPDATE browser_ad_block_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM browser_ad_block_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM browser_ad_block_rules WHERE typeName = 'WHITELIST_WEBSITE' AND LOWER(pattern) = LOWER(:domain)")
    suspend fun deleteWhitelistByDomain(domain: String)

    @Query("DELETE FROM browser_ad_block_rules WHERE typeName = :typeName")
    suspend fun clearByType(typeName: String)

    @Query("DELETE FROM browser_ad_block_rules")
    suspend fun clearAll()
}
