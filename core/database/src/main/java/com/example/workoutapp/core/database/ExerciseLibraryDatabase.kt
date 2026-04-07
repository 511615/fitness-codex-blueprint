package com.example.workoutapp.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val aliases: String,
    val shortDescription: String,
    val primaryMuscleGroups: String,
    val secondaryMuscleGroups: String,
    val equipmentTypes: String,
    val difficulty: String,
    val pattern: String,
    val trainingScenes: String,
    val tags: String,
    val imageAssetName: String?,
    val animationAssetName: String?,
    val videoUrl: String?,
    val mediaPlaceholderLabel: String,
    val steps: String,
    val breathing: String,
    val commonMistakes: String,
    val defaultSets: Int,
    val defaultReps: String,
    val defaultRestSeconds: Int,
)

@Entity(tableName = "exercise_alternatives", primaryKeys = ["sourceExerciseId", "targetExerciseId"])
data class ExerciseAlternativeEntity(
    val sourceExerciseId: String,
    val targetExerciseId: String,
    val reason: String,
)

@Entity(tableName = "exercise_favorites")
data class ExerciseFavoriteEntity(
    @PrimaryKey val exerciseId: String,
    val createdAtEpochMillis: Long,
)

@Entity(tableName = "recent_exercises")
data class RecentExerciseEntity(
    @PrimaryKey val exerciseId: String,
    val lastUsedAtEpochMillis: Long,
)

@Entity(tableName = "seed_metadata")
data class SeedMetadataEntity(
    @PrimaryKey val key: String,
    val version: Int,
    val importedAtEpochMillis: Long,
)

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises")
    fun observeExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :exerciseId")
    fun observeExercise(exerciseId: String): Flow<ExerciseEntity?>

    @Query("SELECT * FROM exercises WHERE id = :exerciseId LIMIT 1")
    suspend fun getExerciseById(exerciseId: String): ExerciseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ExerciseEntity>)

    @Query("DELETE FROM exercises")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int
}

@Dao
interface ExerciseAlternativeDao {
    @Query("SELECT * FROM exercise_alternatives")
    fun observeAlternatives(): Flow<List<ExerciseAlternativeEntity>>

    @Query("SELECT * FROM exercise_alternatives WHERE sourceExerciseId = :exerciseId")
    fun observeAlternativesFor(exerciseId: String): Flow<List<ExerciseAlternativeEntity>>

    @Query("SELECT * FROM exercise_alternatives WHERE sourceExerciseId = :exerciseId")
    suspend fun getAlternativesFor(exerciseId: String): List<ExerciseAlternativeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ExerciseAlternativeEntity>)

    @Query("DELETE FROM exercise_alternatives")
    suspend fun clearAll()
}

@Dao
interface ExerciseFavoriteDao {
    @Query("SELECT exerciseId FROM exercise_favorites")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM exercise_favorites WHERE exerciseId = :exerciseId)")
    suspend fun isFavorite(exerciseId: String): Boolean

    @Upsert
    suspend fun upsert(entity: ExerciseFavoriteEntity)

    @Query("DELETE FROM exercise_favorites WHERE exerciseId = :exerciseId")
    suspend fun deleteByExerciseId(exerciseId: String)
}

@Dao
interface RecentExerciseDao {
    @Query("SELECT * FROM recent_exercises")
    fun observeRecentExercises(): Flow<List<RecentExerciseEntity>>

    @Upsert
    suspend fun upsert(entity: RecentExerciseEntity)
}

@Dao
interface SeedMetadataDao {
    @Query("SELECT * FROM seed_metadata WHERE key = :key")
    suspend fun getByKey(key: String): SeedMetadataEntity?

    @Upsert
    suspend fun upsert(entity: SeedMetadataEntity)
}
