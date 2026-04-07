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

@Entity(tableName = "foods")
data class FoodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val aliases: String,
    val category: String,
    val tags: String,
    val recommendedMealSlots: String,
    val servingSizeGrams: Double,
    val servingLabel: String,
    val caloriesPerServing: Double,
    val proteinGrams: Double,
    val carbohydrateGrams: Double,
    val fatGrams: Double,
    val imageAssetName: String?,
    val placeholderLabel: String,
)

@Entity(tableName = "food_favorites")
data class FoodFavoriteEntity(
    @PrimaryKey val foodId: String,
    val createdAtEpochMillis: Long,
)

@Entity(tableName = "saved_meals")
data class SavedMealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "saved_meal_items",
    indices = [Index(value = ["mealId"]), Index(value = ["foodId"])],
)
data class SavedMealItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mealId: Long,
    val foodId: String,
    val foodName: String,
    val quantity: Double,
    val orderIndex: Int,
    val servingSizeGrams: Double,
    val servingLabel: String,
    val caloriesPerServing: Double,
    val proteinGrams: Double,
    val carbohydrateGrams: Double,
    val fatGrams: Double,
    val imageAssetName: String?,
    val placeholderLabel: String,
)

@Dao
interface FoodDao {
    @Query("SELECT * FROM foods")
    fun observeFoods(): Flow<List<FoodEntity>>

    @Query("SELECT * FROM foods WHERE id = :foodId")
    fun observeFood(foodId: String): Flow<FoodEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<FoodEntity>)

    @Query("DELETE FROM foods")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM foods")
    suspend fun count(): Int
}

@Dao
interface FoodFavoriteDao {
    @Query("SELECT foodId FROM food_favorites")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM food_favorites WHERE foodId = :foodId)")
    suspend fun isFavorite(foodId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FoodFavoriteEntity)

    @Query("DELETE FROM food_favorites WHERE foodId = :foodId")
    suspend fun deleteByFoodId(foodId: String)
}

@Dao
interface SavedMealDao {
    @Query("SELECT * FROM saved_meals ORDER BY updatedAtEpochMillis DESC, id DESC")
    fun observeMeals(): Flow<List<SavedMealEntity>>

    @Query("SELECT * FROM saved_meals WHERE id = :mealId LIMIT 1")
    fun observeMeal(mealId: Long): Flow<SavedMealEntity?>

    @Query("SELECT * FROM saved_meals WHERE id = :mealId LIMIT 1")
    suspend fun getById(mealId: Long): SavedMealEntity?

    @Insert
    suspend fun insert(entity: SavedMealEntity): Long

    @Update
    suspend fun update(entity: SavedMealEntity)

    @Query("DELETE FROM saved_meals WHERE id = :mealId")
    suspend fun deleteById(mealId: Long)
}

@Dao
interface SavedMealItemDao {
    @Query("SELECT * FROM saved_meal_items ORDER BY mealId ASC, orderIndex ASC, id ASC")
    fun observeItems(): Flow<List<SavedMealItemEntity>>

    @Query("SELECT * FROM saved_meal_items WHERE mealId = :mealId ORDER BY orderIndex ASC, id ASC")
    fun observeItemsForMeal(mealId: Long): Flow<List<SavedMealItemEntity>>

    @Query("SELECT * FROM saved_meal_items WHERE mealId = :mealId ORDER BY orderIndex ASC, id ASC")
    suspend fun getItemsForMeal(mealId: Long): List<SavedMealItemEntity>

    @Insert
    suspend fun insertAll(entities: List<SavedMealItemEntity>)

    @Query("DELETE FROM saved_meal_items WHERE mealId = :mealId")
    suspend fun deleteForMeal(mealId: Long)
}
