package com.example.workoutapp.core.model

import java.time.LocalDate

enum class ReportTimeRange {
    CURRENT_WEEK,
    LAST_4_WEEKS,
    CURRENT_MONTH,
    LAST_3_MONTHS,
    LAST_12_WEEKS,
    ALL_TIME,
}

enum class ExerciseTrendMetric {
    WEIGHT_KG,
    REPS,
    DURATION_SECONDS,
}

data class ReportHighlight(
    val title: String,
    val value: String,
    val subtitle: String,
)

data class VolumeStat(
    val label: String,
    val value: Double,
    val unit: String,
)

data class ReportDayOverview(
    val date: LocalDate,
    val completedWorkoutCount: Int,
    val completedExerciseCount: Int,
    val totalExerciseCount: Int,
    val skippedExerciseCount: Int,
    val totalDurationSeconds: Long,
    val totalVolumeKg: Double,
)

data class WeeklySummary(
    val range: ReportTimeRange,
    val completedTrainingDays: Int,
    val targetTrainingDays: Int,
    val completionRate: Float,
    val totalDurationSeconds: Long,
    val totalVolumeKg: Double,
    val longestStreakDays: Int,
    val personalRecordCount: Int,
    val totalWorkoutCount: Int,
    val activeDays: List<ReportDayOverview>,
    val highlights: List<ReportHighlight> = emptyList(),
)

data class MonthlySummary(
    val range: ReportTimeRange,
    val totalWorkoutCount: Int,
    val activeDays: Int,
    val activeWeeks: Int,
    val totalDurationSeconds: Long,
    val totalVolumeKg: Double,
    val personalRecordCount: Int,
    val bodyWeightChangeKg: Double? = null,
    val highlights: List<ReportHighlight> = emptyList(),
)

data class ExerciseTrendPoint(
    val date: LocalDate,
    val value: Double,
)

data class ExerciseTrend(
    val exerciseId: ExerciseId,
    val exerciseName: String,
    val metric: ExerciseTrendMetric,
    val points: List<ExerciseTrendPoint>,
)

data class BodyWeightEntry(
    val id: Long = 0L,
    val recordedAt: LocalDate,
    val weightKg: Double,
)

data class PersonalRecord(
    val id: Long = 0L,
    val sessionId: WorkoutSessionId,
    val achievedAt: LocalDate,
    val exerciseId: ExerciseId,
    val exerciseName: String,
    val reason: String,
    val valueLabel: String,
)

data class ReportDayExerciseDetail(
    val exerciseId: ExerciseId,
    val exerciseName: String,
    val status: SessionExerciseStatus,
    val completedSetCount: Int,
    val totalSetCount: Int,
    val skippedSetCount: Int,
    val totalVolumeKg: Double,
)

data class ReportDayDetail(
    val date: LocalDate,
    val completedWorkoutCount: Int,
    val completedExerciseCount: Int,
    val totalExerciseCount: Int,
    val skippedExerciseCount: Int,
    val completedSetCount: Int,
    val totalDurationSeconds: Long,
    val totalVolumeKg: Double,
    val exercises: List<ReportDayExerciseDetail>,
)
