package com.example.workoutapp.core.model

data class DataAndDeviceSnapshot(
    val syncState: SyncState,
    val queueItems: List<SyncQueueItem>,
    val lastSuccessfulSyncAtEpochMillis: Long? = null,
    val isNotificationPermissionRequired: Boolean,
    val isNotificationPermissionGranted: Boolean,
    val healthConnectionStatus: HealthConnectionStatus,
    val healthDataPreview: HealthDataPreview,
    val exportJobs: List<ExportJob>,
    val releaseChecklist: List<ReleaseChecklistItem>,
) {
    val pendingCount: Int
        get() = queueItems.count { item -> item.syncState == SyncState.PENDING || item.syncState == SyncState.RUNNING }

    val failedCount: Int
        get() = queueItems.count { item -> item.syncState == SyncState.FAILED }
}

enum class SyncState {
    IDLE,
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED,
}

enum class SyncEntityType {
    PROFILE,
    BODY_WEIGHT,
    WORKOUT_SUMMARY,
}

data class SyncQueueItem(
    val id: Long = 0L,
    val entityType: SyncEntityType,
    val entityId: String,
    val syncState: SyncState,
    val attemptCount: Int,
    val updatedAtEpochMillis: Long,
    val queuedAtEpochMillis: Long,
    val lastErrorMessage: String? = null,
)

enum class HealthConnectionStatus {
    UNAVAILABLE,
    NEEDS_PERMISSION,
    CONNECTED,
}

data class HealthWorkoutSessionPreview(
    val id: String,
    val title: String,
    val startedAtEpochMillis: Long,
    val durationMinutes: Long,
)

data class HealthDataPreview(
    val status: HealthConnectionStatus,
    val weightEntries: List<BodyWeightEntry> = emptyList(),
    val workoutSessions: List<HealthWorkoutSessionPreview> = emptyList(),
    val lastRefreshedAtEpochMillis: Long? = null,
    val lastErrorMessage: String? = null,
)

enum class ExportJobStatus {
    IN_PROGRESS,
    SUCCEEDED,
    FAILED,
}

data class ExportJob(
    val id: Long = 0L,
    val fileName: String,
    val destinationUri: String,
    val requestedAtEpochMillis: Long,
    val completedAtEpochMillis: Long? = null,
    val status: ExportJobStatus,
    val errorMessage: String? = null,
)

enum class ReleaseChecklistStatus {
    COMPLETE,
    ACTION_NEEDED,
}

data class ReleaseChecklistItem(
    val id: String,
    val title: String,
    val detail: String,
    val status: ReleaseChecklistStatus,
)
