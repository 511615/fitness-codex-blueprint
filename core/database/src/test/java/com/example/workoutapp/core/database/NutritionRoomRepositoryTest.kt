package com.example.workoutapp.core.database

import com.example.workoutapp.core.model.BodyMetrics
import com.example.workoutapp.core.model.DietPreference
import com.example.workoutapp.core.model.DietTag
import com.example.workoutapp.core.model.EquipmentProfile
import com.example.workoutapp.core.model.Gender
import com.example.workoutapp.core.model.GoalProfile
import com.example.workoutapp.core.model.NutritionProfile
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionRoomRepositoryTest {
    @Test
    fun `mifflin formula applies for male and female profiles`() {
        val maleTarget = calculateCalorieTarget(sampleUserProfile(gender = Gender.MALE))
        val femaleTarget = calculateCalorieTarget(sampleUserProfile(gender = Gender.FEMALE))

        assertEquals(2585, maleTarget.maintenanceCalories)
        assertEquals(2327, femaleTarget.maintenanceCalories)
    }

    @Test
    fun `gender missing falls back to conservative weight formula`() {
        val target = calculateCalorieTarget(sampleUserProfile(gender = null))

        assertEquals(1.55, target.activityFactor, 0.0)
        assertEquals(2353, target.maintenanceCalories)
    }

    @Test
    fun `macro strategy adjusts for high protein and low carb tags`() {
        val macroTarget =
            calculateMacroTarget(
                userProfile = sampleUserProfile(gender = Gender.MALE),
                nutritionProfile =
                    NutritionProfile(
                        dietTags = setOf(DietTag.HIGH_PROTEIN, DietTag.LOW_CARB),
                    ),
                recommendedCalories = 2300,
            )

        assertEquals(152, macroTarget.proteinGrams)
        assertEquals(69, macroTarget.fatGrams)
        assertEquals(268, macroTarget.carbohydrateGrams)
    }

    @Test
    fun `default nutrition profile preserves existing diet preference`() {
        val profile =
            (null as NutritionProfileEntity?).toDomainModel(
                userProfile =
                    sampleUserProfile(
                        gender = Gender.MALE,
                        dietPreference = DietPreference(tags = setOf(DietTag.VEGETARIAN), notes = "no onion"),
                    ),
            )

        assertEquals(3, profile.mealsPerDay)
        assertEquals(setOf(DietTag.VEGETARIAN), profile.dietTags)
        assertEquals("no onion", profile.dietNotes)
    }

    @Test
    fun `food swaps prioritize dining mode and avoidance notes`() {
        val swaps =
            buildFoodSwaps(
                NutritionProfile(
                    dietTags = setOf(DietTag.LOW_CARB),
                    diningMode = com.example.workoutapp.core.model.DiningMode.EAT_OUT,
                    avoidanceNotes = "prefer less fried food",
                ),
            )

        assertTrue(swaps.take(3).map { it.id }.contains("swap_fried_side"))
        assertTrue(swaps.take(3).map { it.id }.contains("swap_sugary_drink"))
    }

    private fun sampleUserProfile(
        gender: Gender?,
        dietPreference: DietPreference = DietPreference(),
    ): UserProfile =
        UserProfile(
            nickname = "Alex",
            bodyMetrics =
                BodyMetrics(
                    age = 28,
                    heightCm = 178,
                    weightKg = 69,
                    gender = gender,
                ),
            goalProfile =
                GoalProfile(
                    trainingGoal = TrainingGoal.BUILD_MUSCLE,
                    trainingLevel = TrainingLevel.INTERMEDIATE,
                    trainingDaysPerWeek = 3,
                    sessionDurationMinutes = 60,
                    trainingScene = TrainingScene.GYM,
                ),
            equipmentProfile = EquipmentProfile(),
            dietPreference = dietPreference,
            onboardingCompletedAtEpochMillis = 1L,
        )
}
