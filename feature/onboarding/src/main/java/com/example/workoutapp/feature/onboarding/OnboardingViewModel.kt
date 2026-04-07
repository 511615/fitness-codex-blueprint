package com.example.workoutapp.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.model.DietTag
import com.example.workoutapp.core.model.EquipmentOption
import com.example.workoutapp.core.model.Gender
import com.example.workoutapp.core.model.InitialRecommendationSummary
import com.example.workoutapp.core.model.OnboardingDraft
import com.example.workoutapp.core.model.OnboardingDraftRepository
import com.example.workoutapp.core.model.OnboardingStep
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.UserProfileRepository
import com.example.workoutapp.core.model.toInitialRecommendationSummary
import com.example.workoutapp.core.model.toUserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WelcomeUiState(
    val isLoading: Boolean = true,
    val nickname: String = "",
    val hasRestorableDraft: Boolean = false,
)

sealed interface WelcomeNavigation {
    data object StartOnboarding : WelcomeNavigation
}

@HiltViewModel
class WelcomeViewModel
    @Inject
    constructor(
        private val onboardingDraftRepository: OnboardingDraftRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(WelcomeUiState())
        val uiState: StateFlow<WelcomeUiState> = _uiState.asStateFlow()

        private val _navigation = MutableSharedFlow<WelcomeNavigation>()
        val navigation: SharedFlow<WelcomeNavigation> = _navigation.asSharedFlow()

        init {
            viewModelScope.launch {
                val draft = onboardingDraftRepository.onboardingDraft.first()
                _uiState.value =
                    WelcomeUiState(
                        isLoading = false,
                        nickname = draft?.nickname.orEmpty(),
                        hasRestorableDraft = draft != null,
                    )
            }
        }

        fun onNicknameChanged(value: String) {
            _uiState.update { it.copy(nickname = value.take(24)) }
        }

        fun startFresh() {
            viewModelScope.launch {
                val nickname = _uiState.value.nickname.trim()
                if (nickname.isNotEmpty()) {
                    onboardingDraftRepository.saveDraft(OnboardingDraft(nickname = nickname))
                } else {
                    onboardingDraftRepository.clearDraft()
                }
                _navigation.emit(WelcomeNavigation.StartOnboarding)
            }
        }

        fun resumeDraft() {
            viewModelScope.launch {
                val currentDraft = onboardingDraftRepository.onboardingDraft.first()
                val updatedDraft =
                    (currentDraft ?: OnboardingDraft()).copy(
                        nickname = _uiState.value.nickname.trim().ifBlank { currentDraft?.nickname.orEmpty() },
                    )
                if (updatedDraft.hasMeaningfulData) {
                    onboardingDraftRepository.saveDraft(updatedDraft)
                }
                _navigation.emit(WelcomeNavigation.StartOnboarding)
            }
        }
    }

data class OnboardingUiState(
    val isLoading: Boolean = true,
    val currentStep: OnboardingStep = OnboardingStep.GOAL,
    val draft: OnboardingDraft = OnboardingDraft(),
    val fieldErrors: Map<OnboardingField, UiText> = emptyMap(),
    val summary: InitialRecommendationSummary? = null,
)

sealed interface OnboardingNavigation {
    data object Completed : OnboardingNavigation

    data object ExitToWelcome : OnboardingNavigation
}

sealed interface OnboardingEvent {
    data class AgeChanged(val value: String) : OnboardingEvent

    data class HeightChanged(val value: String) : OnboardingEvent

    data class WeightChanged(val value: String) : OnboardingEvent

    data class NicknameChanged(val value: String) : OnboardingEvent

    data class GenderChanged(val value: Gender?) : OnboardingEvent

    data class TrainingGoalChanged(val value: TrainingGoal) : OnboardingEvent

    data class TrainingLevelChanged(val value: TrainingLevel) : OnboardingEvent

    data class TrainingDaysChanged(val value: String) : OnboardingEvent

    data class SessionDurationChanged(val value: String) : OnboardingEvent

    data class TrainingSceneChanged(val value: TrainingScene) : OnboardingEvent

    data class EquipmentToggled(val value: EquipmentOption) : OnboardingEvent

    data class EquipmentNotesChanged(val value: String) : OnboardingEvent

    data class DietTagToggled(val value: DietTag) : OnboardingEvent

    data class DietNotesChanged(val value: String) : OnboardingEvent

    data object BackClicked : OnboardingEvent

    data object NextClicked : OnboardingEvent
}

@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        private val onboardingDraftRepository: OnboardingDraftRepository,
        private val userProfileRepository: UserProfileRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(OnboardingUiState())
        val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

        private val _navigation = MutableSharedFlow<OnboardingNavigation>()
        val navigation: SharedFlow<OnboardingNavigation> = _navigation.asSharedFlow()

        init {
            viewModelScope.launch {
                val draft = onboardingDraftRepository.onboardingDraft.first() ?: OnboardingDraft()
                _uiState.value =
                    OnboardingUiState(
                        isLoading = false,
                        currentStep = draft.currentStep,
                        draft = draft,
                        summary = draft.toSummaryOrNull(),
                    )
            }
        }

        fun onEvent(event: OnboardingEvent) {
            when (event) {
                is OnboardingEvent.AgeChanged -> updateDraft { copy(age = event.value.toDigitIntOrNull()) }
                is OnboardingEvent.HeightChanged -> updateDraft { copy(heightCm = event.value.toDigitIntOrNull()) }
                is OnboardingEvent.WeightChanged -> updateDraft { copy(weightKg = event.value.toDigitIntOrNull()) }
                is OnboardingEvent.NicknameChanged -> updateDraft { copy(nickname = event.value.take(24)) }
                is OnboardingEvent.GenderChanged -> updateDraft { copy(gender = event.value) }
                is OnboardingEvent.TrainingGoalChanged -> updateDraft { copy(trainingGoal = event.value) }
                is OnboardingEvent.TrainingLevelChanged -> updateDraft { copy(trainingLevel = event.value) }
                is OnboardingEvent.TrainingDaysChanged -> updateDraft { copy(trainingDaysPerWeek = event.value.toDigitIntOrNull()) }
                is OnboardingEvent.SessionDurationChanged ->
                    updateDraft {
                        copy(sessionDurationMinutes = event.value.toDigitIntOrNull())
                    }
                is OnboardingEvent.TrainingSceneChanged -> updateDraft { copy(trainingScene = event.value) }
                is OnboardingEvent.EquipmentToggled ->
                    updateDraft {
                        copy(availableEquipment = availableEquipment.toggle(event.value))
                    }
                is OnboardingEvent.EquipmentNotesChanged -> updateDraft { copy(equipmentNotes = event.value.take(80)) }
                is OnboardingEvent.DietTagToggled -> updateDraft { copy(dietTags = dietTags.toggle(event.value)) }
                is OnboardingEvent.DietNotesChanged -> updateDraft { copy(dietNotes = event.value.take(80)) }
                OnboardingEvent.BackClicked -> moveBack()
                OnboardingEvent.NextClicked -> moveNext()
            }
        }

        private fun moveBack() {
            val previousStep = _uiState.value.currentStep.previousStep()
            if (previousStep == null) {
                viewModelScope.launch { _navigation.emit(OnboardingNavigation.ExitToWelcome) }
                return
            }
            updateStep(previousStep)
        }

        private fun moveNext() {
            val currentState = _uiState.value
            val errors = OnboardingValidation.validateStep(currentState.currentStep, currentState.draft)
            if (errors.isNotEmpty()) {
                _uiState.update { it.copy(fieldErrors = errors) }
                return
            }

            if (currentState.currentStep == OnboardingStep.SUMMARY) {
                completeOnboarding()
                return
            }

            val nextStep = currentState.currentStep.nextStep() ?: OnboardingStep.SUMMARY
            updateStep(nextStep)
        }

        private fun completeOnboarding() {
            viewModelScope.launch {
                val currentDraft = _uiState.value.draft
                val errors = OnboardingValidation.validateStep(OnboardingStep.SUMMARY, currentDraft)
                if (errors.isNotEmpty()) {
                    _uiState.update { it.copy(fieldErrors = errors) }
                    return@launch
                }

                val userProfile = currentDraft.toUserProfile(System.currentTimeMillis())
                userProfileRepository.saveUserProfile(userProfile)
                onboardingDraftRepository.clearDraft()
                _navigation.emit(OnboardingNavigation.Completed)
            }
        }

        private fun updateStep(step: OnboardingStep) {
            val updatedDraft = _uiState.value.draft.copy(currentStep = step)
            _uiState.update {
                it.copy(
                    currentStep = step,
                    draft = updatedDraft,
                    fieldErrors = emptyMap(),
                    summary = updatedDraft.toSummaryOrNull(),
                )
            }
            persistDraft(updatedDraft)
        }

        private fun updateDraft(transform: OnboardingDraft.() -> OnboardingDraft) {
            val updatedDraft = _uiState.value.draft.transform()
            _uiState.update {
                it.copy(
                    draft = updatedDraft,
                    fieldErrors = emptyMap(),
                    summary = updatedDraft.toSummaryOrNull(),
                )
            }
            persistDraft(updatedDraft.copy(currentStep = _uiState.value.currentStep))
        }

        private fun persistDraft(draft: OnboardingDraft) {
            viewModelScope.launch {
                if (draft.hasMeaningfulData) {
                    onboardingDraftRepository.saveDraft(draft)
                } else {
                    onboardingDraftRepository.clearDraft()
                }
            }
        }
    }

private fun Set<EquipmentOption>.toggle(value: EquipmentOption): Set<EquipmentOption> = if (contains(value)) this - value else this + value

private fun Set<DietTag>.toggle(value: DietTag): Set<DietTag> = if (contains(value)) this - value else this + value

private fun String.toDigitIntOrNull(): Int? = filter(Char::isDigit).takeIf { it.isNotBlank() }?.toIntOrNull()

private fun OnboardingDraft.toSummaryOrNull(): InitialRecommendationSummary? =
    runCatching {
        toUserProfile(completedAtEpochMillis = 0L).toInitialRecommendationSummary()
    }.getOrNull()

private fun OnboardingStep.nextStep(): OnboardingStep? =
    when (this) {
        OnboardingStep.GOAL -> OnboardingStep.BODY_INFO
        OnboardingStep.BODY_INFO -> OnboardingStep.TRAINING_PROFILE
        OnboardingStep.TRAINING_PROFILE -> OnboardingStep.EQUIPMENT
        OnboardingStep.EQUIPMENT -> OnboardingStep.DIET_PREFERENCE
        OnboardingStep.DIET_PREFERENCE -> OnboardingStep.SUMMARY
        OnboardingStep.SUMMARY -> null
    }

private fun OnboardingStep.previousStep(): OnboardingStep? =
    when (this) {
        OnboardingStep.GOAL -> null
        OnboardingStep.BODY_INFO -> OnboardingStep.GOAL
        OnboardingStep.TRAINING_PROFILE -> OnboardingStep.BODY_INFO
        OnboardingStep.EQUIPMENT -> OnboardingStep.TRAINING_PROFILE
        OnboardingStep.DIET_PREFERENCE -> OnboardingStep.EQUIPMENT
        OnboardingStep.SUMMARY -> OnboardingStep.DIET_PREFERENCE
    }
