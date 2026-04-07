package com.example.workoutapp

import com.example.workoutapp.core.datastore.LanguagePreferencesRepository
import com.example.workoutapp.core.datastore.ThemePreferencesRepository
import com.example.workoutapp.core.model.AppLanguage
import com.example.workoutapp.core.model.BodyMetrics
import com.example.workoutapp.core.model.DietPreference
import com.example.workoutapp.core.model.EquipmentProfile
import com.example.workoutapp.core.model.GoalProfile
import com.example.workoutapp.core.model.ThemePreference
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.UserProfile
import com.example.workoutapp.core.model.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class MainActivityViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `launch state is welcome when no profile exists`() =
        runTest(dispatcher) {
            val viewModel =
                MainActivityViewModel(
                    languagePreferencesRepository = FakeLanguagePreferencesRepository(),
                    themePreferencesRepository = FakeThemePreferencesRepository(),
                    userProfileRepository = FakeUserProfileRepository(profile = null),
                )
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            dispatcher.scheduler.runCurrent()

            assertEquals(AppLaunchState.Welcome, viewModel.uiState.value.launchState)
            collectionJob.cancel()
        }

    @Test
    fun `launch state is home when profile exists`() =
        runTest(dispatcher) {
            val viewModel =
                MainActivityViewModel(
                    languagePreferencesRepository = FakeLanguagePreferencesRepository(),
                    themePreferencesRepository = FakeThemePreferencesRepository(),
                    userProfileRepository = FakeUserProfileRepository(profile = sampleUserProfile()),
                )
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            dispatcher.scheduler.runCurrent()

            assertEquals(AppLaunchState.Home, viewModel.uiState.value.launchState)
            collectionJob.cancel()
        }
}

private class FakeThemePreferencesRepository : ThemePreferencesRepository {
    override val themePreference: Flow<ThemePreference> = MutableStateFlow(ThemePreference.SYSTEM)

    override suspend fun setThemePreference(preference: ThemePreference) = Unit
}

private class FakeLanguagePreferencesRepository : LanguagePreferencesRepository {
    override val appLanguage: Flow<AppLanguage> = MutableStateFlow(AppLanguage.ZH_CN)

    override suspend fun setAppLanguage(appLanguage: AppLanguage) = Unit
}

private class FakeUserProfileRepository(
    profile: UserProfile?,
) : UserProfileRepository {
    override val userProfile: Flow<UserProfile?> = MutableStateFlow(profile)

    override suspend fun saveUserProfile(userProfile: UserProfile) = Unit

    override suspend fun clearUserProfile() = Unit
}

private fun sampleUserProfile(): UserProfile =
    UserProfile(
        nickname = "Alex",
        bodyMetrics = BodyMetrics(age = 28, heightCm = 176, weightKg = 72),
        goalProfile =
            GoalProfile(
                trainingGoal = TrainingGoal.LOSE_FAT,
                trainingLevel = TrainingLevel.INTERMEDIATE,
                trainingDaysPerWeek = 4,
                sessionDurationMinutes = 50,
                trainingScene = TrainingScene.GYM,
            ),
        equipmentProfile = EquipmentProfile(),
        dietPreference = DietPreference(),
        onboardingCompletedAtEpochMillis = 1L,
    )
