package com.example.workoutapp.core.model

import com.example.workoutapp.core.common.text.UiText
import java.time.LocalDate

sealed interface AppRoute {
    val route: String

    data object Splash : AppRoute {
        override val route: String = "splash"
    }

    data object Welcome : AppRoute {
        override val route: String = "welcome"
    }

    data object Onboarding : AppRoute {
        override val route: String = "onboarding"
    }

    data object Home : AppRoute {
        override val route: String = "home"
    }

    data object Planner : AppRoute {
        override val route: String = "planner"
    }

    data object PlannerWeek : AppRoute {
        override val route: String = "planner/week"
    }

    data object DayPlanDetail : AppRoute {
        override val route: String = "planner/day/{dayOfWeek}"

        const val ARG_DAY_OF_WEEK: String = "dayOfWeek"

        fun createRoute(dayOfWeek: PlanDayOfWeek): String = "planner/day/${dayOfWeek.name}"
    }

    data object PlanExerciseConfig : AppRoute {
        override val route: String =
            "planner/config?dayOfWeek={dayOfWeek}&exerciseId={exerciseId}&planExerciseId={planExerciseId}"

        const val ARG_DAY_OF_WEEK: String = "dayOfWeek"
        const val ARG_EXERCISE_ID: String = "exerciseId"
        const val ARG_PLAN_EXERCISE_ID: String = "planExerciseId"

        fun createAddRoute(
            dayOfWeek: PlanDayOfWeek,
            exerciseId: String,
        ): String = "planner/config?dayOfWeek=${dayOfWeek.name}&exerciseId=$exerciseId"

        fun createEditRoute(
            dayOfWeek: PlanDayOfWeek,
            planExerciseId: Long,
        ): String = "planner/config?dayOfWeek=${dayOfWeek.name}&planExerciseId=$planExerciseId"
    }

    data object PlanTemplatePicker : AppRoute {
        override val route: String = "planner/templates"
    }

    data object ExerciseLibrary : AppRoute {
        override val route: String = "exercise/library?targetDayOfWeek={targetDayOfWeek}"

        const val ARG_TARGET_DAY_OF_WEEK: String = "targetDayOfWeek"

        fun createRoute(targetDayOfWeek: PlanDayOfWeek? = null): String =
            if (targetDayOfWeek == null) {
                "exercise/library"
            } else {
                "exercise/library?targetDayOfWeek=${targetDayOfWeek.name}"
            }
    }

    data object ExerciseDetail : AppRoute {
        override val route: String = "exercise/detail/{exerciseId}?targetDayOfWeek={targetDayOfWeek}"

        const val ARG_EXERCISE_ID: String = "exerciseId"
        const val ARG_TARGET_DAY_OF_WEEK: String = "targetDayOfWeek"

        fun createRoute(
            exerciseId: String,
            targetDayOfWeek: PlanDayOfWeek? = null,
        ): String =
            if (targetDayOfWeek == null) {
                "exercise/detail/$exerciseId"
            } else {
                "exercise/detail/$exerciseId?targetDayOfWeek=${targetDayOfWeek.name}"
            }
    }

    data object Workout : AppRoute {
        override val route: String = "workout"
    }

    data object WorkoutSession : AppRoute {
        override val route: String = "workout/session?dayOfWeek={dayOfWeek}"

        const val ARG_DAY_OF_WEEK: String = "dayOfWeek"

        fun createRoute(dayOfWeek: PlanDayOfWeek? = null): String =
            if (dayOfWeek == null) {
                "workout/session"
            } else {
                "workout/session?dayOfWeek=${dayOfWeek.name}"
            }
    }

    data object WorkoutComplete : AppRoute {
        override val route: String = "workout/complete/{sessionId}"

        const val ARG_SESSION_ID: String = "sessionId"

        fun createRoute(sessionId: WorkoutSessionId): String = "workout/complete/${sessionId.value}"
    }

    data object Report : AppRoute {
        override val route: String = "report"
    }

    data object ReportDayDetail : AppRoute {
        override val route: String = "report/day/{date}"

        const val ARG_DATE: String = "date"

        fun createRoute(date: LocalDate): String = "report/day/$date"
    }

    data object Nutrition : AppRoute {
        override val route: String = "nutrition"
    }

    data object NutritionFoodLibrary : AppRoute {
        override val route: String = "nutrition/library"
    }

    data object NutritionFoodDetail : AppRoute {
        override val route: String = "nutrition/food/{foodId}"

        const val ARG_FOOD_ID: String = "foodId"

        fun createRoute(foodId: String): String = "nutrition/food/$foodId"
    }

    data object NutritionMealEditor : AppRoute {
        override val route: String = "nutrition/meal-editor?mealId={mealId}&foodId={foodId}"

        const val ARG_MEAL_ID: String = "mealId"
        const val ARG_FOOD_ID: String = "foodId"

        fun createRoute(
            mealId: Long? = null,
            foodId: String? = null,
        ): String =
            if (mealId == null && foodId == null) {
                "nutrition/meal-editor"
            } else if (mealId == null) {
                "nutrition/meal-editor?foodId=$foodId"
            } else if (foodId == null) {
                "nutrition/meal-editor?mealId=$mealId"
            } else {
                "nutrition/meal-editor?mealId=$mealId&foodId=$foodId"
            }
    }

    data object DataAndDevice : AppRoute {
        override val route: String = "profile/data-device"
    }

    data object HealthPermission : AppRoute {
        override val route: String = "profile/health-permission"
    }

    data object Profile : AppRoute {
        override val route: String = "profile"
    }
}

enum class DestinationIcon {
    HOME,
    PLANNER,
    WORKOUT,
    REPORT,
    PROFILE,
}

data class AppDestination(
    val route: AppRoute,
    val label: UiText,
    val icon: DestinationIcon,
)
