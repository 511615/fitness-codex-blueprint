package com.example.workoutapp.core.database

import android.content.Context
import androidx.room.withTransaction
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseLoadSuggestion
import com.example.workoutapp.core.model.PlanDay
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.PlanExercise
import com.example.workoutapp.core.model.PlanSetScheme
import com.example.workoutapp.core.model.PlanTargetType
import com.example.workoutapp.core.model.PlannerRepository
import com.example.workoutapp.core.model.ProgramTemplate
import com.example.workoutapp.core.model.TodayPlanSummary
import com.example.workoutapp.core.model.WeeklyPlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@OptIn(ExperimentalCoroutinesApi::class)
class PlannerRoomRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val clock: Clock = Clock.systemDefaultZone(),
) : PlannerRepository {
    private val weekMutex = Mutex()

    override fun observeCurrentWeekPlan(): Flow<WeeklyPlan> =
        flow {
            val weekStartDate = currentWeekStartDate()
            ensureWeekPlan(weekStartDate)
            emitAll(
                database.weeklyPlanDao().observeWeekByStartDate(weekStartDate.toString())
                    .flatMapLatest { entity ->
                        checkNotNull(entity) { "Current week plan should exist" }
                        database.planExerciseDao().observeExercisesForPlan(entity.id)
                            .map { exercises -> entity.toDomain(exercises) }
                    },
            )
        }

    override fun observeDayPlan(dayOfWeek: PlanDayOfWeek): Flow<PlanDay> =
        flow {
            val weekStartDate = currentWeekStartDate()
            ensureWeekPlan(weekStartDate)
            emitAll(
                database.weeklyPlanDao().observeWeekByStartDate(weekStartDate.toString())
                    .flatMapLatest { entity ->
                        checkNotNull(entity) { "Current week plan should exist" }
                        database.planExerciseDao().observeExercisesForDay(entity.id, dayOfWeek.name)
                            .map { exercises -> PlanDay(dayOfWeek = dayOfWeek, exercises = exercises.map(PlanExerciseEntity::toDomain)) }
                    },
            )
        }

    override suspend fun addExerciseToDay(
        dayOfWeek: PlanDayOfWeek,
        exerciseId: ExerciseId,
        exerciseName: String,
        exerciseShortDescription: String,
        setScheme: PlanSetScheme,
    ): Long =
        database.withTransaction {
            val weekPlan = ensureWeekPlan(currentWeekStartDate())
            val currentExercises = database.planExerciseDao().getExercisesForDay(weekPlan.id, dayOfWeek.name)
            val planExercise =
                PlanExerciseEntity(
                    planId = weekPlan.id,
                    dayOfWeek = dayOfWeek.name,
                    exerciseId = exerciseId.value,
                    exerciseName = exerciseName,
                    exerciseShortDescription = exerciseShortDescription,
                    orderIndex = currentExercises.size,
                    setCount = setScheme.setCount,
                    targetType = setScheme.targetType.name,
                    targetReps = setScheme.targetReps,
                    targetDurationSeconds = setScheme.targetDurationSeconds,
                    weightKg = setScheme.weightKg,
                    restSeconds = setScheme.restSeconds,
                    notes = setScheme.notes,
                    warmUpSets = setScheme.warmUpSets,
                    progressiveOverload = setScheme.progressiveOverload,
                )
            database.planExerciseDao().insert(planExercise).also {
                touchWeek(weekPlan.id)
            }
        }

    override suspend fun updatePlanExercise(
        dayOfWeek: PlanDayOfWeek,
        planExercise: PlanExercise,
    ) {
        database.withTransaction {
            val currentEntity = database.planExerciseDao().getById(planExercise.id) ?: return@withTransaction
            database.planExerciseDao().update(
                currentEntity.copy(
                    dayOfWeek = dayOfWeek.name,
                    exerciseId = planExercise.exerciseId.value,
                    exerciseName = planExercise.exerciseName,
                    exerciseShortDescription = planExercise.exerciseShortDescription,
                    orderIndex = planExercise.orderIndex,
                    setCount = planExercise.setScheme.setCount,
                    targetType = planExercise.setScheme.targetType.name,
                    targetReps = planExercise.setScheme.targetReps,
                    targetDurationSeconds = planExercise.setScheme.targetDurationSeconds,
                    weightKg = planExercise.setScheme.weightKg,
                    restSeconds = planExercise.setScheme.restSeconds,
                    notes = planExercise.setScheme.notes,
                    warmUpSets = planExercise.setScheme.warmUpSets,
                    progressiveOverload = planExercise.setScheme.progressiveOverload,
                ),
            )
            touchWeek(currentEntity.planId)
        }
    }

    override suspend fun removePlanExercise(planExerciseId: Long) {
        database.withTransaction {
            val entity = database.planExerciseDao().getById(planExerciseId) ?: return@withTransaction
            database.planExerciseDao().deleteById(planExerciseId)
            val remaining = database.planExerciseDao().getExercisesForDay(entity.planId, entity.dayOfWeek)
            database.planExerciseDao().updateAll(remaining.reindexed(dayOfWeek = entity.dayOfWeek))
            touchWeek(entity.planId)
        }
    }

    override suspend fun reorderPlanExercise(
        dayOfWeek: PlanDayOfWeek,
        planExerciseId: Long,
        targetIndex: Int,
    ) {
        database.withTransaction {
            val weekPlan = ensureWeekPlan(currentWeekStartDate())
            val dayExercises = database.planExerciseDao().getExercisesForDay(weekPlan.id, dayOfWeek.name).toMutableList()
            val currentIndex = dayExercises.indexOfFirst { it.id == planExerciseId }
            if (currentIndex == -1) return@withTransaction

            val moved = dayExercises.removeAt(currentIndex)
            dayExercises.add(targetIndex.coerceIn(0, dayExercises.size), moved)
            database.planExerciseDao().updateAll(dayExercises.reindexed(dayOfWeek = dayOfWeek.name))
            touchWeek(weekPlan.id)
        }
    }

    override suspend fun movePlanExercise(
        planExerciseId: Long,
        targetDayOfWeek: PlanDayOfWeek,
    ) {
        database.withTransaction {
            val entity = database.planExerciseDao().getById(planExerciseId) ?: return@withTransaction
            if (entity.dayOfWeek == targetDayOfWeek.name) return@withTransaction

            val sourceDayExercises = database.planExerciseDao().getExercisesForDay(entity.planId, entity.dayOfWeek)
            val targetDayExercises = database.planExerciseDao().getExercisesForDay(entity.planId, targetDayOfWeek.name)
            database.planExerciseDao().updateAll(
                sourceDayExercises
                    .filterNot { it.id == planExerciseId }
                    .reindexed(dayOfWeek = entity.dayOfWeek),
            )
            database.planExerciseDao().update(
                entity.copy(
                    dayOfWeek = targetDayOfWeek.name,
                    orderIndex = targetDayExercises.size,
                ),
            )
            touchWeek(entity.planId)
        }
    }

    override suspend fun copyPlanExercise(
        planExerciseId: Long,
        targetDayOfWeek: PlanDayOfWeek,
    ): Long =
        database.withTransaction {
            val entity = database.planExerciseDao().getById(planExerciseId) ?: return@withTransaction 0L
            val targetDayExercises = database.planExerciseDao().getExercisesForDay(entity.planId, targetDayOfWeek.name)
            database.planExerciseDao().insert(
                entity.copy(
                    id = 0L,
                    dayOfWeek = targetDayOfWeek.name,
                    orderIndex = targetDayExercises.size,
                ),
            ).also {
                touchWeek(entity.planId)
            }
        }

    override suspend fun saveTemplate(name: String): Long =
        database.withTransaction {
            val weekPlan = ensureWeekPlan(currentWeekStartDate())
            val currentExercises = database.planExerciseDao().getExercisesForPlan(weekPlan.id)
            val templateId =
                database.programTemplateDao().insert(
                    ProgramTemplateEntity(
                        name = name.trim().ifBlank { DEFAULT_TEMPLATE_NAME },
                        createdAtEpochMillis = nowEpochMillis(),
                    ),
                )
            if (currentExercises.isNotEmpty()) {
                database.programTemplateExerciseDao().insertAll(
                    currentExercises.map { exercise -> exercise.toTemplateEntity(templateId) },
                )
            }
            templateId
        }

    override fun observeTemplates(): Flow<List<ProgramTemplate>> =
        combine(
            database.programTemplateDao().observeTemplates(),
            database.programTemplateExerciseDao().observeTemplateExercises(),
        ) { templates, exercises ->
            loadBuiltInProgramTemplates(context) +
                templates.map { template ->
                    template.toDomain(
                        exercises = exercises.filter { it.templateId == template.id },
                    )
                }
        }

    override suspend fun applyTemplate(templateId: Long) {
        database.withTransaction {
            val builtInTemplate = loadBuiltInProgramTemplates(context).firstOrNull { it.id == templateId }
            val templateExercises =
                if (builtInTemplate != null) {
                    builtInTemplate.days.flatMap { day ->
                        day.exercises.map { exercise ->
                            exercise.toPlanEntity(day.dayOfWeek)
                        }
                    }
                } else {
                    val template = database.programTemplateDao().getById(templateId) ?: return@withTransaction
                    database.programTemplateExerciseDao().getForTemplate(template.id)
                        .map { exercise -> exercise.toPlanEntity(planId = 0L) }
                }
            val currentWeek = ensureWeekPlan(currentWeekStartDate())
            database.planExerciseDao().deleteForPlan(currentWeek.id)
            if (templateExercises.isNotEmpty()) {
                database.planExerciseDao().insertAll(
                    templateExercises.map { exercise ->
                        exercise.copy(id = 0L, planId = currentWeek.id)
                    },
                )
            }
            touchWeek(currentWeek.id)
        }
    }

    override suspend fun copyCurrentWeekToNextWeek() {
        database.withTransaction {
            val currentWeek = ensureWeekPlan(currentWeekStartDate())
            val nextWeek = ensureWeekPlan(currentWeek.weekStartDate.toLocalDate().plusWeeks(1))
            val currentExercises = database.planExerciseDao().getExercisesForPlan(currentWeek.id)
            database.planExerciseDao().deleteForPlan(nextWeek.id)
            if (currentExercises.isNotEmpty()) {
                database.planExerciseDao().insertAll(
                    currentExercises.map { exercise ->
                        exercise.copy(id = 0L, planId = nextWeek.id)
                    },
                )
            }
            touchWeek(nextWeek.id)
        }
    }

    override fun observeTodayPlanSummary(): Flow<TodayPlanSummary> =
        observeDayPlan(currentPlanDay())
            .map { dayPlan ->
                TodayPlanSummary(
                    dayOfWeek = dayPlan.dayOfWeek,
                    exerciseCount = dayPlan.exercises.size,
                    firstExerciseName = dayPlan.exercises.firstOrNull()?.exerciseName,
                )
            }

    override fun observeLoadSuggestion(exerciseId: ExerciseId): Flow<ExerciseLoadSuggestion?> = flowOf(null)

    private suspend fun ensureWeekPlan(weekStartDate: LocalDate): WeeklyPlanEntity =
        weekMutex.withLock {
            val weekStartValue = weekStartDate.toString()
            val existing = database.weeklyPlanDao().getWeekByStartDate(weekStartValue)
            if (existing != null) {
                return existing
            }

            val now = nowEpochMillis()
            val planId =
                database.weeklyPlanDao().insert(
                    WeeklyPlanEntity(
                        weekStartDate = weekStartValue,
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                    ),
                )
            database.planDayDao().insertAll(
                PlanDayOfWeek.entries.map { dayOfWeek ->
                    PlanDayEntity(
                        planId = planId,
                        dayOfWeek = dayOfWeek.name,
                    )
                },
            )
            WeeklyPlanEntity(
                id = planId,
                weekStartDate = weekStartValue,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now,
            )
        }

    private suspend fun touchWeek(planId: Long) {
        database.weeklyPlanDao().updateTimestamp(planId = planId, updatedAtEpochMillis = nowEpochMillis())
    }

    private fun currentWeekStartDate(): LocalDate {
        return LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }

    private fun currentPlanDay(): PlanDayOfWeek {
        return PlanDayOfWeek.from(LocalDate.now(clock).dayOfWeek)
    }

    private fun nowEpochMillis(): Long {
        return clock.instant().toEpochMilli()
    }
}

private fun WeeklyPlanEntity.toDomain(exercises: List<PlanExerciseEntity>): WeeklyPlan =
    WeeklyPlan(
        id = id,
        weekStartDate = weekStartDate.toLocalDate(),
        days =
            PlanDayOfWeek.entries.map { dayOfWeek ->
                PlanDay(
                    dayOfWeek = dayOfWeek,
                    exercises =
                        exercises
                            .filter { it.dayOfWeek == dayOfWeek.name }
                            .sortedBy { it.orderIndex }
                            .map(PlanExerciseEntity::toDomain),
                )
            },
    )

private fun ProgramTemplateEntity.toDomain(exercises: List<ProgramTemplateExerciseEntity>): ProgramTemplate =
    ProgramTemplate(
        id = id,
        name = name,
        description = "",
        createdAtEpochMillis = createdAtEpochMillis,
        days =
            PlanDayOfWeek.entries.map { dayOfWeek ->
                PlanDay(
                    dayOfWeek = dayOfWeek,
                    exercises =
                        exercises
                            .filter { it.dayOfWeek == dayOfWeek.name }
                            .sortedBy { it.orderIndex }
                            .map(ProgramTemplateExerciseEntity::toDomain),
                )
            },
    )

private fun PlanExerciseEntity.toDomain(): PlanExercise =
    PlanExercise(
        id = id,
        exerciseId = ExerciseId(exerciseId),
        exerciseName = exerciseName,
        exerciseShortDescription = exerciseShortDescription,
        orderIndex = orderIndex,
        setScheme =
            PlanSetScheme(
                setCount = setCount,
                targetType = PlanTargetType.valueOf(targetType),
                targetReps = targetReps,
                targetDurationSeconds = targetDurationSeconds,
                weightKg = weightKg,
                restSeconds = restSeconds,
                notes = notes,
                warmUpSets = warmUpSets,
                progressiveOverload = progressiveOverload,
            ),
    )

private fun ProgramTemplateExerciseEntity.toDomain(): PlanExercise =
    PlanExercise(
        id = id,
        exerciseId = ExerciseId(exerciseId),
        exerciseName = exerciseName,
        exerciseShortDescription = exerciseShortDescription,
        orderIndex = orderIndex,
        setScheme =
            PlanSetScheme(
                setCount = setCount,
                targetType = PlanTargetType.valueOf(targetType),
                targetReps = targetReps,
                targetDurationSeconds = targetDurationSeconds,
                weightKg = weightKg,
                restSeconds = restSeconds,
                notes = notes,
                warmUpSets = warmUpSets,
                progressiveOverload = progressiveOverload,
            ),
    )

private fun PlanExerciseEntity.toTemplateEntity(templateId: Long): ProgramTemplateExerciseEntity =
    ProgramTemplateExerciseEntity(
        templateId = templateId,
        dayOfWeek = dayOfWeek,
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        exerciseShortDescription = exerciseShortDescription,
        orderIndex = orderIndex,
        setCount = setCount,
        targetType = targetType,
        targetReps = targetReps,
        targetDurationSeconds = targetDurationSeconds,
        weightKg = weightKg,
        restSeconds = restSeconds,
        notes = notes,
        warmUpSets = warmUpSets,
        progressiveOverload = progressiveOverload,
    )

private fun ProgramTemplateExerciseEntity.toPlanEntity(planId: Long): PlanExerciseEntity =
    PlanExerciseEntity(
        planId = planId,
        dayOfWeek = dayOfWeek,
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        exerciseShortDescription = exerciseShortDescription,
        orderIndex = orderIndex,
        setCount = setCount,
        targetType = targetType,
        targetReps = targetReps,
        targetDurationSeconds = targetDurationSeconds,
        weightKg = weightKg,
        restSeconds = restSeconds,
        notes = notes,
        warmUpSets = warmUpSets,
        progressiveOverload = progressiveOverload,
    )

private fun PlanExercise.toPlanEntity(dayOfWeek: PlanDayOfWeek): PlanExerciseEntity =
    PlanExerciseEntity(
        planId = 0L,
        dayOfWeek = dayOfWeek.name,
        exerciseId = exerciseId.value,
        exerciseName = exerciseName,
        exerciseShortDescription = exerciseShortDescription,
        orderIndex = orderIndex,
        setCount = setScheme.setCount,
        targetType = setScheme.targetType.name,
        targetReps = setScheme.targetReps,
        targetDurationSeconds = setScheme.targetDurationSeconds,
        weightKg = setScheme.weightKg,
        restSeconds = setScheme.restSeconds,
        notes = setScheme.notes,
        warmUpSets = setScheme.warmUpSets,
        progressiveOverload = setScheme.progressiveOverload,
    )

private fun List<PlanExerciseEntity>.reindexed(dayOfWeek: String): List<PlanExerciseEntity> =
    sortedBy { it.orderIndex }
        .mapIndexed { index, entity ->
            entity.copy(
                dayOfWeek = dayOfWeek,
                orderIndex = index,
            )
        }

private fun String.toLocalDate(): LocalDate = LocalDate.parse(this)

private const val DEFAULT_TEMPLATE_NAME: String = "My Weekly Template"
