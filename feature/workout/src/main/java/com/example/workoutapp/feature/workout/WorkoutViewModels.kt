package com.example.workoutapp.feature.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.common.error.AppError
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.model.AppRoute
import com.example.workoutapp.core.model.Exercise
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseLibraryRepository
import com.example.workoutapp.core.model.ExerciseQuery
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.PlanTargetType
import com.example.workoutapp.core.model.SetRecordStatus
import com.example.workoutapp.core.model.TodayWorkoutEntry
import com.example.workoutapp.core.model.WorkoutSession
import com.example.workoutapp.core.model.WorkoutSessionId
import com.example.workoutapp.core.model.WorkoutSessionRepository
import com.example.workoutapp.core.model.WorkoutSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface TodayWorkoutHubUiState {
    data object Loading : TodayWorkoutHubUiState

    data class Error(val error: AppError) : TodayWorkoutHubUiState

    data class Empty(val entry: TodayWorkoutEntry) : TodayWorkoutHubUiState

    data class Content(val entry: TodayWorkoutEntry) : TodayWorkoutHubUiState
}

data class WorkoutReplacementPickerUiState(
    val targetSessionExerciseId: Long,
    val currentExerciseName: String,
    val query: String,
    val alternatives: List<Exercise>,
    val libraryExercises: List<Exercise>,
)

sealed interface WorkoutSessionUiState {
    data object Loading : WorkoutSessionUiState

    data class Error(val error: AppError) : WorkoutSessionUiState

    data class Content(
        val session: WorkoutSession,
        val nowEpochMillis: Long,
        val replacementPicker: WorkoutReplacementPickerUiState? = null,
        val isFinishing: Boolean = false,
    ) : WorkoutSessionUiState
}

sealed interface WorkoutCompleteUiState {
    data object Loading : WorkoutCompleteUiState

    data class Error(val error: AppError) : WorkoutCompleteUiState

    data class Content(
        val session: WorkoutSession,
        val summary: WorkoutSummary,
    ) : WorkoutCompleteUiState
}

sealed interface WorkoutSessionEffect {
    data class OpenComplete(val sessionId: WorkoutSessionId) : WorkoutSessionEffect
}

@HiltViewModel
class TodayWorkoutHubViewModel
    @Inject
    constructor(
        repository: WorkoutSessionRepository,
    ) : ViewModel() {
        val uiState: StateFlow<TodayWorkoutHubUiState> =
            repository.observeTodayWorkoutEntry()
                .map<TodayWorkoutEntry, TodayWorkoutHubUiState> { entry ->
                    if (!entry.hasPlan && !entry.hasActiveSession) {
                        TodayWorkoutHubUiState.Empty(entry)
                    } else {
                        TodayWorkoutHubUiState.Content(entry)
                    }
                }
                .catch { emit(TodayWorkoutHubUiState.Error(defaultWorkoutError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = TodayWorkoutHubUiState.Loading,
                )
    }

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutSessionViewModel
    @Inject
    constructor(
        private val workoutSessionRepository: WorkoutSessionRepository,
        private val exerciseLibraryRepository: ExerciseLibraryRepository,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val requestedDayOfWeek =
            savedStateHandle.get<String>(AppRoute.WorkoutSession.ARG_DAY_OF_WEEK)?.let(PlanDayOfWeek::valueOf)
        private val sessionId = MutableStateFlow<WorkoutSessionId?>(null)
        private val isInitializing = MutableStateFlow(true)
        private val isFinishing = MutableStateFlow(false)
        private val replacementTargetSessionExerciseId = MutableStateFlow<Long?>(null)
        private val replacementSearchQuery = MutableStateFlow("")
        private val _effects = MutableSharedFlow<WorkoutSessionEffect>()

        private val sessionFlow: StateFlow<WorkoutSession?> =
            sessionId.flatMapLatest { targetSessionId ->
                if (targetSessionId == null) {
                    flowOf(null)
                } else {
                    workoutSessionRepository.observeSession(targetSessionId)
                }
            }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = null,
                )

        private val replacementCurrentExerciseId: StateFlow<ExerciseId?> =
            combine(sessionFlow, replacementTargetSessionExerciseId) { session, targetId ->
                session?.exercises?.firstOrNull { it.id == targetId }?.exerciseId
            }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = null,
                )

        private val replacementExerciseDetail: StateFlow<Exercise?> =
            replacementCurrentExerciseId.flatMapLatest { exerciseId ->
                if (exerciseId == null) {
                    flowOf(null)
                } else {
                    exerciseLibraryRepository.observeExerciseDetail(exerciseId)
                }
            }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = null,
                )

        private val replacementLibraryExercises: StateFlow<List<Exercise>> =
            replacementSearchQuery.flatMapLatest { query ->
                exerciseLibraryRepository.observeLibrary(
                    ExerciseQuery(keyword = query),
                )
            }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = emptyList(),
                )

        private val replacementPickerState: StateFlow<WorkoutReplacementPickerUiState?> =
            combine(
                sessionFlow,
                replacementTargetSessionExerciseId,
                replacementSearchQuery,
                replacementExerciseDetail,
                replacementLibraryExercises,
            ) { session, replacementTargetId, query, detail, libraryExercises ->
                replacementTargetId?.let { targetId ->
                    val targetExercise = session?.exercises?.firstOrNull { it.id == targetId }
                    targetExercise?.let { sessionExercise ->
                        WorkoutReplacementPickerUiState(
                            targetSessionExerciseId = targetId,
                            currentExerciseName = sessionExercise.exerciseName,
                            query = query,
                            alternatives =
                                detail?.alternatives
                                    ?.mapNotNull { alternative ->
                                        libraryExercises.firstOrNull { exercise -> exercise.id == alternative.exerciseId }
                                    }
                                    ?: emptyList(),
                            libraryExercises =
                                libraryExercises.filter { exercise ->
                                    exercise.id != sessionExercise.exerciseId
                                },
                        )
                    }
                }
            }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = null,
                )

        private val ticker: Flow<Long> =
            flow {
                while (true) {
                    emit(System.currentTimeMillis())
                    delay(1_000L)
                }
            }

        val effects = _effects.asSharedFlow()
        val uiState: StateFlow<WorkoutSessionUiState> =
            combine(
                isInitializing,
                sessionFlow,
                ticker,
                replacementPickerState,
                isFinishing,
            ) { loading, session, nowEpochMillis, replacementPicker, finishing ->
                when {
                    loading -> WorkoutSessionUiState.Loading
                    session == null -> WorkoutSessionUiState.Error(defaultWorkoutError())
                    else ->
                        WorkoutSessionUiState.Content(
                            session = session,
                            nowEpochMillis = nowEpochMillis,
                            replacementPicker = replacementPicker,
                            isFinishing = finishing,
                        )
                }
            }
                .catch { emit(WorkoutSessionUiState.Error(defaultWorkoutError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = WorkoutSessionUiState.Loading,
                )

        init {
            viewModelScope.launch {
                val targetSessionId =
                    requestedDayOfWeek?.let { dayOfWeek ->
                        workoutSessionRepository.startSessionFromPlanDay(dayOfWeek)
                    }
                        ?: workoutSessionRepository.resumeOrStartToday()
                sessionId.value = targetSessionId
                isInitializing.value = false
            }
        }

        fun completeSet(
            sessionExerciseId: Long,
            setRecordId: Long,
            actualValue: String,
            actualWeight: String,
            notes: String,
            rpe: String,
        ) {
            val session = sessionFlow.value ?: return
            val sessionExercise = session.exercises.firstOrNull { it.id == sessionExerciseId } ?: return
            val currentSetRecord = sessionExercise.setRecords.firstOrNull { it.id == setRecordId } ?: return

            val actualReps =
                if (currentSetRecord.targetType == PlanTargetType.REPS) {
                    actualValue.toIntOrNull() ?: currentSetRecord.actualReps ?: currentSetRecord.targetReps ?: return
                } else {
                    null
                }
            val actualDurationSeconds =
                if (currentSetRecord.targetType == PlanTargetType.DURATION_SECONDS) {
                    actualValue.toIntOrNull() ?: currentSetRecord.actualDurationSeconds ?: currentSetRecord.targetDurationSeconds ?: return
                } else {
                    null
                }
            val actualWeightKg = actualWeight.toDoubleOrNull() ?: currentSetRecord.actualWeightKg ?: currentSetRecord.targetWeightKg
            val rpeValue = rpe.toIntOrNull()?.coerceIn(1, 10)
            val shouldStartRest = currentSetRecord.status != SetRecordStatus.COMPLETED && (sessionExercise.setScheme.restSeconds ?: 0) > 0

            viewModelScope.launch {
                workoutSessionRepository.updateSetRecord(
                    sessionExerciseId = sessionExerciseId,
                    setRecord =
                        currentSetRecord.copy(
                            actualReps = actualReps,
                            actualDurationSeconds = actualDurationSeconds,
                            actualWeightKg = actualWeightKg,
                            status = SetRecordStatus.COMPLETED,
                            notes = notes,
                            rpe = rpeValue,
                        ),
                )
                if (shouldStartRest) {
                    workoutSessionRepository.startRestTimer(
                        sessionId = session.id,
                        sessionExerciseId = sessionExerciseId,
                        sourceSetRecordId = currentSetRecord.id,
                        durationSeconds = sessionExercise.setScheme.restSeconds ?: 0,
                    )
                }
            }
        }

        fun addExtraSet(sessionExerciseId: Long) {
            viewModelScope.launch {
                workoutSessionRepository.addExtraSet(sessionExerciseId)
            }
        }

        fun skipExercise(sessionExerciseId: Long) {
            viewModelScope.launch {
                workoutSessionRepository.skipExercise(sessionExerciseId)
            }
        }

        fun openReplacementPicker(sessionExerciseId: Long) {
            replacementTargetSessionExerciseId.value = sessionExerciseId
            replacementSearchQuery.value = ""
        }

        fun dismissReplacementPicker() {
            replacementTargetSessionExerciseId.value = null
            replacementSearchQuery.value = ""
        }

        fun updateReplacementSearchQuery(value: String) {
            replacementSearchQuery.value = value
        }

        fun replaceExercise(exerciseId: ExerciseId) {
            val targetSessionExerciseId = replacementTargetSessionExerciseId.value ?: return
            viewModelScope.launch {
                workoutSessionRepository.replaceExercise(
                    sessionExerciseId = targetSessionExerciseId,
                    exerciseId = exerciseId,
                )
                dismissReplacementPicker()
            }
        }

        fun adjustRestTimer(deltaSeconds: Int) {
            val currentSession = sessionFlow.value ?: return
            viewModelScope.launch {
                workoutSessionRepository.adjustRestTimer(
                    sessionId = currentSession.id,
                    deltaSeconds = deltaSeconds,
                )
            }
        }

        fun skipRestTimer() {
            val currentSession = sessionFlow.value ?: return
            viewModelScope.launch {
                workoutSessionRepository.skipRestTimer(currentSession.id)
            }
        }

        fun finishWorkout() {
            val currentSession = sessionFlow.value ?: return
            viewModelScope.launch {
                isFinishing.value = true
                val summary = workoutSessionRepository.finishSession(currentSession.id)
                isFinishing.value = false
                _effects.emit(WorkoutSessionEffect.OpenComplete(summary.sessionId))
            }
        }
    }

@HiltViewModel
class WorkoutCompleteViewModel
    @Inject
    constructor(
        workoutSessionRepository: WorkoutSessionRepository,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val sessionId =
            WorkoutSessionId(
                checkNotNull(savedStateHandle.get<String>(AppRoute.WorkoutComplete.ARG_SESSION_ID)).toLong(),
            )

        val uiState: StateFlow<WorkoutCompleteUiState> =
            workoutSessionRepository.observeSession(sessionId)
                .map<WorkoutSession?, WorkoutCompleteUiState> { session ->
                    val currentSession = session
                    val summary = currentSession?.summary
                    if (summary == null) {
                        WorkoutCompleteUiState.Error(defaultWorkoutError())
                    } else {
                        WorkoutCompleteUiState.Content(session = currentSession, summary = summary)
                    }
                }
                .catch { emit(WorkoutCompleteUiState.Error(defaultWorkoutError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = WorkoutCompleteUiState.Loading,
                )
    }

private fun defaultWorkoutError(): AppError =
    AppError(
        title = UiText.StringResource(R.string.workout_error_title),
        message = UiText.StringResource(R.string.workout_error_message),
        primaryActionLabel = UiText.StringResource(R.string.workout_action_retry),
    )
