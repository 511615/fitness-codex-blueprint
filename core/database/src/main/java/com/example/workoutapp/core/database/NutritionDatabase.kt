package com.example.workoutapp.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "nutrition_profile")
data class NutritionProfileEntity(
    @PrimaryKey val id: Int = USER_PROFILE_ID,
    val mealsPerDay: Int,
    val diningMode: String,
    val cookingEffort: String,
    val avoidanceNotes: String,
    val updatedAtEpochMillis: Long,
)

@Dao
interface NutritionProfileDao {
    @Query("SELECT * FROM nutrition_profile WHERE id = $USER_PROFILE_ID")
    fun observeNutritionProfile(): Flow<NutritionProfileEntity?>

    @Query("SELECT * FROM nutrition_profile WHERE id = $USER_PROFILE_ID")
    suspend fun getNutritionProfile(): NutritionProfileEntity?

    @Upsert
    suspend fun upsertNutritionProfile(entity: NutritionProfileEntity)
}
