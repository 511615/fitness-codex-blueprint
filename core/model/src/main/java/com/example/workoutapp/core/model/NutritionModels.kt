package com.example.workoutapp.core.model

@JvmInline
value class FoodId(val value: String)

enum class FoodCategory {
    PROTEIN,
    CARBOHYDRATE,
    VEGETABLE,
    FRUIT,
    DAIRY,
    FAT_SOURCE,
    BEVERAGE,
    SNACK,
    READY_MEAL,
}

enum class FoodTag {
    HIGH_PROTEIN,
    HIGH_FIBER,
    LOW_FAT,
    LOW_SUGAR,
    QUICK_PREP,
    PORTABLE,
    PRE_WORKOUT,
    POST_WORKOUT,
    VEGETARIAN,
    LACTOSE_FREE,
    EAT_OUT_FRIENDLY,
}

enum class DiningMode {
    HOME,
    EAT_OUT,
    MIXED,
}

enum class CookingEffort {
    LOW,
    MEDIUM,
    HIGH,
}

enum class MealSlot {
    BREAKFAST,
    MORNING_SNACK,
    LUNCH,
    AFTERNOON_SNACK,
    DINNER,
    PRE_WORKOUT,
    POST_WORKOUT,
}

data class NutritionProfile(
    val dietTags: Set<DietTag> = emptySet(),
    val dietNotes: String = "",
    val mealsPerDay: Int = 3,
    val diningMode: DiningMode = DiningMode.MIXED,
    val cookingEffort: CookingEffort = CookingEffort.MEDIUM,
    val avoidanceNotes: String = "",
)

data class FoodItem(
    val id: FoodId,
    val name: String,
    val aliases: List<String> = emptyList(),
    val category: FoodCategory,
    val tags: Set<FoodTag> = emptySet(),
    val recommendedMealSlots: List<MealSlot> = emptyList(),
    val servingSizeGrams: Double,
    val servingLabel: String,
    val caloriesPerServing: Double,
    val proteinGrams: Double,
    val carbohydrateGrams: Double,
    val fatGrams: Double,
    val imageAssetName: String? = null,
    val placeholderLabel: String = "",
    val isFavorite: Boolean = false,
)

data class FoodFilter(
    val categories: Set<FoodCategory> = emptySet(),
    val tags: Set<FoodTag> = emptySet(),
    val favoritesOnly: Boolean = false,
)

enum class FoodSortOrder {
    NAME,
    CALORIES_ASC,
    PROTEIN_DESC,
    FAVORITES_FIRST,
}

data class FoodQuery(
    val keyword: String = "",
    val filter: FoodFilter = FoodFilter(),
    val sortOrder: FoodSortOrder = FoodSortOrder.NAME,
)

data class SavedMealItem(
    val id: Long = 0L,
    val foodId: FoodId,
    val foodName: String,
    val quantity: Double,
    val orderIndex: Int,
    val servingSizeGrams: Double,
    val servingLabel: String,
    val caloriesPerServing: Double,
    val proteinGrams: Double,
    val carbohydrateGrams: Double,
    val fatGrams: Double,
    val imageAssetName: String? = null,
    val placeholderLabel: String = "",
)

data class MealNutritionSummary(
    val totalWeightGrams: Double,
    val totalCalories: Double,
    val totalProteinGrams: Double,
    val totalCarbohydrateGrams: Double,
    val totalFatGrams: Double,
    val itemCount: Int,
)

data class SavedMeal(
    val id: Long = 0L,
    val name: String,
    val items: List<SavedMealItem>,
    val summary: MealNutritionSummary,
    val updatedAtEpochMillis: Long,
)

data class CalorieTarget(
    val recommendedCalories: Int,
    val maintenanceCalories: Int,
    val activityFactor: Double,
    val goalAdjustmentCalories: Int,
    val floorCalories: Int,
)

data class MacroTarget(
    val proteinGrams: Int,
    val carbohydrateGrams: Int,
    val fatGrams: Int,
    val proteinGramsPerKg: Double,
    val fatGramsPerKg: Double,
)

data class MealSuggestion(
    val id: String,
    val slot: MealSlot,
)

data class FoodSwap(
    val id: String,
)

data class WorkoutNutritionTip(
    val id: String,
    val slot: MealSlot,
)

data class NutritionOverview(
    val profile: NutritionProfile,
    val calorieTarget: CalorieTarget,
    val macroTarget: MacroTarget,
    val mealSuggestions: List<MealSuggestion>,
    val foodSwaps: List<FoodSwap>,
    val workoutNutritionTips: List<WorkoutNutritionTip>,
    val savedMeals: List<SavedMeal> = emptyList(),
)
