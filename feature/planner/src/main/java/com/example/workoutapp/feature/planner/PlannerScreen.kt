package com.example.workoutapp.feature.planner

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.workoutapp.core.designsystem.component.AppErrorState
import com.example.workoutapp.core.designsystem.component.AppLoadingState
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.PlanDay
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.PlanExercise
import com.example.workoutapp.core.model.PlanSetScheme
import com.example.workoutapp.core.model.PlanTargetType
import com.example.workoutapp.core.model.ProgramTemplate
import com.example.workoutapp.core.model.WeeklyPlan
import java.time.LocalDate

@Composable
fun PlannerRoute(
    viewModel: WeeklyPlannerViewModel,
    onOpenDayDetail: (PlanDayOfWeek) -> Unit,
    onAddExercise: (PlanDayOfWeek) -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WeeklyPlannerRoute(
        viewModel = viewModel,
        onOpenDayDetail = onOpenDayDetail,
        onAddExercise = onAddExercise,
        onOpenTemplates = onOpenTemplates,
        modifier = modifier,
    )
}

@Composable
fun WeeklyPlannerRoute(
    viewModel: WeeklyPlannerViewModel,
    onOpenDayDetail: (PlanDayOfWeek) -> Unit,
    onAddExercise: (PlanDayOfWeek) -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WeeklyPlannerScreen(
        uiState = uiState,
        onOpenDayDetail = onOpenDayDetail,
        onAddExercise = onAddExercise,
        onOpenTemplates = onOpenTemplates,
        onCopyCurrentWeekToNextWeek = viewModel::copyCurrentWeekToNextWeek,
        modifier = modifier,
    )
}

@Composable
fun DayPlanDetailRoute(
    viewModel: DayPlanDetailViewModel,
    onBack: () -> Unit,
    onAddExercise: (PlanDayOfWeek) -> Unit,
    onStartWorkout: (PlanDayOfWeek) -> Unit,
    onEditExercise: (PlanDayOfWeek, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DayPlanDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onAddExercise = onAddExercise,
        onStartWorkout = onStartWorkout,
        onEditExercise = onEditExercise,
        onDeleteExercise = viewModel::onDeleteExercise,
        onMoveUp = viewModel::onMoveUp,
        onMoveDown = viewModel::onMoveDown,
        onMoveExercise = viewModel::onMoveExercise,
        onCopyExercise = viewModel::onCopyExercise,
        modifier = modifier,
    )
}

@Composable
fun PlanExerciseConfigRoute(
    viewModel: PlanExerciseConfigViewModel,
    onBack: () -> Unit,
    onSaved: (PlanDayOfWeek, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is PlanExerciseConfigEffect.Saved -> onSaved(effect.dayOfWeek, effect.fromEdit)
            }
        }
    }
    PlanExerciseConfigScreen(
        uiState = uiState,
        onBack = onBack,
        onSetCountChanged = viewModel::onSetCountChanged,
        onTargetTypeChanged = viewModel::onTargetTypeChanged,
        onTargetRepsChanged = viewModel::onTargetRepsChanged,
        onTargetDurationChanged = viewModel::onTargetDurationChanged,
        onWeightChanged = viewModel::onWeightChanged,
        onRestSecondsChanged = viewModel::onRestSecondsChanged,
        onNotesChanged = viewModel::onNotesChanged,
        onWarmUpSetsChanged = viewModel::onWarmUpSetsChanged,
        onProgressiveOverloadChanged = viewModel::onProgressiveOverloadChanged,
        onSave = viewModel::save,
        modifier = modifier,
    )
}

@Composable
fun PlanTemplatePickerRoute(
    viewModel: PlanTemplatePickerViewModel,
    onBack: () -> Unit,
    onTemplateApplied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                PlanTemplatePickerEffect.TemplateApplied -> onTemplateApplied()
            }
        }
    }
    PlanTemplatePickerScreen(
        uiState = uiState,
        onBack = onBack,
        onTemplateNameChanged = viewModel::onTemplateNameChanged,
        onSaveTemplate = viewModel::onSaveTemplate,
        onApplyTemplate = viewModel::onApplyTemplate,
        modifier = modifier,
    )
}

@Composable
fun WeeklyPlannerScreen(
    uiState: WeeklyPlannerUiState,
    onOpenDayDetail: (PlanDayOfWeek) -> Unit,
    onAddExercise: (PlanDayOfWeek) -> Unit,
    onOpenTemplates: () -> Unit,
    onCopyCurrentWeekToNextWeek: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        WeeklyPlannerUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = stringResource(R.string.planner_loading),
            )

        is WeeklyPlannerUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is WeeklyPlannerUiState.Empty ->
            WeeklyPlannerContent(
                plan = uiState.plan,
                today = uiState.today,
                onOpenDayDetail = onOpenDayDetail,
                onAddExercise = onAddExercise,
                onOpenTemplates = onOpenTemplates,
                onCopyCurrentWeekToNextWeek = onCopyCurrentWeekToNextWeek,
                modifier = modifier,
                showEmptyHint = true,
            )

        is WeeklyPlannerUiState.Content ->
            WeeklyPlannerContent(
                plan = uiState.plan,
                today = uiState.today,
                onOpenDayDetail = onOpenDayDetail,
                onAddExercise = onAddExercise,
                onOpenTemplates = onOpenTemplates,
                onCopyCurrentWeekToNextWeek = onCopyCurrentWeekToNextWeek,
                modifier = modifier,
                showEmptyHint = false,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeeklyPlannerContent(
    plan: WeeklyPlan,
    today: PlanDayOfWeek,
    onOpenDayDetail: (PlanDayOfWeek) -> Unit,
    onAddExercise: (PlanDayOfWeek) -> Unit,
    onOpenTemplates: () -> Unit,
    onCopyCurrentWeekToNextWeek: () -> Unit,
    modifier: Modifier = Modifier,
    showEmptyHint: Boolean = false,
) {
    AppContentState(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.planner_week_title)) },
                actions = {
                    TextButton(onClick = onOpenTemplates) {
                        Text(stringResource(R.string.planner_templates))
                    }
                    IconButton(onClick = onCopyCurrentWeekToNextWeek) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                    }
                },
            )
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .padding(horizontal = WorkoutTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            ) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                        ) {
                            Text(
                                text = weekRangeLabel(plan.weekStartDate),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text =
                                    if (showEmptyHint) {
                                        stringResource(R.string.planner_empty_message)
                                    } else {
                                        stringResource(R.string.planner_week_subtitle)
                                    },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(items = plan.days, key = { it.dayOfWeek.name }) { dayPlan ->
                    DaySummaryCard(
                        dayPlan = dayPlan,
                        isToday = dayPlan.dayOfWeek == today,
                        onOpen = { onOpenDayDetail(dayPlan.dayOfWeek) },
                        onAddExercise = { onAddExercise(dayPlan.dayOfWeek) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DaySummaryCard(
    dayPlan: PlanDay,
    isToday: Boolean,
    onOpen: () -> Unit,
    onAddExercise: () -> Unit,
) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen),
    ) {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs)) {
                    Text(
                        text = dayPlan.dayOfWeek.label(),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text =
                            if (dayPlan.isRestDay) {
                                stringResource(R.string.planner_rest_day)
                            } else {
                                stringResource(R.string.planner_training_day_count, dayPlan.exercises.size)
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isToday) {
                    AssistChip(
                        onClick = onOpen,
                        label = { Text(stringResource(R.string.planner_today)) },
                    )
                }
            }
            Text(
                text = dayPlan.exercises.firstOrNull()?.exerciseName ?: stringResource(R.string.planner_day_empty_line),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm)) {
                OutlinedButton(onClick = onOpen) {
                    Text(stringResource(R.string.planner_open_day))
                }
                Button(onClick = onAddExercise) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text(
                        text = stringResource(R.string.planner_add_exercise),
                        modifier = Modifier.padding(start = WorkoutTheme.spacing.xs),
                    )
                }
            }
        }
    }
}

@Composable
fun DayPlanDetailScreen(
    uiState: DayPlanDetailUiState,
    onBack: () -> Unit,
    onAddExercise: (PlanDayOfWeek) -> Unit,
    onStartWorkout: (PlanDayOfWeek) -> Unit,
    onEditExercise: (PlanDayOfWeek, Long) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onMoveUp: (Long) -> Unit,
    onMoveDown: (Long) -> Unit,
    onMoveExercise: (Long, PlanDayOfWeek) -> Unit,
    onCopyExercise: (Long, PlanDayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        DayPlanDetailUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = stringResource(R.string.planner_loading),
            )

        is DayPlanDetailUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is DayPlanDetailUiState.Empty ->
            DayPlanDetailContent(
                dayPlan = uiState.dayPlan,
                onBack = onBack,
                onAddExercise = onAddExercise,
                onStartWorkout = onStartWorkout,
                onEditExercise = onEditExercise,
                onDeleteExercise = onDeleteExercise,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onMoveExercise = onMoveExercise,
                onCopyExercise = onCopyExercise,
                modifier = modifier,
                showEmptyState = true,
            )

        is DayPlanDetailUiState.Content ->
            DayPlanDetailContent(
                dayPlan = uiState.dayPlan,
                onBack = onBack,
                onAddExercise = onAddExercise,
                onStartWorkout = onStartWorkout,
                onEditExercise = onEditExercise,
                onDeleteExercise = onDeleteExercise,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onMoveExercise = onMoveExercise,
                onCopyExercise = onCopyExercise,
                modifier = modifier,
                showEmptyState = false,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayPlanDetailContent(
    dayPlan: PlanDay,
    onBack: () -> Unit,
    onAddExercise: (PlanDayOfWeek) -> Unit,
    onStartWorkout: (PlanDayOfWeek) -> Unit,
    onEditExercise: (PlanDayOfWeek, Long) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onMoveUp: (Long) -> Unit,
    onMoveDown: (Long) -> Unit,
    onMoveExercise: (Long, PlanDayOfWeek) -> Unit,
    onCopyExercise: (Long, PlanDayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
    showEmptyState: Boolean,
) {
    AppContentState(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(
                title = { Text(dayPlan.dayOfWeek.label()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (!dayPlan.isRestDay) {
                        IconButton(onClick = { onStartWorkout(dayPlan.dayOfWeek) }) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                        }
                    }
                    IconButton(onClick = { onAddExercise(dayPlan.dayOfWeek) }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                    }
                },
            )
            if (showEmptyState) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(WorkoutTheme.spacing.lg),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.widthIn(max = 520.dp),
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 2.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                        ) {
                            Text(
                                text = stringResource(R.string.planner_day_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = stringResource(R.string.planner_day_empty_message),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = { onAddExercise(dayPlan.dayOfWeek) }) {
                                Text(stringResource(R.string.planner_add_exercise))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                            .padding(horizontal = WorkoutTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                ) {
                    items(items = dayPlan.exercises, key = { it.id }) { exercise ->
                        PlanExerciseCard(
                            planExercise = exercise,
                            onEdit = { onEditExercise(dayPlan.dayOfWeek, exercise.id) },
                            onDelete = { onDeleteExercise(exercise.id) },
                            onMoveUp = { onMoveUp(exercise.id) },
                            onMoveDown = { onMoveDown(exercise.id) },
                            onMoveExercise = { target -> onMoveExercise(exercise.id, target) },
                            onCopyExercise = { target -> onCopyExercise(exercise.id, target) },
                        )
                    }
                    item {
                        Button(
                            onClick = { onStartWorkout(dayPlan.dayOfWeek) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.planner_start_workout))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanExerciseCard(
    planExercise: PlanExercise,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveExercise: (PlanDayOfWeek) -> Unit,
    onCopyExercise: (PlanDayOfWeek) -> Unit,
) {
    var moveDialogVisible by rememberSaveable { mutableStateOf(false) }
    var copyDialogVisible by rememberSaveable { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Text(
                text = planExercise.exerciseName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = planExercise.exerciseShortDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = planExercise.setScheme.summaryLine(),
                style = MaterialTheme.typography.bodyLarge,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            ) {
                AssistChip(onClick = onEdit, label = { Text(stringResource(R.string.planner_edit)) })
                AssistChip(onClick = onMoveUp, label = { Text(stringResource(R.string.planner_move_up)) })
                AssistChip(onClick = onMoveDown, label = { Text(stringResource(R.string.planner_move_down)) })
                AssistChip(onClick = { moveDialogVisible = true }, label = { Text(stringResource(R.string.planner_move_to_day)) })
                AssistChip(onClick = { copyDialogVisible = true }, label = { Text(stringResource(R.string.planner_copy_to_day)) })
                AssistChip(onClick = onDelete, label = { Text(stringResource(R.string.planner_delete)) })
            }
        }
    }
    if (moveDialogVisible) {
        DayPickerDialog(
            title = stringResource(R.string.planner_move_to_day),
            onDismissRequest = { moveDialogVisible = false },
            onSelectDay = { targetDay ->
                moveDialogVisible = false
                onMoveExercise(targetDay)
            },
        )
    }
    if (copyDialogVisible) {
        DayPickerDialog(
            title = stringResource(R.string.planner_copy_to_day),
            onDismissRequest = { copyDialogVisible = false },
            onSelectDay = { targetDay ->
                copyDialogVisible = false
                onCopyExercise(targetDay)
            },
        )
    }
}

@Composable
fun PlanExerciseConfigScreen(
    uiState: PlanExerciseConfigUiState,
    onBack: () -> Unit,
    onSetCountChanged: (String) -> Unit,
    onTargetTypeChanged: (PlanTargetType) -> Unit,
    onTargetRepsChanged: (String) -> Unit,
    onTargetDurationChanged: (String) -> Unit,
    onWeightChanged: (String) -> Unit,
    onRestSecondsChanged: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onWarmUpSetsChanged: (String) -> Unit,
    onProgressiveOverloadChanged: (Boolean) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        PlanExerciseConfigUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = stringResource(R.string.planner_loading),
            )

        is PlanExerciseConfigUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is PlanExerciseConfigUiState.Editing ->
            PlanExerciseConfigContent(
                uiState = uiState,
                onBack = onBack,
                onSetCountChanged = onSetCountChanged,
                onTargetTypeChanged = onTargetTypeChanged,
                onTargetRepsChanged = onTargetRepsChanged,
                onTargetDurationChanged = onTargetDurationChanged,
                onWeightChanged = onWeightChanged,
                onRestSecondsChanged = onRestSecondsChanged,
                onNotesChanged = onNotesChanged,
                onWarmUpSetsChanged = onWarmUpSetsChanged,
                onProgressiveOverloadChanged = onProgressiveOverloadChanged,
                onSave = onSave,
                modifier = modifier,
            )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun PlanExerciseConfigContent(
    uiState: PlanExerciseConfigUiState.Editing,
    onBack: () -> Unit,
    onSetCountChanged: (String) -> Unit,
    onTargetTypeChanged: (PlanTargetType) -> Unit,
    onTargetRepsChanged: (String) -> Unit,
    onTargetDurationChanged: (String) -> Unit,
    onWeightChanged: (String) -> Unit,
    onRestSecondsChanged: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onWarmUpSetsChanged: (String) -> Unit,
    onProgressiveOverloadChanged: (Boolean) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppContentState(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text =
                            if (uiState.mode == PlanExerciseEditorMode.ADD) {
                                stringResource(R.string.planner_config_add_title)
                            } else {
                                stringResource(R.string.planner_config_edit_title)
                            },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                    }
                },
            )
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .padding(horizontal = WorkoutTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            ) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
                        ) {
                            Text(text = uiState.exerciseName, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = uiState.exerciseShortDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.planner_config_target_day, uiState.targetDayOfWeek.label()),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                        ) {
                            Text(
                                text = stringResource(R.string.planner_config_scheme_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            OutlinedTextField(
                                value = uiState.form.setCount,
                                onValueChange = onSetCountChanged,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(stringResource(R.string.planner_config_sets)) },
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                            ) {
                                PlanTargetType.entries.forEach { targetType ->
                                    FilterChip(
                                        selected = uiState.form.targetType == targetType,
                                        onClick = { onTargetTypeChanged(targetType) },
                                        label = { Text(targetType.label()) },
                                    )
                                }
                            }
                            if (uiState.form.targetType == PlanTargetType.REPS) {
                                OutlinedTextField(
                                    value = uiState.form.targetReps,
                                    onValueChange = onTargetRepsChanged,
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    label = { Text(stringResource(R.string.planner_config_reps)) },
                                )
                            } else {
                                OutlinedTextField(
                                    value = uiState.form.targetDurationSeconds,
                                    onValueChange = onTargetDurationChanged,
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    label = { Text(stringResource(R.string.planner_config_duration)) },
                                )
                            }
                            OutlinedTextField(
                                value = uiState.form.weightKg,
                                onValueChange = onWeightChanged,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(stringResource(R.string.planner_config_weight)) },
                            )
                            OutlinedTextField(
                                value = uiState.form.restSeconds,
                                onValueChange = onRestSecondsChanged,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(stringResource(R.string.planner_config_rest)) },
                            )
                            OutlinedTextField(
                                value = uiState.form.warmUpSets,
                                onValueChange = onWarmUpSetsChanged,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(stringResource(R.string.planner_config_warmup_sets)) },
                            )
                            OutlinedTextField(
                                value = uiState.form.notes,
                                onValueChange = onNotesChanged,
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                label = { Text(stringResource(R.string.planner_config_notes)) },
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.planner_config_progressive),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = stringResource(R.string.planner_config_progressive_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = uiState.form.progressiveOverload,
                                    onCheckedChange = onProgressiveOverloadChanged,
                                )
                            }
                        }
                    }
                }
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                        ) {
                            Text(
                                text = stringResource(R.string.planner_config_load_suggestion),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text =
                                    uiState.loadSuggestion?.suggestedWeightKg?.let { weight ->
                                        stringResource(R.string.planner_config_load_value, weight)
                                    } ?: stringResource(R.string.planner_config_load_empty),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            uiState.loadSuggestion?.note?.takeIf { it.isNotBlank() }?.let { note ->
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (uiState.validationMessage != null) {
                    item {
                        Text(
                            text = uiState.validationMessage.asString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                item {
                    Button(
                        onClick = onSave,
                        enabled = !uiState.isSaving,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null)
                        Text(
                            text = stringResource(R.string.planner_config_save),
                            modifier = Modifier.padding(start = WorkoutTheme.spacing.xs),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlanTemplatePickerScreen(
    uiState: PlanTemplatePickerUiState,
    onBack: () -> Unit,
    onTemplateNameChanged: (String) -> Unit,
    onSaveTemplate: () -> Unit,
    onApplyTemplate: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        PlanTemplatePickerUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = stringResource(R.string.planner_loading),
            )

        is PlanTemplatePickerUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is PlanTemplatePickerUiState.Empty ->
            PlanTemplatePickerContent(
                draftName = uiState.draftName,
                templates = uiState.templates,
                onBack = onBack,
                onTemplateNameChanged = onTemplateNameChanged,
                onSaveTemplate = onSaveTemplate,
                onApplyTemplate = onApplyTemplate,
                modifier = modifier,
                showEmptyState = true,
            )

        is PlanTemplatePickerUiState.Content ->
            PlanTemplatePickerContent(
                draftName = uiState.draftName,
                templates = uiState.templates,
                onBack = onBack,
                onTemplateNameChanged = onTemplateNameChanged,
                onSaveTemplate = onSaveTemplate,
                onApplyTemplate = onApplyTemplate,
                modifier = modifier,
                showEmptyState = false,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlanTemplatePickerContent(
    draftName: String,
    templates: List<ProgramTemplate>,
    onBack: () -> Unit,
    onTemplateNameChanged: (String) -> Unit,
    onSaveTemplate: () -> Unit,
    onApplyTemplate: (Long) -> Unit,
    modifier: Modifier = Modifier,
    showEmptyState: Boolean,
) {
    var pendingApplyTemplateId by rememberSaveable { mutableStateOf<Long?>(null) }
    val builtInTemplates = templates.filter { it.isBuiltIn }
    val customTemplates = templates.filterNot { it.isBuiltIn }
    AppContentState(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.planner_template_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                    }
                },
            )
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .padding(horizontal = WorkoutTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            ) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                        ) {
                            Text(
                                text = stringResource(R.string.planner_template_save_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            OutlinedTextField(
                                value = draftName,
                                onValueChange = onTemplateNameChanged,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(stringResource(R.string.planner_template_name)) },
                            )
                            Button(onClick = onSaveTemplate, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.planner_template_save))
                            }
                        }
                    }
                }
                if (showEmptyState) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                            ) {
                                Text(
                                    text = stringResource(R.string.planner_template_empty_title),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = stringResource(R.string.planner_template_empty_message),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (builtInTemplates.isNotEmpty()) {
                    item {
                        Text(
                            text = "内置模板",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    items(items = builtInTemplates, key = { it.id }) { template ->
                        TemplateCard(
                            template = template,
                            onApplyTemplate = { pendingApplyTemplateId = template.id },
                        )
                    }
                }
                if (customTemplates.isNotEmpty()) {
                    item {
                        Text(
                            text = "我的模板",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    items(items = customTemplates, key = { it.id }) { template ->
                        TemplateCard(
                            template = template,
                            onApplyTemplate = { pendingApplyTemplateId = template.id },
                        )
                    }
                }
            }
        }
    }
    if (pendingApplyTemplateId != null) {
        AlertDialog(
            onDismissRequest = { pendingApplyTemplateId = null },
            title = { Text(stringResource(R.string.planner_template_confirm_title)) },
            text = { Text(stringResource(R.string.planner_template_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onApplyTemplate(checkNotNull(pendingApplyTemplateId))
                        pendingApplyTemplateId = null
                    },
                ) {
                    Text(stringResource(R.string.planner_template_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingApplyTemplateId = null }) {
                    Text(stringResource(R.string.planner_cancel))
                }
            },
        )
    }
}

@Composable
private fun TemplateCard(
    template: ProgramTemplate,
    onApplyTemplate: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Text(text = template.name, style = MaterialTheme.typography.titleMedium)
            if (template.description.isNotBlank()) {
                Text(
                    text = template.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = template.summaryLine(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onApplyTemplate) {
                Text(stringResource(R.string.planner_template_apply))
            }
        }
    }
}

@Composable
private fun DayPickerDialog(
    title: String,
    onDismissRequest: () -> Unit,
    onSelectDay: (PlanDayOfWeek) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs)) {
                PlanDayOfWeek.entries.forEach { dayOfWeek ->
                    TextButton(
                        onClick = { onSelectDay(dayOfWeek) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(dayOfWeek.label())
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.planner_cancel))
            }
        },
    )
}

@Composable
private fun weekRangeLabel(weekStartDate: LocalDate): String {
    val endDate = weekStartDate.plusDays(6)
    return stringResource(
        R.string.planner_week_range,
        weekStartDate.monthValue,
        weekStartDate.dayOfMonth,
        endDate.monthValue,
        endDate.dayOfMonth,
    )
}

@Composable
private fun PlanDayOfWeek.label(): String =
    when (this) {
        PlanDayOfWeek.MONDAY -> stringResource(R.string.planner_day_monday)
        PlanDayOfWeek.TUESDAY -> stringResource(R.string.planner_day_tuesday)
        PlanDayOfWeek.WEDNESDAY -> stringResource(R.string.planner_day_wednesday)
        PlanDayOfWeek.THURSDAY -> stringResource(R.string.planner_day_thursday)
        PlanDayOfWeek.FRIDAY -> stringResource(R.string.planner_day_friday)
        PlanDayOfWeek.SATURDAY -> stringResource(R.string.planner_day_saturday)
        PlanDayOfWeek.SUNDAY -> stringResource(R.string.planner_day_sunday)
    }

@Composable
private fun PlanTargetType.label(): String =
    when (this) {
        PlanTargetType.REPS -> stringResource(R.string.planner_config_target_reps)
        PlanTargetType.DURATION_SECONDS -> stringResource(R.string.planner_config_target_duration)
    }

@Composable
private fun PlanSetScheme.summaryLine(): String =
    when (targetType) {
        PlanTargetType.REPS ->
            stringResource(
                R.string.planner_exercise_summary_reps,
                setCount,
                targetReps ?: 0,
                restSeconds ?: 0,
            )

        PlanTargetType.DURATION_SECONDS ->
            stringResource(
                R.string.planner_exercise_summary_duration,
                setCount,
                targetDurationSeconds ?: 0,
                restSeconds ?: 0,
            )
    }

@Composable
private fun UiText.asString(): String =
    when (this) {
        is UiText.DynamicString -> value
        is UiText.StringResource -> stringResource(resId, *formatArgs.toTypedArray())
    }

private fun ProgramTemplate.summaryLine(): String {
    val dayCount = days.count { it.exercises.isNotEmpty() }
    val exerciseCount = days.sumOf { it.exercises.size }
    return "$dayCount 天 · $exerciseCount 个动作"
}

@Preview(showBackground = true)
@Composable
private fun WeeklyPlannerPreview() {
    WorkoutThemeHost.AppTheme {
        WeeklyPlannerScreen(
            uiState =
                WeeklyPlannerUiState.Content(
                    plan =
                        WeeklyPlan(
                            id = 1L,
                            weekStartDate = LocalDate.of(2026, 4, 6),
                            days =
                                listOf(
                                    PlanDay(
                                        dayOfWeek = PlanDayOfWeek.MONDAY,
                                        exercises =
                                            listOf(
                                                PlanExercise(
                                                    id = 1L,
                                                    exerciseId = ExerciseId("push_up"),
                                                    exerciseName = "Push-Up",
                                                    exerciseShortDescription = "Upper body press",
                                                    orderIndex = 0,
                                                    setScheme = PlanSetScheme(),
                                                ),
                                            ),
                                    ),
                                ) + PlanDayOfWeek.entries.drop(1).map { PlanDay(it) },
                        ),
                    today = PlanDayOfWeek.MONDAY,
                ),
            onOpenDayDetail = {},
            onAddExercise = {},
            onOpenTemplates = {},
            onCopyCurrentWeekToNextWeek = {},
        )
    }
}
