package com.example.workoutapp.core.model

import android.net.Uri
import kotlinx.coroutines.flow.Flow

interface UserProfileRepository {
    val userProfile: Flow<UserProfile?>

    suspend fun saveUserProfile(userProfile: UserProfile)

    suspend fun clearUserProfile()
}

interface OnboardingDraftRepository {
    val onboardingDraft: Flow<OnboardingDraft?>

    suspend fun saveDraft(draft: OnboardingDraft)

    suspend fun clearDraft()
}

interface ExerciseLibraryRepository {
    fun observeLibrary(query: ExerciseQuery): Flow<List<Exercise>>

    fun observeExerciseDetail(exerciseId: ExerciseId): Flow<Exercise?>

    suspend fun toggleFavorite(exerciseId: ExerciseId)

    suspend fun markRecentlyUsed(exerciseId: ExerciseId)

    suspend fun seedIfNeeded()
}

interface FoodLibraryRepository {
    fun observeLibrary(query: FoodQuery): Flow<List<FoodItem>>

    fun observeFoodDetail(foodId: FoodId): Flow<FoodItem?>

    fun observeSavedMeals(): Flow<List<SavedMeal>>

    fun observeSavedMeal(mealId: Long): Flow<SavedMeal?>

    suspend fun toggleFavorite(foodId: FoodId)

    suspend fun saveMeal(
        mealId: Long?,
        name: String,
        items: List<SavedMealItem>,
    ): Long

    suspend fun deleteMeal(mealId: Long)

    suspend fun seedIfNeeded()
}

interface PlannerRepository {
    fun observeCurrentWeekPlan(): Flow<WeeklyPlan>

    fun observeDayPlan(dayOfWeek: PlanDayOfWeek): Flow<PlanDay>

    suspend fun addExerciseToDay(
        dayOfWeek: PlanDayOfWeek,
        exerciseId: ExerciseId,
        exerciseName: String,
        exerciseShortDescription: String,
        setScheme: PlanSetScheme,
    ): Long

    suspend fun updatePlanExercise(
        dayOfWeek: PlanDayOfWeek,
        planExercise: PlanExercise,
    )

    suspend fun removePlanExercise(planExerciseId: Long)

    suspend fun reorderPlanExercise(
        dayOfWeek: PlanDayOfWeek,
        planExerciseId: Long,
        targetIndex: Int,
    )

    suspend fun movePlanExercise(
        planExerciseId: Long,
        targetDayOfWeek: PlanDayOfWeek,
    )

    suspend fun copyPlanExercise(
        planExerciseId: Long,
        targetDayOfWeek: PlanDayOfWeek,
    ): Long

    suspend fun saveTemplate(name: String): Long

    fun observeTemplates(): Flow<List<ProgramTemplate>>

    suspend fun applyTemplate(templateId: Long)

    suspend fun copyCurrentWeekToNextWeek()

    fun observeTodayPlanSummary(): Flow<TodayPlanSummary>

    fun observeLoadSuggestion(exerciseId: ExerciseId): Flow<ExerciseLoadSuggestion?>
}

interface WorkoutSessionRepository {
    fun observeTodayWorkoutEntry(): Flow<TodayWorkoutEntry>

    fun observeActiveSession(): Flow<WorkoutSession?>

    fun observeSession(sessionId: WorkoutSessionId): Flow<WorkoutSession?>

    suspend fun startSessionFromPlanDay(dayOfWeek: PlanDayOfWeek): WorkoutSessionId

    suspend fun resumeOrStartToday(): WorkoutSessionId?

    suspend fun updateSetRecord(
        sessionExerciseId: Long,
        setRecord: SetRecord,
    )

    suspend fun addExtraSet(sessionExerciseId: Long): Long

    suspend fun skipExercise(sessionExerciseId: Long)

    suspend fun replaceExercise(
        sessionExerciseId: Long,
        exerciseId: ExerciseId,
    )

    suspend fun startRestTimer(
        sessionId: WorkoutSessionId,
        sessionExerciseId: Long,
        sourceSetRecordId: Long?,
        durationSeconds: Int,
    )

    suspend fun adjustRestTimer(
        sessionId: WorkoutSessionId,
        deltaSeconds: Int,
    )

    suspend fun skipRestTimer(sessionId: WorkoutSessionId)

    suspend fun finishSession(sessionId: WorkoutSessionId): WorkoutSummary

    suspend fun abandonSession(sessionId: WorkoutSessionId)
}

interface ReportRepository {
    fun observeHighlights(): Flow<List<ReportHighlight>>

    fun observeWeeklySummary(range: ReportTimeRange): Flow<WeeklySummary>

    fun observeMonthlySummary(range: ReportTimeRange): Flow<MonthlySummary>

    fun observeExerciseTrends(range: ReportTimeRange): Flow<List<ExerciseTrend>>

    fun observeBodyWeightEntries(range: ReportTimeRange): Flow<List<BodyWeightEntry>>

    fun observePersonalRecords(range: ReportTimeRange): Flow<List<PersonalRecord>>

    fun observeReportDayDetail(date: java.time.LocalDate): Flow<ReportDayDetail?>

    suspend fun addBodyWeightEntry(
        recordedAt: java.time.LocalDate,
        weightKg: Double,
    ): Long

    suspend fun updateBodyWeightEntry(entry: BodyWeightEntry)
}

interface NutritionRepository {
    fun observeNutritionOverview(): Flow<NutritionOverview?>

    fun observeNutritionProfile(): Flow<NutritionProfile?>

    suspend fun updateNutritionProfile(profile: NutritionProfile)
}

interface DataAndDeviceRepository {
    fun observeSnapshot(): Flow<DataAndDeviceSnapshot>

    fun requiredHealthPermissions(): Set<String>

    suspend fun refreshHealthDataPreview()

    suspend fun refreshNotificationPermissionStatus()

    suspend fun requestSync()

    suspend fun retryFailedSync()

    suspend fun exportData(destination: Uri): ExportJob
}
