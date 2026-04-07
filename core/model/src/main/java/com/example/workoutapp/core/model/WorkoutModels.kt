package com.example.workoutapp.core.model

@JvmInline
value class WorkoutSessionId(val value: Long)

enum class WorkoutSessionStatus {
    IN_PROGRESS,
    COMPLETED,
    ABANDONED,
}

enum class SessionExerciseStatus {
    PENDING,
    ACTIVE,
    COMPLETED,
    SKIPPED,
}

enum class SetRecordStatus {
    PLANNED,
    COMPLETED,
}

data class SetRecord(
    val id: Long = 0L,
    val setIndex: Int,
    val targetType: PlanTargetType,
    val targetReps: Int? = null,
    val targetDurationSeconds: Int? = null,
    val targetWeightKg: Double? = null,
    val actualReps: Int? = null,
    val actualDurationSeconds: Int? = null,
    val actualWeightKg: Double? = null,
    val status: SetRecordStatus = SetRecordStatus.PLANNED,
    val notes: String = "",
    val rpe: Int? = null,
    val isExtraSet: Boolean = false,
    val isWarmUpSet: Boolean = false,
)

data class SessionExercise(
    val id: Long = 0L,
    val exerciseId: ExerciseId,
    val exerciseName: String,
    val exerciseShortDescription: String,
    val orderIndex: Int,
    val sourcePlanExerciseId: Long? = null,
    val sourceWeekPlanId: Long? = null,
    val sourceDayOfWeek: PlanDayOfWeek? = null,
    val setScheme: PlanSetScheme,
    val status: SessionExerciseStatus = SessionExerciseStatus.PENDING,
    val setRecords: List<SetRecord> = emptyList(),
    val wasReplaced: Boolean = false,
)

data class RestTimerRecord(
    val id: Long = 0L,
    val sessionId: WorkoutSessionId,
    val sessionExerciseId: Long,
    val sourceSetRecordId: Long? = null,
    val durationSeconds: Int,
    val startedAtEpochMillis: Long,
    val endsAtEpochMillis: Long,
    val stoppedAtEpochMillis: Long? = null,
    val isActive: Boolean = true,
) {
    fun remainingSeconds(nowEpochMillis: Long): Int = ((endsAtEpochMillis - nowEpochMillis) / 1000L).toInt().coerceAtLeast(0)
}

data class PersonalRecordCandidate(
    val exerciseId: ExerciseId,
    val exerciseName: String,
    val reason: String,
    val valueLabel: String,
)

data class WorkoutSummary(
    val sessionId: WorkoutSessionId,
    val durationSeconds: Long,
    val completedSetCount: Int,
    val completedExerciseCount: Int,
    val skippedExerciseCount: Int,
    val totalVolumeKg: Double,
    val estimatedCalories: Double? = null,
    val personalRecords: List<PersonalRecordCandidate> = emptyList(),
)

data class WorkoutSession(
    val id: WorkoutSessionId,
    val sourceDayOfWeek: PlanDayOfWeek? = null,
    val startedAtEpochMillis: Long,
    val completedAtEpochMillis: Long? = null,
    val abandonedAtEpochMillis: Long? = null,
    val status: WorkoutSessionStatus,
    val currentExerciseIndex: Int,
    val exercises: List<SessionExercise>,
    val activeRestTimer: RestTimerRecord? = null,
    val summary: WorkoutSummary? = null,
) {
    val currentExercise: SessionExercise?
        get() = exercises.getOrNull(currentExerciseIndex)
}

data class TodayWorkoutEntry(
    val dayOfWeek: PlanDayOfWeek,
    val exerciseCount: Int,
    val firstExerciseName: String? = null,
    val activeSessionId: WorkoutSessionId? = null,
    val activeExerciseName: String? = null,
    val activeSessionStartedAtEpochMillis: Long? = null,
) {
    val hasPlan: Boolean
        get() = exerciseCount > 0

    val hasActiveSession: Boolean
        get() = activeSessionId != null
}
