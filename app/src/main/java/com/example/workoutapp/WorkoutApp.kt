package com.example.workoutapp

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.workoutapp.core.common.text.resolve
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.AppRoute
import com.example.workoutapp.core.model.DestinationIcon
import com.example.workoutapp.core.model.ThemePreference
import com.example.workoutapp.core.model.TopLevelDestinations
import com.example.workoutapp.feature.exercise.ExerciseDetailRoute
import com.example.workoutapp.feature.exercise.ExerciseDetailViewModel
import com.example.workoutapp.feature.exercise.ExerciseLibraryRoute
import com.example.workoutapp.feature.exercise.ExerciseLibraryViewModel
import com.example.workoutapp.feature.home.HomeRoute
import com.example.workoutapp.feature.home.HomeViewModel
import com.example.workoutapp.feature.nutrition.FoodDetailRoute
import com.example.workoutapp.feature.nutrition.FoodDetailViewModel
import com.example.workoutapp.feature.nutrition.FoodLibraryRoute
import com.example.workoutapp.feature.nutrition.FoodLibraryViewModel
import com.example.workoutapp.feature.nutrition.MealEditorRoute
import com.example.workoutapp.feature.nutrition.MealEditorViewModel
import com.example.workoutapp.feature.nutrition.NutritionRoute
import com.example.workoutapp.feature.nutrition.NutritionViewModel
import com.example.workoutapp.feature.onboarding.OnboardingRoute
import com.example.workoutapp.feature.onboarding.OnboardingViewModel
import com.example.workoutapp.feature.onboarding.SplashScreen
import com.example.workoutapp.feature.onboarding.WelcomeRoute
import com.example.workoutapp.feature.onboarding.WelcomeViewModel
import com.example.workoutapp.feature.planner.DayPlanDetailRoute
import com.example.workoutapp.feature.planner.DayPlanDetailViewModel
import com.example.workoutapp.feature.planner.PlanExerciseConfigRoute
import com.example.workoutapp.feature.planner.PlanExerciseConfigViewModel
import com.example.workoutapp.feature.planner.PlanTemplatePickerRoute
import com.example.workoutapp.feature.planner.PlanTemplatePickerViewModel
import com.example.workoutapp.feature.planner.PlannerRoute
import com.example.workoutapp.feature.planner.WeeklyPlannerViewModel
import com.example.workoutapp.feature.profile.DataAndDeviceRoute
import com.example.workoutapp.feature.profile.DataAndDeviceViewModel
import com.example.workoutapp.feature.profile.HealthPermissionRoute
import com.example.workoutapp.feature.profile.HealthPermissionViewModel
import com.example.workoutapp.feature.profile.ProfileRoute
import com.example.workoutapp.feature.profile.ProfileViewModel
import com.example.workoutapp.feature.report.ReportDayDetailRoute
import com.example.workoutapp.feature.report.ReportDayDetailViewModel
import com.example.workoutapp.feature.report.ReportRoute
import com.example.workoutapp.feature.report.ReportViewModel
import com.example.workoutapp.feature.workout.TodayWorkoutHubRoute
import com.example.workoutapp.feature.workout.WorkoutCompleteRoute
import com.example.workoutapp.feature.workout.WorkoutCompleteViewModel
import com.example.workoutapp.feature.workout.WorkoutSessionRoute
import com.example.workoutapp.feature.workout.WorkoutSessionViewModel

@Composable
fun WorkoutApp(viewModel: MainActivityViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    WorkoutThemeHost.AppTheme(
        darkTheme =
            when (uiState.themePreference) {
                ThemePreference.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            },
    ) {
        AppShell(launchState = uiState.launchState)
    }
}

@Composable
private fun AppShell(launchState: AppLaunchState) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentDestination = currentEntry?.destination
    val context = LocalContext.current
    val showBottomBar =
        currentDestination
            ?.route
            ?.let { route -> TopLevelDestinations.all.any { it.route.route == route } }
            ?: false

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelDestinations.all.forEach { destination ->
                        val selected =
                            currentDestination?.hierarchy?.any { it.route == destination.route.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navController.navigateToTopLevel(destination.route.route) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon.toImageVector(),
                                    contentDescription = null,
                                )
                            },
                            label = { Text(destination.label.resolve(context)) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            AppNavigation(
                navController = navController,
                launchState = launchState,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
            )
        }
    }
}

@Composable
private fun AppNavigation(
    navController: NavHostController,
    launchState: AppLaunchState,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = AppRoute.Splash.route,
        modifier = modifier,
    ) {
        composable(AppRoute.Splash.route) {
            SplashScreen(modifier = Modifier.fillMaxSize())
            LaunchedEffect(launchState) {
                when (launchState) {
                    AppLaunchState.Loading -> Unit
                    AppLaunchState.Home -> navController.replaceFromSplash(AppRoute.Home.route)
                    AppLaunchState.Welcome -> navController.replaceFromSplash(AppRoute.Welcome.route)
                }
            }
        }
        composable(AppRoute.Welcome.route) {
            val welcomeViewModel: WelcomeViewModel = hiltViewModel()
            WelcomeRoute(
                viewModel = welcomeViewModel,
                modifier = Modifier.fillMaxSize(),
                onNavigateToOnboarding = { navController.navigate(AppRoute.Onboarding.route) },
            )
        }
        composable(AppRoute.Onboarding.route) {
            val onboardingViewModel: OnboardingViewModel = hiltViewModel()
            OnboardingRoute(
                viewModel = onboardingViewModel,
                modifier = Modifier.fillMaxSize(),
                onCompleted = { navController.finishOnboarding() },
                onExitToWelcome = { navController.popBackStack() },
            )
        }
        composable(AppRoute.Home.route) {
            val homeViewModel: HomeViewModel = hiltViewModel()
            HomeRoute(
                viewModel = homeViewModel,
                onOpenExerciseLibrary = { navController.navigate(AppRoute.ExerciseLibrary.createRoute()) },
                onOpenWorkoutSession = { dayOfWeek ->
                    navController.navigate(AppRoute.WorkoutSession.createRoute(dayOfWeek))
                },
                onOpenPlanner = { navController.navigateToTopLevel(AppRoute.Planner.route) },
                onOpenNutrition = { navController.navigate(AppRoute.NutritionFoodLibrary.route) },
                onOpenFoodLibrary = { navController.navigate(AppRoute.NutritionFoodLibrary.route) },
                onOpenMealEditor = { navController.navigate(AppRoute.NutritionMealEditor.createRoute()) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(AppRoute.Planner.route) {
            val plannerViewModel: WeeklyPlannerViewModel = hiltViewModel()
            PlannerRoute(
                viewModel = plannerViewModel,
                onOpenDayDetail = { dayOfWeek ->
                    navController.navigate(AppRoute.DayPlanDetail.createRoute(dayOfWeek))
                },
                onAddExercise = { dayOfWeek ->
                    navController.navigate(AppRoute.ExerciseLibrary.createRoute(dayOfWeek))
                },
                onOpenTemplates = { navController.navigate(AppRoute.PlanTemplatePicker.route) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(AppRoute.PlannerWeek.route) {
            val plannerViewModel: WeeklyPlannerViewModel = hiltViewModel()
            PlannerRoute(
                viewModel = plannerViewModel,
                onOpenDayDetail = { dayOfWeek ->
                    navController.navigate(AppRoute.DayPlanDetail.createRoute(dayOfWeek))
                },
                onAddExercise = { dayOfWeek ->
                    navController.navigate(AppRoute.ExerciseLibrary.createRoute(dayOfWeek))
                },
                onOpenTemplates = { navController.navigate(AppRoute.PlanTemplatePicker.route) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(
            route = AppRoute.DayPlanDetail.route,
            arguments = listOf(navArgument(AppRoute.DayPlanDetail.ARG_DAY_OF_WEEK) { type = NavType.StringType }),
        ) {
            val dayPlanDetailViewModel: DayPlanDetailViewModel = hiltViewModel()
            DayPlanDetailRoute(
                viewModel = dayPlanDetailViewModel,
                onBack = { navController.popBackStack() },
                onAddExercise = { dayOfWeek ->
                    navController.navigate(AppRoute.ExerciseLibrary.createRoute(dayOfWeek))
                },
                onStartWorkout = { dayOfWeek ->
                    navController.navigate(AppRoute.WorkoutSession.createRoute(dayOfWeek))
                },
                onEditExercise = { dayOfWeek, planExerciseId ->
                    navController.navigate(AppRoute.PlanExerciseConfig.createEditRoute(dayOfWeek, planExerciseId))
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(
            route = AppRoute.PlanExerciseConfig.route,
            arguments =
                listOf(
                    navArgument(AppRoute.PlanExerciseConfig.ARG_DAY_OF_WEEK) { type = NavType.StringType },
                    navArgument(AppRoute.PlanExerciseConfig.ARG_EXERCISE_ID) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument(AppRoute.PlanExerciseConfig.ARG_PLAN_EXERCISE_ID) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
        ) {
            val planExerciseConfigViewModel: PlanExerciseConfigViewModel = hiltViewModel()
            PlanExerciseConfigRoute(
                viewModel = planExerciseConfigViewModel,
                onBack = { navController.popBackStack() },
                onSaved = { dayOfWeek, fromEdit ->
                    navController.handlePlanExerciseSaved(dayOfWeek = dayOfWeek, fromEdit = fromEdit)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(AppRoute.PlanTemplatePicker.route) {
            val planTemplatePickerViewModel: PlanTemplatePickerViewModel = hiltViewModel()
            PlanTemplatePickerRoute(
                viewModel = planTemplatePickerViewModel,
                onBack = { navController.popBackStack() },
                onTemplateApplied = { navController.popBackStack() },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(
            route = AppRoute.ExerciseLibrary.route,
            arguments =
                listOf(
                    navArgument(AppRoute.ExerciseLibrary.ARG_TARGET_DAY_OF_WEEK) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
        ) { backStackEntry ->
            val exerciseLibraryViewModel: ExerciseLibraryViewModel = hiltViewModel()
            val targetDay =
                backStackEntry.arguments
                    ?.getString(AppRoute.ExerciseLibrary.ARG_TARGET_DAY_OF_WEEK)
                    ?.let(com.example.workoutapp.core.model.PlanDayOfWeek::valueOf)
            ExerciseLibraryRoute(
                viewModel = exerciseLibraryViewModel,
                onBack = { navController.popBackStack() },
                onOpenExerciseDetail = { exerciseId ->
                    navController.navigate(AppRoute.ExerciseDetail.createRoute(exerciseId.value, targetDay))
                },
                onAddExerciseToPlan = { exerciseId, dayOfWeek ->
                    navController.navigate(AppRoute.PlanExerciseConfig.createAddRoute(dayOfWeek, exerciseId.value))
                },
                plannerDayTarget = targetDay,
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(
            route = AppRoute.ExerciseDetail.route,
            arguments =
                listOf(
                    navArgument(AppRoute.ExerciseDetail.ARG_EXERCISE_ID) { type = NavType.StringType },
                    navArgument(AppRoute.ExerciseDetail.ARG_TARGET_DAY_OF_WEEK) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
        ) { backStackEntry ->
            val exerciseDetailViewModel: ExerciseDetailViewModel = hiltViewModel()
            val targetDay =
                backStackEntry.arguments
                    ?.getString(AppRoute.ExerciseDetail.ARG_TARGET_DAY_OF_WEEK)
                    ?.let(com.example.workoutapp.core.model.PlanDayOfWeek::valueOf)
            ExerciseDetailRoute(
                viewModel = exerciseDetailViewModel,
                onBack = { navController.popBackStack() },
                onOpenExerciseDetail = { exerciseId ->
                    navController.navigate(AppRoute.ExerciseDetail.createRoute(exerciseId.value, targetDay))
                },
                onAddExerciseToPlan = { exerciseId, dayOfWeek ->
                    navController.navigate(AppRoute.PlanExerciseConfig.createAddRoute(dayOfWeek, exerciseId.value))
                },
                plannerDayTarget = targetDay,
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(AppRoute.Workout.route) {
            TodayWorkoutHubRoute(
                onOpenWorkoutSession = { dayOfWeek ->
                    navController.navigate(AppRoute.WorkoutSession.createRoute(dayOfWeek))
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(
            route = AppRoute.WorkoutSession.route,
            arguments =
                listOf(
                    navArgument(AppRoute.WorkoutSession.ARG_DAY_OF_WEEK) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
        ) {
            val workoutSessionViewModel: WorkoutSessionViewModel = hiltViewModel()
            WorkoutSessionRoute(
                viewModel = workoutSessionViewModel,
                onBack = { navController.popBackStack() },
                onOpenComplete = { sessionId ->
                    navController.navigate(AppRoute.WorkoutComplete.createRoute(sessionId))
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(
            route = AppRoute.WorkoutComplete.route,
            arguments = listOf(navArgument(AppRoute.WorkoutComplete.ARG_SESSION_ID) { type = NavType.StringType }),
        ) {
            val workoutCompleteViewModel: WorkoutCompleteViewModel = hiltViewModel()
            WorkoutCompleteRoute(
                viewModel = workoutCompleteViewModel,
                onBackToWorkout = { navController.navigateToTopLevel(AppRoute.Workout.route) },
                onBackToHome = { navController.navigateToTopLevel(AppRoute.Home.route) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(AppRoute.Report.route) {
            val reportViewModel: ReportViewModel = hiltViewModel()
            ReportRoute(
                viewModel = reportViewModel,
                onOpenDayDetail = { date ->
                    navController.navigate(AppRoute.ReportDayDetail.createRoute(date))
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(AppRoute.Nutrition.route) {
            val nutritionViewModel: NutritionViewModel = hiltViewModel()
            NutritionRoute(
                viewModel = nutritionViewModel,
                onBack = { navController.popBackStack() },
                onOpenFoodLibrary = { navController.navigate(AppRoute.NutritionFoodLibrary.route) },
                onOpenMealEditor = { mealId ->
                    navController.navigate(AppRoute.NutritionMealEditor.createRoute(mealId = mealId))
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(AppRoute.NutritionFoodLibrary.route) {
            val foodLibraryViewModel: FoodLibraryViewModel = hiltViewModel()
            FoodLibraryRoute(
                viewModel = foodLibraryViewModel,
                onBack = { navController.popBackStack() },
                onOpenFoodDetail = { foodId ->
                    navController.navigate(AppRoute.NutritionFoodDetail.createRoute(foodId.value))
                },
                onOpenMealEditor = { mealId ->
                    navController.navigate(AppRoute.NutritionMealEditor.createRoute(mealId = mealId))
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(
            route = AppRoute.NutritionFoodDetail.route,
            arguments = listOf(navArgument(AppRoute.NutritionFoodDetail.ARG_FOOD_ID) { type = NavType.StringType }),
        ) {
            val foodDetailViewModel: FoodDetailViewModel = hiltViewModel()
            FoodDetailRoute(
                viewModel = foodDetailViewModel,
                onBack = { navController.popBackStack() },
                onAddToMeal = { foodId ->
                    navController.navigate(AppRoute.NutritionMealEditor.createRoute(foodId = foodId.value))
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(
            route = AppRoute.NutritionMealEditor.route,
            arguments =
                listOf(
                    navArgument(AppRoute.NutritionMealEditor.ARG_MEAL_ID) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument(AppRoute.NutritionMealEditor.ARG_FOOD_ID) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
        ) {
            val mealEditorViewModel: MealEditorViewModel = hiltViewModel()
            MealEditorRoute(
                viewModel = mealEditorViewModel,
                onBack = { navController.popBackStack() },
                onFinished = { navController.popBackStack() },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(
            route = AppRoute.ReportDayDetail.route,
            arguments = listOf(navArgument(AppRoute.ReportDayDetail.ARG_DATE) { type = NavType.StringType }),
        ) {
            val reportDayDetailViewModel: ReportDayDetailViewModel = hiltViewModel()
            ReportDayDetailRoute(
                viewModel = reportDayDetailViewModel,
                onBack = { navController.popBackStack() },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(AppRoute.Profile.route) {
            val profileViewModel: ProfileViewModel = hiltViewModel()
            ProfileRoute(
                viewModel = profileViewModel,
                onOpenNutrition = { navController.navigate(AppRoute.Nutrition.route) },
                onOpenDataAndDevice = { navController.navigate(AppRoute.DataAndDevice.route) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(AppRoute.DataAndDevice.route) {
            val dataAndDeviceViewModel: DataAndDeviceViewModel = hiltViewModel()
            DataAndDeviceRoute(
                viewModel = dataAndDeviceViewModel,
                onBack = { navController.popBackStack() },
                onOpenHealthPermission = { navController.navigate(AppRoute.HealthPermission.route) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(AppRoute.HealthPermission.route) {
            val healthPermissionViewModel: HealthPermissionViewModel = hiltViewModel()
            HealthPermissionRoute(
                viewModel = healthPermissionViewModel,
                onBack = { navController.popBackStack() },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun NavHostController.replaceFromSplash(route: String) {
    navigate(route) {
        popUpTo(AppRoute.Splash.route) {
            inclusive = true
        }
        launchSingleTop = true
    }
}

private fun NavHostController.finishOnboarding() {
    navigate(AppRoute.Home.route) {
        popUpTo(AppRoute.Welcome.route) {
            inclusive = true
        }
        launchSingleTop = true
    }
}

private fun NavHostController.navigateToTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavHostController.handlePlanExerciseSaved(
    dayOfWeek: com.example.workoutapp.core.model.PlanDayOfWeek,
    fromEdit: Boolean,
) {
    if (fromEdit) {
        popBackStack()
        return
    }
    if (popBackStack(AppRoute.DayPlanDetail.createRoute(dayOfWeek), false)) {
        return
    }
    if (popBackStack(AppRoute.Planner.route, false)) {
        return
    }
    navigate(AppRoute.DayPlanDetail.createRoute(dayOfWeek))
}

private fun DestinationIcon.toImageVector(): ImageVector =
    when (this) {
        DestinationIcon.HOME -> Icons.Outlined.Home
        DestinationIcon.PLANNER -> Icons.Outlined.CalendarMonth
        DestinationIcon.WORKOUT -> Icons.Outlined.FitnessCenter
        DestinationIcon.REPORT -> Icons.Outlined.Insights
        DestinationIcon.PROFILE -> Icons.Outlined.PersonOutline
    }
