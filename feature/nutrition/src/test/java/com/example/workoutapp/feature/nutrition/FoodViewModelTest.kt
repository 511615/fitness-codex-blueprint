package com.example.workoutapp.feature.nutrition

import androidx.lifecycle.SavedStateHandle
import com.example.workoutapp.core.model.AppRoute
import com.example.workoutapp.core.model.FoodCategory
import com.example.workoutapp.core.model.FoodId
import com.example.workoutapp.core.model.FoodItem
import com.example.workoutapp.core.model.FoodLibraryRepository
import com.example.workoutapp.core.model.FoodQuery
import com.example.workoutapp.core.model.MealNutritionSummary
import com.example.workoutapp.core.model.SavedMeal
import com.example.workoutapp.core.model.SavedMealItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FoodViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `food library view model updates content when keyword changes`() =
        runTest(dispatcher) {
            val repository = FakeFoodLibraryRepository()
            val viewModel = FoodLibraryViewModel(repository)

            dispatcher.scheduler.runCurrent()
            viewModel.onSearchChanged("rice")
            dispatcher.scheduler.runCurrent()

            val uiState =
                viewModel.uiState
                    .dropWhile { it is FoodLibraryUiState.Loading }
                    .first() as FoodLibraryUiState.Content

            assertEquals(listOf("rice"), uiState.foods.map { it.id.value })
        }

    @Test
    fun `meal editor preloads selected food and saves meal`() =
        runTest(dispatcher) {
            val repository = FakeFoodLibraryRepository()
            val viewModel =
                MealEditorViewModel(
                    foodLibraryRepository = repository,
                    savedStateHandle =
                        SavedStateHandle(
                            mapOf(AppRoute.NutritionMealEditor.ARG_FOOD_ID to "chicken_breast"),
                        ),
                )

            dispatcher.scheduler.runCurrent()

            val editingState =
                viewModel.uiState
                    .dropWhile { it is MealEditorUiState.Loading }
                    .first() as MealEditorUiState.Editing
            assertEquals(listOf("chicken_breast"), editingState.selectedItems.map { it.foodId.value })

            viewModel.onMealNameChanged("Post Workout Meal")
            viewModel.onSaveMeal()
            dispatcher.scheduler.runCurrent()

            assertTrue(repository.savedMeals.value.any { it.name == "Post Workout Meal" })
        }
}

private class FakeFoodLibraryRepository : FoodLibraryRepository {
    private val foods =
        MutableStateFlow(
            listOf(
                FoodItem(
                    id = FoodId("chicken_breast"),
                    name = "Chicken Breast",
                    aliases = listOf("lean chicken"),
                    category = FoodCategory.PROTEIN,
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
                    id = FoodId("rice"),
                    name = "Cooked Rice",
                    aliases = listOf("white rice"),
                    category = FoodCategory.CARBOHYDRATE,
                    servingSizeGrams = 150.0,
                    servingLabel = "1 bowl",
                    caloriesPerServing = 174.0,
                    proteinGrams = 3.2,
                    carbohydrateGrams = 38.4,
                    fatGrams = 0.4,
                    placeholderLabel = "Base carb",
                ),
            ),
        )

    val savedMeals = MutableStateFlow<List<SavedMeal>>(emptyList())

    override fun observeLibrary(query: FoodQuery): Flow<List<FoodItem>> =
        foods.map { list ->
            val keyword = query.keyword.lowercase()
            if (keyword.isBlank()) {
                list
            } else {
                list.filter { food ->
                    food.name.lowercase().contains(keyword) || food.aliases.any { it.lowercase().contains(keyword) }
                }
            }
        }

    override fun observeFoodDetail(foodId: FoodId): Flow<FoodItem?> = foods.map { list -> list.firstOrNull { it.id == foodId } }

    override fun observeSavedMeals(): Flow<List<SavedMeal>> = savedMeals

    override fun observeSavedMeal(mealId: Long): Flow<SavedMeal?> = savedMeals.map { meals -> meals.firstOrNull { it.id == mealId } }

    override suspend fun toggleFavorite(foodId: FoodId) = Unit

    override suspend fun saveMeal(
        mealId: Long?,
        name: String,
        items: List<SavedMealItem>,
    ): Long {
        val summary =
            MealNutritionSummary(
                totalWeightGrams = items.sumOf { it.servingSizeGrams * it.quantity },
                totalCalories = items.sumOf { it.caloriesPerServing * it.quantity },
                totalProteinGrams = items.sumOf { it.proteinGrams * it.quantity },
                totalCarbohydrateGrams = items.sumOf { it.carbohydrateGrams * it.quantity },
                totalFatGrams = items.sumOf { it.fatGrams * it.quantity },
                itemCount = items.size,
            )
        val resolvedId = mealId ?: 1L
        savedMeals.value =
            listOf(
                SavedMeal(
                    id = resolvedId,
                    name = name,
                    items = items,
                    summary = summary,
                    updatedAtEpochMillis = 1L,
                ),
            )
        return resolvedId
    }

    override suspend fun deleteMeal(mealId: Long) {
        savedMeals.value = savedMeals.value.filterNot { it.id == mealId }
    }

    override suspend fun seedIfNeeded() = Unit
}
