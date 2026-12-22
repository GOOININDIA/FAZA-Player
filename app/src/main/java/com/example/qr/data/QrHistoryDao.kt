package com.example.qr.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QrHistoryDao {
    @Query("SELECT * FROM qr_scan_history ORDER BY scannedAtMs DESC, id DESC")
    fun observeAll(): Flow<List<QrHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: QrHistoryEntity): Long

    @Query("DELETE FROM qr_scan_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM qr_scan_history")
    suspend fun deleteAll()
}
