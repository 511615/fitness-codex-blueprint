package com.example.workoutapp.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.charset.StandardCharsets

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {
    @get:Rule
    val helper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDatabase::class.java,
            emptyList(),
            FrameworkSQLiteOpenHelperFactory(),
        )

    @Test
    fun migrate8To11_preservesBetaBaselineDataAndAddsFoodTables() {
        helper.createDatabase(TEST_DB, 8).use { database ->
            createSchemaFromCurrentExport(database)
            seedBaselineData(database)
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            11,
            true,
            AppDatabase.MIGRATION_8_9,
            AppDatabase.MIGRATION_9_10,
            AppDatabase.MIGRATION_10_11,
        ).use { migratedDb ->
            assertSingleString(
                database = migratedDb,
                query = "SELECT nickname FROM user_profile WHERE id = 1",
                expected = "Beta Alex",
            )
            assertSingleInt(
                database = migratedDb,
                query = "SELECT mealsPerDay FROM nutrition_profile WHERE id = 1",
                expected = 4,
            )
            assertSingleInt(
                database = migratedDb,
                query = "SELECT COUNT(*) FROM weekly_plans",
                expected = 1,
            )
            assertSingleInt(
                database = migratedDb,
                query = "SELECT COUNT(*) FROM workout_sessions",
                expected = 1,
            )
            assertSingleInt(
                database = migratedDb,
                query = "SELECT COUNT(*) FROM sync_queue_items",
                expected = 1,
            )
            assertSingleInt(
                database = migratedDb,
                query = "SELECT COUNT(*) FROM export_jobs",
                expected = 1,
            )
            assertSingleInt(
                database = migratedDb,
                query = "SELECT COUNT(*) FROM foods",
                expected = 0,
            )
            assertSingleInt(
                database = migratedDb,
                query = "SELECT COUNT(*) FROM saved_meals",
                expected = 0,
            )
            assertSingleString(
                database = migratedDb,
                query = "SELECT tags FROM foods LIMIT 1",
                expected = "",
                allowEmptyResult = true,
            )
        }
    }

    private fun createSchemaFromCurrentExport(database: SupportSQLiteDatabase) {
        val schemaJson =
            InstrumentationRegistry.getInstrumentation().context.assets
                .open("com.example.workoutapp.core.database.AppDatabase/9.json")
                .bufferedReader(StandardCharsets.UTF_8)
                .use { reader -> reader.readText() }
        val root = JSONObject(schemaJson).getJSONObject("database")
        val entities = root.getJSONArray("entities")

        for (index in 0 until entities.length()) {
            val entity = entities.getJSONObject(index)
            val tableName = entity.getString("tableName")
            database.execSQL(entity.getString("createSql").replace("`${'$'}{TABLE_NAME}`", "`$tableName`"))

            val indices = entity.getJSONArray("indices")
            for (indexPosition in 0 until indices.length()) {
                val indexJson = indices.getJSONObject(indexPosition)
                database.execSQL(indexJson.getString("createSql").replace("`${'$'}{TABLE_NAME}`", "`$tableName`"))
            }
        }
    }

    private fun seedBaselineData(database: SupportSQLiteDatabase) {
        database.execSQL(
            """
            INSERT INTO user_profile (
                id, nickname, gender, age, heightCm, weightKg, trainingGoal, trainingLevel,
                trainingDaysPerWeek, sessionDurationMinutes, trainingScene, availableEquipment,
                equipmentNotes, dietTags, dietNotes, onboardingCompletedAtEpochMillis
            ) VALUES (
                1, 'Beta Alex', 'PREFER_NOT_TO_SAY', 29, 178, 74, 'BUILD_MUSCLE', 'INTERMEDIATE',
                4, 60, 'HYBRID', 'DUMBBELLS,BENCH', '', 'HIGH_PROTEIN', '', 1712000000000
            )
            """.trimIndent(),
        )
        database.execSQL(
            """
            INSERT INTO nutrition_profile (
                id, mealsPerDay, diningMode, cookingEffort, avoidanceNotes, updatedAtEpochMillis
            ) VALUES (
                1, 4, 'MIXED', 'MEDIUM', '', 1712000000100
            )
            """.trimIndent(),
        )
        database.execSQL(
            """
            INSERT INTO weekly_plans (id, weekStartDate, createdAtEpochMillis, updatedAtEpochMillis)
            VALUES (1, '2026-04-06', 1712000000200, 1712000000200)
            """.trimIndent(),
        )
        database.execSQL(
            """
            INSERT INTO plan_days (planId, dayOfWeek)
            VALUES (1, 'MONDAY')
            """.trimIndent(),
        )
        database.execSQL(
            """
            INSERT INTO workout_sessions (
                id, sourceDayOfWeek, startedAtEpochMillis, completedAtEpochMillis, abandonedAtEpochMillis,
                status, currentExerciseIndex, completedSetCount, completedExerciseCount, skippedExerciseCount,
                totalVolumeKg, estimatedCalories
            ) VALUES (
                1, 'MONDAY', 1712001000000, 1712004600000, NULL,
                'COMPLETED', 0, 12, 4, 0, 5400.0, 320.0
            )
            """.trimIndent(),
        )
        database.execSQL(
            """
            INSERT INTO sync_queue_items (
                id, entityType, entityId, syncState, attemptCount, queuedAtEpochMillis, updatedAtEpochMillis, lastErrorMessage
            ) VALUES (
                1, 'PROFILE', 'profile', 'SUCCESS', 1, 1712005000000, 1712005000500, NULL
            )
            """.trimIndent(),
        )
        database.execSQL(
            """
            INSERT INTO export_jobs (
                id, fileName, destinationUri, requestedAtEpochMillis, completedAtEpochMillis, status, errorMessage
            ) VALUES (
                1, 'fitness-codex-beta-export.json', 'content://exports/beta.json', 1712006000000,
                1712006000500, 'SUCCEEDED', NULL
            )
            """.trimIndent(),
        )
    }

    private fun assertSingleInt(
        database: SupportSQLiteDatabase,
        query: String,
        expected: Int,
    ) {
        database.query(query).use { cursor ->
            check(cursor.moveToFirst())
            check(cursor.getInt(0) == expected)
        }
    }

    private fun assertSingleString(
        database: SupportSQLiteDatabase,
        query: String,
        expected: String,
        allowEmptyResult: Boolean = false,
    ) {
        database.query(query).use { cursor ->
            if (!cursor.moveToFirst()) {
                check(allowEmptyResult)
                return
            }
            check(cursor.getString(0) == expected)
        }
    }

    private companion object {
        const val TEST_DB = "beta-migration-test"
    }
}
