package com.example.workoutapp.core.model

import java.time.DayOfWeek
import java.time.LocalDate

enum class PlanDayOfWeek(val dayOfWeek: DayOfWeek) {
    MONDAY(DayOfWeek.MONDAY),
    TUESDAY(DayOfWeek.TUESDAY),
    WEDNESDAY(DayOfWeek.WEDNESDAY),
    THURSDAY(DayOfWeek.THURSDAY),
    FRIDAY(DayOfWeek.FRIDAY),
    SATURDAY(DayOfWeek.SATURDAY),
    SUNDAY(DayOfWeek.SUNDAY),
    ;

    companion object {
        fun from(dayOfWeek: DayOfWeek): PlanDayOfWeek = entries.first { it.dayOfWeek == dayOfWeek }
    }
}

enum class PlanTargetType {
    REPS,
    DURATION_SECONDS,
}

data class PlanSetScheme(
    val setCount: Int = 3,
    val targetType: PlanTargetType = PlanTargetType.REPS,
    val targetReps: Int? = 10,
    val targetDurationSeconds: Int? = null,
    val weightKg: Double? = null,
    val restSeconds: Int? = 60,
    val notes: String = "",
    val warmUpSets: Int = 0,
    val progressiveOverload: Boolean = false,
)

data class PlanExercise(
    val id: Long = 0L,
    val exerciseId: ExerciseId,
    val exerciseName: String,
    val exerciseShortDescription: String,
    val orderIndex: Int,
    val setScheme: PlanSetScheme,
)

data class PlanDay(
    val dayOfWeek: PlanDayOfWeek,
    val exercises: List<PlanExercise> = emptyList(),
) {
    val isRestDay: Boolean
        get() = exercises.isEmpty()
}

data class WeeklyPlan(
    val id: Long,
    val weekStartDate: LocalDate,
    val days: List<PlanDay>,
)

data class ProgramTemplate(
    val id: Long,
    val name: String,
    val description: String = "",
    val days: List<PlanDay>,
    val createdAtEpochMillis: Long,
    val isBuiltIn: Boolean = false,
)

data class ExerciseLoadSuggestion(
    val exerciseId: ExerciseId,
    val suggestedWeightKg: Double? = null,
    val note: String? = null,
)

data class TodayPlanSummary(
    val dayOfWeek: PlanDayOfWeek,
    val exerciseCount: Int,
    val firstExerciseName: String? = null,
) {
    val isRestDay: Boolean
        get() = exerciseCount == 0
}
