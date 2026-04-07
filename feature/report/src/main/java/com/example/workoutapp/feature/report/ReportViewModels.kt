package com.example.workoutapp.feature.report

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.common.error.AppError
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.model.AppRoute
import com.example.workoutapp.core.model.BodyWeightEntry
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseTrend
import com.example.workoutapp.core.model.MonthlySummary
import com.example.workoutapp.core.model.PersonalRecord
import com.example.workoutapp.core.model.ReportDayDetail
import com.example.workoutapp.core.model.ReportHighlight
import com.example.workoutapp.core.model.ReportRepository
import com.example.workoutapp.core.model.ReportTimeRange
import com.example.workoutapp.core.model.WeeklySummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

sealed interface ReportUiState {
    data object Loading : ReportUiState

    data object Empty : ReportUiState

    data class Error(val error: AppError) : ReportUiState

    data class Content(
        val highlights: List<ReportHighlight>,
        val weeklyRange: ReportTimeRange,
        val weeklySummary: WeeklySummary,
        val monthlyRange: ReportTimeRange,
        val monthlySummary: MonthlySummary,
        val exerciseRange: ReportTimeRange,
        val exerciseTrends: List<ExerciseTrend>,
        val selectedExerciseId: ExerciseId?,
        val bodyWeightRange: ReportTimeRange,
        val bodyWeightEntries: List<BodyWeightEntry>,
        val personalRecords: List<PersonalRecord>,
        val bodyWeightEditorEntry: BodyWeightEntry? = null,
        val isSavingBodyWeight: Boolean = false,
    ) : ReportUiState
}

sealed interface ReportDayDetailUiState {
    data object Loading : ReportDayDetailUiState

    data object Empty : ReportDayDetailUiState

    data class Error(val error: AppError) : ReportDayDetailUiState

    data class Content(val detail: ReportDayDetail) : ReportDayDetailUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportViewModel
    @Inject
    constructor(
        private val reportRepository: ReportRepository,
    ) : ViewModel() {
        private val weeklyRange = MutableStateFlow(ReportTimeRange.CURRENT_WEEK)
        private val monthlyRange = MutableStateFlow(ReportTimeRange.CURRENT_MONTH)
        private val exerciseRange = MutableStateFlow(ReportTimeRange.LAST_12_WEEKS)
        private val bodyWeightRange = MutableStateFlow(ReportTimeRange.LAST_12_WEEKS)
        private val selectedExerciseId = MutableStateFlow<ExerciseId?>(null)
        private val bodyWeightEditorEntry = MutableStateFlow<BodyWeightEntry?>(null)
        private val isSavingBodyWeight = MutableStateFlow(false)

        private val highlightsFlow = reportRepository.observeHighlights()
        private val weeklySummaryFlow = weeklyRange.flatMapLatest(reportRepository::observeWeeklySummary)
        private val monthlySummaryFlow = monthlyRange.flatMapLatest(reportRepository::observeMonthlySummary)
        private val exerciseTrendsFlow = exerciseRange.flatMapLatest(reportRepository::observeExerciseTrends)
        private val bodyWeightEntriesFlow = bodyWeightRange.flatMapLatest(reportRepository::observeBodyWeightEntries)
        private val personalRecordsFlow = reportRepository.observePersonalRecords(ReportTimeRange.ALL_TIME)

        val uiState: StateFlow<ReportUiState> =
            combine(
                highlightsFlow,
                weeklyRange,
                weeklySummaryFlow,
                monthlyRange,
                monthlySummaryFlow,
            ) { highlights, currentWeeklyRange, weeklySummary, currentMonthlyRange, monthlySummary ->
                PrimaryState(
                    highlights = highlights,
                    weeklyRange = currentWeeklyRange,
                    weeklySummary = weeklySummary,
                    monthlyRange = currentMonthlyRange,
                    monthlySummary = monthlySummary,
                )
            }.combine(
                combine(
                    exerciseRange,
                    exerciseTrendsFlow,
                    bodyWeightRange,
                    bodyWeightEntriesFlow,
                    personalRecordsFlow,
                ) { currentExerciseRange, exerciseTrends, currentBodyWeightRange, bodyWeightEntries, personalRecords ->
                    SecondaryState(
                        exerciseRange = currentExerciseRange,
                        exerciseTrends = exerciseTrends,
                        bodyWeightRange = currentBodyWeightRange,
                        bodyWeightEntries = bodyWeightEntries,
                        personalRecords = personalRecords,
                    )
                },
            ) { primary, secondary ->
                primary to secondary
            }.combine(
                combine(
                    selectedExerciseId,
                    bodyWeightEditorEntry,
                    isSavingBodyWeight,
                ) { currentExerciseId, editorEntry, saving ->
                    EditorState(
                        selectedExerciseId = currentExerciseId,
                        bodyWeightEditorEntry = editorEntry,
                        isSavingBodyWeight = saving,
                    )
                },
            ) { (primary, secondary), editor ->
                val resolvedExerciseId =
                    editor.selectedExerciseId
                        ?: secondary.exerciseTrends.firstOrNull()?.exerciseId

                if (primary.weeklySummary.totalWorkoutCount == 0 &&
                    primary.monthlySummary.totalWorkoutCount == 0 &&
                    secondary.personalRecords.isEmpty() &&
                    secondary.bodyWeightEntries.size <= 1
                ) {
                    ReportUiState.Empty
                } else {
                    ReportUiState.Content(
                        highlights = primary.highlights,
                        weeklyRange = primary.weeklyRange,
                        weeklySummary = primary.weeklySummary,
                        monthlyRange = primary.monthlyRange,
                        monthlySummary = primary.monthlySummary,
                        exerciseRange = secondary.exerciseRange,
                        exerciseTrends = secondary.exerciseTrends,
                        selectedExerciseId = resolvedExerciseId,
                        bodyWeightRange = secondary.bodyWeightRange,
                        bodyWeightEntries = secondary.bodyWeightEntries,
                        personalRecords = secondary.personalRecords,
                        bodyWeightEditorEntry = editor.bodyWeightEditorEntry,
                        isSavingBodyWeight = editor.isSavingBodyWeight,
                    )
                }
            }
                .catch { emit(ReportUiState.Error(defaultReportError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = ReportUiState.Loading,
                )

        fun updateWeeklyRange(range: ReportTimeRange) {
            weeklyRange.value = range
        }

        fun updateMonthlyRange(range: ReportTimeRange) {
            monthlyRange.value = range
        }

        fun updateExerciseRange(range: ReportTimeRange) {
            exerciseRange.value = range
        }

        fun updateBodyWeightRange(range: ReportTimeRange) {
            bodyWeightRange.value = range
        }

        fun selectExercise(exerciseId: ExerciseId) {
            selectedExerciseId.value = exerciseId
        }

        fun showAddBodyWeightEditor(latestWeight: Double?) {
            bodyWeightEditorEntry.value =
                BodyWeightEntry(
                    recordedAt = LocalDate.now(),
                    weightKg = latestWeight ?: 0.0,
                )
        }

        fun showEditBodyWeightEditor(entry: BodyWeightEntry) {
            bodyWeightEditorEntry.value = entry
        }

        fun dismissBodyWeightEditor() {
            bodyWeightEditorEntry.value = null
        }

        fun saveBodyWeight(
            date: LocalDate,
            weightKg: Double,
        ) {
            val currentEntry = bodyWeightEditorEntry.value ?: return
            viewModelScope.launch {
                isSavingBodyWeight.value = true
                if (currentEntry.id == 0L) {
                    reportRepository.addBodyWeightEntry(
                        recordedAt = date,
                        weightKg = weightKg,
                    )
                } else {
                    reportRepository.updateBodyWeightEntry(
                        currentEntry.copy(
                            recordedAt = date,
                            weightKg = weightKg,
                        ),
                    )
                }
                isSavingBodyWeight.value = false
                bodyWeightEditorEntry.value = null
            }
        }
    }

@HiltViewModel
class ReportDayDetailViewModel
    @Inject
    constructor(
        reportRepository: ReportRepository,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val date =
            LocalDate.parse(
                checkNotNull(savedStateHandle.get<String>(AppRoute.ReportDayDetail.ARG_DATE)),
            )

        val uiState: StateFlow<ReportDayDetailUiState> =
            reportRepository.observeReportDayDetail(date)
                .map<ReportDayDetail?, ReportDayDetailUiState> { detail ->
                    when (detail) {
                        null -> ReportDayDetailUiState.Empty
                        else -> ReportDayDetailUiState.Content(detail)
                    }
                }.catch { emit(ReportDayDetailUiState.Error(defaultReportError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = ReportDayDetailUiState.Loading,
                )
    }

private data class PrimaryState(
    val highlights: List<ReportHighlight>,
    val weeklyRange: ReportTimeRange,
    val weeklySummary: WeeklySummary,
    val monthlyRange: ReportTimeRange,
    val monthlySummary: MonthlySummary,
)

private data class SecondaryState(
    val exerciseRange: ReportTimeRange,
    val exerciseTrends: List<ExerciseTrend>,
    val bodyWeightRange: ReportTimeRange,
    val bodyWeightEntries: List<BodyWeightEntry>,
    val personalRecords: List<PersonalRecord>,
)

private data class EditorState(
    val selectedExerciseId: ExerciseId?,
    val bodyWeightEditorEntry: BodyWeightEntry?,
    val isSavingBodyWeight: Boolean,
)

internal fun defaultReportError(): AppError =
    AppError(
        title = UiText.StringResource(R.string.report_error_title),
        message = UiText.StringResource(R.string.report_error_message),
        primaryActionLabel = UiText.StringResource(R.string.report_action_retry),
    )
