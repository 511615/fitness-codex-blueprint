package com.example.workoutapp.core.database

import com.example.workoutapp.core.model.EquipmentType
import com.example.workoutapp.core.model.Exercise
import com.example.workoutapp.core.model.ExerciseDefaultRecommendation
import com.example.workoutapp.core.model.ExerciseDifficulty
import com.example.workoutapp.core.model.ExerciseFilter
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseMedia
import com.example.workoutapp.core.model.ExercisePattern
import com.example.workoutapp.core.model.ExerciseQuery
import com.example.workoutapp.core.model.ExerciseSortOrder
import com.example.workoutapp.core.model.ExerciseTag
import com.example.workoutapp.core.model.MuscleGroup
import com.example.workoutapp.core.model.TrainingSceneTag
import org.junit.Assert.assertEquals
import org.junit.Test

class ExerciseLibraryRoomRepositoryTest {
    @Test
    fun `filters by keyword and three dimensions`() {
        val result =
            sampleExercises().filterWithQuery(
                ExerciseQuery(
                    keyword = "push",
                    filter =
                        ExerciseFilter(
                            muscleGroups = setOf(MuscleGroup.CHEST),
                            equipmentTypes = setOf(EquipmentType.BODYWEIGHT),
                            trainingScenes = setOf(TrainingSceneTag.HOME),
                        ),
                ),
            )

        assertEquals(listOf("push_up"), result.map { it.id.value })
    }

    @Test
    fun `recent sort places newest usage first`() {
        val result = sampleExercises().sortWith(ExerciseSortOrder.RECENTLY_USED)

        assertEquals(listOf("goblet_squat", "push_up", "lat_pulldown"), result.map { it.id.value })
    }
}

private fun sampleExercises(): List<Exercise> =
    listOf(
        Exercise(
            id = ExerciseId("push_up"),
            name = "Push-Up",
            aliases = listOf("Press-up"),
            shortDescription = "Bodyweight chest press",
            primaryMuscleGroups = listOf(MuscleGroup.CHEST),
            secondaryMuscleGroups = listOf(MuscleGroup.TRICEPS, MuscleGroup.CORE),
            equipmentTypes = listOf(EquipmentType.BODYWEIGHT),
            difficulty = ExerciseDifficulty.BEGINNER,
            pattern = ExercisePattern.PUSH,
            trainingScenes = listOf(TrainingSceneTag.HOME),
            tags = listOf(ExerciseTag.COMPOUND),
            media = ExerciseMedia(placeholderLabel = "Placeholder"),
            steps = listOf("Step 1"),
            breathing = "Exhale up",
            commonMistakes = listOf("Hips sag"),
            defaultRecommendation = ExerciseDefaultRecommendation(3, "8-15", 60),
            isFavorite = true,
            lastUsedAtEpochMillis = 100L,
        ),
        Exercise(
            id = ExerciseId("goblet_squat"),
            name = "Goblet Squat",
            shortDescription = "Front-loaded squat",
            primaryMuscleGroups = listOf(MuscleGroup.QUADS),
            secondaryMuscleGroups = listOf(MuscleGroup.GLUTES),
            equipmentTypes = listOf(EquipmentType.DUMBBELL),
            difficulty = ExerciseDifficulty.BEGINNER,
            pattern = ExercisePattern.SQUAT,
            trainingScenes = listOf(TrainingSceneTag.HOME),
            tags = listOf(ExerciseTag.COMPOUND),
            media = ExerciseMedia(placeholderLabel = "Placeholder"),
            steps = listOf("Step 1"),
            breathing = "Exhale up",
            commonMistakes = listOf("Knees collapse"),
            defaultRecommendation = ExerciseDefaultRecommendation(4, "6-12", 90),
            lastUsedAtEpochMillis = 200L,
        ),
        Exercise(
            id = ExerciseId("lat_pulldown"),
            name = "Lat Pulldown",
            shortDescription = "Cable vertical pull",
            primaryMuscleGroups = listOf(MuscleGroup.BACK),
            secondaryMuscleGroups = listOf(MuscleGroup.BICEPS),
            equipmentTypes = listOf(EquipmentType.CABLE),
            difficulty = ExerciseDifficulty.BEGINNER,
            pattern = ExercisePattern.PULL,
            trainingScenes = listOf(TrainingSceneTag.GYM),
            tags = listOf(ExerciseTag.HYPERTROPHY),
            media = ExerciseMedia(placeholderLabel = "Placeholder"),
            steps = listOf("Step 1"),
            breathing = "Exhale down",
            commonMistakes = listOf("Swinging"),
            defaultRecommendation = ExerciseDefaultRecommendation(4, "8-12", 75),
            lastUsedAtEpochMillis = null,
        ),
    )
