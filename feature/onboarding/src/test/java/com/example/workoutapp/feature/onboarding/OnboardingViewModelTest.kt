package com.example.workoutapp.feature.onboarding

import com.example.workoutapp.core.model.BodyMetrics
import com.example.workoutapp.core.model.DietPreference
import com.example.workoutapp.core.model.GoalProfile
import com.example.workoutapp.core.model.OnboardingDraft
import com.example.workoutapp.core.model.OnboardingDraftRepository
import com.example.workoutapp.core.model.OnboardingStep
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.UserProfile
import com.example.workoutapp.core.model.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OnboardingViewModelTest {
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
    fun `restores saved draft step on init`() =
        runTest(dispatcher) {
            val draftRepository =
                FakeOnboardingDraftRepository(
                    OnboardingDraft(
                        currentStep = OnboardingStep.TRAINING_PROFILE,
                        nickname = "Alex",
                        trainingGoal = TrainingGoal.BUILD_MUSCLE,
                        age = 24,
                        heightCm = 176,
                        weightKg = 70,
                    ),
                )
            val viewModel =
                OnboardingViewModel(
                    onboardingDraftRepository = draftRepository,
                    userProfileRepository = FakeUserProfileRepository(),
                )

            dispatcher.scheduler.runCurrent()

            assertEquals(OnboardingStep.TRAINING_PROFILE, viewModel.uiState.value.currentStep)
            assertEquals("Alex", viewModel.uiState.value.draft.nickname)
        }

    @Test
    fun `blocks next when required goal is missing`() =
        runTest(dispatcher) {
            val viewModel =
                OnboardingViewModel(
                    onboardingDraftRepository = FakeOnboardingDraftRepository(null),
                    userProfileRepository = FakeUserProfileRepository(),
                )

            dispatcher.scheduler.runCurrent()
            viewModel.onEvent(OnboardingEvent.NextClicked)

            assertTrue(viewModel.uiState.value.fieldErrors.containsKey(OnboardingField.GOAL))
        }

    @Test
    fun `finishing onboarding saves profile and clears draft`() =
        runTest(dispatcher) {
            val draftRepository =
                FakeOnboardingDraftRepository(
                    OnboardingDraft(
                        currentStep = OnboardingStep.SUMMARY,
                        nickname = "Alex",
                        age = 24,
                        heightCm = 176,
                        weightKg = 70,
                        trainingGoal = TrainingGoal.BUILD_MUSCLE,
                        trainingLevel = TrainingLevel.BEGINNER,
                        trainingDaysPerWeek = 3,
                        sessionDurationMinutes = 45,
                        trainingScene = TrainingScene.HOME,
                    ),
                )
            val userProfileRepository = FakeUserProfileRepository()
            val viewModel =
                OnboardingViewModel(
                    onboardingDraftRepository = draftRepository,
                    userProfileRepository = userProfileRepository,
                )

            dispatcher.scheduler.runCurrent()
            viewModel.onEvent(OnboardingEvent.NextClicked)
            dispatcher.scheduler.runCurrent()

            assertEquals(null, draftRepository.currentDraft)
            assertEquals("Alex", userProfileRepository.savedProfiles.single().nickname)
        }
}

private class FakeOnboardingDraftRepository(
    draft: OnboardingDraft?,
) : OnboardingDraftRepository {
    private val draftFlow = MutableStateFlow(draft)

    val currentDraft: OnboardingDraft?
        get() = draftFlow.value

    override val onboardingDraft: Flow<OnboardingDraft?> = draftFlow

    override suspend fun saveDraft(draft: OnboardingDraft) {
        draftFlow.value = draft
    }

    override suspend fun clearDraft() {
        draftFlow.value = null
    }
}

private class FakeUserProfileRepository : UserProfileRepository {
    val savedProfiles = mutableListOf<UserProfile>()

    override val userProfile: Flow<UserProfile?> =
        MutableStateFlow(
            UserProfile(
                nickname = "Athlete",
                bodyMetrics = BodyMetrics(age = 26, heightCm = 175, weightKg = 68),
                goalProfile =
                    GoalProfile(
                        trainingGoal = TrainingGoal.MAINTAIN,
                        trainingLevel = TrainingLevel.BEGINNER,
                        trainingDaysPerWeek = 3,
                        sessionDurationMinutes = 45,
                        trainingScene = TrainingScene.HOME,
                    ),
                equipmentProfile = com.example.workoutapp.core.model.EquipmentProfile(),
                dietPreference = DietPreference(),
                onboardingCompletedAtEpochMillis = 1L,
            ),
        )

    override suspend fun saveUserProfile(userProfile: UserProfile) {
        savedProfiles += userProfile
    }

    override suspend fun clearUserProfile() = Unit
}
