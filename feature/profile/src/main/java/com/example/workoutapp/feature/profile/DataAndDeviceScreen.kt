package com.example.workoutapp.feature.profile

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.common.error.AppError
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.designsystem.component.AppContentState
import com.example.workoutapp.core.designsystem.component.AppErrorState
import com.example.workoutapp.core.designsystem.component.AppLoadingState
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.BodyWeightEntry
import com.example.workoutapp.core.model.DataAndDeviceRepository
import com.example.workoutapp.core.model.DataAndDeviceSnapshot
import com.example.workoutapp.core.model.ExportJob
import com.example.workoutapp.core.model.ExportJobStatus
import com.example.workoutapp.core.model.HealthConnectionStatus
import com.example.workoutapp.core.model.HealthDataPreview
import com.example.workoutapp.core.model.HealthWorkoutSessionPreview
import com.example.workoutapp.core.model.ReleaseChecklistItem
import com.example.workoutapp.core.model.ReleaseChecklistStatus
import com.example.workoutapp.core.model.SyncState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

sealed interface DataAndDeviceUiState {
    data object Loading : DataAndDeviceUiState

    data class Error(val error: AppError) : DataAndDeviceUiState

    data class Content(val snapshot: DataAndDeviceSnapshot) : DataAndDeviceUiState
}

@HiltViewModel
class DataAndDeviceViewModel
    @Inject
    constructor(
        private val repository: DataAndDeviceRepository,
    ) : ViewModel() {
        val uiState: StateFlow<DataAndDeviceUiState> =
            repository.observeSnapshot()
                .map<DataAndDeviceSnapshot, DataAndDeviceUiState> { snapshot ->
                    DataAndDeviceUiState.Content(snapshot)
                }.catch { throwable ->
                    emit(
                        DataAndDeviceUiState.Error(
                            AppError(
                                title = UiText.StringResource(R.string.data_device_error_title),
                                message = UiText.DynamicString(throwable.message ?: "Unknown error"),
                            ),
                        ),
                    )
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = DataAndDeviceUiState.Loading,
                )

        fun onSyncNow() {
            viewModelScope.launch {
                repository.requestSync()
            }
        }

        fun onRetryFailed() {
            viewModelScope.launch {
                repository.retryFailedSync()
            }
        }

        fun onRefreshHealth() {
            viewModelScope.launch {
                repository.refreshHealthDataPreview()
            }
        }

        fun onExportSelected(destination: Uri) {
            viewModelScope.launch {
                repository.exportData(destination)
            }
        }

        fun onNotificationPermissionUpdated() {
            viewModelScope.launch {
                repository.refreshNotificationPermissionStatus()
            }
        }
    }

@Composable
fun DataAndDeviceRoute(
    viewModel: DataAndDeviceViewModel,
    onBack: () -> Unit,
    onOpenHealthPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val exportLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri != null) {
                viewModel.onExportSelected(uri)
            }
        }
    val notificationLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) {
            viewModel.onNotificationPermissionUpdated()
        }

    DataAndDeviceScreen(
        uiState = uiState,
        onBack = onBack,
        onSyncNow = viewModel::onSyncNow,
        onRetryFailed = viewModel::onRetryFailed,
        onRefreshHealth = viewModel::onRefreshHealth,
        onOpenHealthPermission = onOpenHealthPermission,
        onExport = { exportLauncher.launch("fitness-codex-beta-export.json") },
        onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.onNotificationPermissionUpdated()
            }
        },
        modifier = modifier,
    )
}

@Composable
fun DataAndDeviceScreen(
    uiState: DataAndDeviceUiState,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
    onRetryFailed: () -> Unit,
    onRefreshHealth: () -> Unit,
    onOpenHealthPermission: () -> Unit,
    onExport: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        DataAndDeviceUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = stringResource(R.string.data_device_loading),
            )

        is DataAndDeviceUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is DataAndDeviceUiState.Content ->
            AppContentState(modifier = modifier) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                        ) {
                            OutlinedButton(onClick = onBack) {
                                Text(stringResource(R.string.data_device_back))
                            }
                        }
                        Text(
                            text = stringResource(R.string.data_device_title),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = stringResource(R.string.data_device_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        NotificationPermissionSection(
                            isRequired = uiState.snapshot.isNotificationPermissionRequired,
                            isGranted = uiState.snapshot.isNotificationPermissionGranted,
                            onRequestPermission = onRequestNotificationPermission,
                        )
                        SyncStatusSection(
                            snapshot = uiState.snapshot,
                            onSyncNow = onSyncNow,
                            onRetryFailed = onRetryFailed,
                        )
                        HealthPreviewSection(
                            preview = uiState.snapshot.healthDataPreview,
                            onRefreshHealth = onRefreshHealth,
                            onOpenHealthPermission = onOpenHealthPermission,
                        )
                        ExportDataSection(
                            exportJobs = uiState.snapshot.exportJobs,
                            onExport = onExport,
                        )
                        ReleaseReadinessChecklist(
                            items = uiState.snapshot.releaseChecklist,
                        )
                    }
                }
            }
    }
}

@Composable
fun SyncStatusSection(
    snapshot: DataAndDeviceSnapshot,
    onSyncNow: () -> Unit,
    onRetryFailed: () -> Unit,
) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.data_device_sync_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text =
                    stringResource(
                        R.string.data_device_sync_state,
                        snapshot.syncState.label(),
                        snapshot.pendingCount,
                        snapshot.failedCount,
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
            snapshot.lastSuccessfulSyncAtEpochMillis?.let { timestamp ->
                Text(
                    text =
                        stringResource(
                            R.string.data_device_sync_last_success,
                            timestamp.asUiDateTime(),
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            ) {
                Button(onClick = onSyncNow) {
                    Text(stringResource(R.string.data_device_sync_action))
                }
                OutlinedButton(
                    onClick = onRetryFailed,
                    enabled = snapshot.failedCount > 0,
                ) {
                    Text(stringResource(R.string.data_device_retry_action))
                }
            }
            if (snapshot.queueItems.isEmpty()) {
                Text(
                    text = stringResource(R.string.data_device_queue_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text =
                        if (snapshot.failedCount == 0) {
                            stringResource(R.string.data_device_queue_summary_clean)
                        } else {
                            stringResource(R.string.data_device_queue_summary_attention)
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NotificationPermissionSection(
    isRequired: Boolean,
    isGranted: Boolean,
    onRequestPermission: () -> Unit,
) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.data_device_notification_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.data_device_notification_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    stringResource(
                        R.string.data_device_notification_status,
                        when {
                            !isRequired -> stringResource(R.string.data_device_notification_not_required)
                            isGranted -> stringResource(R.string.data_device_notification_granted)
                            else -> stringResource(R.string.data_device_notification_required)
                        },
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (isRequired && !isGranted) {
                Button(onClick = onRequestPermission) {
                    Text(stringResource(R.string.data_device_notification_action))
                }
            }
        }
    }
}

@Composable
private fun HealthPreviewSection(
    preview: HealthDataPreview,
    onRefreshHealth: () -> Unit,
    onOpenHealthPermission: () -> Unit,
) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.data_device_health_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text =
                    stringResource(
                        R.string.data_device_health_status,
                        preview.status.label(),
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text =
                    when (preview.status) {
                        HealthConnectionStatus.UNAVAILABLE -> stringResource(R.string.data_device_health_status_unavailable_detail)
                        HealthConnectionStatus.NEEDS_PERMISSION -> stringResource(R.string.data_device_health_status_permission_detail)
                        HealthConnectionStatus.CONNECTED -> stringResource(R.string.data_device_health_status_connected_detail)
                    },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            preview.lastRefreshedAtEpochMillis?.let { timestamp ->
                Text(
                    text =
                        stringResource(
                            R.string.data_device_health_last_refresh,
                            timestamp.asUiDateTime(),
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            preview.lastErrorMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm)) {
                Button(onClick = onOpenHealthPermission) {
                    Text(stringResource(R.string.data_device_health_permission_action))
                }
                OutlinedButton(onClick = onRefreshHealth) {
                    Text(stringResource(R.string.data_device_health_refresh_action))
                }
            }
            Text(
                text =
                    stringResource(
                        R.string.data_device_health_preview_counts,
                        preview.weightEntries.size,
                        preview.workoutSessions.size,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            preview.weightEntries.take(3).forEach { entry ->
                Text(
                    text =
                        stringResource(
                            R.string.data_device_health_weight_item,
                            entry.recordedAt.toString(),
                            entry.weightKg,
                        ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            preview.workoutSessions.take(3).forEach { session ->
                Text(
                    text =
                        stringResource(
                            R.string.data_device_health_session_item,
                            session.title,
                            session.durationMinutes,
                        ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun ExportDataSection(
    exportJobs: List<ExportJob>,
    onExport: () -> Unit,
) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.data_device_export_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.data_device_export_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onExport) {
                Text(stringResource(R.string.data_device_export_action))
            }
            if (exportJobs.isEmpty()) {
                Text(
                    text = stringResource(R.string.data_device_export_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                exportJobs.take(3).forEach { job ->
                    Text(
                        text =
                            stringResource(
                                R.string.data_device_export_item,
                                job.fileName,
                                job.status.label(),
                            ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
fun ReleaseReadinessChecklist(items: List<ReleaseChecklistItem>) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.data_device_checklist_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.data_device_checklist_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            items.forEach { item ->
                Text(
                    text =
                        stringResource(
                            R.string.data_device_checklist_item,
                            item.status.label(),
                            item.title,
                            item.detail,
                        ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun SyncState.label(): String =
    when (this) {
        SyncState.IDLE -> stringResource(R.string.data_device_sync_state_idle)
        SyncState.PENDING -> stringResource(R.string.data_device_sync_state_pending)
        SyncState.RUNNING -> stringResource(R.string.data_device_sync_state_running)
        SyncState.SUCCESS -> stringResource(R.string.data_device_sync_state_success)
        SyncState.FAILED -> stringResource(R.string.data_device_sync_state_failed)
    }

@Composable
private fun HealthConnectionStatus.label(): String =
    when (this) {
        HealthConnectionStatus.UNAVAILABLE -> stringResource(R.string.data_device_health_unavailable)
        HealthConnectionStatus.NEEDS_PERMISSION -> stringResource(R.string.data_device_health_needs_permission)
        HealthConnectionStatus.CONNECTED -> stringResource(R.string.data_device_health_connected)
    }

@Composable
private fun ExportJobStatus.label(): String =
    when (this) {
        ExportJobStatus.IN_PROGRESS -> stringResource(R.string.data_device_export_status_in_progress)
        ExportJobStatus.SUCCEEDED -> stringResource(R.string.data_device_export_status_success)
        ExportJobStatus.FAILED -> stringResource(R.string.data_device_export_status_failed)
    }

@Composable
private fun ReleaseChecklistStatus.label(): String =
    when (this) {
        ReleaseChecklistStatus.COMPLETE -> stringResource(R.string.data_device_checklist_complete)
        ReleaseChecklistStatus.ACTION_NEEDED -> stringResource(R.string.data_device_checklist_action_needed)
    }

private fun Long.asUiDateTime(): String =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        .format(Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()))

@Preview(showBackground = true)
@Composable
private fun DataAndDeviceScreenPreview() {
    WorkoutThemeHost.AppTheme {
        DataAndDeviceScreen(
            uiState =
                DataAndDeviceUiState.Content(
                    DataAndDeviceSnapshot(
                        syncState = SyncState.SUCCESS,
                        queueItems = emptyList(),
                        lastSuccessfulSyncAtEpochMillis = 1_710_000_000_000,
                        isNotificationPermissionRequired = true,
                        isNotificationPermissionGranted = true,
                        healthConnectionStatus = HealthConnectionStatus.CONNECTED,
                        healthDataPreview =
                            HealthDataPreview(
                                status = HealthConnectionStatus.CONNECTED,
                                weightEntries = listOf(BodyWeightEntry(id = 1, recordedAt = java.time.LocalDate.now(), weightKg = 72.5)),
                                workoutSessions =
                                    listOf(
                                        HealthWorkoutSessionPreview(
                                            id = "demo",
                                            title = "Strength Session",
                                            startedAtEpochMillis = 1_710_000_000_000,
                                            durationMinutes = 48,
                                        ),
                                    ),
                            ),
                        exportJobs =
                            listOf(
                                ExportJob(
                                    id = 1,
                                    fileName = "fitness-codex-beta-export.json",
                                    destinationUri = "content://demo/export.json",
                                    requestedAtEpochMillis = 1_710_000_000_000,
                                    completedAtEpochMillis = 1_710_000_100_000,
                                    status = ExportJobStatus.SUCCEEDED,
                                ),
                            ),
                        releaseChecklist =
                            listOf(
                                ReleaseChecklistItem(
                                    id = "migration",
                                    title = "Migration baseline",
                                    detail = "Current beta schema is exported and upgrade-safe",
                                    status = ReleaseChecklistStatus.COMPLETE,
                                ),
                            ),
                    ),
                ),
            onBack = {},
            onSyncNow = {},
            onRetryFailed = {},
            onRefreshHealth = {},
            onOpenHealthPermission = {},
            onExport = {},
            onRequestNotificationPermission = {},
        )
    }
}
