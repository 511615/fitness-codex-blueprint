package com.example.workoutapp.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "body_weight_entries",
    indices = [Index(value = ["recordedAtEpochMillis"])],
)
data class BodyWeightEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val recordedAtEpochMillis: Long,
    val weightKg: Double,
)

@Dao
interface BodyWeightEntryDao {
    @Query("SELECT * FROM body_weight_entries ORDER BY recordedAtEpochMillis ASC, id ASC")
    fun observeAll(): Flow<List<BodyWeightEntryEntity>>

    @Query("SELECT * FROM body_weight_entries ORDER BY recordedAtEpochMillis ASC, id ASC")
    suspend fun getAll(): List<BodyWeightEntryEntity>

    @Query("SELECT COUNT(*) FROM body_weight_entries")
    suspend fun count(): Int

    @Insert
    suspend fun insert(entity: BodyWeightEntryEntity): Long

    @Update
    suspend fun update(entity: BodyWeightEntryEntity)
}
