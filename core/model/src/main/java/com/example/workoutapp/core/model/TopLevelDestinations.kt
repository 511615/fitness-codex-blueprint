package com.example.workoutapp.core.model

import com.example.workoutapp.core.common.R
import com.example.workoutapp.core.common.text.UiText

object TopLevelDestinations {
    val all: List<AppDestination> =
        listOf(
            AppDestination(
                route = AppRoute.Home,
                label = UiText.StringResource(R.string.nav_home),
                icon = DestinationIcon.HOME,
            ),
            AppDestination(
                route = AppRoute.Planner,
                label = UiText.StringResource(R.string.nav_planner),
                icon = DestinationIcon.PLANNER,
            ),
            AppDestination(
                route = AppRoute.Workout,
                label = UiText.StringResource(R.string.nav_workout),
                icon = DestinationIcon.WORKOUT,
            ),
            AppDestination(
                route = AppRoute.Report,
                label = UiText.StringResource(R.string.nav_report),
                icon = DestinationIcon.REPORT,
            ),
            AppDestination(
                route = AppRoute.Profile,
                label = UiText.StringResource(R.string.nav_profile),
                icon = DestinationIcon.PROFILE,
            ),
        )
}
