package com.example.workoutapp.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExerciseSeedQualityTest {
    @Test
    fun `exercise seed keeps final coverage balanced and references valid`() {
        val seed = loadExerciseSeed()
        val templates = extractTopLevelObjects(seed, "templates")
        val exercises = extractTopLevelObjects(seed, "exercises")

        assertEquals(246, exercises.size)
        assertTrue("Expected at least 24 reusable templates, found ${templates.size}", templates.size >= 24)

        val templateIds = templates.mapTo(mutableSetOf()) { it.stringField("id") }
        assertTrue("Expected power_lower template to exist", "power_lower" in templateIds)
        assertTrue("Expected cardio_machine template to exist", "cardio_machine" in templateIds)

        templates.forEach { template ->
            val templateId = template.stringField("id")
            assertTrue("Template $templateId must include localized placeholder text", template.hasLocalizedTextField("placeholderLabel"))
            assertTrue("Template $templateId must include steps", template.localizedTextArrayField("steps").size >= 3)
            assertTrue("Template $templateId must include common mistakes", template.localizedTextArrayField("commonMistakes").size >= 2)
            assertTrue("Template $templateId must include breathing guidance", template.hasLocalizedTextField("breathing"))
        }

        val exerciseIds = mutableSetOf<String>()
        val normalizedNameOwners = mutableMapOf<String, String>()
        val duplicateNormalizedNames = mutableListOf<String>()
        val patternCounts = mutableMapOf<String, Int>()
        val equipmentCounts = mutableMapOf<String, Int>()
        val tagCounts = mutableMapOf<String, Int>()
        val difficultyCounts = mutableMapOf<String, Int>()

        exercises.forEach { exercise ->
            val id = exercise.stringField("id")
            assertTrue("Duplicate exercise id detected: $id", exerciseIds.add(id))
            val normalizedName = exercise.readTextField("name").normalizedCatalogKey()
            val previousOwner = normalizedNameOwners.putIfAbsent(normalizedName, id)
            if (previousOwner != null) {
                duplicateNormalizedNames +=
                    "${exercise.readTextField("name")} ($previousOwner, $id)"
            }
        }

        assertTrue(
            "Duplicate normalized exercise names detected: ${duplicateNormalizedNames.joinToString()}",
            duplicateNormalizedNames.isEmpty(),
        )

        exercises.forEach { exercise ->
            val id = exercise.stringField("id")
            val templateId = exercise.stringField("templateId")
            assertTrue("Exercise $id references missing template $templateId", templateId in templateIds)
            assertTrue("Exercise $id must include parseable name text", exercise.hasLocalizedTextField("name"))
            assertTrue("Exercise $id must include parseable description text", exercise.hasLocalizedTextField("shortDescription"))

            val pattern = exercise.stringField("pattern")
            patternCounts[pattern] = (patternCounts[pattern] ?: 0) + 1

            val difficulty = exercise.stringField("difficulty")
            difficultyCounts[difficulty] = (difficultyCounts[difficulty] ?: 0) + 1

            exercise.stringArrayField("equipmentTypes").forEach { equipment ->
                equipmentCounts[equipment] = (equipmentCounts[equipment] ?: 0) + 1
                assertTrue("Exercise $id uses unsupported equipment $equipment", equipment in EXERCISE_EQUIPMENT)
            }

            exercise.stringArrayField("tags").forEach { tag ->
                tagCounts[tag] = (tagCounts[tag] ?: 0) + 1
                assertTrue("Exercise $id uses unsupported tag $tag", tag in EXERCISE_TAGS)
            }

            val alternativesSection =
                Regex("\"alternatives\"\\s*:\\s*\\[(.*?)]", setOf(RegexOption.DOT_MATCHES_ALL))
                    .find(exercise)
                    ?.groupValues
                    ?.get(1)
                    .orEmpty()
            Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").findAll(alternativesSection).forEach { match ->
                val targetId = match.groupValues[1]
                assertTrue("Exercise $id references missing alternative $targetId", targetId in exerciseIds)
                assertTrue("Exercise $id cannot list itself as an alternative", targetId != id)
            }
        }

        listOf(
            "PUSH",
            "PULL",
            "SQUAT",
            "HINGE",
            "LUNGE",
            "ISOLATION",
            "CARDIO",
            "CARRY",
            "ROTATION",
            "MOBILITY",
        ).forEach { pattern ->
            assertTrue("Missing pattern coverage for $pattern", (patternCounts[pattern] ?: 0) > 0)
        }

        listOf(
            "BODYWEIGHT",
            "DUMBBELL",
            "BARBELL",
            "BENCH",
            "MACHINE",
            "CABLE",
            "RESISTANCE_BAND",
            "PULL_UP_BAR",
            "KETTLEBELL",
            "CARDIO_MACHINE",
        ).forEach { equipment ->
            assertTrue("Missing equipment coverage for $equipment", (equipmentCounts[equipment] ?: 0) > 0)
        }

        assertTrue("Expected at least 15 advanced exercises", (difficultyCounts["ADVANCED"] ?: 0) >= 15)
        assertTrue("Expected at least 10 mobility exercises", (patternCounts["MOBILITY"] ?: 0) >= 10)
        assertTrue("Expected at least 12 rotation exercises", (patternCounts["ROTATION"] ?: 0) >= 12)
        assertTrue("Expected at least 8 carry exercises", (patternCounts["CARRY"] ?: 0) >= 8)
        assertTrue("Expected at least 12 cardio-machine exercises", (equipmentCounts["CARDIO_MACHINE"] ?: 0) >= 12)
        assertTrue("Expected at least 20 resistance-band exercises", (equipmentCounts["RESISTANCE_BAND"] ?: 0) >= 20)
        assertTrue("Expected at least 15 activation-tagged exercises", (tagCounts["ACTIVATION"] ?: 0) >= 15)
        assertTrue("Expected at least 8 power-tagged exercises", (tagCounts["POWER"] ?: 0) >= 8)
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
}

private fun String.hasLocalizedTextField(name: String): Boolean =
    Regex(
        "\"$name\"\\s*:\\s*(\"[^\"]+\"|\\{[^{}]*\"en\"\\s*:\\s*\"[^\"]+\"[^{}]*\"zh\"\\s*:\\s*\"[^\"]+\"[^{}]*})",
        setOf(RegexOption.DOT_MATCHES_ALL),
    ).containsMatchIn(this)

private fun String.readTextField(name: String): String {
    Regex("\"$name\"\\s*:\\s*\"([^\"]+)\"").find(this)?.let { return it.groupValues[1] }
    Regex(
        "\"$name\"\\s*:\\s*\\{[^{}]*\"en\"\\s*:\\s*\"([^\"]+)\"[^{}]*\"zh\"\\s*:\\s*\"([^\"]+)\"[^{}]*}",
        setOf(RegexOption.DOT_MATCHES_ALL),
    ).find(this)?.let { return it.groupValues[1] }
    error("Missing text field $name")
}

private fun String.localizedTextArrayField(name: String): List<String> {
    val fieldIndex = indexOf("\"$name\"")
    require(fieldIndex >= 0) { "Missing array field $name" }
    val arrayStart = indexOf('[', fieldIndex)
    require(arrayStart >= 0) { "Missing opening bracket for $name" }

    val elements = mutableListOf<String>()
    var arrayDepth = 1
    var objectDepth = 0
    var inString = false
    var escaped = false
    var tokenStart = arrayStart + 1

    for (index in arrayStart + 1 until length) {
        val char = this[index]
        if (escaped) {
            escaped = false
            continue
        }
        if (char == '\\') {
            escaped = true
            continue
        }
        if (char == '"') {
            inString = !inString
            continue
        }
        if (inString) continue

        when (char) {
            '[' -> arrayDepth++
            '{' -> objectDepth++
            '}' -> objectDepth--
            ',' -> {
                if (arrayDepth == 1 && objectDepth == 0) {
                    this.substring(tokenStart, index).trim().takeIf(String::isNotBlank)?.let(elements::add)
                    tokenStart = index + 1
                }
            }
            ']' -> {
                arrayDepth--
                if (arrayDepth == 0) {
                    this.substring(tokenStart, index).trim().takeIf(String::isNotBlank)?.let(elements::add)
                    break
                }
            }
        }
    }

    return elements.onEach { element ->
        assertTrue("Unsupported localized text array item: $element", element.isSupportedLocalizedToken())
    }
}

private fun String.isSupportedLocalizedToken(): Boolean =
    startsWith("\"") ||
        Regex("\"en\"\\s*:\\s*\"[^\"]+\"").containsMatchIn(this) &&
        Regex("\"zh\"\\s*:\\s*\"[^\"]+\"").containsMatchIn(this)

private fun String.normalizedCatalogKey(): String = lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

private val EXERCISE_EQUIPMENT =
    setOf(
        "BODYWEIGHT",
        "DUMBBELL",
        "BARBELL",
        "KETTLEBELL",
        "RESISTANCE_BAND",
        "MACHINE",
        "CABLE",
        "BENCH",
        "PULL_UP_BAR",
        "CARDIO_MACHINE",
    )

private val EXERCISE_TAGS =
    setOf(
        "COMPOUND",
        "ISOLATION",
        "UNILATERAL",
        "CORE_STABILITY",
        "MOBILITY",
        "LOW_IMPACT",
        "STRENGTH",
        "HYPERTROPHY",
        "CONDITIONING",
        "BEGINNER_FRIENDLY",
        "ACTIVATION",
        "POWER",
    )
