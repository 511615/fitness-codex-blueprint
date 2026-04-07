package com.example.workoutapp.feature.workout

import androidx.lifecycle.SavedStateHandle
import com.example.workoutapp.core.model.Exercise
import com.example.workoutapp.core.model.ExerciseDefaultRecommendation
import com.example.workoutapp.core.model.ExerciseDifficulty
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseLibraryRepository
import com.example.workoutapp.core.model.ExerciseMedia
import com.example.workoutapp.core.model.ExercisePattern
import com.example.workoutapp.core.model.ExerciseQuery
import com.example.workoutapp.core.model.ExerciseTag
import com.example.workoutapp.core.model.MuscleGroup
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.PlanSetScheme
import com.example.workoutapp.core.model.PlanTargetType
import com.example.workoutapp.core.model.RestTimerRecord
import com.example.workoutapp.core.model.SessionExercise
import com.example.workoutapp.core.model.SessionExerciseStatus
import com.example.workoutapp.core.model.SetRecord
import com.example.workoutapp.core.model.SetRecordStatus
import com.example.workoutapp.core.model.TodayWorkoutEntry
import com.example.workoutapp.core.model.TrainingSceneTag
import com.example.workoutapp.core.model.WorkoutSession
import com.example.workoutapp.core.model.WorkoutSessionId
import com.example.workoutapp.core.model.WorkoutSessionRepository
import com.example.workoutapp.core.model.WorkoutSessionStatus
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WorkoutViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun `today hub maps empty workout entry to empty state`() =
        runTest(testDispatcher) {
            val viewModel =
                TodayWorkoutHubViewModel(
                    repository =
                        FakeWorkoutSessionRepository(
                            todayWorkoutEntry =
                                TodayWorkoutEntry(
                                    dayOfWeek = PlanDayOfWeek.MONDAY,
                                    exerciseCount = 0,
                                ),
                            session = null,
                        ),
                )
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()

            assertTrue(viewModel.uiState.value is TodayWorkoutHubUiState.Empty)
            collectionJob.cancel()
        }

    @Test
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun `completing a set persists record and starts rest timer`() =
        runTest(testDispatcher) {
            val fakeRepository =
                FakeWorkoutSessionRepository(
                    todayWorkoutEntry =
                        TodayWorkoutEntry(
                            dayOfWeek = PlanDayOfWeek.MONDAY,
                            exerciseCount = 1,
                            firstExerciseName = "Push-Up",
                        ),
                    session = previewSession(),
                )
            val viewModel =
                WorkoutSessionViewModel(
                    workoutSessionRepository = fakeRepository,
                    exerciseLibraryRepository = FakeExerciseLibraryRepository(),
                    savedStateHandle = SavedStateHandle(),
                )
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()

            viewModel.completeSet(
                sessionExerciseId = 1L,
                setRecordId = 1L,
                actualValue = "12",
                actualWeight = "",
                notes = "solid",
                rpe = "8",
            )
            testDispatcher.scheduler.runCurrent()

            assertEquals(SetRecordStatus.COMPLETED, fakeRepository.updatedSetRecord?.status)
            assertEquals(60, fakeRepository.startedRestDurationSeconds)
            collectionJob.cancel()
        }
}

private class FakeWorkoutSessionRepository(
    todayWorkoutEntry: TodayWorkoutEntry,
    session: WorkoutSession?,
) : WorkoutSessionRepository {
    private val todayWorkoutEntryFlow = MutableStateFlow(todayWorkoutEntry)
    private val activeSessionFlow = MutableStateFlow(session)
    private val sessionFlow = MutableStateFlow(session)

    var updatedSetRecord: SetRecord? = null
    var startedRestDurationSeconds: Int? = null

    override fun observeTodayWorkoutEntry(): Flow<TodayWorkoutEntry> = todayWorkoutEntryFlow

    override fun observeActiveSession(): Flow<WorkoutSession?> = activeSessionFlow

    override fun observeSession(sessionId: WorkoutSessionId): Flow<WorkoutSession?> = sessionFlow

    override suspend fun startSessionFromPlanDay(dayOfWeek: PlanDayOfWeek): WorkoutSessionId = WorkoutSessionId(1L)

    override suspend fun resumeOrStartToday(): WorkoutSessionId? = sessionFlow.value?.id

    override suspend fun updateSetRecord(
        sessionExerciseId: Long,
        setRecord: SetRecord,
    ) {
        updatedSetRecord = setRecord
        val currentSession = sessionFlow.value ?: return
        sessionFlow.value =
            currentSession.copy(
                exercises =
                    currentSession.exercises.map { exercise ->
                        if (exercise.id == sessionExerciseId) {
                            exercise.copy(
                                setRecords =
                                    exercise.setRecords.map { existing ->
                                        if (existing.id == setRecord.id) {
                                            setRecord
                                        } else {
                                            existing
                                        }
                                    },
                            )
                        } else {
                            exercise
                        }
                    },
            )
    }

    override suspend fun addExtraSet(sessionExerciseId: Long): Long = 2L

    override suspend fun skipExercise(sessionExerciseId: Long) = Unit

    override suspend fun replaceExercise(
        sessionExerciseId: Long,
        exerciseId: ExerciseId,
    ) = Unit

    override suspend fun startRestTimer(
        sessionId: WorkoutSessionId,
        sessionExerciseId: Long,
        sourceSetRecordId: Long?,
        durationSeconds: Int,
    ) {
        startedRestDurationSeconds = durationSeconds
    }

    override suspend fun adjustRestTimer(
        sessionId: WorkoutSessionId,
        deltaSeconds: Int,
    ) = Unit

    override suspend fun skipRestTimer(sessionId: WorkoutSessionId) = Unit

    override suspend fun finishSession(sessionId: WorkoutSessionId): WorkoutSummary =
        WorkoutSummary(
            sessionId = sessionId,
            durationSeconds = 120L,
            completedSetCount = 1,
            completedExerciseCount = 1,
            skippedExerciseCount = 0,
            totalVolumeKg = 0.0,
        )

    override suspend fun abandonSession(sessionId: WorkoutSessionId) = Unit
}

private class FakeExerciseLibraryRepository : ExerciseLibraryRepository {
    override fun observeLibrary(query: ExerciseQuery): Flow<List<Exercise>> = flowOf(listOf(previewExercise()))

    override fun observeExerciseDetail(exerciseId: ExerciseId): Flow<Exercise?> = flowOf(previewExercise())

    override suspend fun toggleFavorite(exerciseId: ExerciseId) = Unit

    override suspend fun markRecentlyUsed(exerciseId: ExerciseId) = Unit

    override suspend fun seedIfNeeded() = Unit
}

private fun previewSession(): WorkoutSession =
    WorkoutSession(
        id = WorkoutSessionId(1L),
        sourceDayOfWeek = PlanDayOfWeek.MONDAY,
        startedAtEpochMillis = 1L,
        status = WorkoutSessionStatus.IN_PROGRESS,
        currentExerciseIndex = 0,
        exercises =
            listOf(
                SessionExercise(
                    id = 1L,
                    exerciseId = ExerciseId("push_up"),
                    exerciseName = "Push-Up",
                    exerciseShortDescription = "Chest focus",
                    orderIndex = 0,
                    setScheme = PlanSetScheme(setCount = 3, targetType = PlanTargetType.REPS, targetReps = 12, restSeconds = 60),
                    status = SessionExerciseStatus.ACTIVE,
                    setRecords =
                        listOf(
                            SetRecord(
                                id = 1L,
                                setIndex = 0,
                                targetType = PlanTargetType.REPS,
                                targetReps = 12,
                            ),
                        ),
                ),
            ),
        activeRestTimer =
            RestTimerRecord(
                id = 1L,
                sessionId = WorkoutSessionId(1L),
                sessionExerciseId = 1L,
                durationSeconds = 60,
                startedAtEpochMillis = 1L,
                endsAtEpochMillis = 61_000L,
                isActive = false,
            ),
    )

private fun previewExercise(): Exercise =
    Exercise(
        id = ExerciseId("push_up"),
        name = "Push-Up",
        shortDescription = "Chest focus",
        primaryMuscleGroups = listOf(MuscleGroup.CHEST),
        equipmentTypes = emptyList(),
        difficulty = ExerciseDifficulty.BEGINNER,
        pattern = ExercisePattern.PUSH,
        trainingScenes = listOf(TrainingSceneTag.HOME),
        tags = listOf(ExerciseTag.STRENGTH),
        media = ExerciseMedia(placeholderLabel = "Preview"),
        steps = listOf("Step 1"),
        breathing = "Steady",
        commonMistakes = listOf("Rush"),
        defaultRecommendation = ExerciseDefaultRecommendation(sets = 3, reps = "12", restSeconds = 60),
    )
