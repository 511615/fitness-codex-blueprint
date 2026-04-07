package com.example.workoutapp.feature.nutrition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.designsystem.component.AppContentState
import com.example.workoutapp.core.designsystem.component.AppEmptyState
import com.example.workoutapp.core.designsystem.component.AppErrorState
import com.example.workoutapp.core.designsystem.component.AppLoadingState
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.CalorieTarget
import com.example.workoutapp.core.model.CookingEffort
import com.example.workoutapp.core.model.DietTag
import com.example.workoutapp.core.model.DiningMode
import com.example.workoutapp.core.model.FoodSwap
import com.example.workoutapp.core.model.MacroTarget
import com.example.workoutapp.core.model.MealSlot
import com.example.workoutapp.core.model.MealSuggestion
import com.example.workoutapp.core.model.NutritionOverview
import com.example.workoutapp.core.model.NutritionProfile
import com.example.workoutapp.core.model.WorkoutNutritionTip
import com.example.workoutapp.core.model.labelRes

@Composable
fun NutritionRoute(
    viewModel: NutritionViewModel,
    onBack: () -> Unit,
    onOpenFoodLibrary: () -> Unit,
    onOpenMealEditor: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    NutritionScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenFoodLibrary = onOpenFoodLibrary,
        onOpenMealEditor = onOpenMealEditor,
        onSaveProfile = viewModel::saveProfile,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionScreen(
    uiState: NutritionUiState,
    onBack: () -> Unit,
    onOpenFoodLibrary: () -> Unit,
    onOpenMealEditor: (Long?) -> Unit,
    onSaveProfile: (NutritionProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nutrition_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                        Text(stringResource(R.string.nutrition_action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        when (uiState) {
            NutritionUiState.Loading ->
                AppLoadingState(
                    modifier = Modifier.padding(innerPadding),
                    label = stringResource(R.string.nutrition_loading),
                )
            NutritionUiState.Empty ->
                AppEmptyState(
                    title = UiText.StringResource(R.string.nutrition_empty_title),
                    message = UiText.StringResource(R.string.nutrition_empty_message),
                    modifier = Modifier.padding(innerPadding),
                )
            is NutritionUiState.Error ->
                AppErrorState(
                    error = uiState.error,
                    modifier = Modifier.padding(innerPadding),
                )
            is NutritionUiState.Content ->
                NutritionContent(
                    overview = uiState.overview,
                    isSaving = uiState.isSaving,
                    onOpenFoodLibrary = onOpenFoodLibrary,
                    onOpenMealEditor = onOpenMealEditor,
                    onSaveProfile = onSaveProfile,
                    modifier = Modifier.padding(innerPadding),
                )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NutritionContent(
    overview: NutritionOverview,
    isSaving: Boolean,
    onOpenFoodLibrary: () -> Unit,
    onOpenMealEditor: (Long?) -> Unit,
    onSaveProfile: (NutritionProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editorVisible by rememberSaveable { mutableStateOf(false) }
    var draftProfile by remember(overview.profile) { mutableStateOf(overview.profile) }

    LaunchedEffect(overview.profile) {
        draftProfile = overview.profile
    }

    AppContentState(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(WorkoutTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            ) {
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.nutrition_notice_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.nutrition_notice_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                    ) {
                        Text(
                            text = "饮食库与餐单",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "进入结构化饮食库挑选食物，或把常吃组合保存成自己的餐单。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                        ) {
                            OutlinedButton(
                                onClick = onOpenFoodLibrary,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("打开饮食库")
                            }
                            Button(
                                onClick = { onOpenMealEditor(null) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("新建餐单")
                            }
                        }
                    }
                }
                if (overview.savedMeals.isNotEmpty()) {
                    ElevatedCard {
                        Column(
                            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                        ) {
                            Text(
                                text = "我的餐单",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            overview.savedMeals.take(3).forEach { meal ->
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = WorkoutTheme.spacing.xs),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
                                        ) {
                                            Text(
                                                text = meal.name,
                                                style = MaterialTheme.typography.bodyLarge,
                                            )
                                            Text(
                                                text =
                                                    "${meal.summary.totalCalories.toInt()} kcal · " +
                                                        "蛋白 ${"%.1f".format(meal.summary.totalProteinGrams)} g",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        TextButton(onClick = { onOpenMealEditor(meal.id) }) {
                                            Text("编辑")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                CalorieTargetCard(target = overview.calorieTarget)
                MacroTargetCard(target = overview.macroTarget)
                MealSuggestionSection(meals = overview.mealSuggestions)
                FoodSwapSection(swaps = overview.foodSwaps)
                WorkoutNutritionTipSection(tips = overview.workoutNutritionTips)
                Button(
                    onClick = { editorVisible = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSaving,
                ) {
                    Text(stringResource(R.string.nutrition_edit_preferences))
                }
            }
        }
    }

    if (editorVisible) {
        NutritionPreferenceEditor(
            initialProfile = draftProfile,
            isSaving = isSaving,
            onDismiss = { editorVisible = false },
            onSave = { updatedProfile ->
                draftProfile = updatedProfile
                editorVisible = false
                onSaveProfile(updatedProfile)
            },
        )
    }
}

@Composable
private fun CalorieTargetCard(target: CalorieTarget) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.nutrition_calorie_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.nutrition_calorie_value, target.recommendedCalories),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text =
                    stringResource(
                        R.string.nutrition_calorie_subtitle,
                        target.maintenanceCalories,
                        formatOneDecimal(target.activityFactor),
                        target.goalAdjustmentCalories,
                        target.floorCalories,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MacroTargetCard(target: MacroTarget) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.nutrition_macro_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text =
                    stringResource(
                        R.string.nutrition_macro_summary,
                        target.proteinGrams,
                        target.carbohydrateGrams,
                        target.fatGrams,
                    ),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text =
                    stringResource(
                        R.string.nutrition_macro_detail,
                        formatOneDecimal(target.proteinGramsPerKg),
                        formatOneDecimal(target.fatGramsPerKg),
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MealSuggestionSection(meals: List<MealSuggestion>) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            Text(
                text = stringResource(R.string.nutrition_meal_title),
                style = MaterialTheme.typography.titleMedium,
            )
            meals.forEach { meal ->
                Column(verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs)) {
                    Text(
                        text =
                            stringResource(
                                R.string.nutrition_meal_item_title,
                                stringResource(meal.slot.labelRes()),
                                stringResource(meal.titleRes()),
                            ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(meal.bodyRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun FoodSwapSection(swaps: List<FoodSwap>) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            Text(
                text = stringResource(R.string.nutrition_swap_title),
                style = MaterialTheme.typography.titleMedium,
            )
            swaps.forEach { swap ->
                Column(verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs)) {
                    Text(
                        text = stringResource(swap.titleRes()),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(swap.bodyRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkoutNutritionTipSection(tips: List<WorkoutNutritionTip>) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            Text(
                text = stringResource(R.string.nutrition_tip_title),
                style = MaterialTheme.typography.titleMedium,
            )
            tips.forEach { tip ->
                Column(verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs)) {
                    Text(
                        text =
                            stringResource(
                                R.string.nutrition_tip_item_title,
                                stringResource(tip.slot.labelRes()),
                                stringResource(tip.titleRes()),
                            ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(tip.bodyRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionPreferenceEditor(
    initialProfile: NutritionProfile,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (NutritionProfile) -> Unit,
) {
    var dietTags by remember(initialProfile) { mutableStateOf(initialProfile.dietTags) }
    var dietNotes by remember(initialProfile) { mutableStateOf(initialProfile.dietNotes) }
    var mealsPerDay by remember(initialProfile) { mutableStateOf(initialProfile.mealsPerDay) }
    var diningMode by remember(initialProfile) { mutableStateOf(initialProfile.diningMode) }
    var cookingEffort by remember(initialProfile) { mutableStateOf(initialProfile.cookingEffort) }
    var avoidanceNotes by remember(initialProfile) { mutableStateOf(initialProfile.avoidanceNotes) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = WorkoutTheme.spacing.lg)
                    .padding(bottom = WorkoutTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            Text(
                text = stringResource(R.string.nutrition_editor_title),
                style = MaterialTheme.typography.titleLarge,
            )
            PreferenceChipGroup(
                title = stringResource(R.string.nutrition_editor_diet_tags),
                options = DietTag.entries,
                selected = dietTags,
                label = { tag -> stringResource(tag.labelRes) },
                onToggle = { tag ->
                    dietTags =
                        if (tag in dietTags) {
                            dietTags - tag
                        } else {
                            dietTags + tag
                        }
                },
            )
            OutlinedTextField(
                value = dietNotes,
                onValueChange = { dietNotes = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.nutrition_editor_diet_notes)) },
                minLines = 2,
            )
            PreferenceChipGroup(
                title = stringResource(R.string.nutrition_editor_meals_per_day),
                options = listOf(2, 3, 4, 5),
                selected = setOf(mealsPerDay),
                label = { count -> stringResource(R.string.nutrition_meals_per_day_value, count) },
                onToggle = { mealsPerDay = it },
            )
            PreferenceChipGroup(
                title = stringResource(R.string.nutrition_editor_dining_mode),
                options = DiningMode.entries,
                selected = setOf(diningMode),
                label = { mode -> stringResource(mode.labelRes) },
                onToggle = { diningMode = it },
            )
            PreferenceChipGroup(
                title = stringResource(R.string.nutrition_editor_cooking_effort),
                options = CookingEffort.entries,
                selected = setOf(cookingEffort),
                label = { effort -> stringResource(effort.labelRes) },
                onToggle = { cookingEffort = it },
            )
            OutlinedTextField(
                value = avoidanceNotes,
                onValueChange = { avoidanceNotes = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.nutrition_editor_avoidance_notes)) },
                minLines = 2,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    enabled = !isSaving,
                ) {
                    Text(stringResource(R.string.nutrition_action_cancel))
                }
                Button(
                    onClick = {
                        onSave(
                            NutritionProfile(
                                dietTags = dietTags,
                                dietNotes = dietNotes.trim(),
                                mealsPerDay = mealsPerDay,
                                diningMode = diningMode,
                                cookingEffort = cookingEffort,
                                avoidanceNotes = avoidanceNotes.trim(),
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !isSaving,
                ) {
                    Text(stringResource(R.string.nutrition_action_save))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> PreferenceChipGroup(
    title: String,
    options: List<T>,
    selected: Set<T>,
    label: @Composable (T) -> String,
    onToggle: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm)) {
            options.forEach { option ->
                FilterChip(
                    selected = option in selected,
                    onClick = { onToggle(option) },
                    label = { Text(label(option)) },
                )
            }
        }
    }
}

private fun MealSlot.labelRes(): Int =
    when (this) {
        MealSlot.BREAKFAST -> R.string.nutrition_slot_breakfast
        MealSlot.MORNING_SNACK -> R.string.nutrition_slot_morning_snack
        MealSlot.LUNCH -> R.string.nutrition_slot_lunch
        MealSlot.AFTERNOON_SNACK -> R.string.nutrition_slot_afternoon_snack
        MealSlot.DINNER -> R.string.nutrition_slot_dinner
        MealSlot.PRE_WORKOUT -> R.string.nutrition_slot_pre_workout
        MealSlot.POST_WORKOUT -> R.string.nutrition_slot_post_workout
    }

private fun MealSuggestion.titleRes(): Int =
    when (id) {
        "meal_breakfast_tofu_wrap" -> R.string.nutrition_meal_breakfast_tofu_wrap_title
        "meal_breakfast_yogurt_cup" -> R.string.nutrition_meal_breakfast_yogurt_cup_title
        "meal_breakfast_protein_oats" -> R.string.nutrition_meal_breakfast_protein_oats_title
        "meal_snack_nuts_fruit" -> R.string.nutrition_meal_snack_nuts_fruit_title
        "meal_snack_yogurt_fruit" -> R.string.nutrition_meal_snack_yogurt_fruit_title
        "meal_lunch_takeout_combo" -> R.string.nutrition_meal_lunch_takeout_combo_title
        "meal_lunch_vegetarian_bowl" -> R.string.nutrition_meal_lunch_vegetarian_bowl_title
        "meal_lunch_balanced_bowl" -> R.string.nutrition_meal_lunch_balanced_bowl_title
        "meal_snack_egg_sandwich" -> R.string.nutrition_meal_snack_egg_sandwich_title
        "meal_snack_protein_shake" -> R.string.nutrition_meal_snack_protein_shake_title
        "meal_dinner_home_stir_fry" -> R.string.nutrition_meal_dinner_home_stir_fry_title
        "meal_dinner_tofu_plate" -> R.string.nutrition_meal_dinner_tofu_plate_title
        else -> R.string.nutrition_meal_dinner_lean_plate_title
    }

private fun MealSuggestion.bodyRes(): Int =
    when (id) {
        "meal_breakfast_tofu_wrap" -> R.string.nutrition_meal_breakfast_tofu_wrap_body
        "meal_breakfast_yogurt_cup" -> R.string.nutrition_meal_breakfast_yogurt_cup_body
        "meal_breakfast_protein_oats" -> R.string.nutrition_meal_breakfast_protein_oats_body
        "meal_snack_nuts_fruit" -> R.string.nutrition_meal_snack_nuts_fruit_body
        "meal_snack_yogurt_fruit" -> R.string.nutrition_meal_snack_yogurt_fruit_body
        "meal_lunch_takeout_combo" -> R.string.nutrition_meal_lunch_takeout_combo_body
        "meal_lunch_vegetarian_bowl" -> R.string.nutrition_meal_lunch_vegetarian_bowl_body
        "meal_lunch_balanced_bowl" -> R.string.nutrition_meal_lunch_balanced_bowl_body
        "meal_snack_egg_sandwich" -> R.string.nutrition_meal_snack_egg_sandwich_body
        "meal_snack_protein_shake" -> R.string.nutrition_meal_snack_protein_shake_body
        "meal_dinner_home_stir_fry" -> R.string.nutrition_meal_dinner_home_stir_fry_body
        "meal_dinner_tofu_plate" -> R.string.nutrition_meal_dinner_tofu_plate_body
        else -> R.string.nutrition_meal_dinner_lean_plate_body
    }

private fun FoodSwap.titleRes(): Int =
    when (id) {
        "swap_sugary_drink" -> R.string.nutrition_swap_sugary_drink_title
        "swap_refined_carb" -> R.string.nutrition_swap_refined_carb_title
        "swap_fried_side" -> R.string.nutrition_swap_fried_side_title
        "swap_sauce_control" -> R.string.nutrition_swap_sauce_control_title
        "swap_plant_protein_upgrade" -> R.string.nutrition_swap_plant_protein_upgrade_title
        "swap_dessert_protein" -> R.string.nutrition_swap_dessert_protein_title
        "swap_breakfast_protein" -> R.string.nutrition_swap_breakfast_protein_title
        else -> R.string.nutrition_swap_lean_protein_title
    }

private fun FoodSwap.bodyRes(): Int =
    when (id) {
        "swap_sugary_drink" -> R.string.nutrition_swap_sugary_drink_body
        "swap_refined_carb" -> R.string.nutrition_swap_refined_carb_body
        "swap_fried_side" -> R.string.nutrition_swap_fried_side_body
        "swap_sauce_control" -> R.string.nutrition_swap_sauce_control_body
        "swap_plant_protein_upgrade" -> R.string.nutrition_swap_plant_protein_upgrade_body
        "swap_dessert_protein" -> R.string.nutrition_swap_dessert_protein_body
        "swap_breakfast_protein" -> R.string.nutrition_swap_breakfast_protein_body
        else -> R.string.nutrition_swap_lean_protein_body
    }

private fun WorkoutNutritionTip.titleRes(): Int =
    when (id) {
        "tip_pre_workout_regular_meal" -> R.string.nutrition_tip_pre_workout_regular_meal_title
        "tip_post_workout_lean_recovery" -> R.string.nutrition_tip_post_workout_lean_recovery_title
        else ->
            when (slot) {
                MealSlot.PRE_WORKOUT -> R.string.nutrition_tip_pre_workout_light_carbs_title
                else -> R.string.nutrition_tip_post_workout_recovery_plate_title
            }
    }

private fun WorkoutNutritionTip.bodyRes(): Int =
    when (id) {
        "tip_pre_workout_regular_meal" -> R.string.nutrition_tip_pre_workout_regular_meal_body
        "tip_post_workout_lean_recovery" -> R.string.nutrition_tip_post_workout_lean_recovery_body
        else ->
            when (slot) {
                MealSlot.PRE_WORKOUT -> R.string.nutrition_tip_pre_workout_light_carbs_body
                else -> R.string.nutrition_tip_post_workout_recovery_plate_body
            }
    }

private fun formatOneDecimal(value: Double): String = "%.1f".format(value)

@Preview(showBackground = true)
@Composable
private fun NutritionScreenPreview() {
    WorkoutThemeHost.AppTheme {
        NutritionScreen(
            uiState =
                NutritionUiState.Content(
                    overview =
                        NutritionOverview(
                            profile =
                                NutritionProfile(
                                    dietTags = setOf(DietTag.HIGH_PROTEIN),
                                    mealsPerDay = 4,
                                    diningMode = DiningMode.MIXED,
                                    cookingEffort = CookingEffort.MEDIUM,
                                ),
                            calorieTarget =
                                CalorieTarget(
                                    recommendedCalories = 2150,
                                    maintenanceCalories = 1900,
                                    activityFactor = 1.55,
                                    goalAdjustmentCalories = 250,
                                    floorCalories = 1600,
                                ),
                            macroTarget =
                                MacroTarget(
                                    proteinGrams = 138,
                                    carbohydrateGrams = 210,
                                    fatGrams = 56,
                                    proteinGramsPerKg = 2.0,
                                    fatGramsPerKg = 0.8,
                                ),
                            mealSuggestions =
                                listOf(
                                    MealSuggestion(id = "meal_breakfast_protein_oats", slot = MealSlot.BREAKFAST),
                                    MealSuggestion(id = "meal_lunch_balanced_bowl", slot = MealSlot.LUNCH),
                                    MealSuggestion(id = "meal_snack_protein_shake", slot = MealSlot.AFTERNOON_SNACK),
                                    MealSuggestion(id = "meal_dinner_lean_plate", slot = MealSlot.DINNER),
                                ),
                            foodSwaps =
                                listOf(
                                    FoodSwap(id = "swap_lean_protein"),
                                    FoodSwap(id = "swap_sugary_drink"),
                                ),
                            workoutNutritionTips =
                                listOf(
                                    WorkoutNutritionTip(id = "tip_pre_workout_light_carbs", slot = MealSlot.PRE_WORKOUT),
                                    WorkoutNutritionTip(id = "tip_post_workout_recovery_plate", slot = MealSlot.POST_WORKOUT),
                                ),
                            savedMeals = emptyList(),
                        ),
                ),
            onBack = {},
            onOpenFoodLibrary = {},
            onOpenMealEditor = {},
            onSaveProfile = {},
        )
    }
}
