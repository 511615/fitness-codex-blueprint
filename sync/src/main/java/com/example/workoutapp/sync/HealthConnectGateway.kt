package com.example.workoutapp.sync

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.workoutapp.core.model.BodyWeightEntry
import com.example.workoutapp.core.model.HealthConnectionStatus
import com.example.workoutapp.core.model.HealthDataPreview
import com.example.workoutapp.core.model.HealthWorkoutSessionPreview
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthConnectGateway
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val clock: Clock = Clock.systemDefaultZone(),
    ) {
        val requiredPermissions: Set<String> =
            setOf(
                HealthPermission.getReadPermission(WeightRecord::class),
                HealthPermission.getReadPermission(ExerciseSessionRecord::class),
            )

        suspend fun loadPreview(): HealthDataPreview {
            val sdkStatus = HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)
            if (sdkStatus != HealthConnectClient.SDK_AVAILABLE) {
                return HealthDataPreview(status = HealthConnectionStatus.UNAVAILABLE)
            }

            return runCatching {
                val client = HealthConnectClient.getOrCreate(context)
                val grantedPermissions = client.permissionController.getGrantedPermissions()
                if (!grantedPermissions.containsAll(requiredPermissions)) {
                    HealthDataPreview(status = HealthConnectionStatus.NEEDS_PERMISSION)
                } else {
                    val now = Instant.now(clock)
                    val weightResponse =
                        client.readRecords(
                            ReadRecordsRequest(
                                recordType = WeightRecord::class,
                                timeRangeFilter = TimeRangeFilter.between(now.minus(90, ChronoUnit.DAYS), now),
                            ),
                        )
                    val workoutResponse =
                        client.readRecords(
                            ReadRecordsRequest(
                                recordType = ExerciseSessionRecord::class,
                                timeRangeFilter = TimeRangeFilter.between(now.minus(30, ChronoUnit.DAYS), now),
                            ),
                        )

                    HealthDataPreview(
                        status = HealthConnectionStatus.CONNECTED,
                        weightEntries =
                            weightResponse.records
                                .sortedBy(WeightRecord::time)
                                .takeLast(7)
                                .mapIndexed { index, record ->
                                    BodyWeightEntry(
                                        id = -(index + 1).toLong(),
                                        recordedAt = record.time.atZone(clock.zone).toLocalDate(),
                                        weightKg = record.weight.inKilograms,
                                    )
                                },
                        workoutSessions =
                            workoutResponse.records
                                .sortedByDescending(ExerciseSessionRecord::startTime)
                                .take(5)
                                .map { record ->
                                    HealthWorkoutSessionPreview(
                                        id = record.metadata.id,
                                        title = record.title ?: record.exerciseType.toString(),
                                        startedAtEpochMillis = record.startTime.toEpochMilli(),
                                        durationMinutes = ChronoUnit.MINUTES.between(record.startTime, record.endTime),
                                    )
                                },
                        lastRefreshedAtEpochMillis = now.toEpochMilli(),
                    )
                }
            }.getOrElse { throwable ->
                HealthDataPreview(
                    status = HealthConnectionStatus.UNAVAILABLE,
                    lastErrorMessage = throwable.message,
                    lastRefreshedAtEpochMillis = clock.instant().toEpochMilli(),
                )
            }
        }

        private companion object {
            const val PROVIDER_PACKAGE_NAME: String = "com.google.android.apps.healthdata"
        }
    }
