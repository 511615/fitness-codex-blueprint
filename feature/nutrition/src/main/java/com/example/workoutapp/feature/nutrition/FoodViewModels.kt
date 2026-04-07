package com.example.workoutapp.feature.nutrition
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.common.error.AppError
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.model.AppRoute
import com.example.workoutapp.core.model.FoodCategory
import com.example.workoutapp.core.model.FoodId
import com.example.workoutapp.core.model.FoodItem
import com.example.workoutapp.core.model.FoodLibraryRepository
import com.example.workoutapp.core.model.FoodQuery
import com.example.workoutapp.core.model.FoodSortOrder
import com.example.workoutapp.core.model.MealNutritionSummary
import com.example.workoutapp.core.model.SavedMeal
import com.example.workoutapp.core.model.SavedMealItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface FoodLibraryUiState {
    data object Loading : FoodLibraryUiState

    data class Error(val error: AppError) : FoodLibraryUiState

    data class Empty(
        val query: FoodQuery,
        val savedMeals: List<SavedMeal>,
    ) : FoodLibraryUiState

    data class Content(
        val query: FoodQuery,
        val foods: List<FoodItem>,
        val savedMeals: List<SavedMeal>,
    ) : FoodLibraryUiState
}

sealed interface FoodDetailUiState {
    data object Loading : FoodDetailUiState

    data class Error(val error: AppError) : FoodDetailUiState

    data class Content(val food: FoodItem) : FoodDetailUiState
}

sealed interface MealEditorUiState {
    data object Loading : MealEditorUiState

    data class Error(val error: AppError) : MealEditorUiState

    data class Editing(
        val mealId: Long?,
        val mealName: String,
        val selectedItems: List<SavedMealItem>,
        val searchKeyword: String,
        val libraryFoods: List<FoodItem>,
        val summary: MealNutritionSummary,
        val isSaving: Boolean,
        val canDelete: Boolean,
    ) : MealEditorUiState
}

sealed interface MealEditorEffect {
    data class Saved(val mealId: Long) : MealEditorEffect

    data object Deleted : MealEditorEffect
}

@HiltViewModel
class FoodLibraryViewModel
    @Inject
    constructor(
        private val foodLibraryRepository: FoodLibraryRepository,
    ) : ViewModel() {
        private val query = MutableStateFlow(FoodQuery())
        private val foods = query.flatMapLatest(foodLibraryRepository::observeLibrary)

        val uiState: StateFlow<FoodLibraryUiState> =
            combine(
                query,
                foods,
                foodLibraryRepository.observeSavedMeals(),
            ) { currentQuery, libraryFoods, savedMeals ->
                if (libraryFoods.isEmpty()) {
                    FoodLibraryUiState.Empty(
                        query = currentQuery,
                        savedMeals = savedMeals,
                    )
                } else {
                    FoodLibraryUiState.Content(
                        query = currentQuery,
                        foods = libraryFoods,
                        savedMeals = savedMeals,
                    )
                }
            }.catch { emit(FoodLibraryUiState.Error(defaultFoodError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = FoodLibraryUiState.Loading,
                )

        fun onSearchChanged(value: String) {
            query.update { current -> current.copy(keyword = value) }
        }

        fun onSortOrderChanged(value: FoodSortOrder) {
            query.update { current -> current.copy(sortOrder = value) }
        }

        fun onFavoriteFilterChanged(value: Boolean) {
            query.update { current ->
                current.copy(filter = current.filter.copy(favoritesOnly = value))
            }
        }

        fun onCategoryToggled(value: FoodCategory) {
            query.update { current ->
                val categories = current.filter.categories
                current.copy(
                    filter =
                        current.filter.copy(
                            categories =
                                if (value in categories) {
                                    categories - value
                                } else {
                                    categories + value
                                },
                        ),
                )
            }
        }

        fun onResetFilters() {
            query.value = FoodQuery(keyword = query.value.keyword)
        }

        fun onToggleFavorite(foodId: FoodId) {
            viewModelScope.launch {
                foodLibraryRepository.toggleFavorite(foodId)
            }
        }

        fun retry() {
            viewModelScope.launch {
                foodLibraryRepository.seedIfNeeded()
            }
        }
    }

@HiltViewModel
class FoodDetailViewModel
    @Inject
    constructor(
        private val foodLibraryRepository: FoodLibraryRepository,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val foodId =
            FoodId(
                checkNotNull(
                    savedStateHandle.get<String>(AppRoute.NutritionFoodDetail.ARG_FOOD_ID),
                ),
            )

        val uiState: StateFlow<FoodDetailUiState> =
            foodLibraryRepository.observeFoodDetail(foodId)
                .map<FoodItem?, FoodDetailUiState> { food ->
                    if (food == null) {
                        FoodDetailUiState.Error(defaultFoodError())
                    } else {
                        FoodDetailUiState.Content(food)
                    }
                }.catch { emit(FoodDetailUiState.Error(defaultFoodError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = FoodDetailUiState.Loading,
                )

        fun onToggleFavorite() {
            viewModelScope.launch {
                foodLibraryRepository.toggleFavorite(foodId)
            }
        }

        fun retry() {
            viewModelScope.launch {
                foodLibraryRepository.seedIfNeeded()
            }
        }
    }

@HiltViewModel
class MealEditorViewModel
    @Inject
    constructor(
        private val foodLibraryRepository: FoodLibraryRepository,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val initialMealId = savedStateHandle.get<String>(AppRoute.NutritionMealEditor.ARG_MEAL_ID)?.toLongOrNull()
        private val initialFoodId = savedStateHandle.get<String>(AppRoute.NutritionMealEditor.ARG_FOOD_ID)?.let(::FoodId)
        private val mealId = MutableStateFlow(initialMealId)
        private val mealName = MutableStateFlow("")
        private val selectedItems = MutableStateFlow<List<SavedMealItem>>(emptyList())
        private val searchKeyword = MutableStateFlow("")
        private val isSaving = MutableStateFlow(false)
        private val _effects = MutableSharedFlow<MealEditorEffect>()

        private val libraryFoods =
            searchKeyword.flatMapLatest { keyword ->
                foodLibraryRepository.observeLibrary(
                    FoodQuery(
                        keyword = keyword.trim(),
                        sortOrder = FoodSortOrder.FAVORITES_FIRST,
                    ),
                )
            }
        private val editorDraft =
            combine(
                mealId,
                mealName,
                selectedItems,
                searchKeyword,
                isSaving,
            ) { currentMealId, currentMealName, currentItems, keyword, saving ->
                MealEditorDraft(
                    mealId = currentMealId,
                    mealName = currentMealName,
                    items = currentItems,
                    searchKeyword = keyword,
                    isSaving = saving,
                )
            }

        val effects = _effects.asSharedFlow()
        val uiState: StateFlow<MealEditorUiState> =
            combine(
                editorDraft,
                libraryFoods,
            ) { draft, foods ->
                MealEditorUiState.Editing(
                    mealId = draft.mealId,
                    mealName = draft.mealName,
                    selectedItems = draft.items.sortedBy { it.orderIndex },
                    searchKeyword = draft.searchKeyword,
                    libraryFoods = foods,
                    summary = draft.items.reindexed().buildSummary(),
                    isSaving = draft.isSaving,
                    canDelete = draft.mealId != null,
                ) as MealEditorUiState
            }.catch { emit(MealEditorUiState.Error(defaultFoodError())) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = MealEditorUiState.Loading,
                )

        init {
            viewModelScope.launch {
                loadDraft()
            }
        }

        fun onMealNameChanged(value: String) {
            mealName.value = value
        }

        fun onSearchChanged(value: String) {
            searchKeyword.value = value
        }

        fun onAddFood(food: FoodItem) {
            selectedItems.update { items ->
                val existingIndex = items.indexOfFirst { it.foodId == food.id }
                if (existingIndex == -1) {
                    (items + food.toMealItem(orderIndex = items.size)).reindexed()
                } else {
                    items.mapIndexed { index, item ->
                        if (index == existingIndex) {
                            item.copy(quantity = item.quantity + 1.0)
                        } else {
                            item
                        }
                    }.reindexed()
                }
            }
        }

        fun onIncreaseQuantity(foodId: FoodId) {
            selectedItems.update { items ->
                items.map { item ->
                    if (item.foodId == foodId) {
                        item.copy(quantity = item.quantity + 1.0)
                    } else {
                        item
                    }
                }.reindexed()
            }
        }

        fun onDecreaseQuantity(foodId: FoodId) {
            selectedItems.update { items ->
                items.mapNotNull { item ->
                    when {
                        item.foodId != foodId -> item
                        item.quantity <= 1.0 -> null
                        else -> item.copy(quantity = item.quantity - 1.0)
                    }
                }.reindexed()
            }
        }

        fun onRemoveFood(foodId: FoodId) {
            selectedItems.update { items ->
                items.filterNot { it.foodId == foodId }.reindexed()
            }
        }

        fun onDeleteMeal() {
            val currentMealId = mealId.value ?: return
            viewModelScope.launch {
                foodLibraryRepository.deleteMeal(currentMealId)
                _effects.emit(MealEditorEffect.Deleted)
            }
        }

        fun onSaveMeal() {
            viewModelScope.launch {
                isSaving.value = true
                val savedMealId =
                    foodLibraryRepository.saveMeal(
                        mealId = mealId.value,
                        name = mealName.value,
                        items = selectedItems.value.reindexed(),
                    )
                mealId.value = savedMealId
                isSaving.value = false
                _effects.emit(MealEditorEffect.Saved(savedMealId))
            }
        }

        fun retry() {
            viewModelScope.launch {
                loadDraft()
            }
        }

        private suspend fun loadDraft() {
            foodLibraryRepository.seedIfNeeded()
            initialMealId?.let { existingMealId ->
                foodLibraryRepository.observeSavedMeal(existingMealId).first()?.let { meal ->
                    mealId.value = meal.id
                    mealName.value = meal.name
                    selectedItems.value = meal.items.reindexed()
                }
            }
            initialFoodId?.let { foodId ->
                foodLibraryRepository.observeFoodDetail(foodId).first()?.let(::onAddFood)
            }
            if (mealName.value.isBlank()) {
                mealName.value = "我的餐单"
            }
        }
    }

private fun FoodItem.toMealItem(orderIndex: Int): SavedMealItem =
    SavedMealItem(
        foodId = id,
        foodName = name,
        quantity = 1.0,
        orderIndex = orderIndex,
        servingSizeGrams = servingSizeGrams,
        servingLabel = servingLabel,
        caloriesPerServing = caloriesPerServing,
        proteinGrams = proteinGrams,
        carbohydrateGrams = carbohydrateGrams,
        fatGrams = fatGrams,
        imageAssetName = imageAssetName,
        placeholderLabel = placeholderLabel,
    )

private fun List<SavedMealItem>.reindexed(): List<SavedMealItem> = mapIndexed { index, item -> item.copy(orderIndex = index) }

private fun List<SavedMealItem>.buildSummary(): MealNutritionSummary =
    MealNutritionSummary(
        totalWeightGrams = sumOf { it.servingSizeGrams * it.quantity },
        totalCalories = sumOf { it.caloriesPerServing * it.quantity },
        totalProteinGrams = sumOf { it.proteinGrams * it.quantity },
        totalCarbohydrateGrams = sumOf { it.carbohydrateGrams * it.quantity },
        totalFatGrams = sumOf { it.fatGrams * it.quantity },
        itemCount = size,
    )

private data class MealEditorDraft(
    val mealId: Long?,
    val mealName: String,
    val items: List<SavedMealItem>,
    val searchKeyword: String,
    val isSaving: Boolean,
)

private fun defaultFoodError(): AppError =
    AppError(
        title = UiText.DynamicString("饮食库暂时不可用"),
        message = UiText.DynamicString("请稍后重试，或重新进入饮食库页面。"),
    )
