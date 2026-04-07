package com.example.workoutapp.feature.workout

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
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.designsystem.component.AppContentState
import com.example.workoutapp.core.designsystem.component.AppEmptyState
import com.example.workoutapp.core.designsystem.component.AppErrorState
import com.example.workoutapp.core.designsystem.component.AppLoadingState
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.Exercise
import com.example.workoutapp.core.model.ExerciseDefaultRecommendation
import com.example.workoutapp.core.model.ExerciseDifficulty
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseMedia
import com.example.workoutapp.core.model.ExercisePattern
import com.example.workoutapp.core.model.ExerciseTag
import com.example.workoutapp.core.model.MuscleGroup
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.PlanSetScheme
import com.example.workoutapp.core.model.PlanTargetType
import com.example.workoutapp.core.model.SessionExercise
import com.example.workoutapp.core.model.SessionExerciseStatus
import com.example.workoutapp.core.model.SetRecord
import com.example.workoutapp.core.model.SetRecordStatus
import com.example.workoutapp.core.model.TodayWorkoutEntry
import com.example.workoutapp.core.model.TrainingSceneTag
import com.example.workoutapp.core.model.WorkoutSession
import com.example.workoutapp.core.model.WorkoutSessionId
import com.example.workoutapp.core.model.WorkoutSessionStatus
import com.example.workoutapp.core.model.WorkoutSummary

@Composable
fun TodayWorkoutHubRoute(
    viewModel: TodayWorkoutHubViewModel = hiltViewModel(),
    onOpenWorkoutSession: (PlanDayOfWeek?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TodayWorkoutHubScreen(
        uiState = uiState,
        onOpenWorkoutSession = onOpenWorkoutSession,
        modifier = modifier,
    )
}

@Composable
fun WorkoutSessionRoute(
    viewModel: WorkoutSessionViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onOpenComplete: (WorkoutSessionId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is WorkoutSessionEffect.OpenComplete -> onOpenComplete(effect.sessionId)
            }
        }
    }

    WorkoutSessionScreen(
        uiState = uiState,
        onBack = onBack,
        onCompleteSet = viewModel::completeSet,
        onAddExtraSet = viewModel::addExtraSet,
        onSkipExercise = viewModel::skipExercise,
        onOpenReplacementPicker = viewModel::openReplacementPicker,
        onDismissReplacementPicker = viewModel::dismissReplacementPicker,
        onReplacementSearchChanged = viewModel::updateReplacementSearchQuery,
        onReplaceExercise = viewModel::replaceExercise,
        onAdjustRestTimer = viewModel::adjustRestTimer,
        onSkipRestTimer = viewModel::skipRestTimer,
        onFinishWorkout = viewModel::finishWorkout,
        modifier = modifier,
    )
}

@Composable
fun WorkoutCompleteRoute(
    viewModel: WorkoutCompleteViewModel = hiltViewModel(),
    onBackToWorkout: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WorkoutCompleteScreen(
        uiState = uiState,
        onBackToWorkout = onBackToWorkout,
        onBackToHome = onBackToHome,
        modifier = modifier,
    )
}

@Composable
fun TodayWorkoutHubScreen(
    uiState: TodayWorkoutHubUiState,
    onOpenWorkoutSession: (PlanDayOfWeek?) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        TodayWorkoutHubUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = stringResource(R.string.workout_hub_loading),
            )

        is TodayWorkoutHubUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is TodayWorkoutHubUiState.Empty ->
            AppEmptyState(
                title = UiText.StringResource(R.string.workout_hub_empty_title),
                message = UiText.StringResource(R.string.workout_hub_empty_message),
                modifier = modifier,
            )

        is TodayWorkoutHubUiState.Content ->
            TodayWorkoutHubContent(
                entry = uiState.entry,
                onOpenWorkoutSession = onOpenWorkoutSession,
                modifier = modifier,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TodayWorkoutHubContent(
    entry: TodayWorkoutEntry,
    onOpenWorkoutSession: (PlanDayOfWeek?) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppContentState(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.workout_hub_title)) },
            )
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .widthIn(max = 840.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(WorkoutTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                ) {
                    ElevatedCard {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                        ) {
                            Text(
                                text =
                                    if (entry.hasActiveSession) {
                                        stringResource(R.string.workout_hub_resume_title)
                                    } else {
                                        stringResource(R.string.workout_hub_start_title)
                                    },
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text =
                                    if (entry.hasActiveSession) {
                                        stringResource(R.string.workout_hub_resume_message, entry.activeExerciseName.orEmpty())
                                    } else {
                                        stringResource(R.string.workout_hub_plan_message, entry.dayOfWeek.label(), entry.exerciseCount)
                                    },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    onOpenWorkoutSession(
                                        if (entry.hasActiveSession) null else entry.dayOfWeek,
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector =
                                        if (entry.hasActiveSession) {
                                            Icons.Outlined.PlayCircleOutline
                                        } else {
                                            Icons.Outlined.FitnessCenter
                                        },
                                    contentDescription = null,
                                )
                                Text(
                                    text =
                                        if (entry.hasActiveSession) {
                                            stringResource(R.string.workout_action_resume)
                                        } else {
                                            stringResource(R.string.workout_action_start)
                                        },
                                    modifier = Modifier.padding(start = WorkoutTheme.spacing.sm),
                                )
                            }
                        }
                    }
                    ElevatedCard {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
                        ) {
                            Text(
                                text = stringResource(R.string.workout_hub_today_plan_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text =
                                    if (entry.hasPlan) {
                                        stringResource(
                                            R.string.workout_hub_today_plan_body,
                                            entry.exerciseCount,
                                            entry.firstExerciseName.orEmpty(),
                                        )
                                    } else {
                                        stringResource(R.string.workout_hub_no_plan_short)
                                    },
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkoutSessionScreen(
    uiState: WorkoutSessionUiState,
    onBack: () -> Unit,
    onCompleteSet: (Long, Long, String, String, String, String) -> Unit,
    onAddExtraSet: (Long) -> Unit,
    onSkipExercise: (Long) -> Unit,
    onOpenReplacementPicker: (Long) -> Unit,
    onDismissReplacementPicker: () -> Unit,
    onReplacementSearchChanged: (String) -> Unit,
    onReplaceExercise: (ExerciseId) -> Unit,
    onAdjustRestTimer: (Int) -> Unit,
    onSkipRestTimer: () -> Unit,
    onFinishWorkout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        WorkoutSessionUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = stringResource(R.string.workout_session_loading),
            )

        is WorkoutSessionUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is WorkoutSessionUiState.Content ->
            WorkoutSessionContent(
                uiState = uiState,
                onBack = onBack,
                onCompleteSet = onCompleteSet,
                onAddExtraSet = onAddExtraSet,
                onSkipExercise = onSkipExercise,
                onOpenReplacementPicker = onOpenReplacementPicker,
                onDismissReplacementPicker = onDismissReplacementPicker,
                onReplacementSearchChanged = onReplacementSearchChanged,
                onReplaceExercise = onReplaceExercise,
                onAdjustRestTimer = onAdjustRestTimer,
                onSkipRestTimer = onSkipRestTimer,
                onFinishWorkout = onFinishWorkout,
                modifier = modifier,
            )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutSessionContent(
    uiState: WorkoutSessionUiState.Content,
    onBack: () -> Unit,
    onCompleteSet: (Long, Long, String, String, String, String) -> Unit,
    onAddExtraSet: (Long) -> Unit,
    onSkipExercise: (Long) -> Unit,
    onOpenReplacementPicker: (Long) -> Unit,
    onDismissReplacementPicker: () -> Unit,
    onReplacementSearchChanged: (String) -> Unit,
    onReplaceExercise: (ExerciseId) -> Unit,
    onAdjustRestTimer: (Int) -> Unit,
    onSkipRestTimer: () -> Unit,
    onFinishWorkout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val session = uiState.session
    val currentExercise = session.currentExercise
    val completedExerciseCount = session.exercises.count { it.status == SessionExerciseStatus.COMPLETED }
    val skippedExerciseCount = session.exercises.count { it.status == SessionExerciseStatus.SKIPPED }
    val completedSetCount = session.exercises.sumOf { exercise -> exercise.setRecords.count { it.status == SetRecordStatus.COMPLETED } }

    AppContentState(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.workout_session_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    Text(
                        text = session.statusLabel(),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(end = WorkoutTheme.spacing.md),
                    )
                },
            )
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(WorkoutTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            ) {
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.workout_progress_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text =
                                stringResource(
                                    R.string.workout_progress_body,
                                    completedExerciseCount,
                                    skippedExerciseCount,
                                    completedSetCount,
                                    session.exercises.size,
                                ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }

                currentExercise?.let { exercise ->
                    CurrentExerciseCard(
                        sessionExercise = exercise,
                        onCompleteSet = onCompleteSet,
                        onAddExtraSet = onAddExtraSet,
                        onSkipExercise = onSkipExercise,
                        onOpenReplacementPicker = onOpenReplacementPicker,
                    )
                }

                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.workout_upcoming_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        session.exercises.forEachIndexed { index, exercise ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = exercise.exerciseName,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Text(
                                        text = exercise.status.label(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (exercise.wasReplaced) {
                                    AssistChip(
                                        onClick = {},
                                        enabled = false,
                                        label = { Text(stringResource(R.string.workout_replaced_chip)) },
                                    )
                                }
                            }
                            if (index != session.exercises.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = WorkoutTheme.spacing.xs))
                            }
                        }
                    }
                }

                Button(
                    onClick = onFinishWorkout,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isFinishing,
                ) {
                    Text(
                        text =
                            if (uiState.isFinishing) {
                                stringResource(R.string.workout_finish_loading)
                            } else {
                                stringResource(R.string.workout_finish)
                            },
                    )
                }
            }
        }

        uiState.session.activeRestTimer?.let { restTimer ->
            if (restTimer.isActive) {
                RestTimerSheet(
                    remainingSeconds = restTimer.remainingSeconds(uiState.nowEpochMillis),
                    onAdjustRestTimer = onAdjustRestTimer,
                    onSkipRestTimer = onSkipRestTimer,
                )
            }
        }

        uiState.replacementPicker?.let { pickerState ->
            ReplacementPickerSheet(
                pickerState = pickerState,
                onDismissRequest = onDismissReplacementPicker,
                onQueryChanged = onReplacementSearchChanged,
                onReplaceExercise = onReplaceExercise,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrentExerciseCard(
    sessionExercise: SessionExercise,
    onCompleteSet: (Long, Long, String, String, String, String) -> Unit,
    onAddExtraSet: (Long) -> Unit,
    onSkipExercise: (Long) -> Unit,
    onOpenReplacementPicker: (Long) -> Unit,
) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            Text(
                text = stringResource(R.string.workout_current_exercise),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = sessionExercise.exerciseName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = sessionExercise.exerciseShortDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            ) {
                AssistChip(
                    onClick = { onAddExtraSet(sessionExercise.id) },
                    label = { Text(stringResource(R.string.workout_add_extra_set)) },
                )
                AssistChip(
                    onClick = { onOpenReplacementPicker(sessionExercise.id) },
                    label = { Text(stringResource(R.string.workout_replace_exercise)) },
                    leadingIcon = {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null)
                    },
                )
                AssistChip(
                    onClick = { onSkipExercise(sessionExercise.id) },
                    label = { Text(stringResource(R.string.workout_skip_exercise)) },
                )
            }
            sessionExercise.setRecords.forEach { setRecord ->
                SetLoggingRow(
                    sessionExerciseId = sessionExercise.id,
                    setRecord = setRecord,
                    onCompleteSet = onCompleteSet,
                )
            }
        }
    }
}

@Composable
fun SetLoggingRow(
    sessionExerciseId: Long,
    setRecord: SetRecord,
    onCompleteSet: (Long, Long, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var valueText by rememberSaveable(setRecord.id) {
        mutableStateOf(
            when (setRecord.targetType) {
                PlanTargetType.REPS -> (setRecord.actualReps ?: setRecord.targetReps)?.toString().orEmpty()
                PlanTargetType.DURATION_SECONDS ->
                    (setRecord.actualDurationSeconds ?: setRecord.targetDurationSeconds)?.toString().orEmpty()
            },
        )
    }
    var weightText by rememberSaveable(setRecord.id) {
        mutableStateOf(
            setRecord.actualWeightKg?.toString() ?: setRecord.targetWeightKg?.toString().orEmpty(),
        )
    }
    var notesText by rememberSaveable(setRecord.id) { mutableStateOf(setRecord.notes) }
    var rpeText by rememberSaveable(setRecord.id) { mutableStateOf(setRecord.rpe?.toString().orEmpty()) }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        if (setRecord.isWarmUpSet) {
                            stringResource(R.string.workout_set_warmup, setRecord.setIndex + 1)
                        } else {
                            stringResource(R.string.workout_set_title, setRecord.setIndex + 1)
                        },
                    style = MaterialTheme.typography.titleSmall,
                )
                if (setRecord.status == SetRecordStatus.COMPLETED) {
                    Icon(Icons.Outlined.CheckCircleOutline, contentDescription = null)
                }
            }
            Text(
                text = setRecord.targetLabel(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            ) {
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    modifier = Modifier.weight(1f),
                    label = {
                        Text(
                            text =
                                if (setRecord.targetType == PlanTargetType.REPS) {
                                    stringResource(R.string.workout_field_actual_reps)
                                } else {
                                    stringResource(R.string.workout_field_actual_duration)
                                },
                        )
                    },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.workout_field_actual_weight)) },
                    singleLine = true,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            ) {
                OutlinedTextField(
                    value = rpeText,
                    onValueChange = { rpeText = it },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.workout_field_rpe)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    modifier = Modifier.weight(2f),
                    label = { Text(stringResource(R.string.workout_field_notes)) },
                    singleLine = true,
                )
            }
            Button(
                onClick = {
                    onCompleteSet(
                        sessionExerciseId,
                        setRecord.id,
                        valueText,
                        weightText,
                        notesText,
                        rpeText,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text =
                        if (setRecord.status == SetRecordStatus.COMPLETED) {
                            stringResource(R.string.workout_action_update_set)
                        } else {
                            stringResource(R.string.workout_action_complete_set)
                        },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestTimerSheet(
    remainingSeconds: Int,
    onAdjustRestTimer: (Int) -> Unit,
    onSkipRestTimer: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onSkipRestTimer,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            Text(
                text = stringResource(R.string.workout_rest_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.workout_rest_remaining, remainingSeconds),
                style = MaterialTheme.typography.displaySmall,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            ) {
                OutlinedButton(
                    onClick = { onAdjustRestTimer(-15) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.workout_rest_minus))
                }
                OutlinedButton(
                    onClick = { onAdjustRestTimer(15) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.workout_rest_plus))
                }
            }
            Button(
                onClick = onSkipRestTimer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.workout_rest_skip))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReplacementPickerSheet(
    pickerState: WorkoutReplacementPickerUiState,
    onDismissRequest: () -> Unit,
    onQueryChanged: (String) -> Unit,
    onReplaceExercise: (ExerciseId) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            Text(
                text = stringResource(R.string.workout_replace_picker_title, pickerState.currentExerciseName),
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedTextField(
                value = pickerState.query,
                onValueChange = onQueryChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.workout_replace_search)) },
                singleLine = true,
            )
            if (pickerState.alternatives.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.workout_replace_alternatives),
                    style = MaterialTheme.typography.titleMedium,
                )
                pickerState.alternatives.forEach { exercise ->
                    ExerciseReplacementRow(
                        exercise = exercise,
                        onReplaceExercise = onReplaceExercise,
                    )
                }
            }
            Text(
                text = stringResource(R.string.workout_replace_library),
                style = MaterialTheme.typography.titleMedium,
            )
            pickerState.libraryExercises.take(12).forEach { exercise ->
                ExerciseReplacementRow(
                    exercise = exercise,
                    onReplaceExercise = onReplaceExercise,
                )
            }
        }
    }
}

@Composable
private fun ExerciseReplacementRow(
    exercise: Exercise,
    onReplaceExercise: (ExerciseId) -> Unit,
) {
    Surface(
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(WorkoutTheme.spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = exercise.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = exercise.shortDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = { onReplaceExercise(exercise.id) }) {
                Text(stringResource(R.string.workout_replace_confirm))
            }
        }
    }
}

@Composable
fun WorkoutCompleteScreen(
    uiState: WorkoutCompleteUiState,
    onBackToWorkout: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        WorkoutCompleteUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = stringResource(R.string.workout_complete_loading),
            )

        is WorkoutCompleteUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is WorkoutCompleteUiState.Content ->
            WorkoutCompleteContent(
                session = uiState.session,
                summary = uiState.summary,
                onBackToWorkout = onBackToWorkout,
                onBackToHome = onBackToHome,
                modifier = modifier,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutCompleteContent(
    session: WorkoutSession,
    summary: WorkoutSummary,
    onBackToWorkout: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppContentState(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.workout_complete_title)) },
            )
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(WorkoutTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            ) {
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.workout_complete_summary_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(text = stringResource(R.string.workout_complete_duration, summary.durationSeconds / 60L))
                        Text(text = stringResource(R.string.workout_complete_sets, summary.completedSetCount))
                        Text(
                            text =
                                stringResource(
                                    R.string.workout_complete_exercises,
                                    summary.completedExerciseCount,
                                    summary.skippedExerciseCount,
                                ),
                        )
                        Text(text = stringResource(R.string.workout_complete_volume, summary.totalVolumeKg))
                        Text(
                            text =
                                summary.estimatedCalories?.let { calories ->
                                    stringResource(R.string.workout_complete_calories, calories)
                                } ?: stringResource(R.string.workout_complete_calories_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (summary.personalRecords.isNotEmpty()) {
                    ElevatedCard {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                        ) {
                            Text(
                                text = stringResource(R.string.workout_complete_pr_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            summary.personalRecords.forEach { record ->
                                Text(
                                    text =
                                        stringResource(
                                            R.string.workout_complete_pr_item,
                                            record.exerciseName,
                                            record.reason,
                                            record.valueLabel,
                                        ),
                                )
                            }
                        }
                    }
                }
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.workout_complete_source_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text =
                                session.sourceDayOfWeek?.let { day ->
                                    stringResource(R.string.workout_complete_source_body, day.label())
                                } ?: stringResource(R.string.workout_complete_source_empty),
                        )
                    }
                }
                Button(onClick = onBackToWorkout, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.workout_complete_back_workout))
                }
                OutlinedButton(onClick = onBackToHome, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.workout_complete_back_home))
                }
            }
        }
    }
}

@Composable
private fun SetRecord.targetLabel(): String =
    when (targetType) {
        PlanTargetType.REPS ->
            stringResource(
                R.string.workout_target_reps,
                targetReps ?: 0,
                targetWeightKg?.toString() ?: "-",
            )

        PlanTargetType.DURATION_SECONDS ->
            stringResource(
                R.string.workout_target_duration,
                targetDurationSeconds ?: 0,
                targetWeightKg?.toString() ?: "-",
            )
    }

@Composable
private fun SessionExerciseStatus.label(): String =
    when (this) {
        SessionExerciseStatus.PENDING -> stringResource(R.string.workout_status_pending)
        SessionExerciseStatus.ACTIVE -> stringResource(R.string.workout_status_active)
        SessionExerciseStatus.COMPLETED -> stringResource(R.string.workout_status_completed)
        SessionExerciseStatus.SKIPPED -> stringResource(R.string.workout_status_skipped)
    }

@Composable
private fun WorkoutSession.statusLabel(): String =
    when (status) {
        WorkoutSessionStatus.IN_PROGRESS -> stringResource(R.string.workout_status_in_progress)
        WorkoutSessionStatus.COMPLETED -> stringResource(R.string.workout_status_completed)
        WorkoutSessionStatus.ABANDONED -> stringResource(R.string.workout_status_abandoned)
    }

@Composable
private fun PlanDayOfWeek.label(): String =
    when (this) {
        PlanDayOfWeek.MONDAY -> stringResource(R.string.workout_day_monday)
        PlanDayOfWeek.TUESDAY -> stringResource(R.string.workout_day_tuesday)
        PlanDayOfWeek.WEDNESDAY -> stringResource(R.string.workout_day_wednesday)
        PlanDayOfWeek.THURSDAY -> stringResource(R.string.workout_day_thursday)
        PlanDayOfWeek.FRIDAY -> stringResource(R.string.workout_day_friday)
        PlanDayOfWeek.SATURDAY -> stringResource(R.string.workout_day_saturday)
        PlanDayOfWeek.SUNDAY -> stringResource(R.string.workout_day_sunday)
    }

@Preview(showBackground = true)
@Composable
private fun TodayWorkoutHubPreview() {
    WorkoutThemeHost.AppTheme {
        TodayWorkoutHubScreen(
            uiState =
                TodayWorkoutHubUiState.Content(
                    TodayWorkoutEntry(
                        dayOfWeek = PlanDayOfWeek.MONDAY,
                        exerciseCount = 4,
                        firstExerciseName = "Push-Up",
                    ),
                ),
            onOpenWorkoutSession = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WorkoutCompletePreview() {
    WorkoutThemeHost.AppTheme {
        WorkoutCompleteScreen(
            uiState =
                WorkoutCompleteUiState.Content(
                    session = previewSession(),
                    summary =
                        WorkoutSummary(
                            sessionId = WorkoutSessionId(1L),
                            durationSeconds = 2_700L,
                            completedSetCount = 9,
                            completedExerciseCount = 3,
                            skippedExerciseCount = 1,
                            totalVolumeKg = 2_400.0,
                            estimatedCalories = 180.0,
                        ),
                ),
            onBackToWorkout = {},
            onBackToHome = {},
        )
    }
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
                    exerciseShortDescription = "Chest and triceps focus",
                    orderIndex = 0,
                    setScheme = PlanSetScheme(setCount = 3, targetReps = 12, weightKg = null, restSeconds = 60),
                    status = SessionExerciseStatus.ACTIVE,
                    setRecords =
                        listOf(
                            SetRecord(
                                id = 1L,
                                setIndex = 0,
                                targetType = PlanTargetType.REPS,
                                targetReps = 12,
                                status = SetRecordStatus.COMPLETED,
                                actualReps = 12,
                            ),
                            SetRecord(
                                id = 2L,
                                setIndex = 1,
                                targetType = PlanTargetType.REPS,
                                targetReps = 12,
                            ),
                        ),
                ),
                SessionExercise(
                    id = 2L,
                    exerciseId = ExerciseId("squat"),
                    exerciseName = "Goblet Squat",
                    exerciseShortDescription = "Lower body strength",
                    orderIndex = 1,
                    setScheme = PlanSetScheme(setCount = 3, targetReps = 10, weightKg = 16.0, restSeconds = 75),
                    status = SessionExerciseStatus.PENDING,
                ),
            ),
    )

private fun previewExercise(
    id: String,
    name: String,
): Exercise =
    Exercise(
        id = ExerciseId(id),
        name = name,
        shortDescription = "Preview exercise",
        primaryMuscleGroups = listOf(MuscleGroup.CHEST),
        equipmentTypes = emptyList(),
        difficulty = ExerciseDifficulty.BEGINNER,
        pattern = ExercisePattern.PUSH,
        trainingScenes = listOf(TrainingSceneTag.HOME),
        tags = listOf(ExerciseTag.STRENGTH),
        media = ExerciseMedia(placeholderLabel = "Preview"),
        steps = listOf("Step 1"),
        breathing = "Steady breathing",
        commonMistakes = listOf("Rushing"),
        defaultRecommendation = ExerciseDefaultRecommendation(sets = 3, reps = "12", restSeconds = 60),
    )
