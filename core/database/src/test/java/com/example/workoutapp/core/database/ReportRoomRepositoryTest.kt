package com.example.workoutapp.core.database

import com.example.workoutapp.core.model.BodyMetrics
import com.example.workoutapp.core.model.DietPreference
import com.example.workoutapp.core.model.EquipmentProfile
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseTrendMetric
import com.example.workoutapp.core.model.GoalProfile
import com.example.workoutapp.core.model.ReportTimeRange
import com.example.workoutapp.core.model.SessionExerciseStatus
import com.example.workoutapp.core.model.SetRecordStatus
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.UserProfile
import com.example.workoutapp.core.model.WorkoutSessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

class ReportRoomRepositoryTest {
    private val zoneId = ZoneId.of("Asia/Shanghai")
    private val clock =
        Clock.fixed(
            LocalDate.of(2026, 4, 9).atStartOfDay(zoneId).toInstant(),
            zoneId,
        )

    @Test
    fun `buildWeeklySummary uses completed training days instead of workout count`() {
        val summary = buildWeeklySummary(sampleSource(), ReportTimeRange.CURRENT_WEEK, clock)

        assertEquals(2, summary.completedTrainingDays)
        assertEquals(4, summary.targetTrainingDays)
        assertEquals(0.5f, summary.completionRate)
        assertEquals(8_100L, summary.totalDurationSeconds)
        assertEquals(675.0, summary.totalVolumeKg, 0.0)
        assertEquals(2, summary.longestStreakDays)
        assertEquals(3, summary.personalRecordCount)
        assertEquals(3, summary.totalWorkoutCount)
        assertEquals(7, summary.activeDays.size)
    }

    @Test
    fun `buildMonthlySummary aggregates active weeks and body weight change`() {
        val summary = buildMonthlySummary(sampleSource(), ReportTimeRange.CURRENT_MONTH, clock)

        assertEquals(4, summary.totalWorkoutCount)
        assertEquals(3, summary.activeDays)
        assertEquals(2, summary.activeWeeks)
        assertEquals(11_700L, summary.totalDurationSeconds)
        assertEquals(975.0, summary.totalVolumeKg, 0.0)
        assertEquals(3, summary.personalRecordCount)
        assertEquals(-1.2, summary.bodyWeightChangeKg ?: 0.0, 0.0)
    }

    @Test
    fun `buildExerciseTrends selects top 3 exercises and metric by available data`() {
        val trends = buildExerciseTrends(sampleSource(), ReportTimeRange.LAST_4_WEEKS, clock)

        assertEquals(listOf("squat", "push_up", "plank"), trends.map { it.exerciseId.value })
        assertEquals(ExerciseTrendMetric.WEIGHT_KG, trends[0].metric)
        assertEquals(listOf(60.0, 65.0, 70.0), trends[0].points.map { it.value })
        assertEquals(ExerciseTrendMetric.REPS, trends[1].metric)
        assertEquals(listOf(12.0, 15.0), trends[1].points.map { it.value })
        assertEquals(ExerciseTrendMetric.DURATION_SECONDS, trends[2].metric)
        assertEquals(listOf(45.0), trends[2].points.map { it.value })
    }

    @Test
    fun `buildReportDayDetail aggregates multiple completed sessions in same day`() {
        val detail = buildReportDayDetail(sampleSource(), LocalDate.of(2026, 4, 7), clock)

        requireNotNull(detail)
        assertEquals(2, detail.completedWorkoutCount)
        assertEquals(3, detail.completedExerciseCount)
        assertEquals(4, detail.totalExerciseCount)
        assertEquals(1, detail.skippedExerciseCount)
        assertEquals(3, detail.completedSetCount)
        assertEquals(4_500L, detail.totalDurationSeconds)
        assertEquals(350.0, detail.totalVolumeKg, 0.0)
        assertEquals(
            listOf("Plank", "Push-Up", "Squat", "Walking Lunge"),
            detail.exercises.map { it.exerciseName },
        )
        assertEquals(
            SessionExerciseStatus.SKIPPED,
            detail.exercises.first { it.exerciseId == ExerciseId("lunge") }.status,
        )
    }

    @Test
    fun `buildPersonalRecords filters by range and sorts newest first`() {
        val records = buildPersonalRecords(sampleSource(), ReportTimeRange.CURRENT_MONTH, clock)

        assertEquals(
            listOf(LocalDate.of(2026, 4, 7), LocalDate.of(2026, 4, 7), LocalDate.of(2026, 4, 6)),
            records.map { it.achievedAt },
        )
        assertEquals(listOf("squat", "push_up", "squat"), records.map { it.exerciseId.value })
    }

    @Test
    fun `buildReportDayDetail returns null when no completed session exists on date`() {
        val detail = buildReportDayDetail(sampleSource(), LocalDate.of(2026, 4, 9), clock)

        assertNull(detail)
    }

    private fun sampleSource(): ReportSource =
        ReportSource(
            sessions =
                listOf(
                    session(id = 1L, date = LocalDate.of(2026, 4, 1), startHour = 7, durationMinutes = 60),
                    session(id = 2L, date = LocalDate.of(2026, 4, 6), startHour = 7, durationMinutes = 60),
                    session(id = 3L, date = LocalDate.of(2026, 4, 7), startHour = 7, durationMinutes = 30),
                    session(id = 4L, date = LocalDate.of(2026, 4, 7), startHour = 18, durationMinutes = 45),
                ),
            exercises =
                listOf(
                    completedExercise(id = 11L, sessionId = 1L, exerciseId = "squat", exerciseName = "Squat"),
                    completedExercise(id = 21L, sessionId = 2L, exerciseId = "squat", exerciseName = "Squat"),
                    completedExercise(id = 22L, sessionId = 2L, exerciseId = "push_up", exerciseName = "Push-Up"),
                    completedExercise(id = 31L, sessionId = 3L, exerciseId = "squat", exerciseName = "Squat"),
                    completedExercise(id = 41L, sessionId = 4L, exerciseId = "push_up", exerciseName = "Push-Up"),
                    completedExercise(
                        id = 42L,
                        sessionId = 4L,
                        exerciseId = "plank",
                        exerciseName = "Plank",
                        targetType = "DURATION_SECONDS",
                    ),
                    skippedExercise(id = 43L, sessionId = 4L, exerciseId = "lunge", exerciseName = "Walking Lunge"),
                ),
            setRecords =
                listOf(
                    completedRepSet(id = 101L, sessionExerciseId = 11L, reps = 5, weightKg = 60.0),
                    completedRepSet(id = 201L, sessionExerciseId = 21L, reps = 5, weightKg = 65.0),
                    completedRepSet(id = 202L, sessionExerciseId = 22L, reps = 12, weightKg = null),
                    completedRepSet(id = 301L, sessionExerciseId = 31L, reps = 5, weightKg = 70.0),
                    completedRepSet(id = 401L, sessionExerciseId = 41L, reps = 15, weightKg = null),
                    completedDurationSet(id = 402L, sessionExerciseId = 42L, durationSeconds = 45),
                    plannedRepSet(id = 403L, sessionExerciseId = 43L, reps = 12),
                ),
            personalRecords =
                listOf(
                    personalRecord(id = 1L, sessionId = 2L, exerciseId = "squat", exerciseName = "Squat"),
                    personalRecord(id = 2L, sessionId = 3L, exerciseId = "squat", exerciseName = "Squat"),
                    personalRecord(id = 3L, sessionId = 4L, exerciseId = "push_up", exerciseName = "Push-Up"),
                ),
            userProfile = sampleUserProfile(),
            bodyWeightEntries =
                listOf(
                    bodyWeightEntry(id = 1L, date = LocalDate.of(2026, 4, 1), weightKg = 70.0),
                    bodyWeightEntry(id = 2L, date = LocalDate.of(2026, 4, 8), weightKg = 68.8),
                ),
        )

    private fun sampleUserProfile(): UserProfile =
        UserProfile(
            nickname = "Alex",
            bodyMetrics =
                BodyMetrics(
                    age = 28,
                    heightCm = 178,
                    weightKg = 70,
                ),
            goalProfile =
                GoalProfile(
                    trainingGoal = TrainingGoal.BUILD_MUSCLE,
                    trainingLevel = TrainingLevel.INTERMEDIATE,
                    trainingDaysPerWeek = 4,
                    sessionDurationMinutes = 60,
                    trainingScene = TrainingScene.GYM,
                ),
            equipmentProfile = EquipmentProfile(),
            dietPreference = DietPreference(),
            onboardingCompletedAtEpochMillis = epochAtStartOfDay(LocalDate.of(2026, 4, 1)),
        )

    private fun session(
        id: Long,
        date: LocalDate,
        startHour: Int,
        durationMinutes: Long,
    ): WorkoutSessionEntity {
        val start = date.atTime(startHour, 0).atZone(zoneId).toInstant().toEpochMilli()
        val end = start + (durationMinutes * 60_000L)
        return WorkoutSessionEntity(
            id = id,
            sourceDayOfWeek = date.dayOfWeek.name,
            startedAtEpochMillis = start,
            completedAtEpochMillis = end,
            status = WorkoutSessionStatus.COMPLETED.name,
        )
    }

    private fun completedExercise(
        id: Long,
        sessionId: Long,
        exerciseId: String,
        exerciseName: String,
        targetType: String = "REPS",
    ): SessionExerciseEntity =
        SessionExerciseEntity(
            id = id,
            sessionId = sessionId,
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            exerciseShortDescription = "$exerciseName description",
            orderIndex = 0,
            setCount = 1,
            targetType = targetType,
            targetReps = if (targetType == "REPS") 10 else null,
            targetDurationSeconds = if (targetType == "DURATION_SECONDS") 45 else null,
            weightKg = null,
            restSeconds = 60,
            notes = "",
            warmUpSets = 0,
            progressiveOverload = false,
            status = SessionExerciseStatus.COMPLETED.name,
        )

    private fun skippedExercise(
        id: Long,
        sessionId: Long,
        exerciseId: String,
        exerciseName: String,
    ): SessionExerciseEntity =
        SessionExerciseEntity(
            id = id,
            sessionId = sessionId,
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            exerciseShortDescription = "$exerciseName description",
            orderIndex = 2,
            setCount = 1,
            targetType = "REPS",
            targetReps = 12,
            targetDurationSeconds = null,
            weightKg = null,
            restSeconds = 60,
            notes = "",
            warmUpSets = 0,
            progressiveOverload = false,
            status = SessionExerciseStatus.SKIPPED.name,
        )

    private fun completedRepSet(
        id: Long,
        sessionExerciseId: Long,
        reps: Int,
        weightKg: Double?,
    ): SetRecordEntity =
        SetRecordEntity(
            id = id,
            sessionExerciseId = sessionExerciseId,
            setIndex = 0,
            targetType = "REPS",
            targetReps = reps,
            targetDurationSeconds = null,
            targetWeightKg = weightKg,
            actualReps = reps,
            actualDurationSeconds = null,
            actualWeightKg = weightKg,
            status = SetRecordStatus.COMPLETED.name,
            notes = "",
        )

    private fun plannedRepSet(
        id: Long,
        sessionExerciseId: Long,
        reps: Int,
    ): SetRecordEntity =
        SetRecordEntity(
            id = id,
            sessionExerciseId = sessionExerciseId,
            setIndex = 0,
            targetType = "REPS",
            targetReps = reps,
            targetDurationSeconds = null,
            targetWeightKg = null,
            actualReps = null,
            actualDurationSeconds = null,
            actualWeightKg = null,
            status = SetRecordStatus.PLANNED.name,
            notes = "",
        )

    private fun completedDurationSet(
        id: Long,
        sessionExerciseId: Long,
        durationSeconds: Int,
    ): SetRecordEntity =
        SetRecordEntity(
            id = id,
            sessionExerciseId = sessionExerciseId,
            setIndex = 0,
            targetType = "DURATION_SECONDS",
            targetReps = null,
            targetDurationSeconds = durationSeconds,
            targetWeightKg = null,
            actualReps = null,
            actualDurationSeconds = durationSeconds,
            actualWeightKg = null,
            status = SetRecordStatus.COMPLETED.name,
            notes = "",
        )

    private fun personalRecord(
        id: Long,
        sessionId: Long,
        exerciseId: String,
        exerciseName: String,
    ): PersonalRecordCandidateEntity =
        PersonalRecordCandidateEntity(
            id = id,
            sessionId = sessionId,
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            reason = "New best",
            valueLabel = "demo",
        )

    private fun bodyWeightEntry(
        id: Long,
        date: LocalDate,
        weightKg: Double,
    ): BodyWeightEntryEntity =
        BodyWeightEntryEntity(
            id = id,
            recordedAtEpochMillis = epochAtStartOfDay(date),
            weightKg = weightKg,
        )

    private fun epochAtStartOfDay(date: LocalDate): Long = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
}
