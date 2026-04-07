package com.example.workoutapp.feature.report

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.designsystem.component.AppContentState
import com.example.workoutapp.core.designsystem.component.AppEmptyState
import com.example.workoutapp.core.designsystem.component.AppErrorState
import com.example.workoutapp.core.designsystem.component.AppLoadingState
import com.example.workoutapp.core.designsystem.component.BarChartPoint
import com.example.workoutapp.core.designsystem.component.LineChartPoint
import com.example.workoutapp.core.designsystem.component.MetricSummaryCard
import com.example.workoutapp.core.designsystem.component.SimpleBarChart
import com.example.workoutapp.core.designsystem.component.SimpleLineChart
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.BodyWeightEntry
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseTrend
import com.example.workoutapp.core.model.ExerciseTrendMetric
import com.example.workoutapp.core.model.MonthlySummary
import com.example.workoutapp.core.model.PersonalRecord
import com.example.workoutapp.core.model.ReportDayDetail
import com.example.workoutapp.core.model.ReportDayOverview
import com.example.workoutapp.core.model.ReportHighlight
import com.example.workoutapp.core.model.ReportTimeRange
import com.example.workoutapp.core.model.SessionExerciseStatus
import com.example.workoutapp.core.model.WeeklySummary
import com.example.workoutapp.core.model.WorkoutSessionId
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private enum class ReportTab {
    WEEKLY,
    MONTHLY,
    EXERCISE,
    BODY,
}

@Composable
fun ReportRoute(
    viewModel: ReportViewModel,
    onOpenDayDetail: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ReportScreen(
        uiState = uiState,
        onOpenDayDetail = onOpenDayDetail,
        onUpdateWeeklyRange = viewModel::updateWeeklyRange,
        onUpdateMonthlyRange = viewModel::updateMonthlyRange,
        onUpdateExerciseRange = viewModel::updateExerciseRange,
        onUpdateBodyWeightRange = viewModel::updateBodyWeightRange,
        onSelectExercise = viewModel::selectExercise,
        onAddBodyWeight = viewModel::showAddBodyWeightEditor,
        onEditBodyWeight = viewModel::showEditBodyWeightEditor,
        onDismissBodyWeightEditor = viewModel::dismissBodyWeightEditor,
        onSaveBodyWeight = viewModel::saveBodyWeight,
        modifier = modifier,
    )
}

@Composable
fun ReportDayDetailRoute(
    viewModel: ReportDayDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ReportDayDetailScreen(
        uiState = uiState,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    uiState: ReportUiState,
    onOpenDayDetail: (LocalDate) -> Unit,
    onUpdateWeeklyRange: (ReportTimeRange) -> Unit,
    onUpdateMonthlyRange: (ReportTimeRange) -> Unit,
    onUpdateExerciseRange: (ReportTimeRange) -> Unit,
    onUpdateBodyWeightRange: (ReportTimeRange) -> Unit,
    onSelectExercise: (ExerciseId) -> Unit,
    onAddBodyWeight: (Double?) -> Unit,
    onEditBodyWeight: (BodyWeightEntry) -> Unit,
    onDismissBodyWeightEditor: () -> Unit,
    onSaveBodyWeight: (LocalDate, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        ReportUiState.Loading -> AppLoadingState(modifier = modifier)
        ReportUiState.Empty ->
            AppEmptyState(
                title = UiText.StringResource(R.string.report_empty_title),
                message = UiText.StringResource(R.string.report_empty_message),
                modifier = modifier,
            )

        is ReportUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is ReportUiState.Content -> {
            var selectedTab by rememberSaveable { mutableStateOf(ReportTab.WEEKLY) }
            val selectedTrend =
                uiState.exerciseTrends.firstOrNull { trend -> trend.exerciseId == uiState.selectedExerciseId }
                    ?: uiState.exerciseTrends.firstOrNull()

            AppContentState(modifier = modifier) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .widthIn(max = 840.dp)
                                .padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.lg),
                    ) {
                        Text(
                            text = stringResource(R.string.report_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.report_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                        ) {
                            uiState.highlights.forEach { highlight ->
                                MetricSummaryCard(
                                    title = highlight.title,
                                    value = highlight.value,
                                    subtitle = highlight.subtitle,
                                    modifier = Modifier.widthIn(max = 220.dp),
                                )
                            }
                        }
                        TabRow(selectedTabIndex = selectedTab.ordinal) {
                            ReportTab.entries.forEach { tab ->
                                Tab(
                                    selected = selectedTab == tab,
                                    onClick = { selectedTab = tab },
                                    text = { Text(text = tab.title()) },
                                )
                            }
                        }
                        when (selectedTab) {
                            ReportTab.WEEKLY ->
                                WeeklySummaryTab(
                                    summary = uiState.weeklySummary,
                                    onSelectRange = onUpdateWeeklyRange,
                                    onOpenDayDetail = onOpenDayDetail,
                                )

                            ReportTab.MONTHLY ->
                                MonthlySummaryTab(
                                    summary = uiState.monthlySummary,
                                    onSelectRange = onUpdateMonthlyRange,
                                )

                            ReportTab.EXERCISE ->
                                ExerciseProgressTab(
                                    range = uiState.exerciseRange,
                                    trends = uiState.exerciseTrends,
                                    selectedTrend = selectedTrend,
                                    onSelectRange = onUpdateExerciseRange,
                                    onSelectExercise = onSelectExercise,
                                )

                            ReportTab.BODY ->
                                BodyTrendTab(
                                    range = uiState.bodyWeightRange,
                                    entries = uiState.bodyWeightEntries,
                                    onSelectRange = onUpdateBodyWeightRange,
                                    onAddEntry = { onAddBodyWeight(uiState.bodyWeightEntries.lastOrNull()?.weightKg) },
                                    onEditEntry = onEditBodyWeight,
                                )
                        }
                        PRHistorySection(records = uiState.personalRecords)
                    }
                }
            }

            uiState.bodyWeightEditorEntry?.let { entry ->
                BodyWeightEditorSheet(
                    entry = entry,
                    isSaving = uiState.isSavingBodyWeight,
                    onDismiss = onDismissBodyWeightEditor,
                    onSave = onSaveBodyWeight,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklySummaryTab(
    summary: WeeklySummary,
    onSelectRange: (ReportTimeRange) -> Unit,
    onOpenDayDetail: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.lg),
    ) {
        RangeChipRow(
            selectedRange = summary.range,
            ranges = listOf(ReportTimeRange.CURRENT_WEEK, ReportTimeRange.LAST_4_WEEKS),
            onSelectRange = onSelectRange,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            MetricSummaryCard(
                title = stringResource(R.string.report_week_completion),
                value = stringResource(R.string.report_day_fraction, summary.completedTrainingDays, summary.targetTrainingDays),
                subtitle = stringResource(R.string.report_week_completion_subtitle),
                modifier = Modifier.widthIn(max = 220.dp),
            )
            MetricSummaryCard(
                title = stringResource(R.string.report_total_duration),
                value = summary.totalDurationSeconds.toMinuteLabel(),
                subtitle = stringResource(R.string.report_value_estimate_training_time),
                modifier = Modifier.widthIn(max = 220.dp),
            )
            MetricSummaryCard(
                title = stringResource(R.string.report_total_volume),
                value = stringResource(R.string.report_volume_value, summary.totalVolumeKg.formatValue()),
                subtitle = stringResource(R.string.report_value_completed_sets),
                modifier = Modifier.widthIn(max = 220.dp),
            )
            MetricSummaryCard(
                title = stringResource(R.string.report_pr_count),
                value = stringResource(R.string.report_count_value, summary.personalRecordCount),
                subtitle = stringResource(R.string.report_streak_value, summary.longestStreakDays),
                modifier = Modifier.widthIn(max = 220.dp),
            )
        }
        Card {
            Column(
                modifier = Modifier.padding(WorkoutTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            ) {
                Text(
                    text = stringResource(R.string.report_week_chart_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                SimpleBarChart(points = toWeeklyBarChartPoints(summary))
            }
        }
        Text(
            text = stringResource(R.string.report_week_days_title),
            style = MaterialTheme.typography.titleMedium,
        )
        summary.activeDays.forEach { day ->
            DayOverviewCard(
                day = day,
                onClick = { onOpenDayDetail(day.date) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlySummaryTab(
    summary: MonthlySummary,
    onSelectRange: (ReportTimeRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.lg),
    ) {
        RangeChipRow(
            selectedRange = summary.range,
            ranges = listOf(ReportTimeRange.CURRENT_MONTH, ReportTimeRange.LAST_3_MONTHS),
            onSelectRange = onSelectRange,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            MetricSummaryCard(
                title = stringResource(R.string.report_month_workout_count),
                value = stringResource(R.string.report_count_value, summary.totalWorkoutCount),
                subtitle = stringResource(R.string.report_month_workout_subtitle),
                modifier = Modifier.widthIn(max = 220.dp),
            )
            MetricSummaryCard(
                title = stringResource(R.string.report_month_active_days),
                value = stringResource(R.string.report_count_value, summary.activeDays),
                subtitle = stringResource(R.string.report_month_active_weeks, summary.activeWeeks),
                modifier = Modifier.widthIn(max = 220.dp),
            )
            MetricSummaryCard(
                title = stringResource(R.string.report_total_duration),
                value = summary.totalDurationSeconds.toMinuteLabel(),
                subtitle = stringResource(R.string.report_month_duration_subtitle),
                modifier = Modifier.widthIn(max = 220.dp),
            )
            MetricSummaryCard(
                title = stringResource(R.string.report_total_volume),
                value = stringResource(R.string.report_volume_value, summary.totalVolumeKg.formatValue()),
                subtitle =
                    summary.bodyWeightChangeKg?.let { change ->
                        stringResource(R.string.report_month_weight_change, change.formatSignedValue())
                    } ?: stringResource(R.string.report_month_weight_unavailable),
                modifier = Modifier.widthIn(max = 220.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseProgressTab(
    range: ReportTimeRange,
    trends: List<ExerciseTrend>,
    selectedTrend: ExerciseTrend?,
    onSelectRange: (ReportTimeRange) -> Unit,
    onSelectExercise: (ExerciseId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.lg),
    ) {
        RangeChipRow(
            selectedRange = range,
            ranges = listOf(ReportTimeRange.LAST_4_WEEKS, ReportTimeRange.LAST_12_WEEKS, ReportTimeRange.ALL_TIME),
            onSelectRange = onSelectRange,
        )
        if (trends.isEmpty()) {
            AppEmptyState(
                title = UiText.StringResource(R.string.report_exercise_empty_title),
                message = UiText.StringResource(R.string.report_exercise_empty_message),
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            ) {
                trends.forEach { trend ->
                    FilterChip(
                        selected = selectedTrend?.exerciseId == trend.exerciseId,
                        onClick = { onSelectExercise(trend.exerciseId) },
                        label = { Text(text = trend.exerciseName) },
                    )
                }
            }
            selectedTrend?.let { trend ->
                MetricSummaryCard(
                    title = trend.exerciseName,
                    value = trend.metric.label(),
                    subtitle = stringResource(R.string.report_exercise_metric_subtitle),
                )
                Card {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.md),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                    ) {
                        Text(
                            text = stringResource(R.string.report_exercise_chart_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        SimpleLineChart(points = toExerciseLineChartPoints(trend))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyTrendTab(
    range: ReportTimeRange,
    entries: List<BodyWeightEntry>,
    onSelectRange: (ReportTimeRange) -> Unit,
    onAddEntry: () -> Unit,
    onEditEntry: (BodyWeightEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.lg),
    ) {
        RangeChipRow(
            selectedRange = range,
            ranges = listOf(ReportTimeRange.LAST_4_WEEKS, ReportTimeRange.LAST_12_WEEKS, ReportTimeRange.ALL_TIME),
            onSelectRange = onSelectRange,
        )
        Button(onClick = onAddEntry) {
            Text(text = stringResource(R.string.report_body_add_entry))
        }
        if (entries.isEmpty()) {
            AppEmptyState(
                title = UiText.StringResource(R.string.report_body_empty_title),
                message = UiText.StringResource(R.string.report_body_empty_message),
            )
        } else {
            Card {
                Column(
                    modifier = Modifier.padding(WorkoutTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.report_body_chart_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    SimpleLineChart(points = toBodyWeightLineChartPoints(entries))
                }
            }
            entries.sortedByDescending(BodyWeightEntry::recordedAt).forEach { entry ->
                Card {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(WorkoutTheme.spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs)) {
                            Text(text = entry.recordedAt.displayDate())
                            Text(
                                text = stringResource(R.string.report_weight_value, entry.weightKg.formatValue()),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        IconButton(onClick = { onEditEntry(entry) }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.report_body_edit_entry),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PRHistorySection(
    records: List<PersonalRecord>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
    ) {
        Text(
            text = stringResource(R.string.report_pr_history_title),
            style = MaterialTheme.typography.titleMedium,
        )
        if (records.isEmpty()) {
            Text(
                text = stringResource(R.string.report_pr_history_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            records.take(8).forEach { record ->
                Card {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.md),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
                    ) {
                        Text(
                            text = record.exerciseName,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = record.valueLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.report_pr_reason_date, record.reason, record.achievedAt.displayDate()),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportDayDetailScreen(
    uiState: ReportDayDetailUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        ReportDayDetailUiState.Loading -> AppLoadingState(modifier = modifier)
        ReportDayDetailUiState.Empty ->
            AppEmptyState(
                title = UiText.StringResource(R.string.report_day_empty_title),
                message = UiText.StringResource(R.string.report_day_empty_message),
                modifier = modifier,
            )

        is ReportDayDetailUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is ReportDayDetailUiState.Content ->
            Surface(
                modifier = modifier.fillMaxSize(),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                ) {
                    CenterAlignedTopAppBar(
                        title = { Text(text = uiState.detail.date.displayDate()) },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = stringResource(R.string.report_action_back),
                                )
                            }
                        },
                    )
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .widthIn(max = 840.dp)
                                .padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.lg),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                        ) {
                            MetricSummaryCard(
                                title = stringResource(R.string.report_day_completed_exercises),
                                value =
                                    stringResource(
                                        R.string.report_fraction_value,
                                        uiState.detail.completedExerciseCount,
                                        uiState.detail.totalExerciseCount,
                                    ),
                                subtitle =
                                    stringResource(
                                        R.string.report_day_skipped_value,
                                        uiState.detail.skippedExerciseCount,
                                    ),
                                modifier = Modifier.widthIn(max = 220.dp),
                            )
                            MetricSummaryCard(
                                title = stringResource(R.string.report_total_duration),
                                value = uiState.detail.totalDurationSeconds.toMinuteLabel(),
                                subtitle =
                                    stringResource(
                                        R.string.report_day_workout_count,
                                        uiState.detail.completedWorkoutCount,
                                    ),
                                modifier = Modifier.widthIn(max = 220.dp),
                            )
                            MetricSummaryCard(
                                title = stringResource(R.string.report_total_volume),
                                value =
                                    stringResource(
                                        R.string.report_volume_value,
                                        uiState.detail.totalVolumeKg.formatValue(),
                                    ),
                                subtitle =
                                    stringResource(
                                        R.string.report_day_set_count,
                                        uiState.detail.completedSetCount,
                                    ),
                                modifier = Modifier.widthIn(max = 220.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.report_day_exercise_list_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        uiState.detail.exercises.forEach { exercise ->
                            Card {
                                Column(
                                    modifier = Modifier.padding(WorkoutTheme.spacing.md),
                                    verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
                                ) {
                                    Text(
                                        text = exercise.exerciseName,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = exercise.status.label(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text =
                                            stringResource(
                                                R.string.report_fraction_value,
                                                exercise.completedSetCount,
                                                exercise.totalSetCount,
                                            ),
                                    )
                                    Text(
                                        text = stringResource(R.string.report_volume_value, exercise.totalVolumeKg.formatValue()),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RangeChipRow(
    selectedRange: ReportTimeRange,
    ranges: List<ReportTimeRange>,
    onSelectRange: (ReportTimeRange) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
    ) {
        ranges.forEach { range ->
            FilterChip(
                selected = selectedRange == range,
                onClick = { onSelectRange(range) },
                label = { Text(text = range.label()) },
            )
        }
    }
}

@Composable
private fun DayOverviewCard(
    day: ReportDayOverview,
    onClick: () -> Unit,
) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = day.date.displayDate(),
                    style = MaterialTheme.typography.titleSmall,
                )
                AssistChip(
                    onClick = onClick,
                    label = { Text(text = stringResource(R.string.report_action_view_day)) },
                )
            }
            Text(
                text = stringResource(R.string.report_fraction_value, day.completedExerciseCount, day.totalExerciseCount),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    stringResource(
                        R.string.report_day_card_meta,
                        day.completedWorkoutCount,
                        day.skippedExerciseCount,
                        day.totalDurationSeconds / 60L,
                    ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BodyWeightEditorSheet(
    entry: BodyWeightEntry,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (LocalDate, Double) -> Unit,
) {
    var dateText by remember(entry.id, entry.recordedAt) { mutableStateOf(entry.recordedAt.toString()) }
    var weightText by remember(entry.id, entry.weightKg) { mutableStateOf(entry.weightKg.formatValue()) }
    val parsedDate = remember(dateText) { runCatching { LocalDate.parse(dateText) }.getOrNull() }
    val parsedWeight = remember(weightText) { weightText.toDoubleOrNull() }
    val canSave = parsedDate != null && parsedWeight != null && parsedWeight > 0.0 && !isSaving

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            Text(
                text =
                    if (entry.id == 0L) {
                        stringResource(R.string.report_body_add_entry)
                    } else {
                        stringResource(R.string.report_body_edit_entry)
                    },
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.report_body_date_label)) },
                supportingText = { Text(text = stringResource(R.string.report_body_date_hint)) },
            )
            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.report_body_weight_label)) },
                supportingText = { Text(text = stringResource(R.string.report_body_weight_hint)) },
            )
            Button(
                onClick = { onSave(checkNotNull(parsedDate), checkNotNull(parsedWeight)) },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.report_action_save))
            }
        }
    }
}

internal fun toWeeklyBarChartPoints(summary: WeeklySummary): List<BarChartPoint> =
    summary.activeDays.map { day ->
        BarChartPoint(
            label = day.date.shortLabel(),
            value = day.completedExerciseCount.toDouble(),
        )
    }

internal fun toExerciseLineChartPoints(trend: ExerciseTrend): List<LineChartPoint> =
    trend.points.map { point ->
        LineChartPoint(
            label = point.date.shortLabel(),
            value = point.value,
        )
    }

internal fun toBodyWeightLineChartPoints(entries: List<BodyWeightEntry>): List<LineChartPoint> =
    entries.map { entry ->
        LineChartPoint(
            label = entry.recordedAt.shortLabel(),
            value = entry.weightKg,
        )
    }

@Composable
private fun ReportTab.title(): String =
    when (this) {
        ReportTab.WEEKLY -> stringResource(R.string.report_tab_weekly)
        ReportTab.MONTHLY -> stringResource(R.string.report_tab_monthly)
        ReportTab.EXERCISE -> stringResource(R.string.report_tab_exercise)
        ReportTab.BODY -> stringResource(R.string.report_tab_body)
    }

@Composable
private fun ReportTimeRange.label(): String =
    when (this) {
        ReportTimeRange.CURRENT_WEEK -> stringResource(R.string.report_range_current_week)
        ReportTimeRange.LAST_4_WEEKS -> stringResource(R.string.report_range_last_4_weeks)
        ReportTimeRange.CURRENT_MONTH -> stringResource(R.string.report_range_current_month)
        ReportTimeRange.LAST_3_MONTHS -> stringResource(R.string.report_range_last_3_months)
        ReportTimeRange.LAST_12_WEEKS -> stringResource(R.string.report_range_last_12_weeks)
        ReportTimeRange.ALL_TIME -> stringResource(R.string.report_range_all_time)
    }

@Composable
private fun ExerciseTrendMetric.label(): String =
    when (this) {
        ExerciseTrendMetric.WEIGHT_KG -> stringResource(R.string.report_metric_weight)
        ExerciseTrendMetric.REPS -> stringResource(R.string.report_metric_reps)
        ExerciseTrendMetric.DURATION_SECONDS -> stringResource(R.string.report_metric_duration)
    }

@Composable
private fun SessionExerciseStatus.label(): String =
    when (this) {
        SessionExerciseStatus.PENDING -> stringResource(R.string.report_status_pending)
        SessionExerciseStatus.ACTIVE -> stringResource(R.string.report_status_active)
        SessionExerciseStatus.COMPLETED -> stringResource(R.string.report_status_completed)
        SessionExerciseStatus.SKIPPED -> stringResource(R.string.report_status_skipped)
    }

@Composable
private fun Long.toMinuteLabel(): String = stringResource(R.string.report_minutes_value, this / 60L)

private fun Double.formatValue(): String =
    if (this % 1.0 == 0.0) {
        toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", this)
    }

private fun Double.formatSignedValue(): String =
    if (this > 0) {
        "+${formatValue()}"
    } else {
        formatValue()
    }

private fun LocalDate.displayDate(): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(Locale.CHINA)
        .format(this)

private fun LocalDate.shortLabel(): String = "$monthValue/$dayOfMonth"

@Preview(showBackground = true)
@Composable
private fun ReportScreenPreview() {
    WorkoutThemeHost.AppTheme {
        ReportScreen(
            uiState =
                ReportUiState.Content(
                    highlights =
                        listOf(
                            ReportHighlight("本周完成率", "3 / 4 天", "已完成训练天数 / 目标训练天数"),
                            ReportHighlight("本月训练量", "1280 kg", "已完成训练 6 次"),
                            ReportHighlight("最近体重", "68.0 kg", "较上一条 -0.4 kg"),
                        ),
                    weeklyRange = ReportTimeRange.CURRENT_WEEK,
                    weeklySummary =
                        WeeklySummary(
                            range = ReportTimeRange.CURRENT_WEEK,
                            completedTrainingDays = 3,
                            targetTrainingDays = 4,
                            completionRate = 0.75f,
                            totalDurationSeconds = 5_400,
                            totalVolumeKg = 1_280.0,
                            longestStreakDays = 2,
                            personalRecordCount = 1,
                            totalWorkoutCount = 3,
                            activeDays =
                                listOf(
                                    ReportDayOverview(
                                        date = LocalDate.now().minusDays(2),
                                        completedWorkoutCount = 1,
                                        completedExerciseCount = 4,
                                        totalExerciseCount = 5,
                                        skippedExerciseCount = 1,
                                        totalDurationSeconds = 1_800,
                                        totalVolumeKg = 420.0,
                                    ),
                                    ReportDayOverview(
                                        date = LocalDate.now().minusDays(1),
                                        completedWorkoutCount = 1,
                                        completedExerciseCount = 5,
                                        totalExerciseCount = 5,
                                        skippedExerciseCount = 0,
                                        totalDurationSeconds = 1_900,
                                        totalVolumeKg = 460.0,
                                    ),
                                ),
                        ),
                    monthlyRange = ReportTimeRange.CURRENT_MONTH,
                    monthlySummary =
                        MonthlySummary(
                            range = ReportTimeRange.CURRENT_MONTH,
                            totalWorkoutCount = 6,
                            activeDays = 6,
                            activeWeeks = 3,
                            totalDurationSeconds = 10_800,
                            totalVolumeKg = 2_460.0,
                            personalRecordCount = 2,
                            bodyWeightChangeKg = -0.4,
                        ),
                    exerciseRange = ReportTimeRange.LAST_12_WEEKS,
                    exerciseTrends =
                        listOf(
                            ExerciseTrend(
                                exerciseId = ExerciseId("squat"),
                                exerciseName = "深蹲",
                                metric = ExerciseTrendMetric.WEIGHT_KG,
                                points =
                                    listOf(
                                        com.example.workoutapp.core.model.ExerciseTrendPoint(LocalDate.now().minusWeeks(2), 60.0),
                                        com.example.workoutapp.core.model.ExerciseTrendPoint(LocalDate.now().minusWeeks(1), 65.0),
                                        com.example.workoutapp.core.model.ExerciseTrendPoint(LocalDate.now(), 70.0),
                                    ),
                            ),
                        ),
                    selectedExerciseId = ExerciseId("squat"),
                    bodyWeightRange = ReportTimeRange.LAST_12_WEEKS,
                    bodyWeightEntries =
                        listOf(
                            BodyWeightEntry(1L, LocalDate.now().minusWeeks(2), 69.0),
                            BodyWeightEntry(2L, LocalDate.now().minusWeeks(1), 68.5),
                            BodyWeightEntry(3L, LocalDate.now(), 68.0),
                        ),
                    personalRecords =
                        listOf(
                            PersonalRecord(
                                id = 1L,
                                sessionId = WorkoutSessionId(1L),
                                achievedAt = LocalDate.now(),
                                exerciseId = ExerciseId("squat"),
                                exerciseName = "深蹲",
                                reason = "更高重量",
                                valueLabel = "70 kg",
                            ),
                        ),
                ),
            onOpenDayDetail = {},
            onUpdateWeeklyRange = {},
            onUpdateMonthlyRange = {},
            onUpdateExerciseRange = {},
            onUpdateBodyWeightRange = {},
            onSelectExercise = {},
            onAddBodyWeight = {},
            onEditBodyWeight = {},
            onDismissBodyWeightEditor = {},
            onSaveBodyWeight = { _, _ -> },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ReportDayDetailScreenPreview() {
    WorkoutThemeHost.AppTheme {
        ReportDayDetailScreen(
            uiState =
                ReportDayDetailUiState.Content(
                    detail =
                        ReportDayDetail(
                            date = LocalDate.now(),
                            completedWorkoutCount = 1,
                            completedExerciseCount = 4,
                            totalExerciseCount = 5,
                            skippedExerciseCount = 1,
                            completedSetCount = 12,
                            totalDurationSeconds = 2_100,
                            totalVolumeKg = 560.0,
                            exercises =
                                listOf(
                                    com.example.workoutapp.core.model.ReportDayExerciseDetail(
                                        exerciseId = ExerciseId("squat"),
                                        exerciseName = "深蹲",
                                        status = SessionExerciseStatus.COMPLETED,
                                        completedSetCount = 4,
                                        totalSetCount = 4,
                                        skippedSetCount = 0,
                                        totalVolumeKg = 320.0,
                                    ),
                                ),
                        ),
                ),
            onBack = {},
        )
    }
}
