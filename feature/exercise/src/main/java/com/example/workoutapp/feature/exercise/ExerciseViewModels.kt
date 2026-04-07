package com.example.workoutapp.feature.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.common.error.AppError
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.model.AppRoute
import com.example.workoutapp.core.model.EquipmentType
import com.example.workoutapp.core.model.Exercise
import com.example.workoutapp.core.model.ExerciseDifficulty
import com.example.workoutapp.core.model.ExerciseFilter
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseLibraryRepository
import com.example.workoutapp.core.model.ExercisePattern
import com.example.workoutapp.core.model.ExerciseQuery
import com.example.workoutapp.core.model.ExerciseSortOrder
import com.example.workoutapp.core.model.MuscleGroup
import com.example.workoutapp.core.model.TrainingSceneTag
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ExerciseLibraryUiState {
    data object Loading : ExerciseLibraryUiState

    data class Error(val error: AppError) : ExerciseLibraryUiState

    data class Empty(
        val query: ExerciseQuery,
        val reason: ExerciseLibraryEmptyReason,
    ) : ExerciseLibraryUiState

    data class Content(
        val query: ExerciseQuery,
        val exercises: List<Exercise>,
    ) : ExerciseLibraryUiState
}

enum class ExerciseLibraryEmptyReason {
    LIBRARY_EMPTY,
    SEARCH_NO_RESULTS,
    FILTER_NO_RESULTS,
    SEARCH_AND_FILTER_NO_RESULTS,
}

sealed interface ExerciseDetailUiState {
    data object Loading : ExerciseDetailUiState

    data class Error(val error: AppError) : ExerciseDetailUiState

    data class Content(val exercise: Exercise) : ExerciseDetailUiState
}

@HiltViewModel
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ExerciseLibraryViewModel
    @Inject
    constructor(
        private val repository: ExerciseLibraryRepository,
    ) : ViewModel() {
        private val queryState = MutableStateFlow(ExerciseQuery())

        val uiState: StateFlow<ExerciseLibraryUiState> =
            queryState
                .flatMapLatest { query ->
                    repository.observeLibrary(query)
                        .map<List<Exercise>, ExerciseLibraryUiState> { exercises ->
                            if (exercises.isEmpty()) {
                                ExerciseLibraryUiState.Empty(
                                    query = query,
                                    reason = query.emptyReason(),
                                )
                            } else {
                                ExerciseLibraryUiState.Content(
                                    query = query,
                                    exercises = exercises,
                                )
                            }
                        }
                }
                .catch { emit(ExerciseLibraryUiState.Error(defaultLibraryError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = ExerciseLibraryUiState.Loading,
                )

        fun onSearchChanged(value: String) {
            queryState.update { it.copy(keyword = value) }
        }

        fun onSortOrderChanged(value: ExerciseSortOrder) {
            queryState.update { it.copy(sortOrder = value) }
        }

        fun onFavoriteFilterChanged(enabled: Boolean) {
            queryState.update { state ->
                state.copy(filter = state.filter.copy(favoritesOnly = enabled))
            }
        }

        fun onMuscleGroupToggled(value: MuscleGroup) {
            queryState.update { state ->
                state.copy(filter = state.filter.copy(muscleGroups = state.filter.muscleGroups.toggle(value)))
            }
        }

        fun onEquipmentTypeToggled(value: EquipmentType) {
            queryState.update { state ->
                state.copy(filter = state.filter.copy(equipmentTypes = state.filter.equipmentTypes.toggle(value)))
            }
        }

        fun onDifficultyToggled(value: ExerciseDifficulty) {
            queryState.update { state ->
                state.copy(filter = state.filter.copy(difficulties = state.filter.difficulties.toggle(value)))
            }
        }

        fun onPatternToggled(value: ExercisePattern) {
            queryState.update { state ->
                state.copy(filter = state.filter.copy(patterns = state.filter.patterns.toggle(value)))
            }
        }

        fun onTrainingSceneToggled(value: TrainingSceneTag) {
            queryState.update { state ->
                state.copy(filter = state.filter.copy(trainingScenes = state.filter.trainingScenes.toggle(value)))
            }
        }

        fun onResetFilters() {
            queryState.update { it.copy(filter = ExerciseFilter()) }
        }

        fun onToggleFavorite(exerciseId: ExerciseId) {
            viewModelScope.launch {
                repository.toggleFavorite(exerciseId)
            }
        }

        fun retry() {
            viewModelScope.launch {
                repository.seedIfNeeded()
                queryState.update { it.copy() }
            }
        }
    }

@HiltViewModel
class ExerciseDetailViewModel
    @Inject
    constructor(
        private val repository: ExerciseLibraryRepository,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val exerciseId =
            ExerciseId(
                checkNotNull(savedStateHandle.get<String>(AppRoute.ExerciseDetail.ARG_EXERCISE_ID)),
            )

        val uiState: StateFlow<ExerciseDetailUiState> =
            repository.observeExerciseDetail(exerciseId)
                .map<Exercise?, ExerciseDetailUiState> { exercise ->
                    if (exercise == null) {
                        ExerciseDetailUiState.Error(notFoundError())
                    } else {
                        ExerciseDetailUiState.Content(exercise)
                    }
                }
                .catch { emit(ExerciseDetailUiState.Error(defaultDetailError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = ExerciseDetailUiState.Loading,
                )

        fun onToggleFavorite() {
            val currentExercise = (uiState.value as? ExerciseDetailUiState.Content)?.exercise ?: return
            viewModelScope.launch {
                repository.toggleFavorite(currentExercise.id)
            }
        }

        fun onMarkRecentlyUsed() {
            viewModelScope.launch {
                repository.markRecentlyUsed(exerciseId)
            }
        }

        fun retry() {
            viewModelScope.launch {
                repository.seedIfNeeded()
            }
        }
    }

internal fun ExerciseQuery.activeFilterCount(): Int =
    buildList {
        if (filter.muscleGroups.isNotEmpty()) add(Unit)
        if (filter.equipmentTypes.isNotEmpty()) add(Unit)
        if (filter.difficulties.isNotEmpty()) add(Unit)
        if (filter.patterns.isNotEmpty()) add(Unit)
        if (filter.trainingScenes.isNotEmpty()) add(Unit)
        if (filter.favoritesOnly) add(Unit)
    }.size

private fun <T> Set<T>.toggle(value: T): Set<T> = if (contains(value)) this - value else this + value

private fun ExerciseQuery.emptyReason(): ExerciseLibraryEmptyReason =
    when {
        keyword.isNotBlank() && activeFilterCount() > 0 -> ExerciseLibraryEmptyReason.SEARCH_AND_FILTER_NO_RESULTS
        keyword.isNotBlank() -> ExerciseLibraryEmptyReason.SEARCH_NO_RESULTS
        activeFilterCount() > 0 -> ExerciseLibraryEmptyReason.FILTER_NO_RESULTS
        else -> ExerciseLibraryEmptyReason.LIBRARY_EMPTY
    }

private fun defaultLibraryError(): AppError =
    AppError(
        title = UiText.StringResource(R.string.exercise_library_error_title),
        message = UiText.StringResource(R.string.exercise_library_error_message),
        primaryActionLabel = UiText.StringResource(R.string.exercise_action_retry),
    )

private fun defaultDetailError(): AppError =
    AppError(
        title = UiText.StringResource(R.string.exercise_detail_title),
        message = UiText.StringResource(R.string.exercise_library_empty_message),
        primaryActionLabel = UiText.StringResource(R.string.exercise_action_retry),
    )

private fun notFoundError(): AppError =
    AppError(
        title = UiText.StringResource(R.string.exercise_detail_not_found),
        message = UiText.StringResource(R.string.exercise_detail_not_found_message),
        primaryActionLabel = UiText.StringResource(R.string.exercise_action_retry),
    )
