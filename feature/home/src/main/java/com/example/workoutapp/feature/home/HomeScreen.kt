package com.example.workoutapp.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.common.error.AppError
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.common.text.resolve
import com.example.workoutapp.core.designsystem.component.AppContentState
import com.example.workoutapp.core.designsystem.component.AppEmptyState
import com.example.workoutapp.core.designsystem.component.AppErrorState
import com.example.workoutapp.core.designsystem.component.AppLoadingState
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.CalorieTarget
import com.example.workoutapp.core.model.MacroTarget
import com.example.workoutapp.core.model.NutritionOverview
import com.example.workoutapp.core.model.NutritionProfile
import com.example.workoutapp.core.model.NutritionRepository
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.TodayWorkoutEntry
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.UserProfileRepository
import com.example.workoutapp.core.model.WorkoutSessionRepository
import com.example.workoutapp.core.model.labelRes
import com.example.workoutapp.core.model.toInitialRecommendationSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data object Empty : HomeUiState

    data class Error(val error: AppError) : HomeUiState

    data class Content(
        val summary: com.example.workoutapp.core.model.InitialRecommendationSummary,
        val primaryActionLabel: UiText,
        val todayWorkoutEntry: TodayWorkoutEntry,
        val workoutActionLabel: UiText,
        val plannerActionLabel: UiText,
        val nutritionOverview: NutritionOverview,
    ) : HomeUiState
}

@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        userProfileRepository: UserProfileRepository,
        workoutSessionRepository: WorkoutSessionRepository,
        nutritionRepository: NutritionRepository,
    ) : ViewModel() {
        val uiState: StateFlow<HomeUiState> =
            combine(
                userProfileRepository.userProfile,
                workoutSessionRepository.observeTodayWorkoutEntry(),
                nutritionRepository.observeNutritionOverview(),
            ) { profile, todayWorkoutEntry, nutritionOverview ->
                when {
                    profile == null -> HomeUiState.Empty
                    nutritionOverview == null -> HomeUiState.Empty
                    else -> {
                        val summary = profile.toInitialRecommendationSummary()
                        HomeUiState.Content(
                            summary = summary,
                            primaryActionLabel = UiText.StringResource(R.string.home_open_library),
                            todayWorkoutEntry = todayWorkoutEntry,
                            workoutActionLabel =
                                if (todayWorkoutEntry.hasActiveSession) {
                                    UiText.StringResource(R.string.home_resume_workout)
                                } else {
                                    UiText.StringResource(R.string.home_start_workout)
                                },
                            plannerActionLabel = UiText.StringResource(R.string.home_open_planner),
                            nutritionOverview = nutritionOverview,
                        )
                    }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = HomeUiState.Loading,
            )
    }

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onOpenExerciseLibrary: () -> Unit,
    onOpenWorkoutSession: (PlanDayOfWeek?) -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenNutrition: () -> Unit,
    onOpenFoodLibrary: () -> Unit,
    onOpenMealEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        uiState = uiState,
        onOpenExerciseLibrary = onOpenExerciseLibrary,
        onOpenWorkoutSession = onOpenWorkoutSession,
        onOpenPlanner = onOpenPlanner,
        onOpenNutrition = onOpenNutrition,
        onOpenFoodLibrary = onOpenFoodLibrary,
        onOpenMealEditor = onOpenMealEditor,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenExerciseLibrary: () -> Unit,
    onOpenWorkoutSession: (PlanDayOfWeek?) -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenNutrition: () -> Unit,
    onOpenFoodLibrary: () -> Unit,
    onOpenMealEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        HomeUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = androidx.compose.ui.res.stringResource(R.string.home_loading),
            )
        HomeUiState.Empty ->
            AppEmptyState(
                title = UiText.StringResource(R.string.home_empty_title),
                message = UiText.StringResource(R.string.home_empty_message),
                modifier = modifier,
            )

        is HomeUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is HomeUiState.Content ->
            HomeContent(
                uiState = uiState,
                onOpenExerciseLibrary = onOpenExerciseLibrary,
                onOpenWorkoutSession = onOpenWorkoutSession,
                onOpenPlanner = onOpenPlanner,
                onOpenNutrition = onOpenNutrition,
                onOpenFoodLibrary = onOpenFoodLibrary,
                onOpenMealEditor = onOpenMealEditor,
                modifier = modifier,
            )
    }
}

@Composable
private fun HomeContent(
    uiState: HomeUiState.Content,
    onOpenExerciseLibrary: () -> Unit,
    onOpenWorkoutSession: (PlanDayOfWeek?) -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenNutrition: () -> Unit,
    onOpenFoodLibrary: () -> Unit,
    onOpenMealEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    AppContentState(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(WorkoutTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            ) {
                Text(
                    text = uiState.summary.greetingText(),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = uiState.summary.profileLineText(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                    ) {
                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.home_highlights_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        uiState.summary.highlightTexts().forEach { item ->
                            Text("- $item", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                    ) {
                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.home_today_plan_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = uiState.todayWorkoutEntry.titleText(),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = uiState.todayWorkoutEntry.bodyText(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                onOpenWorkoutSession(
                                    if (uiState.todayWorkoutEntry.hasActiveSession) {
                                        null
                                    } else {
                                        uiState.todayWorkoutEntry.dayOfWeek.takeIf { uiState.todayWorkoutEntry.hasPlan }
                                    },
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = uiState.todayWorkoutEntry.hasPlan || uiState.todayWorkoutEntry.hasActiveSession,
                        ) {
                            Text(uiState.workoutActionLabel.resolve(context))
                        }
                        OutlinedActionButton(
                            label = uiState.plannerActionLabel.resolve(context),
                            onClick = onOpenPlanner,
                        )
                    }
                }
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                    ) {
                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.home_nutrition_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text =
                                androidx.compose.ui.res.stringResource(
                                    R.string.home_nutrition_summary,
                                    uiState.nutritionOverview.calorieTarget.recommendedCalories,
                                    uiState.nutritionOverview.macroTarget.proteinGrams,
                                    uiState.nutritionOverview.macroTarget.carbohydrateGrams,
                                    uiState.nutritionOverview.macroTarget.fatGrams,
                                ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.home_nutrition_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedActionButton(
                            label = androidx.compose.ui.res.stringResource(R.string.home_open_nutrition),
                            onClick = onOpenNutrition,
                        )
                    }
                }
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                    ) {
                        Text(
                            text = "\u8d44\u6e90\u5e93\u5feb\u6377\u5165\u53e3",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text =
                                "\u5728\u9996\u9875\u76f4\u63a5\u6253\u5f00\u52a8\u4f5c\u5e93\u3001" +
                                    "\u996e\u98df\u5e93\uff0c\u6216\u8005\u7acb\u5373\u65b0\u5efa\u9910\u5355\u3002",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onOpenFoodLibrary,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("\u6253\u5f00\u996e\u98df\u5e93")
                        }
                        OutlinedActionButton(
                            label = "\u65b0\u5efa\u9910\u5355",
                            onClick = onOpenMealEditor,
                        )
                        OutlinedActionButton(
                            label = uiState.primaryActionLabel.resolve(context),
                            onClick = onOpenExerciseLibrary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OutlinedActionButton(
    label: String,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick = onClick) {
        Text(label)
    }
}

@Composable
private fun TodayWorkoutEntry.titleText(): String =
    if (hasActiveSession) {
        androidx.compose.ui.res.stringResource(
            R.string.home_today_workout_resume,
            activeExerciseName.orEmpty(),
        )
    } else if (!hasPlan) {
        androidx.compose.ui.res.stringResource(R.string.home_today_plan_rest)
    } else {
        androidx.compose.ui.res.stringResource(
            R.string.home_today_plan_training,
            dayOfWeek.label(),
            exerciseCount,
        )
    }

@Composable
private fun TodayWorkoutEntry.bodyText(): String =
    if (hasActiveSession) {
        androidx.compose.ui.res.stringResource(
            R.string.home_today_workout_resume_body,
            dayOfWeek.label(),
        )
    } else if (!hasPlan) {
        androidx.compose.ui.res.stringResource(R.string.home_today_plan_empty_body)
    } else {
        androidx.compose.ui.res.stringResource(
            R.string.home_today_plan_body,
            firstExerciseName.orEmpty(),
        )
    }

@Composable
private fun PlanDayOfWeek.label(): String =
    when (this) {
        PlanDayOfWeek.MONDAY -> androidx.compose.ui.res.stringResource(R.string.home_day_monday)
        PlanDayOfWeek.TUESDAY -> androidx.compose.ui.res.stringResource(R.string.home_day_tuesday)
        PlanDayOfWeek.WEDNESDAY -> androidx.compose.ui.res.stringResource(R.string.home_day_wednesday)
        PlanDayOfWeek.THURSDAY -> androidx.compose.ui.res.stringResource(R.string.home_day_thursday)
        PlanDayOfWeek.FRIDAY -> androidx.compose.ui.res.stringResource(R.string.home_day_friday)
        PlanDayOfWeek.SATURDAY -> androidx.compose.ui.res.stringResource(R.string.home_day_saturday)
        PlanDayOfWeek.SUNDAY -> androidx.compose.ui.res.stringResource(R.string.home_day_sunday)
    }

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    WorkoutThemeHost.AppTheme {
        HomeScreen(
            uiState =
                HomeUiState.Content(
                    summary =
                        com.example.workoutapp.core.model.InitialRecommendationSummary(
                            displayName = "Alex",
                            goal = TrainingGoal.LOSE_FAT,
                            level = TrainingLevel.INTERMEDIATE,
                            scene = TrainingScene.HOME,
                            trainingDaysPerWeek = 4,
                            sessionDurationMinutes = 50,
                            hasEquipment = false,
                        ),
                    primaryActionLabel = UiText.StringResource(R.string.home_open_library),
                    todayWorkoutEntry =
                        TodayWorkoutEntry(
                            dayOfWeek = PlanDayOfWeek.MONDAY,
                            exerciseCount = 3,
                            firstExerciseName = "Push-Up",
                        ),
                    workoutActionLabel = UiText.StringResource(R.string.home_start_workout),
                    plannerActionLabel = UiText.StringResource(R.string.home_open_planner),
                    nutritionOverview =
                        NutritionOverview(
                            profile = NutritionProfile(),
                            calorieTarget =
                                CalorieTarget(
                                    recommendedCalories = 2100,
                                    maintenanceCalories = 1850,
                                    activityFactor = 1.5,
                                    goalAdjustmentCalories = 250,
                                    floorCalories = 1600,
                                ),
                            macroTarget =
                                MacroTarget(
                                    proteinGrams = 135,
                                    carbohydrateGrams = 220,
                                    fatGrams = 55,
                                    proteinGramsPerKg = 2.0,
                                    fatGramsPerKg = 0.8,
                                ),
                            mealSuggestions = emptyList(),
                            foodSwaps = emptyList(),
                            workoutNutritionTips = emptyList(),
                        ),
                ),
            onOpenExerciseLibrary = {},
            onOpenWorkoutSession = {},
            onOpenPlanner = {},
            onOpenNutrition = {},
            onOpenFoodLibrary = {},
            onOpenMealEditor = {},
        )
    }
}

@Composable
private fun com.example.workoutapp.core.model.InitialRecommendationSummary.greetingText(): String =
    androidx.compose.ui.res.stringResource(
        R.string.home_greeting,
        displayName.ifBlank { androidx.compose.ui.res.stringResource(R.string.home_default_name) },
    )

@Composable
private fun com.example.workoutapp.core.model.InitialRecommendationSummary.profileLineText(): String =
    androidx.compose.ui.res.stringResource(
        R.string.home_profile_line,
        androidx.compose.ui.res.stringResource(goal.labelRes),
        androidx.compose.ui.res.stringResource(level.labelRes),
    )

@Composable
private fun com.example.workoutapp.core.model.InitialRecommendationSummary.highlightTexts(): List<String> =
    buildList {
        add(
            if (trainingDaysPerWeek <= 2) {
                androidx.compose.ui.res.stringResource(R.string.home_highlight_days_low, trainingDaysPerWeek)
            } else {
                androidx.compose.ui.res.stringResource(R.string.home_highlight_days_high, trainingDaysPerWeek)
            },
        )
        add(
            if (sessionDurationMinutes < 45) {
                androidx.compose.ui.res.stringResource(R.string.home_highlight_duration_short)
            } else {
                androidx.compose.ui.res.stringResource(R.string.home_highlight_duration_long)
            },
        )
        add(
            if (hasEquipment) {
                androidx.compose.ui.res.stringResource(R.string.home_highlight_equipment_ready)
            } else {
                androidx.compose.ui.res.stringResource(
                    R.string.home_highlight_equipment_open,
                    androidx.compose.ui.res.stringResource(scene.labelRes),
                )
            },
        )
    }
