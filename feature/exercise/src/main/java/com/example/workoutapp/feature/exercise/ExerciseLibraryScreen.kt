package com.example.workoutapp.feature.exercise

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.workoutapp.core.designsystem.component.AppContentState
import com.example.workoutapp.core.designsystem.component.AppErrorState
import com.example.workoutapp.core.designsystem.component.AppLoadingState
import com.example.workoutapp.core.designsystem.component.CatalogBrowsePositionBar
import com.example.workoutapp.core.designsystem.component.CatalogImage
import com.example.workoutapp.core.designsystem.component.calculateCatalogBrowsePosition
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.EquipmentType
import com.example.workoutapp.core.model.Exercise
import com.example.workoutapp.core.model.ExerciseAlternative
import com.example.workoutapp.core.model.ExerciseDefaultRecommendation
import com.example.workoutapp.core.model.ExerciseDifficulty
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseMedia
import com.example.workoutapp.core.model.ExercisePattern
import com.example.workoutapp.core.model.ExerciseQuery
import com.example.workoutapp.core.model.ExerciseSortOrder
import com.example.workoutapp.core.model.ExerciseTag
import com.example.workoutapp.core.model.MuscleGroup
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.TrainingSceneTag

@Composable
fun ExerciseLibraryRoute(
    viewModel: ExerciseLibraryViewModel,
    onBack: () -> Unit,
    onOpenExerciseDetail: (ExerciseId) -> Unit,
    onAddExerciseToPlan: (ExerciseId, PlanDayOfWeek) -> Unit,
    plannerDayTarget: PlanDayOfWeek? = null,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExerciseLibraryScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenExerciseDetail = onOpenExerciseDetail,
        onAddExerciseToPlan = onAddExerciseToPlan,
        plannerDayTarget = plannerDayTarget,
        onSearchChanged = viewModel::onSearchChanged,
        onToggleFavorite = viewModel::onToggleFavorite,
        onSortOrderChanged = viewModel::onSortOrderChanged,
        onFavoriteFilterChanged = viewModel::onFavoriteFilterChanged,
        onMuscleGroupToggled = viewModel::onMuscleGroupToggled,
        onEquipmentTypeToggled = viewModel::onEquipmentTypeToggled,
        onDifficultyToggled = viewModel::onDifficultyToggled,
        onPatternToggled = viewModel::onPatternToggled,
        onTrainingSceneToggled = viewModel::onTrainingSceneToggled,
        onResetFilters = viewModel::onResetFilters,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
fun ExerciseLibraryScreen(
    uiState: ExerciseLibraryUiState,
    onBack: () -> Unit,
    onOpenExerciseDetail: (ExerciseId) -> Unit,
    onAddExerciseToPlan: (ExerciseId, PlanDayOfWeek) -> Unit,
    plannerDayTarget: PlanDayOfWeek? = null,
    onSearchChanged: (String) -> Unit,
    onToggleFavorite: (ExerciseId) -> Unit,
    onSortOrderChanged: (ExerciseSortOrder) -> Unit,
    onFavoriteFilterChanged: (Boolean) -> Unit,
    onMuscleGroupToggled: (MuscleGroup) -> Unit,
    onEquipmentTypeToggled: (EquipmentType) -> Unit,
    onDifficultyToggled: (ExerciseDifficulty) -> Unit,
    onPatternToggled: (ExercisePattern) -> Unit,
    onTrainingSceneToggled: (TrainingSceneTag) -> Unit,
    onResetFilters: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        ExerciseLibraryUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = stringResource(R.string.exercise_library_loading),
            )

        is ExerciseLibraryUiState.Error ->
            AppErrorState(
                error = uiState.error,
                modifier = modifier,
                onRetryClick = onRetry,
            )

        is ExerciseLibraryUiState.Empty ->
            ExerciseLibraryContent(
                query = uiState.query,
                exercises = emptyList(),
                emptyReason = uiState.reason,
                plannerDayTarget = plannerDayTarget,
                onBack = onBack,
                onOpenExerciseDetail = onOpenExerciseDetail,
                onAddExerciseToPlan = onAddExerciseToPlan,
                onSearchChanged = onSearchChanged,
                onToggleFavorite = onToggleFavorite,
                onSortOrderChanged = onSortOrderChanged,
                onFavoriteFilterChanged = onFavoriteFilterChanged,
                onMuscleGroupToggled = onMuscleGroupToggled,
                onEquipmentTypeToggled = onEquipmentTypeToggled,
                onDifficultyToggled = onDifficultyToggled,
                onPatternToggled = onPatternToggled,
                onTrainingSceneToggled = onTrainingSceneToggled,
                onResetFilters = onResetFilters,
                onRetry = onRetry,
                modifier = modifier,
            )

        is ExerciseLibraryUiState.Content ->
            ExerciseLibraryContent(
                query = uiState.query,
                exercises = uiState.exercises,
                emptyReason = null,
                plannerDayTarget = plannerDayTarget,
                onBack = onBack,
                onOpenExerciseDetail = onOpenExerciseDetail,
                onAddExerciseToPlan = onAddExerciseToPlan,
                onSearchChanged = onSearchChanged,
                onToggleFavorite = onToggleFavorite,
                onSortOrderChanged = onSortOrderChanged,
                onFavoriteFilterChanged = onFavoriteFilterChanged,
                onMuscleGroupToggled = onMuscleGroupToggled,
                onEquipmentTypeToggled = onEquipmentTypeToggled,
                onDifficultyToggled = onDifficultyToggled,
                onPatternToggled = onPatternToggled,
                onTrainingSceneToggled = onTrainingSceneToggled,
                onResetFilters = onResetFilters,
                onRetry = onRetry,
                modifier = modifier,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseLibraryContent(
    query: ExerciseQuery,
    exercises: List<Exercise>,
    emptyReason: ExerciseLibraryEmptyReason?,
    plannerDayTarget: PlanDayOfWeek?,
    onBack: () -> Unit,
    onOpenExerciseDetail: (ExerciseId) -> Unit,
    onAddExerciseToPlan: (ExerciseId, PlanDayOfWeek) -> Unit,
    onSearchChanged: (String) -> Unit,
    onToggleFavorite: (ExerciseId) -> Unit,
    onSortOrderChanged: (ExerciseSortOrder) -> Unit,
    onFavoriteFilterChanged: (Boolean) -> Unit,
    onMuscleGroupToggled: (MuscleGroup) -> Unit,
    onEquipmentTypeToggled: (EquipmentType) -> Unit,
    onDifficultyToggled: (ExerciseDifficulty) -> Unit,
    onPatternToggled: (ExercisePattern) -> Unit,
    onTrainingSceneToggled: (TrainingSceneTag) -> Unit,
    onResetFilters: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val browsePosition by remember(exercises.size, listState) {
        derivedStateOf {
            calculateCatalogBrowsePosition(
                totalCount = exercises.size,
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
            )
        }
    }
    AppContentState(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.exercise_library_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                    }
                },
            )
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                        .padding(horizontal = WorkoutTheme.spacing.lg),
            ) {
                OutlinedTextField(
                    value = query.keyword,
                    onValueChange = onSearchChanged,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.exercise_library_search_label)) },
                    placeholder = { Text(stringResource(R.string.exercise_library_search_placeholder)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = WorkoutTheme.spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { showFilterSheet = true }) {
                        Icon(Icons.Outlined.FilterList, contentDescription = null)
                        Text(
                            text = stringResource(R.string.exercise_library_filter_button),
                            modifier = Modifier.padding(start = WorkoutTheme.spacing.xs),
                        )
                    }
                    if (query.activeFilterCount() > 0) {
                        Text(
                            text = stringResource(R.string.exercise_library_filter_active, query.activeFilterCount()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            if (emptyReason != null) {
                val emptyState = emptyReason.toStateCard()
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(WorkoutTheme.spacing.lg),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.widthIn(max = 560.dp),
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 2.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                        ) {
                            Text(
                                text = stringResource(emptyState.titleRes),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = stringResource(emptyState.messageRes),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    when (emptyReason) {
                                        ExerciseLibraryEmptyReason.LIBRARY_EMPTY -> onRetry()
                                        ExerciseLibraryEmptyReason.SEARCH_NO_RESULTS -> onSearchChanged("")
                                        ExerciseLibraryEmptyReason.FILTER_NO_RESULTS -> onResetFilters()
                                        ExerciseLibraryEmptyReason.SEARCH_AND_FILTER_NO_RESULTS -> {
                                            onSearchChanged("")
                                            onResetFilters()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(emptyState.actionRes))
                            }
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                start = WorkoutTheme.spacing.lg,
                                top = WorkoutTheme.spacing.lg,
                                end = WorkoutTheme.spacing.lg + 84.dp,
                                bottom = WorkoutTheme.spacing.lg,
                            ),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                    ) {
                        items(items = exercises, key = { it.id.value }) { exercise ->
                            ExerciseListItem(
                                exercise = exercise,
                                onOpenDetail = {
                                    if (plannerDayTarget == null) {
                                        onOpenExerciseDetail(exercise.id)
                                    } else {
                                        onAddExerciseToPlan(exercise.id, plannerDayTarget)
                                    }
                                },
                                onToggleFavorite = { onToggleFavorite(exercise.id) },
                            )
                        }
                    }
                    browsePosition?.let { position ->
                        CatalogBrowsePositionBar(
                            position = position,
                            modifier =
                                Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = WorkoutTheme.spacing.sm),
                        )
                    }
                }
            }
        }
        if (showFilterSheet) {
            ExerciseFilterSheet(
                query = query,
                onDismissRequest = { showFilterSheet = false },
                onSortOrderChanged = onSortOrderChanged,
                onFavoriteFilterChanged = onFavoriteFilterChanged,
                onMuscleGroupToggled = onMuscleGroupToggled,
                onEquipmentTypeToggled = onEquipmentTypeToggled,
                onDifficultyToggled = onDifficultyToggled,
                onPatternToggled = onPatternToggled,
                onTrainingSceneToggled = onTrainingSceneToggled,
                onResetFilters = onResetFilters,
            )
        }
    }
}

private data class ExerciseLibraryEmptyCardState(
    val titleRes: Int,
    val messageRes: Int,
    val actionRes: Int,
)

private fun ExerciseLibraryEmptyReason.toStateCard(): ExerciseLibraryEmptyCardState =
    when (this) {
        ExerciseLibraryEmptyReason.LIBRARY_EMPTY ->
            ExerciseLibraryEmptyCardState(
                titleRes = R.string.exercise_library_empty_library_title,
                messageRes = R.string.exercise_library_empty_library_message,
                actionRes = R.string.exercise_library_empty_library_action,
            )

        ExerciseLibraryEmptyReason.SEARCH_NO_RESULTS ->
            ExerciseLibraryEmptyCardState(
                titleRes = R.string.exercise_library_empty_search_title,
                messageRes = R.string.exercise_library_empty_search_message,
                actionRes = R.string.exercise_library_empty_search_action,
            )

        ExerciseLibraryEmptyReason.FILTER_NO_RESULTS ->
            ExerciseLibraryEmptyCardState(
                titleRes = R.string.exercise_library_empty_filter_title,
                messageRes = R.string.exercise_library_empty_filter_message,
                actionRes = R.string.exercise_library_empty_filter_action,
            )

        ExerciseLibraryEmptyReason.SEARCH_AND_FILTER_NO_RESULTS ->
            ExerciseLibraryEmptyCardState(
                titleRes = R.string.exercise_library_empty_combined_title,
                messageRes = R.string.exercise_library_empty_combined_message,
                actionRes = R.string.exercise_library_empty_combined_action,
            )
    }

@Composable
private fun ExerciseListItem(
    exercise: Exercise,
    onOpenDetail: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val context = LocalContext.current
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenDetail),
    ) {
        Row(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CatalogImage(
                imageAssetName = exercise.media.imageAssetName,
                placeholderLabel = exercise.media.placeholderLabel,
                modifier = Modifier.width(104.dp),
                contentDescription = exercise.name,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
                    ) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = exercise.shortDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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
                }
                Text(
                    text =
                        listOf(
                            exercise.primaryMuscleGroups.joinToString { it.label(context) },
                            exercise.equipmentTypes.joinToString { it.label(context) },
                            exercise.difficulty.label(context),
                        ).joinToString(" | "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm)) {
                    if (exercise.isFavorite) {
                        AssistChip(onClick = onToggleFavorite, label = { Text(stringResource(R.string.exercise_tag_favorite)) })
                    }
                    if (exercise.lastUsedAtEpochMillis != null) {
                        AssistChip(onClick = onOpenDetail, label = { Text(stringResource(R.string.exercise_tag_recent)) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseFilterSheet(
    query: ExerciseQuery,
    onDismissRequest: () -> Unit,
    onSortOrderChanged: (ExerciseSortOrder) -> Unit,
    onFavoriteFilterChanged: (Boolean) -> Unit,
    onMuscleGroupToggled: (MuscleGroup) -> Unit,
    onEquipmentTypeToggled: (EquipmentType) -> Unit,
    onDifficultyToggled: (ExerciseDifficulty) -> Unit,
    onPatternToggled: (ExercisePattern) -> Unit,
    onTrainingSceneToggled: (TrainingSceneTag) -> Unit,
    onResetFilters: () -> Unit,
) {
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            Text(
                text = stringResource(R.string.exercise_filter_sheet_title),
                style = MaterialTheme.typography.titleLarge,
            )
            FilterSection(title = stringResource(R.string.exercise_filter_section_sort)) {
                ExerciseSortOrder.entries.forEach { value ->
                    FilterChip(
                        selected = query.sortOrder == value,
                        onClick = { onSortOrderChanged(value) },
                        label = { Text(value.sortLabel()) },
                    )
                }
            }
            FilterSection(title = stringResource(R.string.exercise_filter_section_muscle)) {
                MuscleGroup.entries.forEach { value ->
                    FilterChip(
                        selected = query.filter.muscleGroups.contains(value),
                        onClick = { onMuscleGroupToggled(value) },
                        label = { Text(value.label(context)) },
                    )
                }
            }
            FilterSection(title = stringResource(R.string.exercise_filter_section_equipment)) {
                EquipmentType.entries.forEach { value ->
                    FilterChip(
                        selected = query.filter.equipmentTypes.contains(value),
                        onClick = { onEquipmentTypeToggled(value) },
                        label = { Text(value.label(context)) },
                    )
                }
            }
            FilterSection(title = stringResource(R.string.exercise_filter_section_difficulty)) {
                ExerciseDifficulty.entries.forEach { value ->
                    FilterChip(
                        selected = query.filter.difficulties.contains(value),
                        onClick = { onDifficultyToggled(value) },
                        label = { Text(value.label(context)) },
                    )
                }
            }
            FilterSection(title = stringResource(R.string.exercise_filter_section_pattern)) {
                ExercisePattern.entries.forEach { value ->
                    FilterChip(
                        selected = query.filter.patterns.contains(value),
                        onClick = { onPatternToggled(value) },
                        label = { Text(value.label(context)) },
                    )
                }
            }
            FilterSection(title = stringResource(R.string.exercise_filter_section_scene)) {
                TrainingSceneTag.entries.forEach { value ->
                    FilterChip(
                        selected = query.filter.trainingScenes.contains(value),
                        onClick = { onTrainingSceneToggled(value) },
                        label = { Text(value.label(context)) },
                    )
                }
            }
            FilterSection(title = stringResource(R.string.exercise_library_filter_button)) {
                FilterChip(
                    selected = query.filter.favoritesOnly,
                    onClick = { onFavoriteFilterChanged(!query.filter.favoritesOnly) },
                    label = { Text(stringResource(R.string.exercise_filter_favorites_only)) },
                )
            }
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = WorkoutTheme.spacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = onResetFilters) {
                    Text(stringResource(R.string.exercise_filter_sheet_reset))
                }
                TextButton(onClick = onDismissRequest) {
                    Text(stringResource(R.string.exercise_filter_sheet_done))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            content()
        }
    }
}

@Composable
internal fun ExerciseSortOrder.sortLabel(): String =
    when (this) {
        ExerciseSortOrder.NAME -> stringResource(R.string.exercise_sort_name)
        ExerciseSortOrder.FAVORITES_FIRST -> stringResource(R.string.exercise_sort_favorites)
        ExerciseSortOrder.RECENTLY_USED -> stringResource(R.string.exercise_sort_recent)
    }

internal fun MuscleGroup.label(context: android.content.Context): String =
    when (this) {
        MuscleGroup.CHEST -> context.getString(R.string.exercise_label_muscle_chest)
        MuscleGroup.BACK -> context.getString(R.string.exercise_label_muscle_back)
        MuscleGroup.SHOULDERS -> context.getString(R.string.exercise_label_muscle_shoulders)
        MuscleGroup.BICEPS -> context.getString(R.string.exercise_label_muscle_biceps)
        MuscleGroup.TRICEPS -> context.getString(R.string.exercise_label_muscle_triceps)
        MuscleGroup.QUADS -> context.getString(R.string.exercise_label_muscle_quads)
        MuscleGroup.HAMSTRINGS -> context.getString(R.string.exercise_label_muscle_hamstrings)
        MuscleGroup.GLUTES -> context.getString(R.string.exercise_label_muscle_glutes)
        MuscleGroup.CALVES -> context.getString(R.string.exercise_label_muscle_calves)
        MuscleGroup.CORE -> context.getString(R.string.exercise_label_muscle_core)
        MuscleGroup.FULL_BODY -> context.getString(R.string.exercise_label_muscle_full_body)
    }

internal fun EquipmentType.label(context: android.content.Context): String =
    when (this) {
        EquipmentType.BODYWEIGHT -> context.getString(R.string.exercise_label_equipment_bodyweight)
        EquipmentType.DUMBBELL -> context.getString(R.string.exercise_label_equipment_dumbbell)
        EquipmentType.BARBELL -> context.getString(R.string.exercise_label_equipment_barbell)
        EquipmentType.KETTLEBELL -> context.getString(R.string.exercise_label_equipment_kettlebell)
        EquipmentType.RESISTANCE_BAND -> context.getString(R.string.exercise_label_equipment_resistance_band)
        EquipmentType.MACHINE -> context.getString(R.string.exercise_label_equipment_machine)
        EquipmentType.CABLE -> context.getString(R.string.exercise_label_equipment_cable)
        EquipmentType.BENCH -> context.getString(R.string.exercise_label_equipment_bench)
        EquipmentType.PULL_UP_BAR -> context.getString(R.string.exercise_label_equipment_pull_up_bar)
        EquipmentType.CARDIO_MACHINE -> context.getString(R.string.exercise_label_equipment_cardio_machine)
    }

internal fun ExerciseDifficulty.label(context: android.content.Context): String =
    when (this) {
        ExerciseDifficulty.BEGINNER -> context.getString(R.string.exercise_label_difficulty_beginner)
        ExerciseDifficulty.INTERMEDIATE -> context.getString(R.string.exercise_label_difficulty_intermediate)
        ExerciseDifficulty.ADVANCED -> context.getString(R.string.exercise_label_difficulty_advanced)
    }

internal fun ExercisePattern.label(context: android.content.Context): String =
    when (this) {
        ExercisePattern.PUSH -> context.getString(R.string.exercise_label_pattern_push)
        ExercisePattern.PULL -> context.getString(R.string.exercise_label_pattern_pull)
        ExercisePattern.SQUAT -> context.getString(R.string.exercise_label_pattern_squat)
        ExercisePattern.HINGE -> context.getString(R.string.exercise_label_pattern_hinge)
        ExercisePattern.LUNGE -> context.getString(R.string.exercise_label_pattern_lunge)
        ExercisePattern.CARRY -> context.getString(R.string.exercise_label_pattern_carry)
        ExercisePattern.ROTATION -> context.getString(R.string.exercise_label_pattern_rotation)
        ExercisePattern.ISOLATION -> context.getString(R.string.exercise_label_pattern_isolation)
        ExercisePattern.CARDIO -> context.getString(R.string.exercise_label_pattern_cardio)
        ExercisePattern.MOBILITY -> context.getString(R.string.exercise_label_pattern_mobility)
    }

internal fun TrainingSceneTag.label(context: android.content.Context): String =
    when (this) {
        TrainingSceneTag.GYM -> context.getString(R.string.exercise_label_scene_gym)
        TrainingSceneTag.HOME -> context.getString(R.string.exercise_label_scene_home)
        TrainingSceneTag.HYBRID -> context.getString(R.string.exercise_label_scene_hybrid)
    }

@Preview(showBackground = true)
@Composable
private fun ExerciseLibraryScreenPreview() {
    WorkoutThemeHost.AppTheme {
        ExerciseLibraryScreen(
            uiState =
                ExerciseLibraryUiState.Content(
                    query = ExerciseQuery(),
                    exercises = sampleExercises(),
                ),
            onBack = {},
            onOpenExerciseDetail = {},
            onAddExerciseToPlan = { _, _ -> },
            onSearchChanged = {},
            onToggleFavorite = {},
            onSortOrderChanged = {},
            onFavoriteFilterChanged = {},
            onMuscleGroupToggled = {},
            onEquipmentTypeToggled = {},
            onDifficultyToggled = {},
            onPatternToggled = {},
            onTrainingSceneToggled = {},
            onResetFilters = {},
            onRetry = {},
        )
    }
}

internal fun sampleExercises(): List<Exercise> =
    listOf(
        Exercise(
            id = ExerciseId("push_up"),
            name = "Push-Up",
            shortDescription = "A bodyweight chest press that builds pressing control.",
            primaryMuscleGroups = listOf(MuscleGroup.CHEST),
            secondaryMuscleGroups = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS, MuscleGroup.CORE),
            equipmentTypes = listOf(EquipmentType.BODYWEIGHT),
            difficulty = ExerciseDifficulty.BEGINNER,
            pattern = ExercisePattern.PUSH,
            trainingScenes = listOf(TrainingSceneTag.HOME, TrainingSceneTag.HYBRID),
            tags = listOf(ExerciseTag.COMPOUND, ExerciseTag.STRENGTH),
            media = ExerciseMedia(placeholderLabel = "Action placeholder"),
            steps = listOf("Step 1", "Step 2", "Step 3"),
            breathing = "Inhale down, exhale up.",
            commonMistakes = listOf("Sagging hips"),
            defaultRecommendation = ExerciseDefaultRecommendation(sets = 3, reps = "8-15", restSeconds = 60),
            alternatives =
                listOf(
                    ExerciseAlternative(
                        exerciseId = ExerciseId("incline_push_up"),
                        name = "Incline Push-Up",
                        reason = "Use a higher hand position to reduce the load.",
                    ),
                ),
            isFavorite = true,
            lastUsedAtEpochMillis = 1L,
        ),
        Exercise(
            id = ExerciseId("goblet_squat"),
            name = "Goblet Squat",
            shortDescription = "A front-loaded squat that is easy to teach and repeat.",
            primaryMuscleGroups = listOf(MuscleGroup.QUADS),
            secondaryMuscleGroups = listOf(MuscleGroup.GLUTES, MuscleGroup.CORE),
            equipmentTypes = listOf(EquipmentType.DUMBBELL),
            difficulty = ExerciseDifficulty.BEGINNER,
            pattern = ExercisePattern.SQUAT,
            trainingScenes = listOf(TrainingSceneTag.HOME, TrainingSceneTag.HYBRID),
            tags = listOf(ExerciseTag.COMPOUND),
            media = ExerciseMedia(placeholderLabel = "Action placeholder"),
            steps = listOf("Step 1", "Step 2", "Step 3"),
            breathing = "Inhale down, exhale up.",
            commonMistakes = listOf("Knees collapse"),
            defaultRecommendation = ExerciseDefaultRecommendation(sets = 4, reps = "6-12", restSeconds = 90),
        ),
    )
