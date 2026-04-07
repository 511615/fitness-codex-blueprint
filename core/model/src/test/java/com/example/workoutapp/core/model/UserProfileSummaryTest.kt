package com.example.workoutapp.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class UserProfileSummaryTest {
    @Test
    fun `summary falls back to blank display name and preserves core training fields`() {
        val profile =
            UserProfile(
                bodyMetrics =
                    BodyMetrics(
                        age = 26,
                        heightCm = 175,
                        weightKg = 70,
                    ),
                goalProfile =
                    GoalProfile(
                        trainingGoal = TrainingGoal.BUILD_MUSCLE,
                        trainingLevel = TrainingLevel.BEGINNER,
                        trainingDaysPerWeek = 3,
                        sessionDurationMinutes = 60,
                        trainingScene = TrainingScene.HOME,
                    ),
                equipmentProfile = EquipmentProfile(),
                dietPreference = DietPreference(),
                onboardingCompletedAtEpochMillis = 1L,
            )

        val summary = profile.toInitialRecommendationSummary()

        assertEquals(profile.displayName, summary.displayName)
        assertEquals(profile.goalProfile.trainingGoal, summary.goal)
        assertEquals(profile.goalProfile.trainingLevel, summary.level)
        assertEquals(profile.goalProfile.trainingScene, summary.scene)
        assertEquals(profile.goalProfile.trainingDaysPerWeek, summary.trainingDaysPerWeek)
        assertEquals(profile.goalProfile.sessionDurationMinutes, summary.sessionDurationMinutes)
    }
}
