package com.example.workoutapp.feature.onboarding

import com.example.workoutapp.core.model.OnboardingDraft
import com.example.workoutapp.core.model.OnboardingDraftRepository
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

class WelcomeViewModelTest {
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
    fun `welcome exposes restorable draft state when draft exists`() =
        runTest(dispatcher) {
            val viewModel =
                WelcomeViewModel(
                    onboardingDraftRepository =
                        FakeWelcomeDraftRepository(
                            OnboardingDraft(nickname = "Alex", age = 24),
                        ),
                )

            dispatcher.scheduler.runCurrent()

            assertEquals("Alex", viewModel.uiState.value.nickname)
            assertTrue(viewModel.uiState.value.hasRestorableDraft)
        }
}

private class FakeWelcomeDraftRepository(
    draft: OnboardingDraft?,
) : OnboardingDraftRepository {
    override val onboardingDraft: Flow<OnboardingDraft?> = MutableStateFlow(draft)

    override suspend fun saveDraft(draft: OnboardingDraft) = Unit

    override suspend fun clearDraft() = Unit
}
