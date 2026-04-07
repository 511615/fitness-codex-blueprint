package com.example.workoutapp.feature.profile

import android.net.Uri
import com.example.workoutapp.core.datastore.LanguagePreferencesRepository
import com.example.workoutapp.core.model.AppLanguage
import com.example.workoutapp.core.model.BodyMetrics
import com.example.workoutapp.core.model.DataAndDeviceRepository
import com.example.workoutapp.core.model.DataAndDeviceSnapshot
import com.example.workoutapp.core.model.DietPreference
import com.example.workoutapp.core.model.EquipmentProfile
import com.example.workoutapp.core.model.ExportJob
import com.example.workoutapp.core.model.ExportJobStatus
import com.example.workoutapp.core.model.GoalProfile
import com.example.workoutapp.core.model.HealthConnectionStatus
import com.example.workoutapp.core.model.HealthDataPreview
import com.example.workoutapp.core.model.NutritionProfile
import com.example.workoutapp.core.model.NutritionRepository
import com.example.workoutapp.core.model.ReleaseChecklistItem
import com.example.workoutapp.core.model.ReleaseChecklistStatus
import com.example.workoutapp.core.model.SyncEntityType
import com.example.workoutapp.core.model.SyncQueueItem
import com.example.workoutapp.core.model.SyncState
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.UserProfile
import com.example.workoutapp.core.model.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProfileViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `profile view model maps repositories to content state`() =
        runTest(testDispatcher) {
            val viewModel =
                ProfileViewModel(
                    languagePreferencesRepository = FakeLanguagePreferencesRepository(AppLanguage.EN),
                    userProfileRepository = FakeUserProfileRepository(profile = sampleProfile()),
                    nutritionRepository =
                        FakeNutritionRepository(
                            nutritionProfile =
                                NutritionProfile(
                                    mealsPerDay = 4,
                                    dietNotes = "High protein",
                                ),
                        ),
                )
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()

            val content = viewModel.uiState.value as ProfileUiState.Content
            assertEquals("Alex", content.displayName)
            assertEquals(AppLanguage.EN, content.appLanguage)
            assertEquals(4, content.nutritionProfile.mealsPerDay)
            collectionJob.cancel()
        }

    @Test
    fun `profile view model forwards selected language`() =
        runTest(testDispatcher) {
            val languageRepository = FakeLanguagePreferencesRepository(AppLanguage.ZH_CN)
            val viewModel =
                ProfileViewModel(
                    languagePreferencesRepository = languageRepository,
                    userProfileRepository = FakeUserProfileRepository(profile = sampleProfile()),
                    nutritionRepository = FakeNutritionRepository(),
                )

            viewModel.onLanguageSelected(AppLanguage.EN)
            testDispatcher.scheduler.runCurrent()

            assertEquals(AppLanguage.EN, languageRepository.appLanguage.value)
            assertEquals(AppLanguage.EN, languageRepository.lastSetLanguage)
        }

    @Test
    fun `data and device view model refreshes notification permission state`() =
        runTest(testDispatcher) {
            val repository = FakeDataAndDeviceRepository(snapshot = sampleDataAndDeviceSnapshot())
            val viewModel = DataAndDeviceViewModel(repository)
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()
            viewModel.onNotificationPermissionUpdated()
            testDispatcher.scheduler.runCurrent()

            assertEquals(1, repository.notificationRefreshRequests)
            assertTrue(viewModel.uiState.value is DataAndDeviceUiState.Content)
            collectionJob.cancel()
        }

    @Test
    fun `health permission view model exposes status and refreshes preview`() =
        runTest(testDispatcher) {
            val repository =
                FakeDataAndDeviceRepository(
                    snapshot =
                        sampleDataAndDeviceSnapshot(
                            healthStatus = HealthConnectionStatus.NEEDS_PERMISSION,
                        ),
                    permissions = setOf("read_steps", "read_weight"),
                )
            val viewModel = HealthPermissionViewModel(repository)
            val collectionJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.uiState.collect {}
                }

            testDispatcher.scheduler.runCurrent()

            val uiState = viewModel.uiState.value
            assertEquals(HealthConnectionStatus.NEEDS_PERMISSION, uiState.status)
            assertEquals(setOf("read_steps", "read_weight"), uiState.requiredPermissions)

            viewModel.onPermissionsUpdated()
            testDispatcher.scheduler.runCurrent()

            assertEquals(1, repository.healthRefreshRequests)
            collectionJob.cancel()
        }
}

private class FakeLanguagePreferencesRepository(
    initialLanguage: AppLanguage,
) : LanguagePreferencesRepository {
    override val appLanguage = MutableStateFlow(initialLanguage)
    var lastSetLanguage: AppLanguage? = null

    override suspend fun setAppLanguage(appLanguage: AppLanguage) {
        lastSetLanguage = appLanguage
        this.appLanguage.value = appLanguage
    }
}

private class FakeUserProfileRepository(
    profile: UserProfile?,
) : UserProfileRepository {
    override val userProfile: Flow<UserProfile?> = MutableStateFlow(profile)

    override suspend fun saveUserProfile(userProfile: UserProfile) = Unit

    override suspend fun clearUserProfile() = Unit
}

private class FakeNutritionRepository(
    private val nutritionProfile: NutritionProfile = NutritionProfile(),
) : NutritionRepository {
    override fun observeNutritionOverview() = flowOf(null)

    override fun observeNutritionProfile() = flowOf(nutritionProfile)

    override suspend fun updateNutritionProfile(profile: NutritionProfile) = Unit
}

private class FakeDataAndDeviceRepository(
    snapshot: DataAndDeviceSnapshot,
    private val permissions: Set<String> = setOf("read_weight"),
) : DataAndDeviceRepository {
    private val snapshots = MutableStateFlow(snapshot)

    var healthRefreshRequests: Int = 0
    var notificationRefreshRequests: Int = 0

    override fun observeSnapshot(): Flow<DataAndDeviceSnapshot> = snapshots

    override fun requiredHealthPermissions(): Set<String> = permissions

    override suspend fun refreshHealthDataPreview() {
        healthRefreshRequests += 1
    }

    override suspend fun refreshNotificationPermissionStatus() {
        notificationRefreshRequests += 1
    }

    override suspend fun requestSync() = Unit

    override suspend fun retryFailedSync() = Unit

    override suspend fun exportData(destination: Uri): ExportJob =
        ExportJob(
            id = 1L,
            fileName = "fitness-codex-beta-export.json",
            destinationUri = destination.toString(),
            requestedAtEpochMillis = 1L,
            status = ExportJobStatus.SUCCEEDED,
        )
}

private fun sampleProfile(): UserProfile =
    UserProfile(
        nickname = "Alex",
        bodyMetrics = BodyMetrics(age = 29, heightCm = 178, weightKg = 74),
        goalProfile =
            GoalProfile(
                trainingGoal = TrainingGoal.BUILD_MUSCLE,
                trainingLevel = TrainingLevel.INTERMEDIATE,
                trainingDaysPerWeek = 4,
                sessionDurationMinutes = 60,
                trainingScene = TrainingScene.HYBRID,
            ),
        equipmentProfile = EquipmentProfile(),
        dietPreference = DietPreference(),
        onboardingCompletedAtEpochMillis = 1L,
    )

private fun sampleDataAndDeviceSnapshot(healthStatus: HealthConnectionStatus = HealthConnectionStatus.CONNECTED): DataAndDeviceSnapshot =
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
        healthConnectionStatus = healthStatus,
        healthDataPreview = HealthDataPreview(status = healthStatus),
        exportJobs = emptyList(),
        releaseChecklist =
            listOf(
                ReleaseChecklistItem(
                    id = "notification_permission",
                    title = "Notifications",
                    detail = "Action needed",
                    status = ReleaseChecklistStatus.ACTION_NEEDED,
                ),
            ),
    )
