package com.example.workoutapp.feature.onboarding

import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.model.OnboardingDraft
import com.example.workoutapp.core.model.OnboardingStep

enum class OnboardingField {
    AGE,
    HEIGHT,
    WEIGHT,
    GOAL,
    TRAINING_LEVEL,
    TRAINING_DAYS,
    SESSION_DURATION,
    TRAINING_SCENE,
}

object OnboardingValidation {
    fun validateStep(
        step: OnboardingStep,
        draft: OnboardingDraft,
    ): Map<OnboardingField, UiText> =
        when (step) {
            OnboardingStep.GOAL -> validateGoalStep(draft)
            OnboardingStep.BODY_INFO -> validateBodyInfoStep(draft)
            OnboardingStep.TRAINING_PROFILE -> validateTrainingProfileStep(draft)
            OnboardingStep.EQUIPMENT -> emptyMap()
            OnboardingStep.DIET_PREFERENCE -> emptyMap()
            OnboardingStep.SUMMARY ->
                buildMap {
                    putAll(validateGoalStep(draft))
                    putAll(validateBodyInfoStep(draft))
                    putAll(validateTrainingProfileStep(draft))
                }
        }

    private fun validateGoalStep(draft: OnboardingDraft): Map<OnboardingField, UiText> =
        buildMap {
            if (draft.trainingGoal == null) {
                put(OnboardingField.GOAL, UiText.StringResource(R.string.onboarding_error_goal_required))
            }
        }

    private fun validateBodyInfoStep(draft: OnboardingDraft): Map<OnboardingField, UiText> =
        buildMap {
            when {
                draft.age == null -> put(OnboardingField.AGE, UiText.StringResource(R.string.onboarding_error_age_required))
                draft.age !in 13..80 -> put(OnboardingField.AGE, UiText.StringResource(R.string.onboarding_error_age_range))
            }
            when {
                draft.heightCm == null -> put(OnboardingField.HEIGHT, UiText.StringResource(R.string.onboarding_error_height_required))
                draft.heightCm !in 120..230 -> put(OnboardingField.HEIGHT, UiText.StringResource(R.string.onboarding_error_height_range))
            }
            when {
                draft.weightKg == null -> put(OnboardingField.WEIGHT, UiText.StringResource(R.string.onboarding_error_weight_required))
                draft.weightKg !in 30..250 -> put(OnboardingField.WEIGHT, UiText.StringResource(R.string.onboarding_error_weight_range))
            }
        }

    private fun validateTrainingProfileStep(draft: OnboardingDraft): Map<OnboardingField, UiText> =
        buildMap {
            if (draft.trainingLevel == null) {
                put(OnboardingField.TRAINING_LEVEL, UiText.StringResource(R.string.onboarding_error_level_required))
            }
            when {
                draft.trainingDaysPerWeek == null ->
                    put(
                        OnboardingField.TRAINING_DAYS,
                        UiText.StringResource(R.string.onboarding_error_days_required),
                    )
                draft.trainingDaysPerWeek !in 1..7 ->
                    put(
                        OnboardingField.TRAINING_DAYS,
                        UiText.StringResource(R.string.onboarding_error_days_range),
                    )
            }
            when {
                draft.sessionDurationMinutes == null ->
                    put(OnboardingField.SESSION_DURATION, UiText.StringResource(R.string.onboarding_error_duration_required))

                draft.sessionDurationMinutes !in 15..180 ->
                    put(OnboardingField.SESSION_DURATION, UiText.StringResource(R.string.onboarding_error_duration_range))
            }
            if (draft.trainingScene == null) {
                put(OnboardingField.TRAINING_SCENE, UiText.StringResource(R.string.onboarding_error_scene_required))
            }
        }
}
