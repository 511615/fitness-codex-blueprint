package com.example.workoutapp.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class FoodSeedQualityTest {
    @Test
    fun `food seed keeps final nutrition data complete and category coverage balanced`() {
        val foods = extractTopLevelObjects(loadFoodSeed(), "foods")

        assertEquals(100, foods.size)

        val ids = mutableSetOf<String>()
        val normalizedNames = mutableSetOf<String>()
        val categories = mutableMapOf<String, Int>()

        foods.forEach { food ->
            val id = food.stringField("id")
            assertTrue("Duplicate food id detected: $id", ids.add(id))
            assertTrue(
                "Duplicate normalized food name detected: ${food.readTextField("name")}",
                normalizedNames.add(food.readTextField("name").normalizedCatalogKey()),
            )

            val category = food.stringField("category")
            categories[category] = (categories[category] ?: 0) + 1

            assertTrue("Food $id must include localized name text", food.hasLocalizedTextField("name"))
            assertTrue("Food $id must define at least one tag", food.stringArrayField("tags").isNotEmpty())
            assertTrue("Food $id must define at least one meal slot", food.stringArrayField("recommendedMealSlots").isNotEmpty())
            assertTrue("Food $id must have at least one alias entry", food.stringArrayField("aliases").isNotEmpty())
            assertTrue("Food $id must have a non-empty image asset", food.stringField("imageAssetName").isNotBlank())
            assertTrue("Food $id must have a localized placeholder", food.hasLocalizedTextField("placeholderLabel"))
            assertTrue("Food $id must have a localized serving label", food.hasLocalizedTextField("servingLabel"))
            assertTrue("Food $id must have a positive serving size", food.numberField("servingSizeGrams") > 0.0)
            assertTrue("Food $id must have positive calories", food.numberField("caloriesPerServing") > 0.0)
            assertTrue("Food $id protein cannot be negative", food.numberField("proteinGrams") >= 0.0)
            assertTrue("Food $id carbs cannot be negative", food.numberField("carbohydrateGrams") >= 0.0)
            assertTrue("Food $id fat cannot be negative", food.numberField("fatGrams") >= 0.0)

            val caloriesFromMacros =
                (food.numberField("proteinGrams") * 4) +
                    (food.numberField("carbohydrateGrams") * 4) +
                    (food.numberField("fatGrams") * 9)
            assertTrue(
                "Food $id has implausible calories vs macros",
                abs(food.numberField("caloriesPerServing") - caloriesFromMacros) <= 25.0,
            )
        }

        assertEquals(
            mapOf(
                "PROTEIN" to 18,
                "CARBOHYDRATE" to 15,
                "VEGETABLE" to 12,
                "FRUIT" to 10,
                "DAIRY" to 10,
                "FAT_SOURCE" to 6,
                "BEVERAGE" to 10,
                "SNACK" to 9,
                "READY_MEAL" to 10,
            ),
            categories.toSortedMap(),
        )
    }

    @Test
    fun `food seed keeps tags and meal slots parseable`() {
        val foods = extractTopLevelObjects(loadFoodSeed(), "foods")

        foods.forEach { food ->
            val id = food.stringField("id")
            food.stringArrayField("tags").forEach { tag ->
                assertTrue("Food $id uses unsupported tag $tag", tag in FOOD_TAGS)
            }
            food.stringArrayField("recommendedMealSlots").forEach { slot ->
                assertTrue("Food $id uses unsupported meal slot $slot", slot in FOOD_MEAL_SLOTS)
            }
        }

        assertEquals(100, foods.size)
    }

    private fun loadFoodSeed(): String {
        val candidates =
            listOf(
                File("src/main/assets/food_seed.json"),
                File("core/database/src/main/assets/food_seed.json"),
            )
        val existing =
            candidates.firstOrNull(File::exists)
                ?: error("Unable to locate food_seed.json from test working directory")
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

private fun String.normalizedCatalogKey(): String = lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

private val FOOD_TAGS =
    setOf(
        "HIGH_PROTEIN",
        "HIGH_FIBER",
        "LOW_FAT",
        "LOW_SUGAR",
        "QUICK_PREP",
        "PORTABLE",
        "PRE_WORKOUT",
        "POST_WORKOUT",
        "VEGETARIAN",
        "LACTOSE_FREE",
        "EAT_OUT_FRIENDLY",
    )

private val FOOD_MEAL_SLOTS =
    setOf(
        "BREAKFAST",
        "MORNING_SNACK",
        "LUNCH",
        "AFTERNOON_SNACK",
        "DINNER",
        "PRE_WORKOUT",
        "POST_WORKOUT",
    )
