package com.example.workoutapp.sync

import com.example.workoutapp.core.model.ExportJob
import com.example.workoutapp.core.model.ExportJobStatus
import com.example.workoutapp.core.model.HealthConnectionStatus
import com.example.workoutapp.core.model.HealthDataPreview
import com.example.workoutapp.core.model.ReleaseChecklistStatus
import com.example.workoutapp.core.model.SyncEntityType
import com.example.workoutapp.core.model.SyncQueueItem
import com.example.workoutapp.core.model.SyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataAndDeviceRepositoryImplTest {
    @Test
    fun `deriveSyncState prioritizes running over failure and pending`() {
        val result =
            deriveSyncState(
                listOf(
                    queueItem(syncState = SyncState.FAILED),
                    queueItem(syncState = SyncState.RUNNING),
                    queueItem(syncState = SyncState.PENDING),
                ),
            )

        assertEquals(SyncState.RUNNING, result)
    }

    @Test
    fun `buildReleaseChecklist marks items complete when requirements are met`() {
        val checklist =
            buildReleaseChecklist(
                appIdentityReady = true,
                iconConfigured = true,
                backupDisabled = true,
                migrationReady = true,
                notificationPermissionRequired = true,
                notificationPermissionGranted = true,
                queueItems = listOf(queueItem(syncState = SyncState.SUCCESS)),
                exportJobs =
                    listOf(
                        ExportJob(
                            id = 1,
                            fileName = "export.json",
                            destinationUri = "content://demo/export.json",
                            requestedAtEpochMillis = 1L,
                            completedAtEpochMillis = 2L,
                            status = ExportJobStatus.SUCCEEDED,
                        ),
                    ),
                healthPreview = HealthDataPreview(status = HealthConnectionStatus.CONNECTED),
                debugElementsHidden = true,
                strings = releaseChecklistStrings(),
            )

        assertTrue(checklist.all { item -> item.status == ReleaseChecklistStatus.COMPLETE })
    }

    @Test
    fun `buildReleaseChecklist marks notification and health items actionable when beta gates are incomplete`() {
        val checklist =
            buildReleaseChecklist(
                appIdentityReady = false,
                iconConfigured = true,
                backupDisabled = false,
                migrationReady = false,
                notificationPermissionRequired = true,
                notificationPermissionGranted = false,
                queueItems = listOf(queueItem(syncState = SyncState.FAILED)),
                exportJobs = emptyList(),
                healthPreview = HealthDataPreview(status = HealthConnectionStatus.NEEDS_PERMISSION),
                debugElementsHidden = false,
                strings = releaseChecklistStrings(),
            )

        assertEquals(ReleaseChecklistStatus.ACTION_NEEDED, checklist.first { it.id == "app_identity" }.status)
        assertEquals(ReleaseChecklistStatus.ACTION_NEEDED, checklist.first { it.id == "database_migration" }.status)
        assertEquals(ReleaseChecklistStatus.ACTION_NEEDED, checklist.first { it.id == "notification_permission" }.status)
        assertEquals(ReleaseChecklistStatus.ACTION_NEEDED, checklist.first { it.id == "health_connect" }.status)
        assertEquals(ReleaseChecklistStatus.ACTION_NEEDED, checklist.first { it.id == "debug_cleanup" }.status)
    }

    private fun queueItem(syncState: SyncState): SyncQueueItem =
        SyncQueueItem(
            id = 1,
            entityType = SyncEntityType.PROFILE,
            entityId = "1",
            syncState = syncState,
            attemptCount = 1,
            updatedAtEpochMillis = 1L,
            queuedAtEpochMillis = 1L,
        )

    private fun releaseChecklistStrings(): ReleaseChecklistStrings =
        ReleaseChecklistStrings(
            appIdentityTitle = "App identity",
            appIdentityReady = "ready",
            appIdentityAction = "action",
            appIconTitle = "Icon",
            appIconReady = "ready",
            appIconAction = "action",
            migrationTitle = "Migration",
            migrationReady = "ready",
            migrationAction = "action",
            notificationTitle = "Notifications",
            notificationReady = "ready",
            notificationNotRequired = "not required",
            notificationAction = "action",
            syncTitle = "Sync",
            syncReady = "ready",
            syncAction = "action",
            healthTitle = "Health",
            healthReady = "ready",
            healthNeedsPermission = "needs permission",
            healthUnavailable = "unavailable",
            exportTitle = "Export",
            exportReady = "ready",
            exportAction = "action",
            debugTitle = "Debug",
            debugReady = "ready",
            debugAction = "action",
        )
}
