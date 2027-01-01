package com.example.ai.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "faza_ai_sessions")
data class FazaAiSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val modeId: String,
    val updatedAtMs: Long,
    val previewText: String
)

@Entity(
    tableName = "faza_ai_messages",
    foreignKeys = [
        ForeignKey(
            entity = FazaAiSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class FazaAiMessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String,
    val content: String,
    val createdAtMs: Long,
    val isError: Boolean = false,
    val stoppedByUser: Boolean = false
)

@Dao
interface FazaAiDao {

    @Query("SELECT * FROM faza_ai_sessions ORDER BY updatedAtMs DESC")
    fun observeSessions(): Flow<List<FazaAiSessionEntity>>

    @Query("SELECT * FROM faza_ai_messages WHERE sessionId = :sessionId ORDER BY createdAtMs ASC")
    fun observeMessages(sessionId: String): Flow<List<FazaAiMessageEntity>>

    @Query("SELECT * FROM faza_ai_sessions ORDER BY updatedAtMs DESC LIMIT 1")
    suspend fun getLatestSession(): FazaAiSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: FazaAiSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: FazaAiMessageEntity)

    @Query("DELETE FROM faza_ai_messages WHERE sessionId = :sessionId")
    suspend fun clearSessionMessages(sessionId: String)

    @Query("DELETE FROM faza_ai_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)
}
