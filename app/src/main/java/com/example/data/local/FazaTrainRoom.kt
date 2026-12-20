package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "train_saved_schedules")
data class TrainScheduleEntity(
    @PrimaryKey val trainNumber: String,
    val trainName: String,
    val trainType: String,
    val sourceCode: String,
    val sourceName: String,
    val destinationCode: String,
    val destinationName: String,
    val routeStationTokens: String,
    val scheduleJson: String,
    val isFavourite: Boolean = false,
    val isDownloaded: Boolean = false,
    val downloadedAtMillis: Long = 0L,
    val lastViewedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "train_live_cache")
data class TrainLiveCacheEntity(
    @PrimaryKey val trainNumber: String,
    val trainName: String,
    val trackingJson: String,
    val trustLevel: String,
    val lastUpdatedMillis: Long
)

@Entity(tableName = "train_search_history")
data class TrainSearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val query: String,
    val trainNumber: String,
    val trainName: String,
    val trainType: String,
    val sourceCode: String,
    val destinationCode: String,
    val searchedAtMillis: Long
)

@Dao
interface FazaTrainDao {
    @Query("SELECT * FROM train_saved_schedules WHERE isDownloaded = 1 OR isFavourite = 1 ORDER BY isFavourite DESC, lastViewedAtMillis DESC")
    fun observeSavedTrains(): Flow<List<TrainScheduleEntity>>

    @Query("SELECT * FROM train_saved_schedules WHERE isFavourite = 1 ORDER BY lastViewedAtMillis DESC")
    fun observeFavouriteTrains(): Flow<List<TrainScheduleEntity>>

    @Query("SELECT * FROM train_saved_schedules WHERE isDownloaded = 1 ORDER BY downloadedAtMillis DESC")
    fun observeDownloadedTrains(): Flow<List<TrainScheduleEntity>>

    @Query("SELECT * FROM train_saved_schedules WHERE trainNumber = :trainNumber LIMIT 1")
    suspend fun getSchedule(trainNumber: String): TrainScheduleEntity?

    @Query(
        """
        SELECT * FROM train_saved_schedules
        WHERE (isDownloaded = 1 OR isFavourite = 1)
          AND (
              trainNumber LIKE '%' || :query || '%'
              OR trainName LIKE '%' || :query || '%'
              OR sourceCode LIKE '%' || :query || '%'
              OR destinationCode LIKE '%' || :query || '%'
              OR routeStationTokens LIKE '%' || :query || '%'
          )
        ORDER BY isFavourite DESC, downloadedAtMillis DESC
        """
    )
    suspend fun searchOfflineSchedules(query: String): List<TrainScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(entity: TrainScheduleEntity)

    @Query("UPDATE train_saved_schedules SET isFavourite = :isFavourite WHERE trainNumber = :trainNumber")
    suspend fun updateFavourite(trainNumber: String, isFavourite: Boolean)

    @Query("UPDATE train_saved_schedules SET isDownloaded = :isDownloaded, downloadedAtMillis = :downloadedAtMillis WHERE trainNumber = :trainNumber")
    suspend fun updateDownloaded(trainNumber: String, isDownloaded: Boolean, downloadedAtMillis: Long)

    @Query("SELECT * FROM train_live_cache WHERE trainNumber = :trainNumber LIMIT 1")
    suspend fun getLiveCache(trainNumber: String): TrainLiveCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiveCache(entity: TrainLiveCacheEntity)

    @Query("SELECT * FROM train_search_history ORDER BY searchedAtMillis DESC LIMIT 15")
    fun observeRecentSearches(): Flow<List<TrainSearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(entity: TrainSearchHistoryEntity)

    @Query("DELETE FROM train_search_history WHERE trainNumber = :trainNumber")
    suspend fun deleteSearchHistoryByTrain(trainNumber: String)

    @Query("DELETE FROM train_search_history")
    suspend fun clearSearchHistory()
}
