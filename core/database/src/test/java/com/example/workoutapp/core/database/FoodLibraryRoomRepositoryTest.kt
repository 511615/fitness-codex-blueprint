package com.example.workoutapp.core.database

import com.example.workoutapp.core.model.FoodCategory
import com.example.workoutapp.core.model.FoodId
import com.example.workoutapp.core.model.FoodItem
import com.example.workoutapp.core.model.FoodQuery
import com.example.workoutapp.core.model.FoodSortOrder
import com.example.workoutapp.core.model.FoodTag
import com.example.workoutapp.core.model.MealSlot
import com.example.workoutapp.core.model.SavedMealItem
import org.junit.Assert.assertEquals
import org.junit.Test

class FoodLibraryRoomRepositoryTest {
    @Test
    fun `filters by keyword category and favorite flag`() {
        val result =
            sampleFoods().filterWithQuery(
                FoodQuery(
                    keyword = "chicken",
                    filter =
                        com.example.workoutapp.core.model.FoodFilter(
                            categories = setOf(FoodCategory.PROTEIN),
                            favoritesOnly = true,
                        ),
                ),
            )

        assertEquals(listOf("chicken_breast"), result.map { it.id.value })
    }

    @Test
    fun `protein sort keeps highest protein foods first`() {
        val result = sampleFoods().sortWith(FoodSortOrder.PROTEIN_DESC)

        assertEquals(listOf("chicken_breast", "greek_yogurt", "rice"), result.map { it.id.value })
    }

    @Test
    fun `filters by nutrition tags`() {
        val result =
            sampleFoods().filterWithQuery(
                FoodQuery(
                    filter =
                        com.example.workoutapp.core.model.FoodFilter(
                            tags = setOf(FoodTag.HIGH_PROTEIN),
                        ),
                ),
            )

        assertEquals(listOf("chicken_breast", "greek_yogurt"), result.map { it.id.value })
    }

    @Test
    fun `catalog enum decoding supports unit separator encoded tags and meal slots`() {
        val tags = listOf("HIGH_PROTEIN", "LOW_FAT", "POST_WORKOUT").encodeCatalogList()
        val mealSlots = listOf("LUNCH", "DINNER", "POST_WORKOUT").encodeCatalogList()

        assertEquals(setOf(FoodTag.HIGH_PROTEIN, FoodTag.LOW_FAT, FoodTag.POST_WORKOUT), tags.decodeCatalogEnumSet(FoodTag::valueOf))
        assertEquals(listOf(MealSlot.LUNCH, MealSlot.DINNER, MealSlot.POST_WORKOUT), mealSlots.decodeCatalogEnumList(MealSlot::valueOf))
    }

    @Test
    fun `meal summary totals macros and calories`() {
        val result = buildMealNutritionSummary(sampleMealItems())

        assertEquals(318.0, result.totalWeightGrams, 0.001)
        assertEquals(344.0, result.totalCalories, 0.001)
        assertEquals(31.0, result.totalProteinGrams, 0.001)
        assertEquals(47.0, result.totalCarbohydrateGrams, 0.001)
        assertEquals(4.8, result.totalFatGrams, 0.001)
        assertEquals(2, result.itemCount)
    }
}

private fun sampleFoods(): List<FoodItem> =
    listOf(
        FoodItem(
            id = FoodId("chicken_breast"),
            name = "Chicken Breast",
            aliases = listOf("lean chicken"),
            category = FoodCategory.PROTEIN,
            tags = setOf(FoodTag.HIGH_PROTEIN, FoodTag.LOW_FAT),
            recommendedMealSlots = listOf(MealSlot.LUNCH, MealSlot.POST_WORKOUT),
            servingSizeGrams = 120.0,
            servingLabel = "120 g serving",
            caloriesPerServing = 198.0,
            proteinGrams = 37.0,
            carbohydrateGrams = 0.0,
            fatGrams = 4.2,
            placeholderLabel = "Lean protein",
            isFavorite = true,
        ),
        FoodItem(
            id = FoodId("greek_yogurt"),
            name = "Greek Yogurt",
            aliases = listOf("yogurt"),
            category = FoodCategory.DAIRY,
            tags = setOf(FoodTag.HIGH_PROTEIN, FoodTag.QUICK_PREP),
            recommendedMealSlots = listOf(MealSlot.BREAKFAST, MealSlot.POST_WORKOUT),
            servingSizeGrams = 200.0,
            servingLabel = "200 g cup",
            caloriesPerServing = 146.0,
            proteinGrams = 20.0,
            carbohydrateGrams = 8.0,
            fatGrams = 4.0,
            placeholderLabel = "Protein dairy",
        ),
        FoodItem(
            id = FoodId("rice"),
            name = "Cooked Rice",
            aliases = listOf("white rice"),
            category = FoodCategory.CARBOHYDRATE,
            tags = setOf(FoodTag.PRE_WORKOUT),
            recommendedMealSlots = listOf(MealSlot.LUNCH, MealSlot.PRE_WORKOUT),
            servingSizeGrams = 150.0,
            servingLabel = "1 bowl",
            caloriesPerServing = 174.0,
            proteinGrams = 3.2,
            carbohydrateGrams = 38.4,
            fatGrams = 0.4,
            placeholderLabel = "Base carb",
        ),
    )

private fun List<String>.encodeCatalogList(): String = joinToString("\u001F")

private fun sampleMealItems(): List<SavedMealItem> =
    listOf(
        SavedMealItem(
            foodId = FoodId("greek_yogurt"),
            foodName = "Greek Yogurt",
            quantity = 1.0,
            orderIndex = 0,
            servingSizeGrams = 200.0,
            servingLabel = "200 g cup",
            caloriesPerServing = 146.0,
            proteinGrams = 20.0,
            carbohydrateGrams = 8.0,
            fatGrams = 4.0,
            placeholderLabel = "Protein dairy",
        ),
        SavedMealItem(
            foodId = FoodId("banana"),
            foodName = "Banana",
            quantity = 1.0,
            orderIndex = 1,
            servingSizeGrams = 118.0,
            servingLabel = "1 banana",
            caloriesPerServing = 198.0,
            proteinGrams = 11.0,
            carbohydrateGrams = 39.0,
            fatGrams = 0.8,
            placeholderLabel = "Fruit",
        ),
    )
