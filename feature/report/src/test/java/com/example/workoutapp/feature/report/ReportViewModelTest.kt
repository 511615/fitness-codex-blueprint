package com.example.workoutapp.feature.report

import androidx.lifecycle.SavedStateHandle
import com.example.workoutapp.core.model.BodyWeightEntry
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseTrend
import com.example.workoutapp.core.model.ExerciseTrendMetric
import com.example.workoutapp.core.model.ExerciseTrendPoint
import com.example.workoutapp.core.model.MonthlySummary
import com.example.workoutapp.core.model.PersonalRecord
import com.example.workoutapp.core.model.ReportDayDetail
import com.example.workoutapp.core.model.ReportDayExerciseDetail
import com.example.workoutapp.core.model.ReportDayOverview
import com.example.workoutapp.core.model.ReportHighlight
import com.example.workoutapp.core.model.ReportRepository
import com.example.workoutapp.core.model.ReportTimeRange
import com.example.workoutapp.core.model.SessionExerciseStatus
import com.example.workoutapp.core.model.WeeklySummary
import com.example.workoutapp.core.model.WorkoutSessionId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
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
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModelTest {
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
    fun `maps repository flows into content state`() =
        runTest(testDispatcher) {
            val repository = FakeReportRepository()
            val viewModel = ReportViewModel(repository)
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()

            val state = viewModel.uiState.value
            assertTrue(state is ReportUiState.Content)
            state as ReportUiState.Content
            assertEquals(ExerciseId("squat"), state.selectedExerciseId)
            assertEquals(1, state.highlights.size)
            assertEquals(2, state.bodyWeightEntries.size)
            assertEquals(1, state.personalRecords.size)
            collectionJob.cancel()
        }

    @Test
    fun `emits error state when report source fails`() =
        runTest(testDispatcher) {
            val viewModel = ReportViewModel(FailingReportRepository())
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()

            assertTrue(viewModel.uiState.value is ReportUiState.Error)
            collectionJob.cancel()
        }

    @Test
    fun `day detail view model maps repository detail to content`() =
        runTest(testDispatcher) {
            val repository = FakeReportRepository()
            val viewModel =
                ReportDayDetailViewModel(
                    reportRepository = repository,
                    savedStateHandle =
                        SavedStateHandle(
                            mapOf("date" to "2026-04-07"),
                        ),
                )
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()

            assertTrue(viewModel.uiState.value is ReportDayDetailUiState.Content)
            collectionJob.cancel()
        }

    @Test
    fun `day detail view model maps null detail to empty`() =
        runTest(testDispatcher) {
            val repository = FakeReportRepository(dayDetail = null)
            val viewModel =
                ReportDayDetailViewModel(
                    reportRepository = repository,
                    savedStateHandle =
                        SavedStateHandle(
                            mapOf("date" to "2026-04-07"),
                        ),
                )
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()

            assertTrue(viewModel.uiState.value is ReportDayDetailUiState.Empty)
            collectionJob.cancel()
        }

    @Test
    fun `chart mapping helpers keep label order and values`() {
        val weeklyPoints = toWeeklyBarChartPoints(sampleWeeklySummary())
        val exercisePoints = toExerciseLineChartPoints(sampleExerciseTrend())
        val bodyWeightPoints = toBodyWeightLineChartPoints(sampleBodyWeightEntries())

        assertEquals(listOf("4/6", "4/7"), weeklyPoints.map { it.label })
        assertEquals(listOf(3.0, 2.0), weeklyPoints.map { it.value })
        assertEquals(listOf("3/31", "4/7"), exercisePoints.map { it.label })
        assertEquals(listOf(60.0, 70.0), exercisePoints.map { it.value })
        assertEquals(listOf("4/1", "4/8"), bodyWeightPoints.map { it.label })
        assertEquals(listOf(70.0, 68.8), bodyWeightPoints.map { it.value })
    }
}

private class FakeReportRepository(
    private val dayDetail: ReportDayDetail? = sampleDayDetail(),
) : ReportRepository {
    private val highlights = MutableStateFlow(listOf(ReportHighlight("Weekly", "2 / 4", "Summary")))
    private val weeklySummary = MutableStateFlow(sampleWeeklySummary())
    private val monthlySummary = MutableStateFlow(sampleMonthlySummary())
    private val exerciseTrends = MutableStateFlow(listOf(sampleExerciseTrend()))
    private val bodyWeightEntries = MutableStateFlow(sampleBodyWeightEntries())
    private val personalRecords = MutableStateFlow(samplePersonalRecords())

    override fun observeHighlights(): Flow<List<ReportHighlight>> = highlights

    override fun observeWeeklySummary(range: ReportTimeRange): Flow<WeeklySummary> = weeklySummary

    override fun observeMonthlySummary(range: ReportTimeRange): Flow<MonthlySummary> = monthlySummary

    override fun observeExerciseTrends(range: ReportTimeRange): Flow<List<ExerciseTrend>> = exerciseTrends

    override fun observeBodyWeightEntries(range: ReportTimeRange): Flow<List<BodyWeightEntry>> = bodyWeightEntries

    override fun observePersonalRecords(range: ReportTimeRange): Flow<List<PersonalRecord>> = personalRecords

    override fun observeReportDayDetail(date: LocalDate): Flow<ReportDayDetail?> = flowOf(dayDetail)

    override suspend fun addBodyWeightEntry(
        recordedAt: LocalDate,
        weightKg: Double,
    ): Long = 1L

    override suspend fun updateBodyWeightEntry(entry: BodyWeightEntry) = Unit
}

private class FailingReportRepository : ReportRepository {
    override fun observeHighlights(): Flow<List<ReportHighlight>> =
        flow {
            error("boom")
        }

    override fun observeWeeklySummary(range: ReportTimeRange): Flow<WeeklySummary> = flowOf(sampleWeeklySummary())

    override fun observeMonthlySummary(range: ReportTimeRange): Flow<MonthlySummary> = flowOf(sampleMonthlySummary())

    override fun observeExerciseTrends(range: ReportTimeRange): Flow<List<ExerciseTrend>> = flowOf(listOf(sampleExerciseTrend()))

    override fun observeBodyWeightEntries(range: ReportTimeRange): Flow<List<BodyWeightEntry>> = flowOf(sampleBodyWeightEntries())

    override fun observePersonalRecords(range: ReportTimeRange): Flow<List<PersonalRecord>> = flowOf(samplePersonalRecords())

    override fun observeReportDayDetail(date: LocalDate): Flow<ReportDayDetail?> = flowOf(sampleDayDetail())

    override suspend fun addBodyWeightEntry(
        recordedAt: LocalDate,
        weightKg: Double,
    ): Long = 1L

    override suspend fun updateBodyWeightEntry(entry: BodyWeightEntry) = Unit
}

private fun sampleWeeklySummary(): WeeklySummary =
    WeeklySummary(
        range = ReportTimeRange.CURRENT_WEEK,
        completedTrainingDays = 2,
        targetTrainingDays = 4,
        completionRate = 0.5f,
        totalDurationSeconds = 8_100L,
        totalVolumeKg = 675.0,
        longestStreakDays = 2,
        personalRecordCount = 1,
        totalWorkoutCount = 3,
        activeDays =
            listOf(
                ReportDayOverview(
                    date = LocalDate.of(2026, 4, 6),
                    completedWorkoutCount = 1,
                    completedExerciseCount = 3,
                    totalExerciseCount = 3,
                    skippedExerciseCount = 0,
                    totalDurationSeconds = 3_600L,
                    totalVolumeKg = 325.0,
                ),
                ReportDayOverview(
                    date = LocalDate.of(2026, 4, 7),
                    completedWorkoutCount = 2,
                    completedExerciseCount = 2,
                    totalExerciseCount = 3,
                    skippedExerciseCount = 1,
                    totalDurationSeconds = 4_500L,
                    totalVolumeKg = 350.0,
                ),
            ),
    )

private fun sampleMonthlySummary(): MonthlySummary =
    MonthlySummary(
        range = ReportTimeRange.CURRENT_MONTH,
        totalWorkoutCount = 4,
        activeDays = 3,
        activeWeeks = 2,
        totalDurationSeconds = 11_700L,
        totalVolumeKg = 975.0,
        personalRecordCount = 3,
        bodyWeightChangeKg = -1.2,
    )

private fun sampleExerciseTrend(): ExerciseTrend =
    ExerciseTrend(
        exerciseId = ExerciseId("squat"),
        exerciseName = "Squat",
        metric = ExerciseTrendMetric.WEIGHT_KG,
        points =
            listOf(
                ExerciseTrendPoint(date = LocalDate.of(2026, 3, 31), value = 60.0),
                ExerciseTrendPoint(date = LocalDate.of(2026, 4, 7), value = 70.0),
            ),
    )

private fun sampleBodyWeightEntries(): List<BodyWeightEntry> =
    listOf(
        BodyWeightEntry(id = 1L, recordedAt = LocalDate.of(2026, 4, 1), weightKg = 70.0),
        BodyWeightEntry(id = 2L, recordedAt = LocalDate.of(2026, 4, 8), weightKg = 68.8),
    )

private fun samplePersonalRecords(): List<PersonalRecord> =
    listOf(
        PersonalRecord(
            id = 1L,
            sessionId = WorkoutSessionId(4L),
            achievedAt = LocalDate.of(2026, 4, 7),
            exerciseId = ExerciseId("squat"),
            exerciseName = "Squat",
            reason = "New best",
            valueLabel = "70 kg",
        ),
    )

private fun sampleDayDetail(): ReportDayDetail =
    ReportDayDetail(
        date = LocalDate.of(2026, 4, 7),
        completedWorkoutCount = 2,
        completedExerciseCount = 3,
        totalExerciseCount = 4,
        skippedExerciseCount = 1,
        completedSetCount = 3,
        totalDurationSeconds = 4_500L,
        totalVolumeKg = 350.0,
        exercises =
            listOf(
                ReportDayExerciseDetail(
                    exerciseId = ExerciseId("squat"),
                    exerciseName = "Squat",
                    status = SessionExerciseStatus.COMPLETED,
                    completedSetCount = 1,
                    totalSetCount = 1,
                    skippedSetCount = 0,
                    totalVolumeKg = 350.0,
                ),
            ),
    )
