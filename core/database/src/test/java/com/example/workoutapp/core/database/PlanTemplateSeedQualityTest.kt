package com.example.workoutapp.core.database

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlanTemplateSeedQualityTest {
    @Test
    fun `built in plan templates only reference known exercise ids`() {
        val exerciseSeed = loadExerciseSeed()
        val knownExerciseIds = "\"id\"\\s*:\\s*\"([^\"]+)\"".toRegex().findAll(exerciseSeed).map { it.groupValues[1] }.toSet()

        val templateSeed = loadPlanTemplateSeed()
        val templateCount = "\"description\"\\s*:".toRegex().findAll(templateSeed).count()
        assertTrue("Expected at least 5 built-in templates, found $templateCount", templateCount >= 5)

        val exerciseIds = "\"exerciseId\"\\s*:\\s*\"([^\"]+)\"".toRegex().findAll(templateSeed).map { it.groupValues[1] }.toSet()
        exerciseIds.forEach { exerciseId ->
            assertTrue("Template seed references missing exercise id $exerciseId", knownExerciseIds.contains(exerciseId))
        }

        assertTrue("Every template should contain a name", templateSeed.contains("\"name\""))
        assertTrue("Every template should contain a description", templateSeed.contains("\"description\""))
    }

    private fun loadExerciseSeed(): String {
        val candidates =
            listOf(
                File("src/main/assets/exercise_seed.json"),
                File("core/database/src/main/assets/exercise_seed.json"),
            )
        val existing =
            candidates.firstOrNull(File::exists)
                ?: error("Unable to locate exercise_seed.json from test working directory")
        return existing.readText()
    }

    private fun loadPlanTemplateSeed(): String {
        val candidates =
            listOf(
                File("src/main/assets/plan_template_seed.json"),
                File("core/database/src/main/assets/plan_template_seed.json"),
            )
        val existing =
            candidates.firstOrNull(File::exists)
                ?: error("Unable to locate plan_template_seed.json from test working directory")
        return existing.readText()
    }
}
