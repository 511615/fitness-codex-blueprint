package com.example.workoutapp.feature.planner

import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseLoadSuggestion
import com.example.workoutapp.core.model.PlanDay
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.PlanExercise
import com.example.workoutapp.core.model.PlanSetScheme
import com.example.workoutapp.core.model.PlannerRepository
import com.example.workoutapp.core.model.ProgramTemplate
import com.example.workoutapp.core.model.TodayPlanSummary
import com.example.workoutapp.core.model.WeeklyPlan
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
import java.time.LocalDate

class WeeklyPlannerViewModelTest {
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
    fun `maps planned week to content state`() =
        runTest(testDispatcher) {
            val viewModel =
                WeeklyPlannerViewModel(
                    plannerRepository =
                        FakePlannerRepository(
                            WeeklyPlan(
                                id = 1L,
                                weekStartDate = LocalDate.of(2026, 4, 6),
                                days =
                                    PlanDayOfWeek.entries.map { day ->
                                        if (day == PlanDayOfWeek.MONDAY) {
                                            PlanDay(
                                                dayOfWeek = day,
                                                exercises =
                                                    listOf(
                                                        PlanExercise(
                                                            id = 1L,
                                                            exerciseId = ExerciseId("push_up"),
                                                            exerciseName = "Push-Up",
                                                            exerciseShortDescription = "Press",
                                                            orderIndex = 0,
                                                            setScheme = PlanSetScheme(),
                                                        ),
                                                    ),
                                            )
                                        } else {
                                            PlanDay(dayOfWeek = day)
                                        }
                                    },
                            ),
                        ),
                )
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()

            assertTrue(viewModel.uiState.value is WeeklyPlannerUiState.Content)
            collectionJob.cancel()
        }
}

private class FakePlannerRepository(
    weeklyPlan: WeeklyPlan,
) : PlannerRepository {
    private val currentWeek = MutableStateFlow(weeklyPlan)

    override fun observeCurrentWeekPlan(): Flow<WeeklyPlan> = currentWeek

    override fun observeDayPlan(dayOfWeek: PlanDayOfWeek): Flow<PlanDay> =
        flowOf(currentWeek.value.days.first { it.dayOfWeek == dayOfWeek })

    override suspend fun addExerciseToDay(
        dayOfWeek: PlanDayOfWeek,
        exerciseId: ExerciseId,
        exerciseName: String,
        exerciseShortDescription: String,
        setScheme: PlanSetScheme,
    ): Long = 1L

    override suspend fun updatePlanExercise(
        dayOfWeek: PlanDayOfWeek,
        planExercise: PlanExercise,
    ) = Unit

    override suspend fun removePlanExercise(planExerciseId: Long) = Unit

    override suspend fun reorderPlanExercise(
        dayOfWeek: PlanDayOfWeek,
        planExerciseId: Long,
        targetIndex: Int,
    ) = Unit

    override suspend fun movePlanExercise(
        planExerciseId: Long,
        targetDayOfWeek: PlanDayOfWeek,
    ) = Unit

    override suspend fun copyPlanExercise(
        planExerciseId: Long,
        targetDayOfWeek: PlanDayOfWeek,
    ): Long = 1L

    override suspend fun saveTemplate(name: String): Long = 1L

    override fun observeTemplates(): Flow<List<ProgramTemplate>> = flowOf(emptyList())

    override suspend fun applyTemplate(templateId: Long) = Unit

    override suspend fun copyCurrentWeekToNextWeek() = Unit

    override fun observeTodayPlanSummary(): Flow<TodayPlanSummary> =
        flowOf(
            TodayPlanSummary(
                dayOfWeek = PlanDayOfWeek.MONDAY,
                exerciseCount = 1,
                firstExerciseName = "Push-Up",
            ),
        )

    override fun observeLoadSuggestion(exerciseId: ExerciseId): Flow<ExerciseLoadSuggestion?> = flowOf(null)
}
