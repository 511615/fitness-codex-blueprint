package com.example.workoutapp.sync

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.workoutapp.core.database.AppDatabase
import com.example.workoutapp.core.database.ExportJobEntity
import com.example.workoutapp.core.database.SyncQueueEntity
import com.example.workoutapp.core.model.DataAndDeviceRepository
import com.example.workoutapp.core.model.DataAndDeviceSnapshot
import com.example.workoutapp.core.model.ExportJob
import com.example.workoutapp.core.model.ExportJobStatus
import com.example.workoutapp.core.model.HealthConnectionStatus
import com.example.workoutapp.core.model.HealthDataPreview
import com.example.workoutapp.core.model.ReleaseChecklistItem
import com.example.workoutapp.core.model.ReleaseChecklistStatus
import com.example.workoutapp.core.model.SyncQueueItem
import com.example.workoutapp.core.model.SyncState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.Clock
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataAndDeviceRepositoryImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val database: AppDatabase,
        private val workManager: WorkManager,
        private val processor: SyncQueueProcessor,
        private val healthConnectGateway: HealthConnectGateway,
        private val exportDataWriter: ExportDataWriter,
        private val notificationManager: SyncNotificationManager,
        private val clock: Clock = Clock.systemDefaultZone(),
    ) : DataAndDeviceRepository {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val notificationPermissionState = MutableStateFlow(currentNotificationPermissionGranted())
        private val healthPreviewState =
            MutableStateFlow(
                HealthDataPreview(
                    status = HealthConnectionStatus.UNAVAILABLE,
                ),
            )

        init {
            scope.launch {
                refreshHealthDataPreview()
            }
        }

        override fun observeSnapshot(): Flow<DataAndDeviceSnapshot> =
            combine(
                database.syncQueueDao().observeAll(),
                database.exportJobDao().observeAll(),
                notificationPermissionState,
                healthPreviewState,
            ) { queueEntities, exportEntities, notificationGranted, healthPreview ->
                val queueItems = queueEntities.map(SyncQueueEntity::toDomain)
                val exportJobs = exportEntities.map(ExportJobEntity::toDomain)
                val lastSuccessfulSyncAtEpochMillis =
                    queueItems
                        .filter { item -> item.syncState == SyncState.SUCCESS }
                        .maxOfOrNull(SyncQueueItem::updatedAtEpochMillis)

                DataAndDeviceSnapshot(
                    syncState = deriveSyncState(queueItems),
                    queueItems = queueItems,
                    lastSuccessfulSyncAtEpochMillis = lastSuccessfulSyncAtEpochMillis,
                    isNotificationPermissionRequired = isNotificationPermissionRequired(),
                    isNotificationPermissionGranted = notificationGranted,
                    healthConnectionStatus = healthPreview.status,
                    healthDataPreview = healthPreview,
                    exportJobs = exportJobs,
                    releaseChecklist =
                        buildReleaseChecklist(
                            appIdentityReady = context.packageName != LEGACY_APPLICATION_ID,
                            iconConfigured = hasConfiguredLauncherIcons(context),
                            backupDisabled = (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) == 0,
                            migrationReady = AppDatabase.DATABASE_VERSION >= 9,
                            notificationPermissionRequired = isNotificationPermissionRequired(),
                            notificationPermissionGranted = notificationGranted,
                            queueItems = queueItems,
                            exportJobs = exportJobs,
                            healthPreview = healthPreview,
                            debugElementsHidden = true,
                            context = context,
                        ),
                )
            }

        override fun requiredHealthPermissions(): Set<String> = healthConnectGateway.requiredPermissions

        override suspend fun refreshHealthDataPreview() {
            healthPreviewState.value = healthConnectGateway.loadPreview()
        }

        override suspend fun refreshNotificationPermissionStatus() {
            notificationPermissionState.value = currentNotificationPermissionGranted()
        }

        override suspend fun requestSync() {
            processor.ensureSeededIfNeeded()
            enqueueSyncWork()
        }

        override suspend fun retryFailedSync() {
            processor.requeueFailedItems()
            enqueueSyncWork()
        }

        override suspend fun exportData(destination: Uri): ExportJob {
            val requestedAt = clock.instant().toEpochMilli()
            val initialJob =
                ExportJobEntity(
                    fileName = exportDataWriter.suggestedFileName(),
                    destinationUri = destination.toString(),
                    requestedAtEpochMillis = requestedAt,
                    status = ExportJobStatus.IN_PROGRESS.name,
                )
            val jobId = database.exportJobDao().insert(initialJob)

            return runCatching {
                val fileName = exportDataWriter.write(destination)
                val completed =
                    initialJob.copy(
                        id = jobId,
                        fileName = fileName,
                        completedAtEpochMillis = clock.instant().toEpochMilli(),
                        status = ExportJobStatus.SUCCEEDED.name,
                    )
                database.exportJobDao().update(completed)
                notificationManager.notifyExportCompleted(fileName = fileName, succeeded = true)
                completed.toDomain()
            }.getOrElse { throwable ->
                val failed =
                    initialJob.copy(
                        id = jobId,
                        completedAtEpochMillis = clock.instant().toEpochMilli(),
                        status = ExportJobStatus.FAILED.name,
                        errorMessage = throwable.message,
                    )
                database.exportJobDao().update(failed)
                notificationManager.notifyExportCompleted(fileName = failed.fileName, succeeded = false)
                failed.toDomain()
            }
        }

        private fun enqueueSyncWork() {
            workManager.enqueueUniqueWork(
                SyncWorker.WORK_NAME,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<SyncWorker>()
                    .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
                    .build(),
            )
        }

        private fun isNotificationPermissionRequired(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

        private fun currentNotificationPermissionGranted(): Boolean =
            !isNotificationPermissionRequired() ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
    }

internal fun buildReleaseChecklist(
    appIdentityReady: Boolean,
    iconConfigured: Boolean,
    backupDisabled: Boolean,
    migrationReady: Boolean,
    notificationPermissionRequired: Boolean,
    notificationPermissionGranted: Boolean,
    queueItems: List<SyncQueueItem>,
    exportJobs: List<ExportJob>,
    healthPreview: HealthDataPreview,
    debugElementsHidden: Boolean,
    context: Context,
): List<ReleaseChecklistItem> =
    buildReleaseChecklist(
        appIdentityReady = appIdentityReady,
        iconConfigured = iconConfigured,
        backupDisabled = backupDisabled,
        migrationReady = migrationReady,
        notificationPermissionRequired = notificationPermissionRequired,
        notificationPermissionGranted = notificationPermissionGranted,
        queueItems = queueItems,
        exportJobs = exportJobs,
        healthPreview = healthPreview,
        debugElementsHidden = debugElementsHidden,
        strings =
            ReleaseChecklistStrings(
                appIdentityTitle = context.getString(R.string.release_check_app_identity_title),
                appIdentityReady = context.getString(R.string.release_check_app_identity_ready),
                appIdentityAction = context.getString(R.string.release_check_app_identity_action),
                appIconTitle = context.getString(R.string.release_check_icon_title),
                appIconReady = context.getString(R.string.release_check_icon_ready),
                appIconAction = context.getString(R.string.release_check_icon_action),
                migrationTitle = context.getString(R.string.release_check_migration_title),
                migrationReady = context.getString(R.string.release_check_migration_ready),
                migrationAction = context.getString(R.string.release_check_migration_action),
                notificationTitle = context.getString(R.string.release_check_notification_title),
                notificationReady = context.getString(R.string.release_check_notification_ready),
                notificationNotRequired = context.getString(R.string.release_check_notification_not_required),
                notificationAction = context.getString(R.string.release_check_notification_action),
                syncTitle = context.getString(R.string.release_check_sync_title),
                syncReady = context.getString(R.string.release_check_sync_ready),
                syncAction = context.getString(R.string.release_check_sync_action),
                healthTitle = context.getString(R.string.release_check_health_title),
                healthReady = context.getString(R.string.release_check_health_ready),
                healthNeedsPermission = context.getString(R.string.release_check_health_permission),
                healthUnavailable = context.getString(R.string.release_check_health_unavailable),
                exportTitle = context.getString(R.string.release_check_export_title),
                exportReady = context.getString(R.string.release_check_export_ready),
                exportAction = context.getString(R.string.release_check_export_action),
                debugTitle = context.getString(R.string.release_check_debug_title),
                debugReady = context.getString(R.string.release_check_debug_ready),
                debugAction = context.getString(R.string.release_check_debug_action),
            ),
    )

internal fun buildReleaseChecklist(
    appIdentityReady: Boolean,
    iconConfigured: Boolean,
    backupDisabled: Boolean,
    migrationReady: Boolean,
    notificationPermissionRequired: Boolean,
    notificationPermissionGranted: Boolean,
    queueItems: List<SyncQueueItem>,
    exportJobs: List<ExportJob>,
    healthPreview: HealthDataPreview,
    debugElementsHidden: Boolean,
    strings: ReleaseChecklistStrings,
): List<ReleaseChecklistItem> {
    val hasSucceededExport = exportJobs.any { job -> job.status == ExportJobStatus.SUCCEEDED }
    val queueClean =
        queueItems.none { item ->
            item.syncState == SyncState.PENDING ||
                item.syncState == SyncState.RUNNING ||
                item.syncState == SyncState.FAILED
        }
    val notificationReady = !notificationPermissionRequired || notificationPermissionGranted

    return listOf(
        ReleaseChecklistItem(
            id = "app_identity",
            title = strings.appIdentityTitle,
            detail =
                if (appIdentityReady) {
                    strings.appIdentityReady
                } else {
                    strings.appIdentityAction
                },
            status = if (appIdentityReady) ReleaseChecklistStatus.COMPLETE else ReleaseChecklistStatus.ACTION_NEEDED,
        ),
        ReleaseChecklistItem(
            id = "app_icon",
            title = strings.appIconTitle,
            detail =
                if (iconConfigured) {
                    strings.appIconReady
                } else {
                    strings.appIconAction
                },
            status = if (iconConfigured) ReleaseChecklistStatus.COMPLETE else ReleaseChecklistStatus.ACTION_NEEDED,
        ),
        ReleaseChecklistItem(
            id = "database_migration",
            title = strings.migrationTitle,
            detail =
                if (backupDisabled && migrationReady) {
                    strings.migrationReady
                } else {
                    strings.migrationAction
                },
            status =
                if (backupDisabled && migrationReady) {
                    ReleaseChecklistStatus.COMPLETE
                } else {
                    ReleaseChecklistStatus.ACTION_NEEDED
                },
        ),
        ReleaseChecklistItem(
            id = "notification_permission",
            title = strings.notificationTitle,
            detail =
                if (notificationPermissionRequired && notificationPermissionGranted) {
                    strings.notificationReady
                } else if (!notificationPermissionRequired) {
                    strings.notificationNotRequired
                } else {
                    strings.notificationAction
                },
            status =
                if (notificationReady) {
                    ReleaseChecklistStatus.COMPLETE
                } else {
                    ReleaseChecklistStatus.ACTION_NEEDED
                },
        ),
        ReleaseChecklistItem(
            id = "sync_queue_clean",
            title = strings.syncTitle,
            detail =
                if (queueClean) {
                    strings.syncReady
                } else {
                    strings.syncAction
                },
            status = if (queueClean) ReleaseChecklistStatus.COMPLETE else ReleaseChecklistStatus.ACTION_NEEDED,
        ),
        ReleaseChecklistItem(
            id = "health_connect",
            title = strings.healthTitle,
            detail =
                when (healthPreview.status) {
                    HealthConnectionStatus.CONNECTED -> strings.healthReady
                    HealthConnectionStatus.NEEDS_PERMISSION -> strings.healthNeedsPermission
                    HealthConnectionStatus.UNAVAILABLE -> strings.healthUnavailable
                },
            status =
                if (healthPreview.status == HealthConnectionStatus.CONNECTED) {
                    ReleaseChecklistStatus.COMPLETE
                } else {
                    ReleaseChecklistStatus.ACTION_NEEDED
                },
        ),
        ReleaseChecklistItem(
            id = "local_export",
            title = strings.exportTitle,
            detail =
                if (hasSucceededExport) {
                    strings.exportReady
                } else {
                    strings.exportAction
                },
            status =
                if (hasSucceededExport) {
                    ReleaseChecklistStatus.COMPLETE
                } else {
                    ReleaseChecklistStatus.ACTION_NEEDED
                },
        ),
        ReleaseChecklistItem(
            id = "debug_cleanup",
            title = strings.debugTitle,
            detail =
                if (debugElementsHidden) {
                    strings.debugReady
                } else {
                    strings.debugAction
                },
            status = if (debugElementsHidden) ReleaseChecklistStatus.COMPLETE else ReleaseChecklistStatus.ACTION_NEEDED,
        ),
    )
}

internal fun deriveSyncState(queueItems: List<SyncQueueItem>): SyncState =
    when {
        queueItems.any { item -> item.syncState == SyncState.RUNNING } -> SyncState.RUNNING
        queueItems.any { item -> item.syncState == SyncState.FAILED } -> SyncState.FAILED
        queueItems.any { item -> item.syncState == SyncState.PENDING } -> SyncState.PENDING
        queueItems.any { item -> item.syncState == SyncState.SUCCESS } -> SyncState.SUCCESS
        else -> SyncState.IDLE
    }

private fun SyncQueueEntity.toDomain(): SyncQueueItem =
    SyncQueueItem(
        id = id,
        entityType = com.example.workoutapp.core.model.SyncEntityType.valueOf(entityType),
        entityId = entityId,
        syncState = SyncState.valueOf(syncState),
        attemptCount = attemptCount,
        updatedAtEpochMillis = updatedAtEpochMillis,
        queuedAtEpochMillis = queuedAtEpochMillis,
        lastErrorMessage = lastErrorMessage,
    )

private fun ExportJobEntity.toDomain(): ExportJob =
    ExportJob(
        id = id,
        fileName = fileName,
        destinationUri = destinationUri,
        requestedAtEpochMillis = requestedAtEpochMillis,
        completedAtEpochMillis = completedAtEpochMillis,
        status = ExportJobStatus.valueOf(status),
        errorMessage = errorMessage,
    )

private fun hasConfiguredLauncherIcons(context: Context): Boolean =
    context.applicationInfo.icon != 0 &&
        context.resources.getIdentifier("ic_launcher_round", "mipmap", context.packageName) != 0

internal data class ReleaseChecklistStrings(
    val appIdentityTitle: String,
    val appIdentityReady: String,
    val appIdentityAction: String,
    val appIconTitle: String,
    val appIconReady: String,
    val appIconAction: String,
    val migrationTitle: String,
    val migrationReady: String,
    val migrationAction: String,
    val notificationTitle: String,
    val notificationReady: String,
    val notificationNotRequired: String,
    val notificationAction: String,
    val syncTitle: String,
    val syncReady: String,
    val syncAction: String,
    val healthTitle: String,
    val healthReady: String,
    val healthNeedsPermission: String,
    val healthUnavailable: String,
    val exportTitle: String,
    val exportReady: String,
    val exportAction: String,
    val debugTitle: String,
    val debugReady: String,
    val debugAction: String,
)

private const val LEGACY_APPLICATION_ID: String = "com.example.workoutapp"
