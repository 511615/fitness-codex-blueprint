package com.example.workoutapp.sync

import android.content.Context
import android.net.Uri
import com.example.workoutapp.core.database.AppDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExportDataWriter
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val database: AppDatabase,
        private val clock: Clock = Clock.systemDefaultZone(),
    ) {
        fun suggestedFileName(): String = "fitness-codex-beta-export-${LocalDate.now(clock)}.json"

        suspend fun write(destination: Uri): String =
            withContext(Dispatchers.IO) {
                val fileName = destination.lastPathSegment?.substringAfterLast('/') ?: suggestedFileName()
                val payload = buildExportPayload()
                context.contentResolver.openOutputStream(destination, "wt")?.use { outputStream ->
                    outputStream.write(payload.toString(2).toByteArray())
                } ?: error("Unable to open export destination.")
                fileName
            }

        private suspend fun buildExportPayload(): JSONObject {
            val profile = database.userProfileDao().getUserProfile()
            val nutrition = database.nutritionProfileDao().getNutritionProfile()
            val bodyWeightEntries = database.bodyWeightEntryDao().getAll()
            val completedSessions = database.workoutSessionDao().getCompletedSessions()
            val sessionExercises = database.sessionExerciseDao().getAllExercises()
            val setRecords = database.setRecordDao().getAllSetRecords()
            val queueItems = database.syncQueueDao().getProcessibleItems()

            return JSONObject()
                .put("generatedAtEpochMillis", clock.instant().toEpochMilli())
                .put("generatedAtDate", DateTimeFormatter.ISO_LOCAL_DATE.format(LocalDate.now(clock)))
                .put(
                    "profile",
                    if (profile == null) {
                        JSONObject.NULL
                    } else {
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
                    },
                ).put(
                    "nutritionProfile",
                    if (nutrition == null) {
                        JSONObject.NULL
                    } else {
                        JSONObject()
                            .put("mealsPerDay", nutrition.mealsPerDay)
                            .put("diningMode", nutrition.diningMode)
                            .put("cookingEffort", nutrition.cookingEffort)
                            .put("avoidanceNotes", nutrition.avoidanceNotes)
                            .put("updatedAtEpochMillis", nutrition.updatedAtEpochMillis)
                    },
                ).put(
                    "bodyWeightEntries",
                    JSONArray(
                        bodyWeightEntries.map { entry ->
                            JSONObject()
                                .put("id", entry.id)
                                .put("recordedAtEpochMillis", entry.recordedAtEpochMillis)
                                .put("weightKg", entry.weightKg)
                        },
                    ),
                ).put(
                    "completedWorkoutSessions",
                    JSONArray(
                        completedSessions.map { session ->
                            JSONObject()
                                .put("id", session.id)
                                .put("sourceDayOfWeek", session.sourceDayOfWeek)
                                .put("startedAtEpochMillis", session.startedAtEpochMillis)
                                .put("completedAtEpochMillis", session.completedAtEpochMillis)
                                .put("completedSetCount", session.completedSetCount)
                                .put("completedExerciseCount", session.completedExerciseCount)
                                .put("skippedExerciseCount", session.skippedExerciseCount)
                                .put("totalVolumeKg", session.totalVolumeKg)
                                .put("estimatedCalories", session.estimatedCalories)
                        },
                    ),
                ).put(
                    "sessionExercises",
                    JSONArray(
                        sessionExercises.map { exercise ->
                            JSONObject()
                                .put("id", exercise.id)
                                .put("sessionId", exercise.sessionId)
                                .put("exerciseId", exercise.exerciseId)
                                .put("exerciseName", exercise.exerciseName)
                                .put("orderIndex", exercise.orderIndex)
                                .put("status", exercise.status)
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
                        },
                    ),
                ).put(
                    "pendingSyncQueue",
                    JSONArray(
                        queueItems.map { item ->
                            JSONObject()
                                .put("id", item.id)
                                .put("entityType", item.entityType)
                                .put("entityId", item.entityId)
                                .put("syncState", item.syncState)
                                .put("attemptCount", item.attemptCount)
                                .put("lastErrorMessage", item.lastErrorMessage)
                        },
                    ),
                )
        }
    }
