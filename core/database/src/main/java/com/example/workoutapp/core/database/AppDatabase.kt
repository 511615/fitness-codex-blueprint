package com.example.workoutapp.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = USER_PROFILE_ID,
    val nickname: String?,
    val gender: String?,
    val age: Int,
    val heightCm: Int,
    val weightKg: Int,
    val trainingGoal: String,
    val trainingLevel: String,
    val trainingDaysPerWeek: Int,
    val sessionDurationMinutes: Int,
    val trainingScene: String,
    val availableEquipment: String,
    val equipmentNotes: String,
    val dietTags: String,
    val dietNotes: String,
    val onboardingCompletedAtEpochMillis: Long,
)

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = $USER_PROFILE_ID")
    fun observeUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = $USER_PROFILE_ID")
    suspend fun getUserProfile(): UserProfileEntity?

    @Upsert
    suspend fun upsertUserProfile(entity: UserProfileEntity)

    @Query("DELETE FROM user_profile WHERE id = $USER_PROFILE_ID")
    suspend fun clearUserProfile()
}

@Database(
    entities = [
        UserProfileEntity::class,
        ExerciseEntity::class,
        ExerciseAlternativeEntity::class,
        ExerciseFavoriteEntity::class,
        RecentExerciseEntity::class,
        SeedMetadataEntity::class,
        FoodEntity::class,
        FoodFavoriteEntity::class,
        SavedMealEntity::class,
        SavedMealItemEntity::class,
        WeeklyPlanEntity::class,
        PlanDayEntity::class,
        PlanExerciseEntity::class,
        ProgramTemplateEntity::class,
        ProgramTemplateExerciseEntity::class,
        WorkoutSessionEntity::class,
        SessionExerciseEntity::class,
        SetRecordEntity::class,
        RestTimerRecordEntity::class,
        PersonalRecordCandidateEntity::class,
        BodyWeightEntryEntity::class,
        NutritionProfileEntity::class,
        SyncQueueEntity::class,
        ExportJobEntity::class,
    ],
    version = AppDatabase.DATABASE_VERSION,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao

    abstract fun exerciseDao(): ExerciseDao

    abstract fun exerciseAlternativeDao(): ExerciseAlternativeDao

    abstract fun exerciseFavoriteDao(): ExerciseFavoriteDao

    abstract fun recentExerciseDao(): RecentExerciseDao

    abstract fun seedMetadataDao(): SeedMetadataDao

    abstract fun foodDao(): FoodDao

    abstract fun foodFavoriteDao(): FoodFavoriteDao

    abstract fun savedMealDao(): SavedMealDao

    abstract fun savedMealItemDao(): SavedMealItemDao

    abstract fun weeklyPlanDao(): WeeklyPlanDao

    abstract fun planDayDao(): PlanDayDao

    abstract fun planExerciseDao(): PlanExerciseDao

    abstract fun programTemplateDao(): ProgramTemplateDao

    abstract fun programTemplateExerciseDao(): ProgramTemplateExerciseDao

    abstract fun workoutSessionDao(): WorkoutSessionDao

    abstract fun sessionExerciseDao(): SessionExerciseDao

    abstract fun setRecordDao(): SetRecordDao

    abstract fun restTimerRecordDao(): RestTimerRecordDao

    abstract fun personalRecordCandidateDao(): PersonalRecordCandidateDao

    abstract fun bodyWeightEntryDao(): BodyWeightEntryDao

    abstract fun nutritionProfileDao(): NutritionProfileDao

    abstract fun syncQueueDao(): SyncQueueDao

    abstract fun exportJobDao(): ExportJobDao

    companion object {
        const val DATABASE_VERSION: Int = 11

        val MIGRATION_8_9: Migration =
            object : Migration(8, 9) {
                override fun migrate(database: SupportSQLiteDatabase) {
                    // Schema is unchanged for the beta baseline; this locks in a safe upgrade path from v8.
                }
            }

        val MIGRATION_9_10: Migration =
            object : Migration(9, 10) {
                override fun migrate(database: SupportSQLiteDatabase) {
                    database.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `foods` (
                            `id` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `aliases` TEXT NOT NULL,
                            `category` TEXT NOT NULL,
                            `servingSizeGrams` REAL NOT NULL,
                            `servingLabel` TEXT NOT NULL,
                            `caloriesPerServing` REAL NOT NULL,
                            `proteinGrams` REAL NOT NULL,
                            `carbohydrateGrams` REAL NOT NULL,
                            `fatGrams` REAL NOT NULL,
                            `imageAssetName` TEXT,
                            `placeholderLabel` TEXT NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent(),
                    )
                    database.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `food_favorites` (
                            `foodId` TEXT NOT NULL,
                            `createdAtEpochMillis` INTEGER NOT NULL,
                            PRIMARY KEY(`foodId`)
                        )
                        """.trimIndent(),
                    )
                    database.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `saved_meals` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `name` TEXT NOT NULL,
                            `updatedAtEpochMillis` INTEGER NOT NULL
                        )
                        """.trimIndent(),
                    )
                    database.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `saved_meal_items` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `mealId` INTEGER NOT NULL,
                            `foodId` TEXT NOT NULL,
                            `foodName` TEXT NOT NULL,
                            `quantity` REAL NOT NULL,
                            `orderIndex` INTEGER NOT NULL,
                            `servingSizeGrams` REAL NOT NULL,
                            `servingLabel` TEXT NOT NULL,
                            `caloriesPerServing` REAL NOT NULL,
                            `proteinGrams` REAL NOT NULL,
                            `carbohydrateGrams` REAL NOT NULL,
                            `fatGrams` REAL NOT NULL,
                            `imageAssetName` TEXT,
                            `placeholderLabel` TEXT NOT NULL
                        )
                        """.trimIndent(),
                    )
                    database.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_saved_meal_items_mealId` ON `saved_meal_items` (`mealId`)",
                    )
                    database.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_saved_meal_items_foodId` ON `saved_meal_items` (`foodId`)",
                    )
                }
            }

        val MIGRATION_10_11: Migration =
            object : Migration(10, 11) {
                override fun migrate(database: SupportSQLiteDatabase) {
                    database.execSQL(
                        """
                        ALTER TABLE `foods`
                        ADD COLUMN `tags` TEXT NOT NULL DEFAULT ''
                        """.trimIndent(),
                    )
                    database.execSQL(
                        """
                        ALTER TABLE `foods`
                        ADD COLUMN `recommendedMealSlots` TEXT NOT NULL DEFAULT ''
                        """.trimIndent(),
                    )
                }
            }
    }
}

const val USER_PROFILE_ID: Int = 1
