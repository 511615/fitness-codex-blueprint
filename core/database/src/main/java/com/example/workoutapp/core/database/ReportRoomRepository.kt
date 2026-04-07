package com.example.workoutapp.core.database

import androidx.room.withTransaction
import com.example.workoutapp.core.model.BodyWeightEntry
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseTrend
import com.example.workoutapp.core.model.ExerciseTrendMetric
import com.example.workoutapp.core.model.ExerciseTrendPoint
import com.example.workoutapp.core.model.MonthlySummary
import com.example.workoutapp.core.model.PersonalRecord
import com.example.workoutapp.core.model.ReportDayDetail
import com.example.workoutapp.core.model.ReportDayExerciseDetail
import com.example.workoutapp.core.model.ReportDayOverview
import com.example.workoutapp.core.model.ReportHighlight
import com.example.workoutapp.core.model.ReportRepository
import com.example.workoutapp.core.model.ReportTimeRange
import com.example.workoutapp.core.model.SessionExerciseStatus
import com.example.workoutapp.core.model.SetRecordStatus
import com.example.workoutapp.core.model.SyncEntityType
import com.example.workoutapp.core.model.UserProfile
import com.example.workoutapp.core.model.WeeklySummary
import com.example.workoutapp.core.model.WorkoutSessionId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.min

class ReportRoomRepository(
    private val database: AppDatabase,
    private val syncQueueDao: SyncQueueDao? = null,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ReportRepository {
    private val seedMutex = Mutex()
    private val zoneId: ZoneId = clock.zone

    private val sourceFlow: Flow<ReportSource> =
        flow {
            ensureWeightSeeded()
            val trainingFlow =
                combine(
                    database.workoutSessionDao().observeCompletedSessions(),
                    database.sessionExerciseDao().observeAllExercises(),
                    database.setRecordDao().observeAllSetRecords(),
                    database.personalRecordCandidateDao().observeAll(),
                    database.userProfileDao().observeUserProfile(),
                ) { sessions, exercises, setRecords, personalRecords, userProfile ->
                    TrainingSource(
                        sessions = sessions,
                        exercises = exercises,
                        setRecords = setRecords,
                        personalRecords = personalRecords,
                        userProfile = userProfile?.toDomainModel(),
                    )
                }
            emitAll(
                combine(
                    trainingFlow,
                    database.bodyWeightEntryDao().observeAll(),
                ) { trainingSource, bodyWeightEntries ->
                    ReportSource(
                        sessions = trainingSource.sessions,
                        exercises = trainingSource.exercises,
                        setRecords = trainingSource.setRecords,
                        personalRecords = trainingSource.personalRecords,
                        userProfile = trainingSource.userProfile,
                        bodyWeightEntries = bodyWeightEntries,
                    )
                },
            )
        }

    override fun observeHighlights(): Flow<List<ReportHighlight>> =
        sourceFlow.map { source ->
            buildHighlights(
                weeklySummary = buildWeeklySummary(source, ReportTimeRange.CURRENT_WEEK, clock),
                monthlySummary = buildMonthlySummary(source, ReportTimeRange.CURRENT_MONTH, clock),
                bodyWeightEntries = source.filteredBodyWeightEntries(ReportTimeRange.LAST_12_WEEKS, clock),
                personalRecords = buildPersonalRecords(source, ReportTimeRange.LAST_4_WEEKS, clock),
            )
        }

    override fun observeWeeklySummary(range: ReportTimeRange): Flow<WeeklySummary> =
        sourceFlow.map { source -> buildWeeklySummary(source, range, clock) }

    override fun observeMonthlySummary(range: ReportTimeRange): Flow<MonthlySummary> =
        sourceFlow.map { source -> buildMonthlySummary(source, range, clock) }

    override fun observeExerciseTrends(range: ReportTimeRange): Flow<List<ExerciseTrend>> =
        sourceFlow.map { source -> buildExerciseTrends(source, range, clock) }

    override fun observeBodyWeightEntries(range: ReportTimeRange): Flow<List<BodyWeightEntry>> =
        sourceFlow.map { source -> source.filteredBodyWeightEntries(range, clock) }

    override fun observePersonalRecords(range: ReportTimeRange): Flow<List<PersonalRecord>> =
        sourceFlow.map { source -> buildPersonalRecords(source, range, clock) }

    override fun observeReportDayDetail(date: LocalDate): Flow<ReportDayDetail?> =
        sourceFlow.map { source -> buildReportDayDetail(source, date, clock) }

    override suspend fun addBodyWeightEntry(
        recordedAt: LocalDate,
        weightKg: Double,
    ): Long {
        val entryId =
            database.bodyWeightEntryDao().insert(
                BodyWeightEntryEntity(
                    recordedAtEpochMillis = recordedAt.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                    weightKg = weightKg,
                ),
            )
        syncQueueDao?.enqueue(
            entityType = SyncEntityType.BODY_WEIGHT,
            entityId = entryId.toString(),
            nowEpochMillis = clock.instant().toEpochMilli(),
        )
        return entryId
    }

    override suspend fun updateBodyWeightEntry(entry: BodyWeightEntry) {
        database.bodyWeightEntryDao().update(
            BodyWeightEntryEntity(
                id = entry.id,
                recordedAtEpochMillis = entry.recordedAt.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                weightKg = entry.weightKg,
            ),
        )
        syncQueueDao?.enqueue(
            entityType = SyncEntityType.BODY_WEIGHT,
            entityId = entry.id.toString(),
            nowEpochMillis = clock.instant().toEpochMilli(),
        )
    }

    private suspend fun ensureWeightSeeded() {
        seedMutex.withLock {
            if (database.bodyWeightEntryDao().count() > 0) {
                return
            }

            val profile = database.userProfileDao().getUserProfile() ?: return
            database.withTransaction {
                if (database.bodyWeightEntryDao().count() > 0) {
                    return@withTransaction
                }
                database.bodyWeightEntryDao().insert(
                    BodyWeightEntryEntity(
                        recordedAtEpochMillis = profile.onboardingCompletedAtEpochMillis,
                        weightKg = profile.weightKg.toDouble(),
                    ),
                )
            }
        }
    }
}

private data class TrainingSource(
    val sessions: List<WorkoutSessionEntity>,
    val exercises: List<SessionExerciseEntity>,
    val setRecords: List<SetRecordEntity>,
    val personalRecords: List<PersonalRecordCandidateEntity>,
    val userProfile: UserProfile?,
)

internal data class ReportSource(
    val sessions: List<WorkoutSessionEntity>,
    val exercises: List<SessionExerciseEntity>,
    val setRecords: List<SetRecordEntity>,
    val personalRecords: List<PersonalRecordCandidateEntity>,
    val userProfile: UserProfile?,
    val bodyWeightEntries: List<BodyWeightEntryEntity>,
)

internal data class CompletedWorkoutSnapshot(
    val session: WorkoutSessionEntity,
    val exercises: List<SessionExerciseEntity>,
    val setRecords: List<SetRecordEntity>,
    val personalRecords: List<PersonalRecordCandidateEntity>,
) {
    val durationSeconds: Long
        get() =
            (
                ((session.completedAtEpochMillis ?: session.startedAtEpochMillis) - session.startedAtEpochMillis) /
                    1000L
            ).coerceAtLeast(0L)

    val completedSetCount: Int
        get() = session.completedSetCount ?: setRecords.count { it.status == SetRecordStatus.COMPLETED.name }

    val completedExerciseCount: Int
        get() = session.completedExerciseCount ?: exercises.count { it.status == SessionExerciseStatus.COMPLETED.name }

    val totalExerciseCount: Int
        get() = exercises.size

    val skippedExerciseCount: Int
        get() = session.skippedExerciseCount ?: exercises.count { it.status == SessionExerciseStatus.SKIPPED.name }

    val totalVolumeKg: Double
        get() =
            session.totalVolumeKg
                ?: setRecords.sumOf { setRecord ->
                    (setRecord.actualWeightKg ?: 0.0) * (setRecord.actualReps ?: 0)
                }

    fun setRecordsFor(sessionExerciseId: Long): List<SetRecordEntity> =
        setRecords.filter { setRecord -> setRecord.sessionExerciseId == sessionExerciseId }
}

internal fun buildWeeklySummary(
    source: ReportSource,
    range: ReportTimeRange,
    clock: Clock,
): WeeklySummary {
    val window = resolveDateWindow(range, clock)
    val filteredSnapshots = source.filteredSnapshots(window, clock)
    val targetTrainingDays = source.userProfile?.goalProfile?.trainingDaysPerWeek ?: 0
    val completedTrainingDays = filteredSnapshots.distinctSessionDates(clock).size
    val totalDurationSeconds = filteredSnapshots.sumOf { snapshot -> snapshot.durationSeconds }
    val totalVolumeKg = filteredSnapshots.sumOf { snapshot -> snapshot.totalVolumeKg }.roundToSingleDecimalValue()

    return WeeklySummary(
        range = range,
        completedTrainingDays = completedTrainingDays,
        targetTrainingDays = targetTrainingDays,
        completionRate =
            if (targetTrainingDays > 0) {
                min(completedTrainingDays / targetTrainingDays.toFloat(), 1f)
            } else {
                0f
            },
        totalDurationSeconds = totalDurationSeconds,
        totalVolumeKg = totalVolumeKg,
        longestStreakDays = calculateLongestStreak(filteredSnapshots.distinctSessionDates(clock)),
        personalRecordCount = filteredSnapshots.sumOf { snapshot -> snapshot.personalRecords.size },
        totalWorkoutCount = filteredSnapshots.size,
        activeDays = buildDayOverviews(filteredSnapshots, window, clock),
        highlights =
            listOf(
                ReportHighlight(
                    title = "完成率",
                    value = "$completedTrainingDays / $targetTrainingDays 天",
                    subtitle = "按已完成训练天数统计",
                ),
                ReportHighlight(
                    title = "总训练量",
                    value = "${totalVolumeKg.formatNumber()} kg",
                    subtitle = "来自已完成组记录",
                ),
            ),
    )
}

internal fun buildMonthlySummary(
    source: ReportSource,
    range: ReportTimeRange,
    clock: Clock,
): MonthlySummary {
    val window = resolveDateWindow(range, clock)
    val filteredSnapshots = source.filteredSnapshots(window, clock)
    val activeDates = filteredSnapshots.distinctSessionDates(clock)
    val bodyWeightEntries = source.filteredBodyWeightEntries(range, clock)

    return MonthlySummary(
        range = range,
        totalWorkoutCount = filteredSnapshots.size,
        activeDays = activeDates.size,
        activeWeeks =
            activeDates
                .map { date -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
                .distinct()
                .size,
        totalDurationSeconds = filteredSnapshots.sumOf { snapshot -> snapshot.durationSeconds },
        totalVolumeKg = filteredSnapshots.sumOf { snapshot -> snapshot.totalVolumeKg }.roundToSingleDecimalValue(),
        personalRecordCount = filteredSnapshots.sumOf { snapshot -> snapshot.personalRecords.size },
        bodyWeightChangeKg =
            bodyWeightEntries
                .takeIf { entries -> entries.size >= 2 }
                ?.let { entries -> (entries.last().weightKg - entries.first().weightKg).roundToSingleDecimalValue() },
        highlights =
            listOf(
                ReportHighlight(
                    title = "训练次数",
                    value = "${filteredSnapshots.size} 次",
                    subtitle = "按已完成会话统计",
                ),
                ReportHighlight(
                    title = "活跃天数",
                    value = "${activeDates.size} 天",
                    subtitle = "本范围内完成训练的自然日",
                ),
            ),
    )
}

internal fun buildExerciseTrends(
    source: ReportSource,
    range: ReportTimeRange,
    clock: Clock,
): List<ExerciseTrend> {
    val window = resolveDateWindow(range, clock)
    val filteredSnapshots = source.filteredSnapshots(window, clock)
    val exerciseOccurrences =
        filteredSnapshots
            .flatMap { snapshot ->
                snapshot.exercises.map { exercise -> exercise to snapshot }
            }.filter { (exercise, snapshot) ->
                snapshot.setRecordsFor(exercise.id).any { setRecord -> setRecord.status == SetRecordStatus.COMPLETED.name }
            }

    val topExercises =
        exerciseOccurrences
            .groupBy { (exercise, _) -> exercise.exerciseId }
            .values
            .sortedByDescending { grouped -> grouped.size }
            .take(3)

    return topExercises.mapNotNull { grouped ->
        val exercise = grouped.first().first
        val allSetRecords =
            grouped.flatMap { (sessionExercise, snapshot) ->
                snapshot.setRecordsFor(sessionExercise.id)
                    .filter { setRecord -> setRecord.status == SetRecordStatus.COMPLETED.name }
            }
        val metric = resolveTrendMetric(allSetRecords)
        val points =
            grouped
                .groupBy { (_, snapshot) -> snapshot.sessionDate(clock) }
                .mapNotNull { (date, entries) ->
                    val setRecords =
                        entries.flatMap { (sessionExercise, snapshot) ->
                            snapshot.setRecordsFor(sessionExercise.id)
                                .filter { setRecord -> setRecord.status == SetRecordStatus.COMPLETED.name }
                        }
                    val value =
                        when (metric) {
                            ExerciseTrendMetric.WEIGHT_KG -> setRecords.maxOfOrNull { it.actualWeightKg ?: 0.0 }
                            ExerciseTrendMetric.REPS -> setRecords.maxOfOrNull { (it.actualReps ?: 0).toDouble() }
                            ExerciseTrendMetric.DURATION_SECONDS ->
                                setRecords.maxOfOrNull { (it.actualDurationSeconds ?: 0).toDouble() }
                        } ?: 0.0
                    if (value <= 0.0) {
                        null
                    } else {
                        ExerciseTrendPoint(date = date, value = value.roundToSingleDecimalValue())
                    }
                }.sortedBy(ExerciseTrendPoint::date)

        if (points.isEmpty()) {
            null
        } else {
            ExerciseTrend(
                exerciseId = ExerciseId(exercise.exerciseId),
                exerciseName = exercise.exerciseName,
                metric = metric,
                points = points,
            )
        }
    }
}

internal fun buildPersonalRecords(
    source: ReportSource,
    range: ReportTimeRange,
    clock: Clock,
): List<PersonalRecord> {
    val window = resolveDateWindow(range, clock)
    val sessionsById = source.sessions.associateBy(WorkoutSessionEntity::id)

    return source.personalRecords
        .mapNotNull { record ->
            val session = sessionsById[record.sessionId] ?: return@mapNotNull null
            val date = session.completedAtEpochMillis?.toLocalDate(clock.zone) ?: return@mapNotNull null
            if (!window.contains(date)) {
                return@mapNotNull null
            }
            PersonalRecord(
                id = record.id,
                sessionId = WorkoutSessionId(record.sessionId),
                achievedAt = date,
                exerciseId = ExerciseId(record.exerciseId),
                exerciseName = record.exerciseName,
                reason = record.reason,
                valueLabel = record.valueLabel,
            )
        }.sortedByDescending(PersonalRecord::achievedAt)
}

internal fun buildReportDayDetail(
    source: ReportSource,
    date: LocalDate,
    clock: Clock,
): ReportDayDetail? {
    val snapshots = source.snapshots().filter { snapshot -> snapshot.sessionDate(clock) == date }
    if (snapshots.isEmpty()) {
        return null
    }

    val exercises =
        snapshots
            .flatMap { snapshot ->
                snapshot.exercises.map { exercise ->
                    val setRecords = snapshot.setRecordsFor(exercise.id)
                    ReportDayExerciseDetail(
                        exerciseId = ExerciseId(exercise.exerciseId),
                        exerciseName = exercise.exerciseName,
                        status = SessionExerciseStatus.valueOf(exercise.status),
                        completedSetCount = setRecords.count { setRecord -> setRecord.status == SetRecordStatus.COMPLETED.name },
                        totalSetCount = setRecords.size,
                        skippedSetCount = if (exercise.status == SessionExerciseStatus.SKIPPED.name) 1 else 0,
                        totalVolumeKg =
                            setRecords.sumOf { setRecord ->
                                (setRecord.actualWeightKg ?: 0.0) * (setRecord.actualReps ?: 0)
                            }.roundToSingleDecimalValue(),
                    )
                }
            }.sortedBy(ReportDayExerciseDetail::exerciseName)

    return ReportDayDetail(
        date = date,
        completedWorkoutCount = snapshots.size,
        completedExerciseCount = snapshots.sumOf { snapshot -> snapshot.completedExerciseCount },
        totalExerciseCount = snapshots.sumOf { snapshot -> snapshot.totalExerciseCount },
        skippedExerciseCount = snapshots.sumOf { snapshot -> snapshot.skippedExerciseCount },
        completedSetCount = snapshots.sumOf { snapshot -> snapshot.completedSetCount },
        totalDurationSeconds = snapshots.sumOf { snapshot -> snapshot.durationSeconds },
        totalVolumeKg = snapshots.sumOf { snapshot -> snapshot.totalVolumeKg }.roundToSingleDecimalValue(),
        exercises = exercises,
    )
}

internal fun buildHighlights(
    weeklySummary: WeeklySummary,
    monthlySummary: MonthlySummary,
    bodyWeightEntries: List<BodyWeightEntry>,
    personalRecords: List<PersonalRecord>,
): List<ReportHighlight> {
    val latestWeight = bodyWeightEntries.lastOrNull()
    val previousWeight = bodyWeightEntries.dropLast(1).lastOrNull()
    val weightSubtitle =
        if (latestWeight != null && previousWeight != null) {
            val delta = (latestWeight.weightKg - previousWeight.weightKg).roundToSingleDecimalValue()
            if (delta > 0) {
                "较上一条 +${delta.formatNumber()} kg"
            } else {
                "较上一条 ${delta.formatNumber()} kg"
            }
        } else {
            "来自体重趋势记录"
        }

    return buildList {
        add(
            ReportHighlight(
                title = "本周完成率",
                value = "${weeklySummary.completedTrainingDays} / ${weeklySummary.targetTrainingDays} 天",
                subtitle = "已完成训练天数 / 目标训练天数",
            ),
        )
        add(
            ReportHighlight(
                title = "本月训练量",
                value = "${monthlySummary.totalVolumeKg.formatNumber()} kg",
                subtitle = "已完成训练 ${monthlySummary.totalWorkoutCount} 次",
            ),
        )
        add(
            if (latestWeight != null) {
                ReportHighlight(
                    title = "最近体重",
                    value = "${latestWeight.weightKg.formatNumber()} kg",
                    subtitle = weightSubtitle,
                )
            } else {
                ReportHighlight(
                    title = "PR 记录",
                    value = "${personalRecords.size} 条",
                    subtitle = "最近 4 周识别到的个人纪录",
                )
            },
        )
    }
}

internal fun resolveTrendMetric(setRecords: List<SetRecordEntity>): ExerciseTrendMetric =
    when {
        setRecords.any { setRecord -> (setRecord.actualWeightKg ?: 0.0) > 0.0 } -> ExerciseTrendMetric.WEIGHT_KG
        setRecords.any { setRecord -> (setRecord.actualReps ?: 0) > 0 } -> ExerciseTrendMetric.REPS
        else -> ExerciseTrendMetric.DURATION_SECONDS
    }

internal fun calculateLongestStreak(dates: List<LocalDate>): Int {
    if (dates.isEmpty()) {
        return 0
    }

    val sortedDates = dates.distinct().sorted()
    var longest = 1
    var current = 1
    for (index in 1 until sortedDates.size) {
        if (sortedDates[index - 1].plusDays(1) == sortedDates[index]) {
            current += 1
            longest = maxOf(longest, current)
        } else {
            current = 1
        }
    }
    return longest
}

internal fun buildDayOverviews(
    snapshots: List<CompletedWorkoutSnapshot>,
    window: DateWindow,
    clock: Clock,
): List<ReportDayOverview> =
    window.dates().map { date ->
        val dailySnapshots = snapshots.filter { snapshot -> snapshot.sessionDate(clock) == date }
        ReportDayOverview(
            date = date,
            completedWorkoutCount = dailySnapshots.size,
            completedExerciseCount = dailySnapshots.sumOf { snapshot -> snapshot.completedExerciseCount },
            totalExerciseCount = dailySnapshots.sumOf { snapshot -> snapshot.totalExerciseCount },
            skippedExerciseCount = dailySnapshots.sumOf { snapshot -> snapshot.skippedExerciseCount },
            totalDurationSeconds = dailySnapshots.sumOf { snapshot -> snapshot.durationSeconds },
            totalVolumeKg = dailySnapshots.sumOf { snapshot -> snapshot.totalVolumeKg }.roundToSingleDecimalValue(),
        )
    }

internal fun ReportSource.filteredBodyWeightEntries(
    range: ReportTimeRange,
    clock: Clock,
): List<BodyWeightEntry> {
    val window = resolveDateWindow(range, clock)
    return bodyWeightEntries
        .map { entity ->
            BodyWeightEntry(
                id = entity.id,
                recordedAt = entity.recordedAtEpochMillis.toLocalDate(clock.zone),
                weightKg = entity.weightKg.roundToSingleDecimalValue(),
            )
        }.filter { entry -> window.contains(entry.recordedAt) }
}

internal fun ReportSource.filteredSnapshots(
    window: DateWindow,
    clock: Clock,
): List<CompletedWorkoutSnapshot> {
    return snapshots().filter { snapshot -> window.contains(snapshot.sessionDate(clock)) }
}

internal fun ReportSource.snapshots(): List<CompletedWorkoutSnapshot> {
    val exercisesBySession = exercises.groupBy(SessionExerciseEntity::sessionId)
    val setRecordsByExercise = setRecords.groupBy(SetRecordEntity::sessionExerciseId)
    val personalRecordsBySession = personalRecords.groupBy(PersonalRecordCandidateEntity::sessionId)

    return sessions.map { session ->
        val sessionExercises = exercisesBySession[session.id].orEmpty()
        CompletedWorkoutSnapshot(
            session = session,
            exercises = sessionExercises,
            setRecords =
                sessionExercises.flatMap { exercise ->
                    setRecordsByExercise[exercise.id].orEmpty()
                },
            personalRecords = personalRecordsBySession[session.id].orEmpty(),
        )
    }
}

internal fun resolveDateWindow(
    range: ReportTimeRange,
    clock: Clock,
): DateWindow {
    val today = LocalDate.now(clock)
    return when (range) {
        ReportTimeRange.CURRENT_WEEK -> {
            val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            DateWindow(start = start, endInclusive = start.plusDays(6))
        }
        ReportTimeRange.LAST_4_WEEKS -> {
            val end = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            DateWindow(
                start = end.minusWeeks(3).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                endInclusive = end,
            )
        }
        ReportTimeRange.CURRENT_MONTH -> {
            val start = today.withDayOfMonth(1)
            DateWindow(start = start, endInclusive = today.with(TemporalAdjusters.lastDayOfMonth()))
        }
        ReportTimeRange.LAST_3_MONTHS -> {
            val start = today.minusMonths(2).withDayOfMonth(1)
            DateWindow(start = start, endInclusive = today.with(TemporalAdjusters.lastDayOfMonth()))
        }
        ReportTimeRange.LAST_12_WEEKS -> {
            val end = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            DateWindow(
                start = end.minusWeeks(11).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                endInclusive = end,
            )
        }
        ReportTimeRange.ALL_TIME -> DateWindow(start = LocalDate.MIN, endInclusive = LocalDate.MAX)
    }
}

internal data class DateWindow(
    val start: LocalDate,
    val endInclusive: LocalDate,
) {
    fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(endInclusive)

    fun dates(): List<LocalDate> =
        generateSequence(start) { current ->
            current.plusDays(1).takeIf { next -> !next.isAfter(endInclusive) }
        }.toList()
}

internal fun CompletedWorkoutSnapshot.sessionDate(clock: Clock): LocalDate =
    (session.completedAtEpochMillis ?: session.startedAtEpochMillis).toLocalDate(clock.zone)

internal fun List<CompletedWorkoutSnapshot>.distinctSessionDates(clock: Clock): List<LocalDate> =
    map { snapshot -> snapshot.sessionDate(clock) }
        .distinct()
        .sorted()

internal fun Long.toLocalDate(zoneId: ZoneId): LocalDate = Instant.ofEpochMilli(this).atZone(zoneId).toLocalDate()

internal fun Double.roundToSingleDecimalValue(): Double = kotlin.math.round(this * 10.0) / 10.0

internal fun Double.formatNumber(): String =
    if (this % 1.0 == 0.0) {
        toInt().toString()
    } else {
        "%.1f".format(this)
    }
