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
    tableName = "weekly_plans",
    indices = [Index(value = ["weekStartDate"], unique = true)],
)
data class WeeklyPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val weekStartDate: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "plan_days",
    primaryKeys = ["planId", "dayOfWeek"],
)
data class PlanDayEntity(
    val planId: Long,
    val dayOfWeek: String,
)

@Entity(
    tableName = "plan_exercises",
    indices = [Index(value = ["planId", "dayOfWeek"]), Index(value = ["exerciseId"])],
)
data class PlanExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val planId: Long,
    val dayOfWeek: String,
    val exerciseId: String,
    val exerciseName: String,
    val exerciseShortDescription: String,
    val orderIndex: Int,
    val setCount: Int,
    val targetType: String,
    val targetReps: Int?,
    val targetDurationSeconds: Int?,
    val weightKg: Double?,
    val restSeconds: Int?,
    val notes: String,
    val warmUpSets: Int,
    val progressiveOverload: Boolean,
)

@Entity(tableName = "program_templates")
data class ProgramTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAtEpochMillis: Long,
)

@Entity(
    tableName = "program_template_exercises",
    indices = [Index(value = ["templateId", "dayOfWeek"]), Index(value = ["exerciseId"])],
)
data class ProgramTemplateExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val templateId: Long,
    val dayOfWeek: String,
    val exerciseId: String,
    val exerciseName: String,
    val exerciseShortDescription: String,
    val orderIndex: Int,
    val setCount: Int,
    val targetType: String,
    val targetReps: Int?,
    val targetDurationSeconds: Int?,
    val weightKg: Double?,
    val restSeconds: Int?,
    val notes: String,
    val warmUpSets: Int,
    val progressiveOverload: Boolean,
)

@Dao
interface WeeklyPlanDao {
    @Query("SELECT * FROM weekly_plans WHERE weekStartDate = :weekStartDate LIMIT 1")
    fun observeWeekByStartDate(weekStartDate: String): Flow<WeeklyPlanEntity?>

    @Query("SELECT * FROM weekly_plans WHERE weekStartDate = :weekStartDate LIMIT 1")
    suspend fun getWeekByStartDate(weekStartDate: String): WeeklyPlanEntity?

    @Insert
    suspend fun insert(entity: WeeklyPlanEntity): Long

    @Query("UPDATE weekly_plans SET updatedAtEpochMillis = :updatedAtEpochMillis WHERE id = :planId")
    suspend fun updateTimestamp(
        planId: Long,
        updatedAtEpochMillis: Long,
    )
}

@Dao
interface PlanDayDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PlanDayEntity>)
}

@Dao
interface PlanExerciseDao {
    @Query("SELECT * FROM plan_exercises WHERE planId = :planId ORDER BY dayOfWeek ASC, orderIndex ASC, id ASC")
    fun observeExercisesForPlan(planId: Long): Flow<List<PlanExerciseEntity>>

    @Query("SELECT * FROM plan_exercises WHERE planId = :planId AND dayOfWeek = :dayOfWeek ORDER BY orderIndex ASC, id ASC")
    fun observeExercisesForDay(
        planId: Long,
        dayOfWeek: String,
    ): Flow<List<PlanExerciseEntity>>

    @Query("SELECT * FROM plan_exercises WHERE planId = :planId ORDER BY dayOfWeek ASC, orderIndex ASC, id ASC")
    suspend fun getExercisesForPlan(planId: Long): List<PlanExerciseEntity>

    @Query("SELECT * FROM plan_exercises WHERE planId = :planId AND dayOfWeek = :dayOfWeek ORDER BY orderIndex ASC, id ASC")
    suspend fun getExercisesForDay(
        planId: Long,
        dayOfWeek: String,
    ): List<PlanExerciseEntity>

    @Query("SELECT * FROM plan_exercises WHERE id = :planExerciseId LIMIT 1")
    suspend fun getById(planExerciseId: Long): PlanExerciseEntity?

    @Insert
    suspend fun insert(entity: PlanExerciseEntity): Long

    @Insert
    suspend fun insertAll(entities: List<PlanExerciseEntity>)

    @Update
    suspend fun update(entity: PlanExerciseEntity)

    @Update
    suspend fun updateAll(entities: List<PlanExerciseEntity>)

    @Query("DELETE FROM plan_exercises WHERE id = :planExerciseId")
    suspend fun deleteById(planExerciseId: Long)

    @Query("DELETE FROM plan_exercises WHERE planId = :planId")
    suspend fun deleteForPlan(planId: Long)
}

@Dao
interface ProgramTemplateDao {
    @Query("SELECT * FROM program_templates ORDER BY createdAtEpochMillis DESC, id DESC")
    fun observeTemplates(): Flow<List<ProgramTemplateEntity>>

    @Query("SELECT * FROM program_templates WHERE id = :templateId LIMIT 1")
    suspend fun getById(templateId: Long): ProgramTemplateEntity?

    @Insert
    suspend fun insert(entity: ProgramTemplateEntity): Long
}

@Dao
interface ProgramTemplateExerciseDao {
    @Query("SELECT * FROM program_template_exercises ORDER BY templateId ASC, dayOfWeek ASC, orderIndex ASC, id ASC")
    fun observeTemplateExercises(): Flow<List<ProgramTemplateExerciseEntity>>

    @Query("SELECT * FROM program_template_exercises WHERE templateId = :templateId ORDER BY dayOfWeek ASC, orderIndex ASC, id ASC")
    suspend fun getForTemplate(templateId: Long): List<ProgramTemplateExerciseEntity>

    @Insert
    suspend fun insertAll(entities: List<ProgramTemplateExerciseEntity>)

    @Query("DELETE FROM program_template_exercises WHERE templateId = :templateId")
    suspend fun deleteForTemplate(templateId: Long)
}
