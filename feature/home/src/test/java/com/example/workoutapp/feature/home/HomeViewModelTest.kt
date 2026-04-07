package com.example.workoutapp.feature.home

import com.example.workoutapp.core.model.BodyMetrics
import com.example.workoutapp.core.model.DietPreference
import com.example.workoutapp.core.model.EquipmentProfile
import com.example.workoutapp.core.model.GoalProfile
import com.example.workoutapp.core.model.NutritionOverview
import com.example.workoutapp.core.model.NutritionProfile
import com.example.workoutapp.core.model.NutritionRepository
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.TodayWorkoutEntry
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.UserProfile
import com.example.workoutapp.core.model.UserProfileRepository
import com.example.workoutapp.core.model.WorkoutSession
import com.example.workoutapp.core.model.WorkoutSessionId
import com.example.workoutapp.core.model.WorkoutSessionRepository
import com.example.workoutapp.core.model.WorkoutSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HomeViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `view model maps saved profile to content state`() =
        runTest(testDispatcher) {
            val viewModel =
                HomeViewModel(
                    userProfileRepository =
                        FakeUserProfileRepository(
                            UserProfile(
                                nickname = "Alex",
                                bodyMetrics = BodyMetrics(age = 26, heightCm = 175, weightKg = 68),
                                goalProfile =
                                    GoalProfile(
                                        trainingGoal = TrainingGoal.BUILD_MUSCLE,
                                        trainingLevel = TrainingLevel.BEGINNER,
                                        trainingDaysPerWeek = 3,
                                        sessionDurationMinutes = 60,
                                        trainingScene = TrainingScene.HOME,
                                    ),
                                equipmentProfile = EquipmentProfile(),
                                dietPreference = DietPreference(),
                                onboardingCompletedAtEpochMillis = 1L,
                            ),
                        ),
                    workoutSessionRepository = FakeWorkoutSessionRepository(),
                    nutritionRepository = FakeNutritionRepository(),
                )
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()

            assertTrue(viewModel.uiState.value is HomeUiState.Content)
            collectionJob.cancel()
        }
}

private class FakeUserProfileRepository(
    profile: UserProfile?,
) : UserProfileRepository {
    override val userProfile: Flow<UserProfile?> = MutableStateFlow(profile)

    override suspend fun saveUserProfile(userProfile: UserProfile) = Unit

    override suspend fun clearUserProfile() = Unit
}

private class FakeWorkoutSessionRepository : WorkoutSessionRepository {
    override fun observeTodayWorkoutEntry(): Flow<TodayWorkoutEntry> =
        flowOf(
            TodayWorkoutEntry(
                dayOfWeek = PlanDayOfWeek.MONDAY,
                exerciseCount = 3,
                firstExerciseName = "Push-Up",
            ),
        )

    override fun observeActiveSession(): Flow<WorkoutSession?> = flowOf(null)

    override fun observeSession(sessionId: WorkoutSessionId): Flow<WorkoutSession?> = flowOf(null)

    override suspend fun startSessionFromPlanDay(dayOfWeek: PlanDayOfWeek): WorkoutSessionId = WorkoutSessionId(1L)

    override suspend fun resumeOrStartToday(): WorkoutSessionId? = WorkoutSessionId(1L)

    override suspend fun updateSetRecord(
        sessionExerciseId: Long,
        setRecord: com.example.workoutapp.core.model.SetRecord,
    ) = Unit

    override suspend fun addExtraSet(sessionExerciseId: Long): Long = 1L

    override suspend fun skipExercise(sessionExerciseId: Long) = Unit

    override suspend fun replaceExercise(
        sessionExerciseId: Long,
        exerciseId: com.example.workoutapp.core.model.ExerciseId,
    ) = Unit

    override suspend fun startRestTimer(
        sessionId: WorkoutSessionId,
        sessionExerciseId: Long,
        sourceSetRecordId: Long?,
        durationSeconds: Int,
    ) = Unit

    override suspend fun adjustRestTimer(
        sessionId: WorkoutSessionId,
        deltaSeconds: Int,
    ) = Unit

    override suspend fun skipRestTimer(sessionId: WorkoutSessionId) = Unit

    override suspend fun finishSession(sessionId: WorkoutSessionId): WorkoutSummary =
        WorkoutSummary(
            sessionId = sessionId,
            durationSeconds = 60L,
            completedSetCount = 1,
            completedExerciseCount = 1,
            skippedExerciseCount = 0,
            totalVolumeKg = 0.0,
        )

    override suspend fun abandonSession(sessionId: WorkoutSessionId) = Unit
}

private class FakeNutritionRepository : NutritionRepository {
    override fun observeNutritionOverview(): Flow<NutritionOverview?> =
        flowOf(
            NutritionOverview(
                profile = NutritionProfile(),
                calorieTarget =
                    com.example.workoutapp.core.model.CalorieTarget(
                        recommendedCalories = 2100,
                        maintenanceCalories = 1900,
                        activityFactor = 1.5,
                        goalAdjustmentCalories = 200,
                        floorCalories = 1600,
                    ),
                macroTarget =
                    com.example.workoutapp.core.model.MacroTarget(
                        proteinGrams = 140,
                        carbohydrateGrams = 220,
                        fatGrams = 60,
                        proteinGramsPerKg = 2.0,
                        fatGramsPerKg = 0.8,
                    ),
                mealSuggestions = emptyList(),
                foodSwaps = emptyList(),
                workoutNutritionTips = emptyList(),
            ),
        )

    override fun observeNutritionProfile(): Flow<NutritionProfile?> = flowOf(NutritionProfile())

    override suspend fun updateNutritionProfile(profile: NutritionProfile) = Unit
}
