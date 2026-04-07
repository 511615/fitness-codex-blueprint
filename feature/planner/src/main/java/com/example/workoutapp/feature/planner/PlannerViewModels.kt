package com.example.workoutapp.feature.planner

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.common.error.AppError
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.model.AppRoute
import com.example.workoutapp.core.model.Exercise
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseLibraryRepository
import com.example.workoutapp.core.model.ExerciseLoadSuggestion
import com.example.workoutapp.core.model.PlanDay
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.PlanExercise
import com.example.workoutapp.core.model.PlanSetScheme
import com.example.workoutapp.core.model.PlanTargetType
import com.example.workoutapp.core.model.PlannerRepository
import com.example.workoutapp.core.model.ProgramTemplate
import com.example.workoutapp.core.model.WeeklyPlan
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

sealed interface WeeklyPlannerUiState {
    data object Loading : WeeklyPlannerUiState

    data class Error(val error: AppError) : WeeklyPlannerUiState

    data class Empty(
        val plan: WeeklyPlan,
        val today: PlanDayOfWeek,
    ) : WeeklyPlannerUiState

    data class Content(
        val plan: WeeklyPlan,
        val today: PlanDayOfWeek,
    ) : WeeklyPlannerUiState
}

sealed interface DayPlanDetailUiState {
    data object Loading : DayPlanDetailUiState

    data class Error(val error: AppError) : DayPlanDetailUiState

    data class Empty(val dayPlan: PlanDay) : DayPlanDetailUiState

    data class Content(val dayPlan: PlanDay) : DayPlanDetailUiState
}

enum class PlanExerciseEditorMode {
    ADD,
    EDIT,
}

data class PlanExerciseFormState(
    val setCount: String = "",
    val targetType: PlanTargetType = PlanTargetType.REPS,
    val targetReps: String = "",
    val targetDurationSeconds: String = "",
    val weightKg: String = "",
    val restSeconds: String = "",
    val notes: String = "",
    val warmUpSets: String = "",
    val progressiveOverload: Boolean = false,
)

sealed interface PlanExerciseConfigUiState {
    data object Loading : PlanExerciseConfigUiState

    data class Error(val error: AppError) : PlanExerciseConfigUiState

    data class Editing(
        val mode: PlanExerciseEditorMode,
        val targetDayOfWeek: PlanDayOfWeek,
        val exerciseId: ExerciseId,
        val exerciseName: String,
        val exerciseShortDescription: String,
        val form: PlanExerciseFormState,
        val loadSuggestion: ExerciseLoadSuggestion?,
        val validationMessage: UiText? = null,
        val isSaving: Boolean = false,
        val planExerciseId: Long? = null,
    ) : PlanExerciseConfigUiState
}

sealed interface PlanTemplatePickerUiState {
    data object Loading : PlanTemplatePickerUiState

    data class Error(val error: AppError) : PlanTemplatePickerUiState

    data class Empty(
        val draftName: String,
        val templates: List<ProgramTemplate>,
    ) : PlanTemplatePickerUiState

    data class Content(
        val draftName: String,
        val templates: List<ProgramTemplate>,
    ) : PlanTemplatePickerUiState
}

sealed interface PlanExerciseConfigEffect {
    data class Saved(
        val dayOfWeek: PlanDayOfWeek,
        val fromEdit: Boolean,
    ) : PlanExerciseConfigEffect
}

sealed interface PlanTemplatePickerEffect {
    data object TemplateApplied : PlanTemplatePickerEffect
}

@HiltViewModel
class WeeklyPlannerViewModel
    @Inject
    constructor(
        private val plannerRepository: PlannerRepository,
    ) : ViewModel() {
        private val today = PlanDayOfWeek.from(LocalDate.now().dayOfWeek)

        val uiState: StateFlow<WeeklyPlannerUiState> =
            plannerRepository.observeCurrentWeekPlan()
                .map<WeeklyPlan, WeeklyPlannerUiState> { plan ->
                    if (plan.days.all { it.isRestDay }) {
                        WeeklyPlannerUiState.Empty(plan = plan, today = today)
                    } else {
                        WeeklyPlannerUiState.Content(plan = plan, today = today)
                    }
                }
                .catch { emit(WeeklyPlannerUiState.Error(defaultPlannerError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = WeeklyPlannerUiState.Loading,
                )

        fun copyCurrentWeekToNextWeek() {
            viewModelScope.launch {
                plannerRepository.copyCurrentWeekToNextWeek()
            }
        }
    }

@HiltViewModel
class DayPlanDetailViewModel
    @Inject
    constructor(
        private val plannerRepository: PlannerRepository,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val dayOfWeek =
            PlanDayOfWeek.valueOf(
                checkNotNull(savedStateHandle.get<String>(AppRoute.DayPlanDetail.ARG_DAY_OF_WEEK)),
            )

        val uiState: StateFlow<DayPlanDetailUiState> =
            plannerRepository.observeDayPlan(dayOfWeek)
                .map<PlanDay, DayPlanDetailUiState> { dayPlan ->
                    if (dayPlan.exercises.isEmpty()) {
                        DayPlanDetailUiState.Empty(dayPlan)
                    } else {
                        DayPlanDetailUiState.Content(dayPlan)
                    }
                }
                .catch { emit(DayPlanDetailUiState.Error(defaultPlannerError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = DayPlanDetailUiState.Loading,
                )

        fun onDeleteExercise(planExerciseId: Long) {
            viewModelScope.launch {
                plannerRepository.removePlanExercise(planExerciseId)
            }
        }

        fun onMoveUp(planExerciseId: Long) {
            val currentState = uiState.value as? DayPlanDetailUiState.Content ?: return
            val currentIndex = currentState.dayPlan.exercises.indexOfFirst { it.id == planExerciseId }
            if (currentIndex <= 0) return
            viewModelScope.launch {
                plannerRepository.reorderPlanExercise(
                    dayOfWeek = dayOfWeek,
                    planExerciseId = planExerciseId,
                    targetIndex = currentIndex - 1,
                )
            }
        }

        fun onMoveDown(planExerciseId: Long) {
            val currentState = uiState.value as? DayPlanDetailUiState.Content ?: return
            val currentIndex = currentState.dayPlan.exercises.indexOfFirst { it.id == planExerciseId }
            if (currentIndex == -1 || currentIndex >= currentState.dayPlan.exercises.lastIndex) return
            viewModelScope.launch {
                plannerRepository.reorderPlanExercise(
                    dayOfWeek = dayOfWeek,
                    planExerciseId = planExerciseId,
                    targetIndex = currentIndex + 1,
                )
            }
        }

        fun onMoveExercise(
            planExerciseId: Long,
            targetDayOfWeek: PlanDayOfWeek,
        ) {
            viewModelScope.launch {
                plannerRepository.movePlanExercise(planExerciseId, targetDayOfWeek)
            }
        }

        fun onCopyExercise(
            planExerciseId: Long,
            targetDayOfWeek: PlanDayOfWeek,
        ) {
            viewModelScope.launch {
                plannerRepository.copyPlanExercise(planExerciseId, targetDayOfWeek)
            }
        }
    }

@HiltViewModel
class PlanExerciseConfigViewModel
    @Inject
    constructor(
        private val plannerRepository: PlannerRepository,
        private val exerciseLibraryRepository: ExerciseLibraryRepository,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val targetDayOfWeek =
            PlanDayOfWeek.valueOf(
                checkNotNull(savedStateHandle.get<String>(AppRoute.PlanExerciseConfig.ARG_DAY_OF_WEEK)),
            )
        private val exerciseIdArg = savedStateHandle.get<String>(AppRoute.PlanExerciseConfig.ARG_EXERCISE_ID)
        private val planExerciseIdArg = savedStateHandle.get<String>(AppRoute.PlanExerciseConfig.ARG_PLAN_EXERCISE_ID)?.toLongOrNull()
        private val _uiState = MutableStateFlow<PlanExerciseConfigUiState>(PlanExerciseConfigUiState.Loading)
        private val _effects = MutableSharedFlow<PlanExerciseConfigEffect>()

        val uiState: StateFlow<PlanExerciseConfigUiState> = _uiState
        val effects = _effects.asSharedFlow()

        init {
            viewModelScope.launch {
                load()
            }
        }

        fun onSetCountChanged(value: String) = updateEditing { copy(form = form.copy(setCount = value), validationMessage = null) }

        fun onTargetTypeChanged(value: PlanTargetType) =
            updateEditing {
                copy(
                    form =
                        form.copy(
                            targetType = value,
                            targetReps = if (value == PlanTargetType.REPS) form.targetReps else "",
                            targetDurationSeconds = if (value == PlanTargetType.DURATION_SECONDS) form.targetDurationSeconds else "",
                        ),
                    validationMessage = null,
                )
            }

        fun onTargetRepsChanged(value: String) = updateEditing { copy(form = form.copy(targetReps = value), validationMessage = null) }

        fun onTargetDurationChanged(value: String) =
            updateEditing {
                copy(form = form.copy(targetDurationSeconds = value), validationMessage = null)
            }

        fun onWeightChanged(value: String) = updateEditing { copy(form = form.copy(weightKg = value), validationMessage = null) }

        fun onRestSecondsChanged(value: String) = updateEditing { copy(form = form.copy(restSeconds = value), validationMessage = null) }

        fun onNotesChanged(value: String) = updateEditing { copy(form = form.copy(notes = value), validationMessage = null) }

        fun onWarmUpSetsChanged(value: String) = updateEditing { copy(form = form.copy(warmUpSets = value), validationMessage = null) }

        fun onProgressiveOverloadChanged(value: Boolean) =
            updateEditing {
                copy(form = form.copy(progressiveOverload = value), validationMessage = null)
            }

        fun save() {
            val currentState = _uiState.value as? PlanExerciseConfigUiState.Editing ?: return
            val parsedForm = currentState.form.toPlanSetSchemeOrNull()
            if (parsedForm == null) {
                updateEditing { copy(validationMessage = UiText.StringResource(R.string.planner_config_validation)) }
                return
            }

            viewModelScope.launch {
                updateEditing { copy(isSaving = true, validationMessage = null) }
                if (currentState.mode == PlanExerciseEditorMode.EDIT && currentState.planExerciseId != null) {
                    plannerRepository.updatePlanExercise(
                        dayOfWeek = targetDayOfWeek,
                        planExercise =
                            PlanExercise(
                                id = currentState.planExerciseId,
                                exerciseId = currentState.exerciseId,
                                exerciseName = currentState.exerciseName,
                                exerciseShortDescription = currentState.exerciseShortDescription,
                                orderIndex = existingOrderIndex(currentState.planExerciseId),
                                setScheme = parsedForm,
                            ),
                    )
                } else {
                    plannerRepository.addExerciseToDay(
                        dayOfWeek = targetDayOfWeek,
                        exerciseId = currentState.exerciseId,
                        exerciseName = currentState.exerciseName,
                        exerciseShortDescription = currentState.exerciseShortDescription,
                        setScheme = parsedForm,
                    )
                }
                _effects.emit(
                    PlanExerciseConfigEffect.Saved(
                        dayOfWeek = targetDayOfWeek,
                        fromEdit = currentState.mode == PlanExerciseEditorMode.EDIT,
                    ),
                )
            }
        }

        private suspend fun load() {
            val loadedState =
                when {
                    planExerciseIdArg != null -> buildEditState(planExerciseIdArg)
                    exerciseIdArg != null -> buildAddState(ExerciseId(exerciseIdArg))
                    else -> null
                }

            _uiState.value = loadedState ?: PlanExerciseConfigUiState.Error(defaultPlannerError())
        }

        private suspend fun buildAddState(exerciseId: ExerciseId): PlanExerciseConfigUiState.Editing? {
            val exercise = exerciseLibraryRepository.observeExerciseDetail(exerciseId).first() ?: return null
            return PlanExerciseConfigUiState.Editing(
                mode = PlanExerciseEditorMode.ADD,
                targetDayOfWeek = targetDayOfWeek,
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                exerciseShortDescription = exercise.shortDescription,
                form = exercise.toDefaultForm(),
                loadSuggestion = plannerRepository.observeLoadSuggestion(exerciseId).first(),
            )
        }

        private suspend fun buildEditState(planExerciseId: Long): PlanExerciseConfigUiState.Editing? {
            val dayPlan = plannerRepository.observeDayPlan(targetDayOfWeek).first()
            val planExercise = dayPlan.exercises.firstOrNull { it.id == planExerciseId } ?: return null
            return PlanExerciseConfigUiState.Editing(
                mode = PlanExerciseEditorMode.EDIT,
                targetDayOfWeek = targetDayOfWeek,
                exerciseId = planExercise.exerciseId,
                exerciseName = planExercise.exerciseName,
                exerciseShortDescription = planExercise.exerciseShortDescription,
                form = planExercise.toForm(),
                loadSuggestion = plannerRepository.observeLoadSuggestion(planExercise.exerciseId).first(),
                planExerciseId = planExercise.id,
            )
        }

        private suspend fun existingOrderIndex(planExerciseId: Long): Int =
            plannerRepository.observeDayPlan(targetDayOfWeek).first()
                .exercises
                .firstOrNull { it.id == planExerciseId }
                ?.orderIndex
                ?: 0

        private fun updateEditing(transform: PlanExerciseConfigUiState.Editing.() -> PlanExerciseConfigUiState.Editing) {
            _uiState.update { currentState ->
                val editingState = currentState as? PlanExerciseConfigUiState.Editing ?: return@update currentState
                editingState.transform()
            }
        }
    }

@HiltViewModel
class PlanTemplatePickerViewModel
    @Inject
    constructor(
        private val plannerRepository: PlannerRepository,
    ) : ViewModel() {
        private val templateName = MutableStateFlow("")
        private val _effects = MutableSharedFlow<PlanTemplatePickerEffect>()

        val effects = _effects.asSharedFlow()
        val uiState: StateFlow<PlanTemplatePickerUiState> =
            combine(
                plannerRepository.observeTemplates(),
                templateName,
            ) { templates, draftName ->
                if (templates.isEmpty()) {
                    PlanTemplatePickerUiState.Empty(
                        draftName = draftName,
                        templates = templates,
                    )
                } else {
                    PlanTemplatePickerUiState.Content(
                        draftName = draftName,
                        templates = templates,
                    )
                }
            }
                .catch { emit(PlanTemplatePickerUiState.Error(defaultPlannerError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = PlanTemplatePickerUiState.Loading,
                )

        fun onTemplateNameChanged(value: String) {
            templateName.value = value
        }

        fun onSaveTemplate() {
            viewModelScope.launch {
                plannerRepository.saveTemplate(templateName.value)
                templateName.value = ""
            }
        }

        fun onApplyTemplate(templateId: Long) {
            viewModelScope.launch {
                plannerRepository.applyTemplate(templateId)
                _effects.emit(PlanTemplatePickerEffect.TemplateApplied)
            }
        }
    }

private fun Exercise.toDefaultForm(): PlanExerciseFormState =
    PlanExerciseFormState(
        setCount = defaultRecommendation.sets.toString(),
        targetType = PlanTargetType.REPS,
        targetReps = defaultRecommendation.reps.filter(Char::isDigit),
        targetDurationSeconds = "",
        weightKg = "",
        restSeconds = defaultRecommendation.restSeconds.toString(),
        notes = "",
        warmUpSets = "0",
        progressiveOverload = false,
    )

private fun PlanExercise.toForm(): PlanExerciseFormState =
    PlanExerciseFormState(
        setCount = setScheme.setCount.toString(),
        targetType = setScheme.targetType,
        targetReps = setScheme.targetReps?.toString().orEmpty(),
        targetDurationSeconds = setScheme.targetDurationSeconds?.toString().orEmpty(),
        weightKg = setScheme.weightKg?.let { trimTrailingZero(it) }.orEmpty(),
        restSeconds = setScheme.restSeconds?.toString().orEmpty(),
        notes = setScheme.notes,
        warmUpSets = setScheme.warmUpSets.toString(),
        progressiveOverload = setScheme.progressiveOverload,
    )

private fun PlanExerciseFormState.toPlanSetSchemeOrNull(): PlanSetScheme? {
    val setCountValue = setCount.toIntOrNull()?.takeIf { it > 0 } ?: return null
    val warmUpSetsValue = warmUpSets.ifBlank { "0" }.toIntOrNull()?.takeIf { it >= 0 } ?: return null
    val restSecondsValue = restSeconds.toIntOrNull()?.takeIf { it >= 0 }
    val weightValue = weightKg.takeIf { it.isNotBlank() }?.toDoubleOrNull()?.takeIf { it >= 0 }
    val repsValue = targetReps.toIntOrNull()?.takeIf { it > 0 }
    val durationValue = targetDurationSeconds.toIntOrNull()?.takeIf { it > 0 }
    return when (targetType) {
        PlanTargetType.REPS ->
            if (repsValue == null) {
                null
            } else {
                PlanSetScheme(
                    setCount = setCountValue,
                    targetType = targetType,
                    targetReps = repsValue,
                    targetDurationSeconds = null,
                    weightKg = weightValue,
                    restSeconds = restSecondsValue,
                    notes = notes.trim(),
                    warmUpSets = warmUpSetsValue,
                    progressiveOverload = progressiveOverload,
                )
            }

        PlanTargetType.DURATION_SECONDS ->
            if (durationValue == null) {
                null
            } else {
                PlanSetScheme(
                    setCount = setCountValue,
                    targetType = targetType,
                    targetReps = null,
                    targetDurationSeconds = durationValue,
                    weightKg = weightValue,
                    restSeconds = restSecondsValue,
                    notes = notes.trim(),
                    warmUpSets = warmUpSetsValue,
                    progressiveOverload = progressiveOverload,
                )
            }
    }
}

private fun defaultPlannerError(): AppError =
    AppError(
        title = UiText.StringResource(R.string.planner_error_title),
        message = UiText.StringResource(R.string.planner_error_message),
        primaryActionLabel = UiText.StringResource(R.string.planner_retry),
    )

private fun trimTrailingZero(value: Double): String =
    if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        value.toString()
    }
