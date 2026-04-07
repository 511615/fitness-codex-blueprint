package com.example.workoutapp.feature.nutrition

import com.example.workoutapp.core.model.CalorieTarget
import com.example.workoutapp.core.model.FoodSwap
import com.example.workoutapp.core.model.MacroTarget
import com.example.workoutapp.core.model.MealSlot
import com.example.workoutapp.core.model.MealSuggestion
import com.example.workoutapp.core.model.NutritionOverview
import com.example.workoutapp.core.model.NutritionProfile
import com.example.workoutapp.core.model.NutritionRepository
import com.example.workoutapp.core.model.WorkoutNutritionTip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NutritionViewModelTest {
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
    fun `maps repository overview into content state`() =
        runTest(testDispatcher) {
            val repository = FakeNutritionRepository()
            val viewModel = NutritionViewModel(repository)
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()

            assertTrue(viewModel.uiState.value is NutritionUiState.Content)
            collectionJob.cancel()
        }

    @Test
    fun `save profile delegates to repository and keeps latest profile`() =
        runTest(testDispatcher) {
            val repository = FakeNutritionRepository()
            val viewModel = NutritionViewModel(repository)
            val updatedProfile =
                NutritionProfile(
                    mealsPerDay = 4,
                    avoidanceNotes = "milk",
                )

            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            viewModel.saveProfile(updatedProfile)
            testDispatcher.scheduler.runCurrent()

            assertEquals(updatedProfile.mealsPerDay, repository.profile.value?.mealsPerDay)
            assertEquals(updatedProfile.avoidanceNotes, repository.profile.value?.avoidanceNotes)
            collectionJob.cancel()
        }
}

private class FakeNutritionRepository : NutritionRepository {
    val profile = MutableStateFlow<NutritionProfile?>(NutritionProfile())
    private val overview =
        MutableStateFlow(
            NutritionOverview(
                profile = NutritionProfile(),
                calorieTarget =
                    CalorieTarget(
                        recommendedCalories = 2100,
                        maintenanceCalories = 1900,
                        activityFactor = 1.5,
                        goalAdjustmentCalories = 200,
                        floorCalories = 1600,
                    ),
                macroTarget =
                    MacroTarget(
                        proteinGrams = 140,
                        carbohydrateGrams = 220,
                        fatGrams = 60,
                        proteinGramsPerKg = 2.0,
                        fatGramsPerKg = 0.8,
                    ),
                mealSuggestions = listOf(MealSuggestion(id = "meal_breakfast_protein_oats", slot = MealSlot.BREAKFAST)),
                foodSwaps = listOf(FoodSwap(id = "swap_lean_protein")),
                workoutNutritionTips =
                    listOf(
                        WorkoutNutritionTip(
                            id = "tip_pre_workout_light_carbs",
                            slot = MealSlot.PRE_WORKOUT,
                        ),
                    ),
            ),
        )

    override fun observeNutritionOverview(): Flow<NutritionOverview?> = overview

    override fun observeNutritionProfile(): Flow<NutritionProfile?> = profile

    override suspend fun updateNutritionProfile(profile: NutritionProfile) {
        this.profile.value = profile
        overview.value = overview.value.copy(profile = profile)
    }
}
