package com.example.workoutapp.feature.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.designsystem.component.AppContentState
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.DataAndDeviceRepository
import com.example.workoutapp.core.model.HealthConnectionStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HealthPermissionUiState(
    val status: HealthConnectionStatus = HealthConnectionStatus.UNAVAILABLE,
    val requiredPermissions: Set<String> = emptySet(),
)

@HiltViewModel
class HealthPermissionViewModel
    @Inject
    constructor(
        private val repository: DataAndDeviceRepository,
    ) : ViewModel() {
        val uiState: StateFlow<HealthPermissionUiState> =
            combine(
                repository.observeSnapshot(),
                kotlinx.coroutines.flow.flowOf(repository.requiredHealthPermissions()),
            ) { snapshot, permissions ->
                HealthPermissionUiState(
                    status = snapshot.healthConnectionStatus,
                    requiredPermissions = permissions,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = HealthPermissionUiState(),
            )

        fun onPermissionsUpdated() {
            viewModelScope.launch {
                repository.refreshHealthDataPreview()
            }
        }
    }

@Composable
fun HealthPermissionRoute(
    viewModel: HealthPermissionViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val launcher =
        rememberLauncherForActivityResult(
            contract = PermissionController.createRequestPermissionResultContract(),
        ) {
            viewModel.onPermissionsUpdated()
        }

    HealthPermissionScreen(
        uiState = uiState,
        onBack = onBack,
        onRequestPermission = {
            launcher.launch(uiState.requiredPermissions)
        },
        modifier = modifier,
    )
}

@Composable
fun HealthPermissionScreen(
    uiState: HealthPermissionUiState,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppContentState(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(WorkoutTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            ) {
                OutlinedButton(onClick = onBack) {
                    Text(stringResource(R.string.health_permission_back))
                }
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.health_permission_title),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = stringResource(R.string.health_permission_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text =
                                stringResource(
                                    R.string.health_permission_status,
                                    when (uiState.status) {
                                        HealthConnectionStatus.UNAVAILABLE -> stringResource(R.string.data_device_health_unavailable)
                                        HealthConnectionStatus.NEEDS_PERMISSION ->
                                            stringResource(
                                                R.string.data_device_health_needs_permission,
                                            )
                                        HealthConnectionStatus.CONNECTED -> stringResource(R.string.data_device_health_connected)
                                    },
                                ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text =
                                when (uiState.status) {
                                    HealthConnectionStatus.UNAVAILABLE ->
                                        stringResource(R.string.health_permission_unavailable_detail)
                                    HealthConnectionStatus.NEEDS_PERMISSION ->
                                        stringResource(R.string.health_permission_needs_permission_detail)
                                    HealthConnectionStatus.CONNECTED ->
                                        stringResource(R.string.health_permission_connected_detail)
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onRequestPermission,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = uiState.status != HealthConnectionStatus.UNAVAILABLE,
                        ) {
                            Text(stringResource(R.string.health_permission_action))
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HealthPermissionScreenPreview() {
    WorkoutThemeHost.AppTheme {
        HealthPermissionScreen(
            uiState =
                HealthPermissionUiState(
                    status = HealthConnectionStatus.NEEDS_PERMISSION,
                    requiredPermissions = setOf("weight", "exercise"),
                ),
            onBack = {},
            onRequestPermission = {},
        )
    }
}
