package com.example.workoutapp.core.database

import androidx.room.withTransaction
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.PersonalRecordCandidate
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.PlanSetScheme
import com.example.workoutapp.core.model.PlanTargetType
import com.example.workoutapp.core.model.RestTimerRecord
import com.example.workoutapp.core.model.SessionExercise
import com.example.workoutapp.core.model.SessionExerciseStatus
import com.example.workoutapp.core.model.SetRecord
import com.example.workoutapp.core.model.SetRecordStatus
import com.example.workoutapp.core.model.SyncEntityType
import com.example.workoutapp.core.model.TodayWorkoutEntry
import com.example.workoutapp.core.model.WorkoutSession
import com.example.workoutapp.core.model.WorkoutSessionId
import com.example.workoutapp.core.model.WorkoutSessionRepository
import com.example.workoutapp.core.model.WorkoutSessionStatus
import com.example.workoutapp.core.model.WorkoutSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutSessionRoomRepository(
    private val database: AppDatabase,
    private val syncQueueDao: SyncQueueDao? = null,
    private val clock: Clock = Clock.systemDefaultZone(),
) : WorkoutSessionRepository {
    private val weekMutex = Mutex()

    override fun observeTodayWorkoutEntry(): Flow<TodayWorkoutEntry> {
        val currentDay = currentPlanDay()
        return combine(
            observePlanExercisesForDay(currentDay),
            observeActiveSession(),
        ) { planExercises, activeSession ->
            TodayWorkoutEntry(
                dayOfWeek = currentDay,
                exerciseCount = planExercises.size,
                firstExerciseName = planExercises.firstOrNull()?.exerciseName,
                activeSessionId = activeSession?.id,
                activeExerciseName = activeSession?.currentExercise?.exerciseName,
                activeSessionStartedAtEpochMillis = activeSession?.startedAtEpochMillis,
            )
        }
    }

    override fun observeActiveSession(): Flow<WorkoutSession?> =
        database.workoutSessionDao().observeActiveSession()
            .flatMapLatest { sessionEntity ->
                if (sessionEntity == null) {
                    flowOf(null)
                } else {
                    observeSessionInternal(sessionEntity.id)
                }
            }

    override fun observeSession(sessionId: WorkoutSessionId): Flow<WorkoutSession?> = observeSessionInternal(sessionId.value)

    override suspend fun startSessionFromPlanDay(dayOfWeek: PlanDayOfWeek): WorkoutSessionId =
        database.withTransaction {
            database.workoutSessionDao().getActiveSession()?.let { return@withTransaction WorkoutSessionId(it.id) }

            val currentWeek = ensureWeekPlan(currentWeekStartDate())
            val planExercises = database.planExerciseDao().getExercisesForDay(currentWeek.id, dayOfWeek.name)
            require(planExercises.isNotEmpty()) { "Cannot start a workout session without planned exercises." }

            val now = nowEpochMillis()
            val sessionId =
                database.workoutSessionDao().insert(
                    WorkoutSessionEntity(
                        sourceDayOfWeek = dayOfWeek.name,
                        startedAtEpochMillis = now,
                        status = WorkoutSessionStatus.IN_PROGRESS.name,
                        currentExerciseIndex = 0,
                    ),
                )

            val sessionExercises =
                planExercises.mapIndexed { index, planExercise ->
                    planExercise.toSessionEntity(
                        sessionId = sessionId,
                        sourceWeekPlanId = currentWeek.id,
                        sourceDayOfWeek = dayOfWeek,
                        status =
                            if (index == 0) {
                                SessionExerciseStatus.ACTIVE
                            } else {
                                SessionExerciseStatus.PENDING
                            },
                    )
                }
            val sessionExerciseIds = database.sessionExerciseDao().insertAll(sessionExercises)
            val setRecords =
                sessionExerciseIds.zip(sessionExercises).flatMap { (sessionExerciseId, sessionExercise) ->
                    sessionExercise.buildInitialSetRecords(sessionExerciseId)
                }
            if (setRecords.isNotEmpty()) {
                database.setRecordDao().insertAll(setRecords)
            }

            WorkoutSessionId(sessionId)
        }

    override suspend fun resumeOrStartToday(): WorkoutSessionId? =
        database.workoutSessionDao().getActiveSession()?.let { WorkoutSessionId(it.id) }
            ?: run {
                val currentWeek = ensureWeekPlan(currentWeekStartDate())
                val currentDay = currentPlanDay()
                val planExercises = database.planExerciseDao().getExercisesForDay(currentWeek.id, currentDay.name)
                if (planExercises.isEmpty()) {
                    null
                } else {
                    startSessionFromPlanDay(currentDay)
                }
            }

    override suspend fun updateSetRecord(
        sessionExerciseId: Long,
        setRecord: SetRecord,
    ) {
        database.withTransaction {
            val currentRecord = database.setRecordDao().getSetRecord(setRecord.id) ?: return@withTransaction
            val sessionExercise = database.sessionExerciseDao().getSessionExercise(sessionExerciseId) ?: return@withTransaction
            database.setRecordDao().update(
                currentRecord.copy(
                    actualReps = setRecord.actualReps,
                    actualDurationSeconds = setRecord.actualDurationSeconds,
                    actualWeightKg = setRecord.actualWeightKg,
                    status = setRecord.status.name,
                    notes = setRecord.notes,
                    rpe = setRecord.rpe,
                ),
            )
            recalculateSessionState(sessionExercise.sessionId)
        }
    }

    override suspend fun addExtraSet(sessionExerciseId: Long): Long =
        database.withTransaction {
            val sessionExercise = database.sessionExerciseDao().getSessionExercise(sessionExerciseId) ?: return@withTransaction 0L
            val existingSets = database.setRecordDao().getSetRecordsForExercise(sessionExerciseId)
            val nextIndex = existingSets.size
            val entity =
                SetRecordEntity(
                    sessionExerciseId = sessionExerciseId,
                    setIndex = nextIndex,
                    targetType = sessionExercise.targetType,
                    targetReps = sessionExercise.targetReps,
                    targetDurationSeconds = sessionExercise.targetDurationSeconds,
                    targetWeightKg = sessionExercise.weightKg,
                    status = SetRecordStatus.PLANNED.name,
                    notes = "",
                    isExtraSet = true,
                    isWarmUpSet = false,
                )
            database.setRecordDao().insert(entity).also {
                recalculateSessionState(sessionExercise.sessionId)
            }
        }

    override suspend fun skipExercise(sessionExerciseId: Long) {
        database.withTransaction {
            val sessionExercise = database.sessionExerciseDao().getSessionExercise(sessionExerciseId) ?: return@withTransaction
            database.sessionExerciseDao().update(
                sessionExercise.copy(
                    status = SessionExerciseStatus.SKIPPED.name,
                ),
            )
            database.restTimerRecordDao().getActiveTimer(sessionExercise.sessionId)?.let { timer ->
                if (timer.sessionExerciseId == sessionExerciseId) {
                    database.restTimerRecordDao().update(
                        timer.copy(
                            stoppedAtEpochMillis = nowEpochMillis(),
                            isActive = false,
                        ),
                    )
                }
            }
            recalculateSessionState(sessionExercise.sessionId)
        }
    }

    override suspend fun replaceExercise(
        sessionExerciseId: Long,
        exerciseId: ExerciseId,
    ) {
        database.withTransaction {
            val exercise = database.exerciseDao().getExerciseById(exerciseId.value) ?: return@withTransaction
            val sessionExercise = database.sessionExerciseDao().getSessionExercise(sessionExerciseId) ?: return@withTransaction
            database.sessionExerciseDao().update(
                sessionExercise.copy(
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    exerciseShortDescription = exercise.shortDescription,
                    wasReplaced = true,
                ),
            )
            sessionExercise.sourcePlanExerciseId?.let { planExerciseId ->
                database.planExerciseDao().getById(planExerciseId)?.let { planExercise ->
                    database.planExerciseDao().update(
                        planExercise.copy(
                            exerciseId = exercise.id,
                            exerciseName = exercise.name,
                            exerciseShortDescription = exercise.shortDescription,
                        ),
                    )
                }
            }
            recalculateSessionState(sessionExercise.sessionId)
        }
    }

    override suspend fun startRestTimer(
        sessionId: WorkoutSessionId,
        sessionExerciseId: Long,
        sourceSetRecordId: Long?,
        durationSeconds: Int,
    ) {
        if (durationSeconds <= 0) return

        database.withTransaction {
            val now = nowEpochMillis()
            database.restTimerRecordDao().getActiveTimer(sessionId.value)?.let { activeTimer ->
                database.restTimerRecordDao().update(
                    activeTimer.copy(
                        stoppedAtEpochMillis = now,
                        isActive = false,
                    ),
                )
            }
            database.restTimerRecordDao().insert(
                RestTimerRecordEntity(
                    sessionId = sessionId.value,
                    sessionExerciseId = sessionExerciseId,
                    sourceSetRecordId = sourceSetRecordId,
                    durationSeconds = durationSeconds,
                    startedAtEpochMillis = now,
                    endsAtEpochMillis = now + durationSeconds * 1000L,
                ),
            )
        }
    }

    override suspend fun adjustRestTimer(
        sessionId: WorkoutSessionId,
        deltaSeconds: Int,
    ) {
        database.withTransaction {
            val activeTimer = database.restTimerRecordDao().getActiveTimer(sessionId.value) ?: return@withTransaction
            val now = nowEpochMillis()
            val remainingMillis = (activeTimer.endsAtEpochMillis - now).coerceAtLeast(0L)
            val adjustedMillis = (remainingMillis + deltaSeconds * 1000L).coerceAtLeast(0L)
            if (adjustedMillis == 0L) {
                database.restTimerRecordDao().update(
                    activeTimer.copy(
                        stoppedAtEpochMillis = now,
                        isActive = false,
                    ),
                )
            } else {
                database.restTimerRecordDao().update(
                    activeTimer.copy(
                        durationSeconds = (adjustedMillis / 1000L).toInt(),
                        startedAtEpochMillis = now,
                        endsAtEpochMillis = now + adjustedMillis,
                    ),
                )
            }
        }
    }

    override suspend fun skipRestTimer(sessionId: WorkoutSessionId) {
        database.withTransaction {
            val activeTimer = database.restTimerRecordDao().getActiveTimer(sessionId.value) ?: return@withTransaction
            database.restTimerRecordDao().update(
                activeTimer.copy(
                    stoppedAtEpochMillis = nowEpochMillis(),
                    isActive = false,
                ),
            )
        }
    }

    override suspend fun finishSession(sessionId: WorkoutSessionId): WorkoutSummary =
        database.withTransaction {
            database.workoutSessionDao().getSession(sessionId.value)
                ?: error("Workout session ${sessionId.value} does not exist.")
            database.restTimerRecordDao().getActiveTimer(sessionId.value)?.let { activeTimer ->
                database.restTimerRecordDao().update(
                    activeTimer.copy(
                        stoppedAtEpochMillis = nowEpochMillis(),
                        isActive = false,
                    ),
                )
            }
            recalculateSessionState(sessionId.value)

            val refreshedSession =
                database.workoutSessionDao().getSession(sessionId.value)
                    ?: error("Workout session ${sessionId.value} disappeared.")
            val sessionExercises = database.sessionExerciseDao().getExercisesForSession(sessionId.value)
            val setRecords = database.setRecordDao().getSetRecordsForSession(sessionId.value)
            val summary = buildSummary(session = refreshedSession, exercises = sessionExercises, setRecords = setRecords)

            database.workoutSessionDao().update(
                refreshedSession.copy(
                    status = WorkoutSessionStatus.COMPLETED.name,
                    completedAtEpochMillis = nowEpochMillis(),
                    completedSetCount = summary.completedSetCount,
                    completedExerciseCount = summary.completedExerciseCount,
                    skippedExerciseCount = summary.skippedExerciseCount,
                    totalVolumeKg = summary.totalVolumeKg,
                    estimatedCalories = summary.estimatedCalories,
                ),
            )
            database.personalRecordCandidateDao().deleteForSession(sessionId.value)
            if (summary.personalRecords.isNotEmpty()) {
                database.personalRecordCandidateDao().insertAll(
                    summary.personalRecords.map { record ->
                        PersonalRecordCandidateEntity(
                            sessionId = sessionId.value,
                            exerciseId = record.exerciseId.value,
                            exerciseName = record.exerciseName,
                            reason = record.reason,
                            valueLabel = record.valueLabel,
                        )
                    },
                )
            }
            syncQueueDao?.enqueue(
                entityType = SyncEntityType.WORKOUT_SUMMARY,
                entityId = sessionId.value.toString(),
                nowEpochMillis = nowEpochMillis(),
            )
            summary
        }

    override suspend fun abandonSession(sessionId: WorkoutSessionId) {
        database.withTransaction {
            val session = database.workoutSessionDao().getSession(sessionId.value) ?: return@withTransaction
            database.restTimerRecordDao().getActiveTimer(sessionId.value)?.let { activeTimer ->
                database.restTimerRecordDao().update(
                    activeTimer.copy(
                        stoppedAtEpochMillis = nowEpochMillis(),
                        isActive = false,
                    ),
                )
            }
            database.workoutSessionDao().update(
                session.copy(
                    status = WorkoutSessionStatus.ABANDONED.name,
                    abandonedAtEpochMillis = nowEpochMillis(),
                ),
            )
        }
    }

    private fun observeSessionInternal(sessionId: Long): Flow<WorkoutSession?> =
        combine(
            database.workoutSessionDao().observeSession(sessionId),
            database.sessionExerciseDao().observeExercisesForSession(sessionId),
            database.setRecordDao().observeSetRecordsForSession(sessionId),
            database.restTimerRecordDao().observeActiveTimer(sessionId),
            database.personalRecordCandidateDao().observeForSession(sessionId),
        ) { sessionEntity, sessionExercises, setRecords, activeTimer, personalRecords ->
            sessionEntity?.toDomain(
                exercises = sessionExercises,
                setRecords = setRecords,
                activeTimer = activeTimer,
                personalRecords = personalRecords,
            )
        }

    private fun observePlanExercisesForDay(dayOfWeek: PlanDayOfWeek): Flow<List<PlanExerciseEntity>> =
        flow {
            val weekStartDate = currentWeekStartDate()
            ensureWeekPlan(weekStartDate)
            emitAll(
                database.weeklyPlanDao().observeWeekByStartDate(weekStartDate.toString())
                    .flatMapLatest { entity ->
                        checkNotNull(entity) { "Current week plan should exist." }
                        database.planExerciseDao().observeExercisesForDay(entity.id, dayOfWeek.name)
                    },
            )
        }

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

    private suspend fun recalculateSessionState(sessionId: Long) {
        val session = database.workoutSessionDao().getSession(sessionId) ?: return
        val sessionExercises = database.sessionExerciseDao().getExercisesForSession(sessionId)
        if (sessionExercises.isEmpty()) {
            database.workoutSessionDao().update(session.copy(currentExerciseIndex = 0))
            return
        }

        val setRecordsByExercise = database.setRecordDao().getSetRecordsForSession(sessionId).groupBy(SetRecordEntity::sessionExerciseId)
        val firstUnfinishedIndex =
            sessionExercises.indexOfFirst { exercise ->
                exercise.status != SessionExerciseStatus.SKIPPED.name &&
                    setRecordsByExercise[exercise.id].orEmpty().any { it.status != SetRecordStatus.COMPLETED.name }
            }
        val currentExerciseIndex =
            when {
                firstUnfinishedIndex >= 0 -> firstUnfinishedIndex
                else -> sessionExercises.lastIndex
            }

        val updatedExercises =
            sessionExercises.mapIndexed { index, exercise ->
                if (exercise.status == SessionExerciseStatus.SKIPPED.name) {
                    exercise
                } else {
                    val exerciseSetRecords = setRecordsByExercise[exercise.id].orEmpty()
                    val allCompleted =
                        exerciseSetRecords.isNotEmpty() &&
                            exerciseSetRecords.all { it.status == SetRecordStatus.COMPLETED.name }
                    val nextStatus =
                        when {
                            allCompleted -> SessionExerciseStatus.COMPLETED
                            index == currentExerciseIndex &&
                                session.status == WorkoutSessionStatus.IN_PROGRESS.name -> {
                                SessionExerciseStatus.ACTIVE
                            }
                            else -> SessionExerciseStatus.PENDING
                        }
                    exercise.copy(status = nextStatus.name)
                }
            }

        database.sessionExerciseDao().updateAll(updatedExercises)
        database.workoutSessionDao().update(
            session.copy(
                currentExerciseIndex = currentExerciseIndex.coerceAtLeast(0),
            ),
        )
    }

    private suspend fun buildSummary(
        session: WorkoutSessionEntity,
        exercises: List<SessionExerciseEntity>,
        setRecords: List<SetRecordEntity>,
    ): WorkoutSummary {
        val completedSetRecords = setRecords.filter { it.status == SetRecordStatus.COMPLETED.name }
        val completedSetCount = completedSetRecords.size
        val completedExerciseCount = exercises.count { it.status == SessionExerciseStatus.COMPLETED.name }
        val skippedExerciseCount = exercises.count { it.status == SessionExerciseStatus.SKIPPED.name }
        val totalVolumeKg =
            completedSetRecords.sumOf { setRecord ->
                val actualWeight = setRecord.actualWeightKg ?: 0.0
                val actualReps = setRecord.actualReps ?: 0
                actualWeight * actualReps
            }
        val durationSeconds = ((nowEpochMillis() - session.startedAtEpochMillis) / 1000L).coerceAtLeast(0L)
        val estimatedCalories =
            database.userProfileDao().getUserProfile()?.weightKg?.let { weightKg ->
                ((durationSeconds / 60.0) * weightKg * ESTIMATED_CALORIES_FACTOR)
                    .roundToSingleDecimal()
            }

        val personalRecords = buildPersonalRecords(sessionId = session.id, exercises = exercises, setRecords = completedSetRecords)
        return WorkoutSummary(
            sessionId = WorkoutSessionId(session.id),
            durationSeconds = durationSeconds,
            completedSetCount = completedSetCount,
            completedExerciseCount = completedExerciseCount,
            skippedExerciseCount = skippedExerciseCount,
            totalVolumeKg = totalVolumeKg.roundToSingleDecimal(),
            estimatedCalories = estimatedCalories,
            personalRecords = personalRecords,
        )
    }

    private suspend fun buildPersonalRecords(
        sessionId: Long,
        exercises: List<SessionExerciseEntity>,
        setRecords: List<SetRecordEntity>,
    ): List<PersonalRecordCandidate> =
        exercises.mapNotNull { exercise ->
            val currentExerciseSets = setRecords.filter { it.sessionExerciseId == exercise.id }
            if (currentExerciseSets.isEmpty()) {
                return@mapNotNull null
            }

            val best = database.setRecordDao().getPersonalBest(exercise.exerciseId, sessionId)
            val currentMaxWeight = currentExerciseSets.maxOfOrNull { it.actualWeightKg ?: 0.0 } ?: 0.0
            val currentMaxReps = currentExerciseSets.maxOfOrNull { it.actualReps ?: 0 } ?: 0
            val currentMaxDuration = currentExerciseSets.maxOfOrNull { it.actualDurationSeconds ?: 0 } ?: 0

            when {
                currentMaxWeight > (best.maxWeightKg ?: 0.0) && currentMaxWeight > 0.0 ->
                    PersonalRecordCandidate(
                        exerciseId = ExerciseId(exercise.exerciseId),
                        exerciseName = exercise.exerciseName,
                        reason = "New top weight",
                        valueLabel = "${currentMaxWeight.roundToSingleDecimal()} kg",
                    )

                currentMaxReps > (best.maxReps ?: 0) && currentMaxReps > 0 ->
                    PersonalRecordCandidate(
                        exerciseId = ExerciseId(exercise.exerciseId),
                        exerciseName = exercise.exerciseName,
                        reason = "New top reps",
                        valueLabel = "$currentMaxReps reps",
                    )

                currentMaxDuration > (best.maxDurationSeconds ?: 0) && currentMaxDuration > 0 ->
                    PersonalRecordCandidate(
                        exerciseId = ExerciseId(exercise.exerciseId),
                        exerciseName = exercise.exerciseName,
                        reason = "New top duration",
                        valueLabel = "$currentMaxDuration s",
                    )

                else -> null
            }
        }

    private fun currentWeekStartDate(): LocalDate = LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private fun currentPlanDay(): PlanDayOfWeek = PlanDayOfWeek.from(LocalDate.now(clock).dayOfWeek)

    private fun nowEpochMillis(): Long = clock.instant().toEpochMilli()
}

private fun WorkoutSessionEntity.toDomain(
    exercises: List<SessionExerciseEntity>,
    setRecords: List<SetRecordEntity>,
    activeTimer: RestTimerRecordEntity?,
    personalRecords: List<PersonalRecordCandidateEntity>,
): WorkoutSession {
    val setRecordsByExercise = setRecords.groupBy(SetRecordEntity::sessionExerciseId)
    return WorkoutSession(
        id = WorkoutSessionId(id),
        sourceDayOfWeek = sourceDayOfWeek?.let(PlanDayOfWeek::valueOf),
        startedAtEpochMillis = startedAtEpochMillis,
        completedAtEpochMillis = completedAtEpochMillis,
        abandonedAtEpochMillis = abandonedAtEpochMillis,
        status = WorkoutSessionStatus.valueOf(status),
        currentExerciseIndex = currentExerciseIndex,
        exercises =
            exercises.map { exercise ->
                exercise.toDomain(setRecordsByExercise[exercise.id].orEmpty())
            },
        activeRestTimer = activeTimer?.toDomain(),
        summary =
            if (status == WorkoutSessionStatus.COMPLETED.name) {
                WorkoutSummary(
                    sessionId = WorkoutSessionId(id),
                    durationSeconds = (((completedAtEpochMillis ?: startedAtEpochMillis) - startedAtEpochMillis) / 1000L).coerceAtLeast(0L),
                    completedSetCount = completedSetCount ?: 0,
                    completedExerciseCount = completedExerciseCount ?: 0,
                    skippedExerciseCount = skippedExerciseCount ?: 0,
                    totalVolumeKg = totalVolumeKg ?: 0.0,
                    estimatedCalories = estimatedCalories,
                    personalRecords =
                        personalRecords.map { record ->
                            PersonalRecordCandidate(
                                exerciseId = ExerciseId(record.exerciseId),
                                exerciseName = record.exerciseName,
                                reason = record.reason,
                                valueLabel = record.valueLabel,
                            )
                        },
                )
            } else {
                null
            },
    )
}

private fun SessionExerciseEntity.toDomain(setRecords: List<SetRecordEntity>): SessionExercise =
    SessionExercise(
        id = id,
        exerciseId = ExerciseId(exerciseId),
        exerciseName = exerciseName,
        exerciseShortDescription = exerciseShortDescription,
        orderIndex = orderIndex,
        sourcePlanExerciseId = sourcePlanExerciseId,
        sourceWeekPlanId = sourceWeekPlanId,
        sourceDayOfWeek = sourceDayOfWeek?.let(PlanDayOfWeek::valueOf),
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
        status = SessionExerciseStatus.valueOf(status),
        setRecords = setRecords.map(SetRecordEntity::toDomain),
        wasReplaced = wasReplaced,
    )

private fun SetRecordEntity.toDomain(): SetRecord =
    SetRecord(
        id = id,
        setIndex = setIndex,
        targetType = PlanTargetType.valueOf(targetType),
        targetReps = targetReps,
        targetDurationSeconds = targetDurationSeconds,
        targetWeightKg = targetWeightKg,
        actualReps = actualReps,
        actualDurationSeconds = actualDurationSeconds,
        actualWeightKg = actualWeightKg,
        status = SetRecordStatus.valueOf(status),
        notes = notes,
        rpe = rpe,
        isExtraSet = isExtraSet,
        isWarmUpSet = isWarmUpSet,
    )

private fun RestTimerRecordEntity.toDomain(): RestTimerRecord =
    RestTimerRecord(
        id = id,
        sessionId = WorkoutSessionId(sessionId),
        sessionExerciseId = sessionExerciseId,
        sourceSetRecordId = sourceSetRecordId,
        durationSeconds = durationSeconds,
        startedAtEpochMillis = startedAtEpochMillis,
        endsAtEpochMillis = endsAtEpochMillis,
        stoppedAtEpochMillis = stoppedAtEpochMillis,
        isActive = isActive,
    )

private fun PlanExerciseEntity.toSessionEntity(
    sessionId: Long,
    sourceWeekPlanId: Long,
    sourceDayOfWeek: PlanDayOfWeek,
    status: SessionExerciseStatus,
): SessionExerciseEntity =
    SessionExerciseEntity(
        sessionId = sessionId,
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        exerciseShortDescription = exerciseShortDescription,
        orderIndex = orderIndex,
        sourcePlanExerciseId = id,
        setCount = setCount,
        targetType = targetType,
        targetReps = targetReps,
        targetDurationSeconds = targetDurationSeconds,
        weightKg = weightKg,
        restSeconds = restSeconds,
        notes = notes,
        warmUpSets = warmUpSets,
        progressiveOverload = progressiveOverload,
        sourceWeekPlanId = sourceWeekPlanId,
        sourceDayOfWeek = sourceDayOfWeek.name,
        status = status.name,
    )

private fun SessionExerciseEntity.buildInitialSetRecords(sessionExerciseId: Long): List<SetRecordEntity> {
    val totalSetCount = (setCount + warmUpSets).coerceAtLeast(1)
    return (0 until totalSetCount).map { setIndex ->
        val isWarmUpSet = setIndex < warmUpSets
        SetRecordEntity(
            sessionExerciseId = sessionExerciseId,
            setIndex = setIndex,
            targetType = targetType,
            targetReps = targetReps,
            targetDurationSeconds = targetDurationSeconds,
            targetWeightKg = if (isWarmUpSet) null else weightKg,
            status = SetRecordStatus.PLANNED.name,
            notes = "",
            isWarmUpSet = isWarmUpSet,
        )
    }
}

private fun Double.roundToSingleDecimal(): Double = (this * 10.0).roundToInt() / 10.0

private const val ESTIMATED_CALORIES_FACTOR: Double = 0.05
