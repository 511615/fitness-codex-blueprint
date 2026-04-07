package com.example.workoutapp

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.model.AppLanguage
import com.example.workoutapp.core.model.CalorieTarget
import com.example.workoutapp.core.model.CookingEffort
import com.example.workoutapp.core.model.DataAndDeviceSnapshot
import com.example.workoutapp.core.model.DiningMode
import com.example.workoutapp.core.model.ExportJob
import com.example.workoutapp.core.model.ExportJobStatus
import com.example.workoutapp.core.model.HealthConnectionStatus
import com.example.workoutapp.core.model.HealthDataPreview
import com.example.workoutapp.core.model.InitialRecommendationSummary
import com.example.workoutapp.core.model.MacroTarget
import com.example.workoutapp.core.model.NutritionOverview
import com.example.workoutapp.core.model.NutritionProfile
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.ReleaseChecklistItem
import com.example.workoutapp.core.model.ReleaseChecklistStatus
import com.example.workoutapp.core.model.SyncEntityType
import com.example.workoutapp.core.model.SyncQueueItem
import com.example.workoutapp.core.model.SyncState
import com.example.workoutapp.core.model.TodayWorkoutEntry
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.feature.home.HomeScreen
import com.example.workoutapp.feature.home.HomeUiState
import com.example.workoutapp.feature.onboarding.SplashScreen
import com.example.workoutapp.feature.profile.DataAndDeviceScreen
import com.example.workoutapp.feature.profile.DataAndDeviceUiState
import com.example.workoutapp.feature.profile.HealthPermissionScreen
import com.example.workoutapp.feature.profile.HealthPermissionUiState
import com.example.workoutapp.feature.profile.ProfileScreen
import com.example.workoutapp.feature.profile.ProfileUiState
import org.junit.Rule
import org.junit.Test

class BetaSmokeNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun splashFlow_reachesWelcomeDestination() {
        composeRule.setContent {
            SplashFlowTestHost(launchState = AppLaunchState.Welcome)
        }

        composeRule.onNodeWithText("Welcome destination").assertIsDisplayed()
    }

    @Test
    fun splashFlow_reachesHomeDestination() {
        composeRule.setContent {
            SplashFlowTestHost(launchState = AppLaunchState.Home)
        }

        composeRule.onNodeWithText("Home destination").assertIsDisplayed()
    }

    @Test
    fun profileFlow_opensDataAndDeviceThenHealthPermission() {
        val openDataAndDevice = composeRule.activity.getString(com.example.workoutapp.feature.profile.R.string.profile_data_device_action)
        val openHealthPermission =
            composeRule.activity.getString(com.example.workoutapp.feature.profile.R.string.data_device_health_permission_action)

        composeRule.setContent {
            val navController = rememberNavController()
            NavHost(navController = navController, startDestination = "profile") {
                composable("profile") {
                    ProfileScreen(
                        uiState = sampleProfileUiState(),
                        onLanguageSelected = {},
                        onOpenNutrition = {},
                        onOpenDataAndDevice = { navController.navigate("data_device") },
                    )
                }
                composable("data_device") {
                    DataAndDeviceScreen(
                        uiState = sampleDataAndDeviceUiState(),
                        onBack = { navController.popBackStack() },
                        onSyncNow = {},
                        onRetryFailed = {},
                        onRefreshHealth = {},
                        onOpenHealthPermission = { navController.navigate("health_permission") },
                        onExport = {},
                        onRequestNotificationPermission = {},
                    )
                }
                composable("health_permission") {
                    HealthPermissionScreen(
                        uiState =
                            HealthPermissionUiState(
                                status = HealthConnectionStatus.NEEDS_PERMISSION,
                                requiredPermissions = setOf("read_weight"),
                            ),
                        onBack = { navController.popBackStack() },
                        onRequestPermission = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText(openDataAndDevice).performClick()
        composeRule.onNodeWithText(openHealthPermission).performClick()
        composeRule.onNodeWithText(
            composeRule.activity.getString(com.example.workoutapp.feature.profile.R.string.health_permission_title),
        ).assertIsDisplayed()
    }

    @Test
    fun homePrimaryWorkoutAction_opensWorkoutDestination() {
        composeRule.setContent {
            val navController = rememberNavController()
            NavHost(navController = navController, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        uiState = sampleHomeUiState(),
                        onOpenExerciseLibrary = {},
                        onOpenWorkoutSession = { navController.navigate("workout") },
                        onOpenPlanner = {},
                        onOpenNutrition = {},
                    )
                }
                composable("workout") {
                    Text("Workout destination")
                }
            }
        }

        composeRule.onNodeWithText("Start workout").performClick()
        composeRule.onNodeWithText("Workout destination").assertIsDisplayed()
    }
}

@Composable
private fun SplashFlowTestHost(launchState: AppLaunchState) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = "splash",
        modifier = Modifier.fillMaxSize(),
    ) {
        composable("splash") {
            SplashScreen(modifier = Modifier.fillMaxSize())
            LaunchedEffect(launchState) {
                when (launchState) {
                    AppLaunchState.Loading -> Unit
                    AppLaunchState.Welcome ->
                        navController.navigate("welcome") {
                            popUpTo("splash") { inclusive = true }
                        }
                    AppLaunchState.Home ->
                        navController.navigate("home") {
                            popUpTo("splash") { inclusive = true }
                        }
                }
            }
        }
        composable("welcome") { Text("Welcome destination") }
        composable("home") { Text("Home destination") }
    }
}

private fun sampleProfileUiState(): ProfileUiState.Content =
    ProfileUiState.Content(
        displayName = "Alex",
        trainingGoal = TrainingGoal.BUILD_MUSCLE,
        trainingScene = TrainingScene.HYBRID,
        appLanguage = AppLanguage.ZH_CN,
        nutritionProfile = NutritionProfile(mealsPerDay = 4, diningMode = DiningMode.MIXED, cookingEffort = CookingEffort.MEDIUM),
    )

private fun sampleDataAndDeviceUiState(): DataAndDeviceUiState.Content =
    DataAndDeviceUiState.Content(
        snapshot =
            DataAndDeviceSnapshot(
                syncState = SyncState.SUCCESS,
                queueItems =
                    listOf(
                        SyncQueueItem(
                            id = 1L,
                            entityType = SyncEntityType.PROFILE,
                            entityId = "profile",
                            syncState = SyncState.SUCCESS,
                            attemptCount = 1,
                            updatedAtEpochMillis = 1L,
                            queuedAtEpochMillis = 1L,
                        ),
                    ),
                lastSuccessfulSyncAtEpochMillis = 1L,
                isNotificationPermissionRequired = true,
                isNotificationPermissionGranted = false,
                healthConnectionStatus = HealthConnectionStatus.NEEDS_PERMISSION,
                healthDataPreview = HealthDataPreview(status = HealthConnectionStatus.NEEDS_PERMISSION),
                exportJobs =
                    listOf(
                        ExportJob(
                            id = 1L,
                            fileName = "fitness-codex-beta-export.json",
                            destinationUri = "content://exports/beta.json",
                            requestedAtEpochMillis = 1L,
                            status = ExportJobStatus.SUCCEEDED,
                        ),
                    ),
                releaseChecklist =
                    listOf(
                        ReleaseChecklistItem(
                            id = "notification_permission",
                            title = "Notifications",
                            detail = "Action needed",
                            status = ReleaseChecklistStatus.ACTION_NEEDED,
                        ),
                    ),
            ),
    )

private fun sampleHomeUiState(): HomeUiState.Content =
    HomeUiState.Content(
        summary =
            InitialRecommendationSummary(
                displayName = "Alex",
                goal = TrainingGoal.BUILD_MUSCLE,
                level = TrainingLevel.INTERMEDIATE,
                scene = TrainingScene.HYBRID,
                trainingDaysPerWeek = 4,
                sessionDurationMinutes = 60,
                hasEquipment = true,
            ),
        primaryActionLabel = UiText.DynamicString("Open library"),
        todayWorkoutEntry =
            TodayWorkoutEntry(
                dayOfWeek = PlanDayOfWeek.MONDAY,
                exerciseCount = 4,
                firstExerciseName = "Push-Up",
            ),
        workoutActionLabel = UiText.DynamicString("Start workout"),
        plannerActionLabel = UiText.DynamicString("Open planner"),
        nutritionOverview =
            NutritionOverview(
                profile =
                    NutritionProfile(
                        mealsPerDay = 4,
                        diningMode = DiningMode.MIXED,
                        cookingEffort = CookingEffort.MEDIUM,
                    ),
                calorieTarget =
                    CalorieTarget(
                        recommendedCalories = 2300,
                        maintenanceCalories = 2100,
                        activityFactor = 1.45,
                        goalAdjustmentCalories = 200,
                        floorCalories = 1700,
                    ),
                macroTarget =
                    MacroTarget(
                        proteinGrams = 150,
                        carbohydrateGrams = 250,
                        fatGrams = 70,
                        proteinGramsPerKg = 2.0,
                        fatGramsPerKg = 0.9,
                    ),
                mealSuggestions = emptyList(),
                foodSwaps = emptyList(),
                workoutNutritionTips = emptyList(),
            ),
    )
