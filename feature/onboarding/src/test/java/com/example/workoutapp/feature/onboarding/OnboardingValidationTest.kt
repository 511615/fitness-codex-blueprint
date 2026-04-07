package com.example.workoutapp.feature.onboarding

import com.example.workoutapp.core.model.OnboardingDraft
import com.example.workoutapp.core.model.OnboardingStep
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingValidationTest {
    @Test
    fun `body info validation rejects obvious out of range values`() {
        val errors =
            OnboardingValidation.validateStep(
                step = OnboardingStep.BODY_INFO,
                draft =
                    OnboardingDraft(
                        age = 9,
                        heightCm = 260,
                        weightKg = 20,
                    ),
            )

        assertEquals(3, errors.size)
        assertTrue(errors.containsKey(OnboardingField.AGE))
        assertTrue(errors.containsKey(OnboardingField.HEIGHT))
        assertTrue(errors.containsKey(OnboardingField.WEIGHT))
    }

    @Test
    fun `summary validation passes for complete balanced draft`() {
        val errors =
            OnboardingValidation.validateStep(
                step = OnboardingStep.SUMMARY,
                draft =
                    OnboardingDraft(
                        age = 28,
                        heightCm = 176,
                        weightKg = 72,
                        trainingGoal = TrainingGoal.LOSE_FAT,
                        trainingLevel = TrainingLevel.INTERMEDIATE,
                        trainingDaysPerWeek = 4,
                        sessionDurationMinutes = 50,
                        trainingScene = TrainingScene.GYM,
                    ),
            )

        assertTrue(errors.isEmpty())
    }
}
