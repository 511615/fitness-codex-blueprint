package com.example.workoutapp.core.database

import androidx.room.withTransaction
import com.example.workoutapp.core.model.CalorieTarget
import com.example.workoutapp.core.model.CookingEffort
import com.example.workoutapp.core.model.DietTag
import com.example.workoutapp.core.model.DiningMode
import com.example.workoutapp.core.model.FoodSwap
import com.example.workoutapp.core.model.Gender
import com.example.workoutapp.core.model.MacroTarget
import com.example.workoutapp.core.model.MealSlot
import com.example.workoutapp.core.model.MealSuggestion
import com.example.workoutapp.core.model.NutritionOverview
import com.example.workoutapp.core.model.NutritionProfile
import com.example.workoutapp.core.model.NutritionRepository
import com.example.workoutapp.core.model.SyncEntityType
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.UserProfile
import com.example.workoutapp.core.model.WorkoutNutritionTip
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Clock
import kotlin.math.roundToInt

class NutritionRoomRepository(
    private val database: AppDatabase,
    private val syncQueueDao: SyncQueueDao? = null,
    private val clock: Clock = Clock.systemDefaultZone(),
) : NutritionRepository {
    override fun observeNutritionOverview(): Flow<NutritionOverview?> =
        combine(
            database.userProfileDao().observeUserProfile(),
            database.nutritionProfileDao().observeNutritionProfile(),
            database.savedMealDao().observeMeals(),
            database.savedMealItemDao().observeItems(),
        ) { userProfileEntity, nutritionEntity, savedMeals, savedMealItems ->
            val userProfile = userProfileEntity?.toDomainModel() ?: return@combine null
            val nutritionProfile = nutritionEntity.toDomainModel(userProfile)
            buildNutritionOverview(
                userProfile = userProfile,
                nutritionProfile = nutritionProfile,
                savedMeals = savedMeals.map { meal -> meal.toDomain(savedMealItems.filter { it.mealId == meal.id }) },
            )
        }

    override fun observeNutritionProfile(): Flow<NutritionProfile?> =
        combine(
            database.userProfileDao().observeUserProfile(),
            database.nutritionProfileDao().observeNutritionProfile(),
        ) { userProfileEntity, nutritionEntity ->
            val userProfile = userProfileEntity?.toDomainModel() ?: return@combine null
            nutritionEntity.toDomainModel(userProfile)
        }

    override suspend fun updateNutritionProfile(profile: NutritionProfile) {
        val now = clock.instant().toEpochMilli()
        database.withTransaction {
            val userProfile = database.userProfileDao().getUserProfile() ?: return@withTransaction
            database.userProfileDao().upsertUserProfile(
                userProfile.copy(
                    dietTags = profile.dietTags.encodeEnumSet(),
                    dietNotes = profile.dietNotes.trim(),
                ),
            )
            database.nutritionProfileDao().upsertNutritionProfile(
                NutritionProfileEntity(
                    mealsPerDay = profile.mealsPerDay.coerceIn(2, 5),
                    diningMode = profile.diningMode.name,
                    cookingEffort = profile.cookingEffort.name,
                    avoidanceNotes = profile.avoidanceNotes.trim(),
                    updatedAtEpochMillis = now,
                ),
            )
            syncQueueDao?.enqueue(
                entityType = SyncEntityType.PROFILE,
                entityId = USER_PROFILE_ID.toString(),
                nowEpochMillis = now,
            )
        }
    }
}

internal fun NutritionProfileEntity?.toDomainModel(userProfile: UserProfile): NutritionProfile =
    NutritionProfile(
        dietTags = userProfile.dietPreference.tags,
        dietNotes = userProfile.dietPreference.notes,
        mealsPerDay = this?.mealsPerDay ?: 3,
        diningMode = this?.diningMode?.let(DiningMode::valueOf) ?: DiningMode.MIXED,
        cookingEffort = this?.cookingEffort?.let(CookingEffort::valueOf) ?: CookingEffort.MEDIUM,
        avoidanceNotes = this?.avoidanceNotes.orEmpty(),
    )

internal fun buildNutritionOverview(
    userProfile: UserProfile,
    nutritionProfile: NutritionProfile,
    savedMeals: List<com.example.workoutapp.core.model.SavedMeal> = emptyList(),
): NutritionOverview {
    val calorieTarget = calculateCalorieTarget(userProfile)
    val macroTarget = calculateMacroTarget(userProfile, nutritionProfile, calorieTarget.recommendedCalories)
    return NutritionOverview(
        profile = nutritionProfile,
        calorieTarget = calorieTarget,
        macroTarget = macroTarget,
        mealSuggestions = buildMealSuggestions(nutritionProfile),
        foodSwaps = buildFoodSwaps(nutritionProfile),
        workoutNutritionTips = buildWorkoutNutritionTips(userProfile, nutritionProfile),
        savedMeals = savedMeals,
    )
}

internal fun calculateCalorieTarget(userProfile: UserProfile): CalorieTarget {
    val body = userProfile.bodyMetrics
    val goal = userProfile.goalProfile.trainingGoal
    val baseBmr =
        when (body.gender) {
            Gender.MALE -> (10 * body.weightKg) + (6.25 * body.heightCm) - (5 * body.age) + 5
            Gender.FEMALE -> (10 * body.weightKg) + (6.25 * body.heightCm) - (5 * body.age) - 161
            else -> 22.0 * body.weightKg
        }
    val activityFactor =
        resolveActivityFactor(
            trainingDaysPerWeek = userProfile.goalProfile.trainingDaysPerWeek,
            trainingScene = userProfile.goalProfile.trainingScene,
        )
    val maintenanceCalories = (baseBmr * activityFactor).roundToInt()
    val goalAdjustment =
        when (goal) {
            TrainingGoal.BUILD_MUSCLE -> 250
            TrainingGoal.LOSE_FAT -> -350
            TrainingGoal.TONING -> -150
            TrainingGoal.PERFORMANCE -> 150
            TrainingGoal.MAINTAIN -> 0
        }
    val floorCalories =
        when (body.gender) {
            Gender.MALE -> 1600
            else -> 1400
        }
    val recommendedCalories = maxOf(maintenanceCalories + goalAdjustment, floorCalories)
    return CalorieTarget(
        recommendedCalories = recommendedCalories,
        maintenanceCalories = maintenanceCalories,
        activityFactor = activityFactor,
        goalAdjustmentCalories = goalAdjustment,
        floorCalories = floorCalories,
    )
}

internal fun resolveActivityFactor(
    trainingDaysPerWeek: Int,
    trainingScene: TrainingScene,
): Double {
    val base =
        when (trainingDaysPerWeek.coerceIn(1, 7)) {
            in 1..2 -> 1.35
            in 3..4 -> 1.50
            else -> 1.65
        }
    val sceneAdjustment =
        when (trainingScene) {
            TrainingScene.GYM, TrainingScene.HYBRID -> 0.05
            TrainingScene.HOME -> 0.0
        }
    return base + sceneAdjustment
}

internal fun calculateMacroTarget(
    userProfile: UserProfile,
    nutritionProfile: NutritionProfile,
    recommendedCalories: Int,
): MacroTarget {
    val weightKg = userProfile.bodyMetrics.weightKg.toDouble()
    val proteinPerKg =
        when (userProfile.goalProfile.trainingGoal) {
            TrainingGoal.LOSE_FAT -> 2.2
            TrainingGoal.BUILD_MUSCLE, TrainingGoal.PERFORMANCE -> 2.0
            TrainingGoal.TONING -> 1.8
            TrainingGoal.MAINTAIN -> 1.6
        } + if (DietTag.HIGH_PROTEIN in nutritionProfile.dietTags) 0.2 else 0.0
    val fatPerKg = if (DietTag.LOW_CARB in nutritionProfile.dietTags) 1.0 else 0.8
    val proteinGrams = (weightKg * proteinPerKg).roundToInt()
    val fatGrams = (weightKg * fatPerKg).roundToInt()
    val remainingCalories = recommendedCalories - (proteinGrams * 4) - (fatGrams * 9)
    val carbohydrateGrams = maxOf(remainingCalories / 4.0, 0.0).roundToInt()
    return MacroTarget(
        proteinGrams = proteinGrams,
        carbohydrateGrams = carbohydrateGrams,
        fatGrams = fatGrams,
        proteinGramsPerKg = proteinPerKg,
        fatGramsPerKg = fatPerKg,
    )
}

internal fun buildMealSuggestions(profile: NutritionProfile): List<MealSuggestion> {
    val slotTemplates = resolveMealSlots(profile.mealsPerDay)
    return slotTemplates.map { slot ->
        MealSuggestion(
            id = resolveMealSuggestionId(slot = slot, profile = profile),
            slot = slot,
        )
    }
}

internal fun resolveMealSlots(mealsPerDay: Int): List<MealSlot> =
    when (mealsPerDay.coerceIn(2, 5)) {
        2 -> listOf(MealSlot.LUNCH, MealSlot.DINNER)
        3 -> listOf(MealSlot.BREAKFAST, MealSlot.LUNCH, MealSlot.DINNER)
        4 -> listOf(MealSlot.BREAKFAST, MealSlot.LUNCH, MealSlot.AFTERNOON_SNACK, MealSlot.DINNER)
        else ->
            listOf(
                MealSlot.BREAKFAST,
                MealSlot.MORNING_SNACK,
                MealSlot.LUNCH,
                MealSlot.AFTERNOON_SNACK,
                MealSlot.DINNER,
            )
    }

internal fun resolveMealSuggestionId(
    slot: MealSlot,
    profile: NutritionProfile,
): String =
    when (slot) {
        MealSlot.BREAKFAST ->
            when {
                DietTag.VEGETARIAN in profile.dietTags -> "meal_breakfast_tofu_wrap"
                profile.cookingEffort == CookingEffort.LOW -> "meal_breakfast_yogurt_cup"
                else -> "meal_breakfast_protein_oats"
            }
        MealSlot.MORNING_SNACK ->
            if (DietTag.LACTOSE_FREE in profile.dietTags) {
                "meal_snack_nuts_fruit"
            } else {
                "meal_snack_yogurt_fruit"
            }
        MealSlot.LUNCH ->
            when {
                profile.diningMode == DiningMode.EAT_OUT -> "meal_lunch_takeout_combo"
                DietTag.VEGETARIAN in profile.dietTags -> "meal_lunch_vegetarian_bowl"
                else -> "meal_lunch_balanced_bowl"
            }
        MealSlot.AFTERNOON_SNACK ->
            if (profile.cookingEffort == CookingEffort.HIGH) {
                "meal_snack_egg_sandwich"
            } else {
                "meal_snack_protein_shake"
            }
        MealSlot.DINNER ->
            when {
                profile.diningMode == DiningMode.HOME && profile.cookingEffort == CookingEffort.HIGH -> {
                    "meal_dinner_home_stir_fry"
                }
                DietTag.VEGETARIAN in profile.dietTags -> "meal_dinner_tofu_plate"
                else -> "meal_dinner_lean_plate"
            }
        MealSlot.PRE_WORKOUT -> "tip_pre_workout_light_carbs"
        MealSlot.POST_WORKOUT -> "tip_post_workout_recovery_plate"
    }

internal fun buildFoodSwaps(profile: NutritionProfile): List<FoodSwap> {
    val allSwaps =
        buildList {
            add(FoodSwap("swap_sugary_drink"))
            add(FoodSwap("swap_refined_carb"))
            add(FoodSwap("swap_fried_side"))
            add(FoodSwap("swap_sauce_control"))
            if (DietTag.VEGETARIAN in profile.dietTags) {
                add(FoodSwap("swap_plant_protein_upgrade"))
            } else {
                add(FoodSwap("swap_lean_protein"))
            }
            if (!containsAvoidanceKeyword(profile.avoidanceNotes, "lactose", "milk", "dairy")) {
                add(FoodSwap("swap_dessert_protein"))
            }
            if (DietTag.HIGH_PROTEIN in profile.dietTags) {
                add(FoodSwap("swap_breakfast_protein"))
            }
        }

    val prioritized =
        allSwaps.distinctBy(FoodSwap::id).sortedByDescending { swap ->
            scoreFoodSwap(swap.id, profile)
        }
    return prioritized.take(6)
}

internal fun scoreFoodSwap(
    swapId: String,
    profile: NutritionProfile,
): Int {
    var score = 0
    if (
        profile.diningMode == DiningMode.EAT_OUT &&
        swapId in setOf("swap_sugary_drink", "swap_fried_side", "swap_sauce_control")
    ) {
        score += 3
    }
    if (
        DietTag.LOW_CARB in profile.dietTags &&
        swapId in setOf("swap_refined_carb", "swap_sugary_drink")
    ) {
        score += 3
    }
    if (
        DietTag.HIGH_PROTEIN in profile.dietTags &&
        swapId in
        setOf("swap_lean_protein", "swap_breakfast_protein", "swap_plant_protein_upgrade")
    ) {
        score += 3
    }
    if (
        containsAvoidanceKeyword(profile.avoidanceNotes, "fried", "oil") &&
        swapId == "swap_fried_side"
    ) {
        score += 2
    }
    if (profile.cookingEffort == CookingEffort.LOW && swapId == "swap_sauce_control") {
        score += 1
    }
    return score
}

internal fun buildWorkoutNutritionTips(
    userProfile: UserProfile,
    nutritionProfile: NutritionProfile,
): List<WorkoutNutritionTip> =
    listOf(
        WorkoutNutritionTip(
            id =
                if (nutritionProfile.mealsPerDay <= 3) {
                    "tip_pre_workout_regular_meal"
                } else {
                    "tip_pre_workout_light_carbs"
                },
            slot = MealSlot.PRE_WORKOUT,
        ),
        WorkoutNutritionTip(
            id =
                if (userProfile.goalProfile.trainingGoal == TrainingGoal.LOSE_FAT) {
                    "tip_post_workout_lean_recovery"
                } else {
                    "tip_post_workout_recovery_plate"
                },
            slot = MealSlot.POST_WORKOUT,
        ),
    )

internal fun containsAvoidanceKeyword(
    source: String,
    vararg keywords: String,
): Boolean {
    val normalized = source.lowercase()
    return keywords.any { keyword -> keyword in normalized }
}
