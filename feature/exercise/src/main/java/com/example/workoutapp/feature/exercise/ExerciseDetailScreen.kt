package com.example.workoutapp.feature.exercise

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.workoutapp.core.designsystem.component.AppContentState
import com.example.workoutapp.core.designsystem.component.AppErrorState
import com.example.workoutapp.core.designsystem.component.AppLoadingState
import com.example.workoutapp.core.designsystem.component.CatalogImage
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.Exercise
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.PlanDayOfWeek

@Composable
fun ExerciseDetailRoute(
    viewModel: ExerciseDetailViewModel,
    onBack: () -> Unit,
    onOpenExerciseDetail: (ExerciseId) -> Unit,
    onAddExerciseToPlan: (ExerciseId, PlanDayOfWeek) -> Unit,
    plannerDayTarget: PlanDayOfWeek? = null,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExerciseDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenExerciseDetail = onOpenExerciseDetail,
        onAddExerciseToPlan = onAddExerciseToPlan,
        plannerDayTarget = plannerDayTarget,
        onToggleFavorite = viewModel::onToggleFavorite,
        onMarkRecentlyUsed = viewModel::onMarkRecentlyUsed,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
fun ExerciseDetailScreen(
    uiState: ExerciseDetailUiState,
    onBack: () -> Unit,
    onOpenExerciseDetail: (ExerciseId) -> Unit,
    onAddExerciseToPlan: (ExerciseId, PlanDayOfWeek) -> Unit,
    plannerDayTarget: PlanDayOfWeek? = null,
    onToggleFavorite: () -> Unit,
    onMarkRecentlyUsed: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        ExerciseDetailUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = stringResource(R.string.exercise_detail_loading),
            )

        is ExerciseDetailUiState.Error ->
            AppErrorState(
                error = uiState.error,
                modifier = modifier,
                onRetryClick = onRetry,
            )

        is ExerciseDetailUiState.Content ->
            ExerciseDetailContent(
                exercise = uiState.exercise,
                onBack = onBack,
                onOpenExerciseDetail = onOpenExerciseDetail,
                onAddExerciseToPlan = onAddExerciseToPlan,
                plannerDayTarget = plannerDayTarget,
                onToggleFavorite = onToggleFavorite,
                onMarkRecentlyUsed = onMarkRecentlyUsed,
                modifier = modifier,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseDetailContent(
    exercise: Exercise,
    onBack: () -> Unit,
    onOpenExerciseDetail: (ExerciseId) -> Unit,
    onAddExerciseToPlan: (ExerciseId, PlanDayOfWeek) -> Unit,
    plannerDayTarget: PlanDayOfWeek? = null,
    onToggleFavorite: () -> Unit,
    onMarkRecentlyUsed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showDayPicker by rememberSaveable { mutableStateOf(false) }
    AppContentState(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.exercise_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (exercise.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                            contentDescription = null,
                            tint =
                                if (exercise.isFavorite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }
                },
            )
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(WorkoutTheme.spacing.lg)
                        .widthIn(max = 840.dp),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            ) {
                Text(text = exercise.name, style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = exercise.shortDescription,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    tonalElevation = 2.dp,
                ) {
                    CatalogImage(
                        imageAssetName = exercise.media.imageAssetName,
                        placeholderLabel =
                            exercise.media.placeholderLabel.ifBlank {
                                stringResource(
                                    R.string.exercise_detail_media_placeholder,
                                )
                            },
                        modifier = Modifier.fillMaxWidth(),
                        aspectRatio = 16f / 9f,
                        contentDescription = exercise.name,
                    )
                }
                DetailMetaCard(
                    title = stringResource(R.string.exercise_detail_primary_muscles),
                    value = exercise.primaryMuscleGroups.joinToString { it.label(context) },
                )
                if (exercise.secondaryMuscleGroups.isNotEmpty()) {
                    DetailMetaCard(
                        title = stringResource(R.string.exercise_detail_secondary_muscles),
                        value = exercise.secondaryMuscleGroups.joinToString { it.label(context) },
                    )
                }
                DetailMetaCard(
                    title = stringResource(R.string.exercise_detail_equipment),
                    value = exercise.equipmentTypes.joinToString { it.label(context) },
                )
                DetailMetaCard(
                    title = stringResource(R.string.exercise_detail_difficulty),
                    value = exercise.difficulty.label(context),
                )
                DetailMetaCard(
                    title = stringResource(R.string.exercise_detail_pattern),
                    value = exercise.pattern.label(context),
                )
                DetailMetaCard(
                    title = stringResource(R.string.exercise_detail_scene),
                    value = exercise.trainingScenes.joinToString { it.label(context) },
                )
                DetailListCard(
                    title = stringResource(R.string.exercise_detail_steps),
                    items = exercise.steps,
                )
                DetailTextCard(
                    title = stringResource(R.string.exercise_detail_breathing),
                    value = exercise.breathing,
                )
                DetailListCard(
                    title = stringResource(R.string.exercise_detail_mistakes),
                    items = exercise.commonMistakes,
                )
                DetailTextCard(
                    title = stringResource(R.string.exercise_detail_default),
                    value =
                        stringResource(
                            R.string.exercise_detail_default_value,
                            exercise.defaultRecommendation.sets,
                            exercise.defaultRecommendation.reps,
                            exercise.defaultRecommendation.restSeconds,
                        ),
                )
                if (exercise.alternatives.isNotEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                        ) {
                            Text(
                                text = stringResource(R.string.exercise_detail_alternatives),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            exercise.alternatives.forEach { alternative ->
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenExerciseDetail(alternative.exerciseId) }
                                            .padding(vertical = WorkoutTheme.spacing.xs),
                                ) {
                                    Text(
                                        text = alternative.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = alternative.reason,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                ) {
                    Button(
                        onClick = onMarkRecentlyUsed,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.exercise_detail_mark_recent))
                    }
                    OutlinedButton(
                        onClick = {
                            if (plannerDayTarget == null) {
                                showDayPicker = true
                            } else {
                                onAddExerciseToPlan(exercise.id, plannerDayTarget)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.exercise_detail_plan_add))
                    }
                }
            }
        }
    }
    if (showDayPicker) {
        AlertDialog(
            onDismissRequest = { showDayPicker = false },
            title = { Text(stringResource(R.string.exercise_plan_pick_day_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs)) {
                    PlanDayOfWeek.entries.forEach { dayOfWeek ->
                        TextButton(
                            onClick = {
                                showDayPicker = false
                                onAddExerciseToPlan(exercise.id, dayOfWeek)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(dayOfWeek.label())
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showDayPicker = false }) {
                    Text(stringResource(R.string.exercise_action_cancel))
                }
            },
        )
    }
}

@Composable
private fun DetailMetaCard(
    title: String,
    value: String,
) {
    DetailTextCard(title = title, value = value)
}

@Composable
private fun DetailTextCard(
    title: String,
    value: String,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailListCard(
    title: String,
    items: List<String>,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            items.forEach { item ->
                Text(
                    text = "- $item",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlanDayOfWeek.label(): String =
    when (this) {
        PlanDayOfWeek.MONDAY -> stringResource(R.string.exercise_plan_day_monday)
        PlanDayOfWeek.TUESDAY -> stringResource(R.string.exercise_plan_day_tuesday)
        PlanDayOfWeek.WEDNESDAY -> stringResource(R.string.exercise_plan_day_wednesday)
        PlanDayOfWeek.THURSDAY -> stringResource(R.string.exercise_plan_day_thursday)
        PlanDayOfWeek.FRIDAY -> stringResource(R.string.exercise_plan_day_friday)
        PlanDayOfWeek.SATURDAY -> stringResource(R.string.exercise_plan_day_saturday)
        PlanDayOfWeek.SUNDAY -> stringResource(R.string.exercise_plan_day_sunday)
    }

@Preview(showBackground = true)
@Composable
private fun ExerciseDetailScreenPreview() {
    WorkoutThemeHost.AppTheme {
        ExerciseDetailScreen(
            uiState = ExerciseDetailUiState.Content(sampleExercises().first()),
            onBack = {},
            onOpenExerciseDetail = {},
            onAddExerciseToPlan = { _, _ -> },
            onToggleFavorite = {},
            onMarkRecentlyUsed = {},
            onRetry = {},
        )
    }
}
