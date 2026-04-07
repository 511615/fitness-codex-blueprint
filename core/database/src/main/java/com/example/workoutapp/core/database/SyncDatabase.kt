package com.example.workoutapp.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "sync_queue_items",
    indices = [Index(value = ["entityType", "entityId"], unique = true), Index(value = ["syncState"])],
)
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val entityType: String,
    val entityId: String,
    val syncState: String,
    val attemptCount: Int,
    val queuedAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val lastErrorMessage: String? = null,
)

@Entity(tableName = "export_jobs")
data class ExportJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fileName: String,
    val destinationUri: String,
    val requestedAtEpochMillis: Long,
    val completedAtEpochMillis: Long? = null,
    val status: String,
    val errorMessage: String? = null,
)

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue_items ORDER BY updatedAtEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<SyncQueueEntity>>

    @Query("SELECT COUNT(*) FROM sync_queue_items")
    suspend fun count(): Int

    @Query("SELECT * FROM sync_queue_items WHERE syncState IN ('PENDING', 'FAILED') ORDER BY queuedAtEpochMillis ASC, id ASC")
    suspend fun getProcessibleItems(): List<SyncQueueEntity>

    @Query("SELECT * FROM sync_queue_items WHERE syncState = 'FAILED' ORDER BY updatedAtEpochMillis DESC, id DESC")
    suspend fun getFailedItems(): List<SyncQueueEntity>

    @Query("SELECT * FROM sync_queue_items WHERE entityType = :entityType AND entityId = :entityId LIMIT 1")
    suspend fun getByEntity(
        entityType: String,
        entityId: String,
    ): SyncQueueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SyncQueueEntity): Long

    @Update
    suspend fun update(entity: SyncQueueEntity)
}

@Dao
interface ExportJobDao {
    @Query("SELECT * FROM export_jobs ORDER BY requestedAtEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<ExportJobEntity>>

    @Insert
    suspend fun insert(entity: ExportJobEntity): Long

    @Update
    suspend fun update(entity: ExportJobEntity)
}
