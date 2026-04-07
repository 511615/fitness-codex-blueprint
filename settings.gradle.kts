pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Workout App"

include(
    ":app",
    ":core:common",
    ":core:model",
    ":core:designsystem",
    ":core:database",
    ":core:datastore",
    ":sync",
    ":feature:onboarding",
    ":feature:home",
    ":feature:planner",
    ":feature:exercise",
    ":feature:workout",
    ":feature:report",
    ":feature:profile",
    ":feature:nutrition",
)
