package com.example.editz.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "editz_projects")
data class EditzProjectEntity(
    @androidx.room.PrimaryKey val id: String,
    val title: String,
    val baseImagePath: String?,
    val layerCount: Int,
    val projectJson: String,
    val updatedAtMs: Long,
    val isLastActive: Boolean
)

@Dao
interface EditzProjectDao {
    @Query("SELECT * FROM editz_projects ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<EditzProjectEntity>>

    @Query("SELECT * FROM editz_projects WHERE isLastActive = 1 ORDER BY updatedAtMs DESC LIMIT 1")
    suspend fun getLatestActive(): EditzProjectEntity?

    @Query("SELECT * FROM editz_projects ORDER BY updatedAtMs DESC LIMIT 1")
    suspend fun getMostRecent(): EditzProjectEntity?

    @Query("SELECT * FROM editz_projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EditzProjectEntity?

    @Query("UPDATE editz_projects SET isLastActive = 0")
    suspend fun clearLastActive()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EditzProjectEntity)

    @Query("DELETE FROM editz_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}
