package com.example.workoutapp.sync

import android.content.Context
import com.example.workoutapp.core.database.AppDatabase
import com.example.workoutapp.core.database.SyncQueueEntity
import com.example.workoutapp.core.database.USER_PROFILE_ID
import com.example.workoutapp.core.database.enqueue
import com.example.workoutapp.core.model.SyncEntityType
import com.example.workoutapp.core.model.SyncState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

data class SyncProcessingResult(
    val successCount: Int,
    val failureCount: Int,
)

interface SyncTransport {
    suspend fun push(
        queueItem: SyncQueueEntity,
        payload: JSONObject,
    )
}

@Singleton
class LocalDebugSyncTransport
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val clock: Clock = Clock.systemDefaultZone(),
    ) : SyncTransport {
        override suspend fun push(
            queueItem: SyncQueueEntity,
            payload: JSONObject,
        ) = withContext(Dispatchers.IO) {
            val directory = File(context.filesDir, "sync-debug").apply { mkdirs() }
            val file =
                File(
                    directory,
                    "${queueItem.entityType.lowercase()}_${queueItem.entityId}_${clock.instant().toEpochMilli()}.json",
                )
            file.writeText(payload.toString(2))
        }
    }

@Singleton
class SyncQueueProcessor
    @Inject
    constructor(
        private val database: AppDatabase,
        private val transport: LocalDebugSyncTransport,
        private val clock: Clock = Clock.systemDefaultZone(),
    ) {
        suspend fun ensureSeededIfNeeded() {
            if (database.syncQueueDao().count() > 0) {
                return
            }

            val now = clock.instant().toEpochMilli()
            if (database.userProfileDao().getUserProfile() != null) {
                database.syncQueueDao().enqueue(
                    entityType = SyncEntityType.PROFILE,
                    entityId = USER_PROFILE_ID.toString(),
                    nowEpochMillis = now,
                )
            }
            database.bodyWeightEntryDao().getAll().forEach { entry ->
                database.syncQueueDao().enqueue(
                    entityType = SyncEntityType.BODY_WEIGHT,
                    entityId = entry.id.toString(),
                    nowEpochMillis = now,
                )
            }
            database.workoutSessionDao().getCompletedSessions().forEach { session ->
                database.syncQueueDao().enqueue(
                    entityType = SyncEntityType.WORKOUT_SUMMARY,
                    entityId = session.id.toString(),
                    nowEpochMillis = now,
                )
            }
        }

        suspend fun requeueFailedItems() {
            val now = clock.instant().toEpochMilli()
            database.syncQueueDao().getFailedItems().forEach { item ->
                database.syncQueueDao().update(
                    item.copy(
                        syncState = SyncState.PENDING.name,
                        updatedAtEpochMillis = now,
                        lastErrorMessage = null,
                    ),
                )
            }
        }

        suspend fun processQueue(): SyncProcessingResult {
            var successCount = 0
            var failureCount = 0
            val items = database.syncQueueDao().getProcessibleItems()

            items.forEach { item ->
                val runningItem =
                    item.copy(
                        syncState = SyncState.RUNNING.name,
                        attemptCount = item.attemptCount + 1,
                        updatedAtEpochMillis = clock.instant().toEpochMilli(),
                    )
                database.syncQueueDao().update(runningItem)

                runCatching {
                    val payload = buildSyncPayload(runningItem)
                    transport.push(runningItem, payload)
                }.onSuccess {
                    successCount += 1
                    database.syncQueueDao().update(
                        runningItem.copy(
                            syncState = SyncState.SUCCESS.name,
                            updatedAtEpochMillis = clock.instant().toEpochMilli(),
                            lastErrorMessage = null,
                        ),
                    )
                }.onFailure { throwable ->
                    failureCount += 1
                    database.syncQueueDao().update(
                        runningItem.copy(
                            syncState = SyncState.FAILED.name,
                            updatedAtEpochMillis = clock.instant().toEpochMilli(),
                            lastErrorMessage = throwable.message,
                        ),
                    )
                }
            }

            return SyncProcessingResult(
                successCount = successCount,
                failureCount = failureCount,
            )
        }

        private suspend fun buildSyncPayload(item: SyncQueueEntity): JSONObject {
            val base =
                JSONObject()
                    .put("entityType", item.entityType)
                    .put("entityId", item.entityId)
                    .put("generatedAtEpochMillis", clock.instant().toEpochMilli())

            return when (SyncEntityType.valueOf(item.entityType)) {
                SyncEntityType.PROFILE -> buildProfilePayload(base)
                SyncEntityType.BODY_WEIGHT -> buildBodyWeightPayload(base, item.entityId)
                SyncEntityType.WORKOUT_SUMMARY -> buildWorkoutSummaryPayload(base, item.entityId)
            }
        }

        private suspend fun buildProfilePayload(base: JSONObject): JSONObject {
            val profile = database.userProfileDao().getUserProfile() ?: error("User profile is missing.")
            val nutrition = database.nutritionProfileDao().getNutritionProfile()
            return base
                .put(
                    "profile",
                    JSONObject()
                        .put("nickname", profile.nickname)
                        .put("gender", profile.gender)
                        .put("age", profile.age)
                        .put("heightCm", profile.heightCm)
                        .put("weightKg", profile.weightKg)
                        .put("trainingGoal", profile.trainingGoal)
                        .put("trainingLevel", profile.trainingLevel)
                        .put("trainingDaysPerWeek", profile.trainingDaysPerWeek)
                        .put("sessionDurationMinutes", profile.sessionDurationMinutes)
                        .put("trainingScene", profile.trainingScene)
                        .put("availableEquipment", profile.availableEquipment)
                        .put("equipmentNotes", profile.equipmentNotes)
                        .put("dietTags", profile.dietTags)
                        .put("dietNotes", profile.dietNotes)
                        .put("onboardingCompletedAtEpochMillis", profile.onboardingCompletedAtEpochMillis),
                ).put(
                    "nutritionProfile",
                    JSONObject()
                        .put("mealsPerDay", nutrition?.mealsPerDay)
                        .put("diningMode", nutrition?.diningMode)
                        .put("cookingEffort", nutrition?.cookingEffort)
                        .put("avoidanceNotes", nutrition?.avoidanceNotes)
                        .put("updatedAtEpochMillis", nutrition?.updatedAtEpochMillis),
                )
        }

        private suspend fun buildBodyWeightPayload(
            base: JSONObject,
            entityId: String,
        ): JSONObject {
            val entry =
                database.bodyWeightEntryDao().getAll().firstOrNull { item -> item.id.toString() == entityId }
                    ?: error("Body weight entry $entityId is missing.")
            return base.put(
                "bodyWeightEntry",
                JSONObject()
                    .put("id", entry.id)
                    .put("recordedAtEpochMillis", entry.recordedAtEpochMillis)
                    .put("weightKg", entry.weightKg),
            )
        }

        private suspend fun buildWorkoutSummaryPayload(
            base: JSONObject,
            entityId: String,
        ): JSONObject {
            val sessionId = entityId.toLong()
            val session = database.workoutSessionDao().getSession(sessionId) ?: error("Workout session $entityId is missing.")
            val sessionExercises = database.sessionExerciseDao().getExercisesForSession(sessionId)
            val setRecords = database.setRecordDao().getSetRecordsForSession(sessionId)
            val personalRecords = database.personalRecordCandidateDao().getAll().filter { item -> item.sessionId == sessionId }

            return base
                .put(
                    "workoutSession",
                    JSONObject()
                        .put("id", session.id)
                        .put("sourceDayOfWeek", session.sourceDayOfWeek)
                        .put("startedAtEpochMillis", session.startedAtEpochMillis)
                        .put("completedAtEpochMillis", session.completedAtEpochMillis)
                        .put("status", session.status)
                        .put("completedSetCount", session.completedSetCount)
                        .put("completedExerciseCount", session.completedExerciseCount)
                        .put("skippedExerciseCount", session.skippedExerciseCount)
                        .put("totalVolumeKg", session.totalVolumeKg)
                        .put("estimatedCalories", session.estimatedCalories),
                ).put(
                    "sessionExercises",
                    JSONArray(
                        sessionExercises.map { exercise ->
                            JSONObject()
                                .put("id", exercise.id)
                                .put("exerciseId", exercise.exerciseId)
                                .put("exerciseName", exercise.exerciseName)
                                .put("orderIndex", exercise.orderIndex)
                                .put("status", exercise.status)
                                .put("wasReplaced", exercise.wasReplaced)
                        },
                    ),
                ).put(
                    "setRecords",
                    JSONArray(
                        setRecords.map { setRecord ->
                            JSONObject()
                                .put("id", setRecord.id)
                                .put("sessionExerciseId", setRecord.sessionExerciseId)
                                .put("setIndex", setRecord.setIndex)
                                .put("status", setRecord.status)
                                .put("actualReps", setRecord.actualReps)
                                .put("actualDurationSeconds", setRecord.actualDurationSeconds)
                                .put("actualWeightKg", setRecord.actualWeightKg)
                                .put("rpe", setRecord.rpe)
                        },
                    ),
                ).put(
                    "personalRecords",
                    JSONArray(
                        personalRecords.map { record ->
                            JSONObject()
                                .put("exerciseId", record.exerciseId)
                                .put("exerciseName", record.exerciseName)
                                .put("reason", record.reason)
                                .put("valueLabel", record.valueLabel)
                        },
                    ),
                )
        }
    }
