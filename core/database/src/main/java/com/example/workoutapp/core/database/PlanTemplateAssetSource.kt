package com.example.workoutapp.core.database

import android.content.Context
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.PlanDay
import com.example.workoutapp.core.model.PlanDayOfWeek
import com.example.workoutapp.core.model.PlanExercise
import com.example.workoutapp.core.model.PlanSetScheme
import com.example.workoutapp.core.model.PlanTargetType
import com.example.workoutapp.core.model.ProgramTemplate
import org.json.JSONObject
import java.nio.charset.StandardCharsets

internal fun loadBuiltInProgramTemplates(context: Context): List<ProgramTemplate> {
    val source =
        context.assets.open(PLAN_TEMPLATE_ASSET).use { input ->
            input.readBytes().toString(StandardCharsets.UTF_8)
        }
    val root = JSONObject(source)
    return root.getJSONArray("templates").toObjects().map { template ->
        ProgramTemplate(
            id = template.getLong("id"),
            name = template.getString("name"),
            description = template.getString("description"),
            createdAtEpochMillis = 0L,
            isBuiltIn = true,
            days =
                template.getJSONArray("days").toObjects().map { day ->
                    PlanDay(
                        dayOfWeek = PlanDayOfWeek.valueOf(day.getString("dayOfWeek")),
                        exercises =
                            day.optJSONArray("exercises")?.toObjects().orEmpty().mapIndexed { index, exercise ->
                                PlanExercise(
                                    id = 0L,
                                    exerciseId = ExerciseId(exercise.getString("exerciseId")),
                                    exerciseName = exercise.getString("exerciseName"),
                                    exerciseShortDescription = exercise.getString("exerciseShortDescription"),
                                    orderIndex = index,
                                    setScheme =
                                        PlanSetScheme(
                                            setCount = exercise.getInt("setCount"),
                                            targetType = PlanTargetType.valueOf(exercise.getString("targetType")),
                                            targetReps = exercise.optInt("targetReps").takeIf { exercise.has("targetReps") },
                                            targetDurationSeconds =
                                                exercise.optInt("targetDurationSeconds")
                                                    .takeIf { exercise.has("targetDurationSeconds") },
                                            weightKg = exercise.optDouble("weightKg").takeIf { exercise.has("weightKg") },
                                            restSeconds = exercise.optInt("restSeconds").takeIf { exercise.has("restSeconds") },
                                            notes = exercise.optString("notes"),
                                            warmUpSets = exercise.optInt("warmUpSets", 0),
                                            progressiveOverload = exercise.optBoolean("progressiveOverload", false),
                                        ),
                                )
                            },
                    )
                },
        )
    }
}

private fun org.json.JSONArray.toObjects(): List<JSONObject> =
    buildList(length()) {
        for (index in 0 until length()) {
            add(getJSONObject(index))
        }
    }

private const val PLAN_TEMPLATE_ASSET: String = "plan_template_seed.json"
