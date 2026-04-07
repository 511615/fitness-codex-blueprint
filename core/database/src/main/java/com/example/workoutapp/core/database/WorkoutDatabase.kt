package com.example.workoutapp.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "workout_sessions",
    indices = [Index(value = ["status"])],
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceDayOfWeek: String?,
    val startedAtEpochMillis: Long,
    val completedAtEpochMillis: Long? = null,
    val abandonedAtEpochMillis: Long? = null,
    val status: String,
    val currentExerciseIndex: Int = 0,
    val completedSetCount: Int? = null,
    val completedExerciseCount: Int? = null,
    val skippedExerciseCount: Int? = null,
    val totalVolumeKg: Double? = null,
    val estimatedCalories: Double? = null,
)

@Entity(
    tableName = "session_exercises",
    indices = [Index(value = ["sessionId", "orderIndex"]), Index(value = ["exerciseId"])],
)
data class SessionExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val exerciseId: String,
    val exerciseName: String,
    val exerciseShortDescription: String,
    val orderIndex: Int,
    val sourcePlanExerciseId: Long? = null,
    val sourceWeekPlanId: Long? = null,
    val sourceDayOfWeek: String? = null,
    val setCount: Int,
    val targetType: String,
    val targetReps: Int?,
    val targetDurationSeconds: Int?,
    val weightKg: Double?,
    val restSeconds: Int?,
    val notes: String,
    val warmUpSets: Int,
    val progressiveOverload: Boolean,
    val status: String,
    val wasReplaced: Boolean = false,
)

@Entity(
    tableName = "set_records",
    indices = [Index(value = ["sessionExerciseId", "setIndex"])],
)
data class SetRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionExerciseId: Long,
    val setIndex: Int,
    val targetType: String,
    val targetReps: Int?,
    val targetDurationSeconds: Int?,
    val targetWeightKg: Double?,
    val actualReps: Int? = null,
    val actualDurationSeconds: Int? = null,
    val actualWeightKg: Double? = null,
    val status: String,
    val notes: String,
    val rpe: Int? = null,
    val isExtraSet: Boolean = false,
    val isWarmUpSet: Boolean = false,
)

@Entity(
    tableName = "rest_timer_records",
    indices = [Index(value = ["sessionId", "isActive"])],
)
data class RestTimerRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val sessionExerciseId: Long,
    val sourceSetRecordId: Long? = null,
    val durationSeconds: Int,
    val startedAtEpochMillis: Long,
    val endsAtEpochMillis: Long,
    val stoppedAtEpochMillis: Long? = null,
    val isActive: Boolean = true,
)

@Entity(
    tableName = "personal_record_candidates",
    indices = [Index(value = ["sessionId"])],
)
data class PersonalRecordCandidateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val exerciseId: String,
    val exerciseName: String,
    val reason: String,
    val valueLabel: String,
)

data class ExercisePersonalBestProjection(
    val maxWeightKg: Double?,
    val maxReps: Int?,
    val maxDurationSeconds: Int?,
)

@Dao
interface WorkoutSessionDao {
    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY completedAtEpochMillis DESC, id DESC")
    fun observeCompletedSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY completedAtEpochMillis DESC, id DESC")
    suspend fun getCompletedSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS' ORDER BY startedAtEpochMillis DESC LIMIT 1")
    fun observeActiveSession(): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS' ORDER BY startedAtEpochMillis DESC LIMIT 1")
    suspend fun getActiveSession(): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    fun observeSession(sessionId: Long): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSession(sessionId: Long): WorkoutSessionEntity?

    @Insert
    suspend fun insert(entity: WorkoutSessionEntity): Long

    @Update
    suspend fun update(entity: WorkoutSessionEntity)
}

@Dao
interface SessionExerciseDao {
    @Query("SELECT * FROM session_exercises ORDER BY sessionId ASC, orderIndex ASC, id ASC")
    fun observeAllExercises(): Flow<List<SessionExerciseEntity>>

    @Query("SELECT * FROM session_exercises ORDER BY sessionId ASC, orderIndex ASC, id ASC")
    suspend fun getAllExercises(): List<SessionExerciseEntity>

    @Query("SELECT * FROM session_exercises WHERE sessionId = :sessionId ORDER BY orderIndex ASC, id ASC")
    fun observeExercisesForSession(sessionId: Long): Flow<List<SessionExerciseEntity>>

    @Query("SELECT * FROM session_exercises WHERE sessionId = :sessionId ORDER BY orderIndex ASC, id ASC")
    suspend fun getExercisesForSession(sessionId: Long): List<SessionExerciseEntity>

    @Query("SELECT * FROM session_exercises WHERE id = :sessionExerciseId LIMIT 1")
    suspend fun getSessionExercise(sessionExerciseId: Long): SessionExerciseEntity?

    @Insert
    suspend fun insertAll(entities: List<SessionExerciseEntity>): List<Long>

    @Update
    suspend fun update(entity: SessionExerciseEntity)

    @Update
    suspend fun updateAll(entities: List<SessionExerciseEntity>)
}

@Dao
interface SetRecordDao {
    @Query("SELECT * FROM set_records ORDER BY sessionExerciseId ASC, setIndex ASC, id ASC")
    fun observeAllSetRecords(): Flow<List<SetRecordEntity>>

    @Query("SELECT * FROM set_records ORDER BY sessionExerciseId ASC, setIndex ASC, id ASC")
    suspend fun getAllSetRecords(): List<SetRecordEntity>

    @Query(
        """
        SELECT sr.* FROM set_records sr
        INNER JOIN session_exercises se ON sr.sessionExerciseId = se.id
        WHERE se.sessionId = :sessionId
        ORDER BY se.orderIndex ASC, sr.setIndex ASC, sr.id ASC
        """,
    )
    fun observeSetRecordsForSession(sessionId: Long): Flow<List<SetRecordEntity>>

    @Query(
        """
        SELECT sr.* FROM set_records sr
        INNER JOIN session_exercises se ON sr.sessionExerciseId = se.id
        WHERE se.sessionId = :sessionId
        ORDER BY se.orderIndex ASC, sr.setIndex ASC, sr.id ASC
        """,
    )
    suspend fun getSetRecordsForSession(sessionId: Long): List<SetRecordEntity>

    @Query("SELECT * FROM set_records WHERE sessionExerciseId = :sessionExerciseId ORDER BY setIndex ASC, id ASC")
    suspend fun getSetRecordsForExercise(sessionExerciseId: Long): List<SetRecordEntity>

    @Query("SELECT * FROM set_records WHERE id = :setRecordId LIMIT 1")
    suspend fun getSetRecord(setRecordId: Long): SetRecordEntity?

    @Insert
    suspend fun insertAll(entities: List<SetRecordEntity>): List<Long>

    @Insert
    suspend fun insert(entity: SetRecordEntity): Long

    @Update
    suspend fun update(entity: SetRecordEntity)

    @Update
    suspend fun updateAll(entities: List<SetRecordEntity>)

    @Query(
        """
        SELECT
            MAX(sr.actualWeightKg) AS maxWeightKg,
            MAX(sr.actualReps) AS maxReps,
            MAX(sr.actualDurationSeconds) AS maxDurationSeconds
        FROM set_records sr
        INNER JOIN session_exercises se ON sr.sessionExerciseId = se.id
        INNER JOIN workout_sessions ws ON se.sessionId = ws.id
        WHERE se.exerciseId = :exerciseId
            AND ws.status = 'COMPLETED'
            AND ws.id != :sessionId
            AND sr.status = 'COMPLETED'
        """,
    )
    suspend fun getPersonalBest(
        exerciseId: String,
        sessionId: Long,
    ): ExercisePersonalBestProjection
}

@Dao
interface RestTimerRecordDao {
    @Query("SELECT * FROM rest_timer_records WHERE sessionId = :sessionId AND isActive = 1 ORDER BY id DESC LIMIT 1")
    fun observeActiveTimer(sessionId: Long): Flow<RestTimerRecordEntity?>

    @Query("SELECT * FROM rest_timer_records WHERE sessionId = :sessionId AND isActive = 1 ORDER BY id DESC LIMIT 1")
    suspend fun getActiveTimer(sessionId: Long): RestTimerRecordEntity?

    @Insert
    suspend fun insert(entity: RestTimerRecordEntity): Long

    @Update
    suspend fun update(entity: RestTimerRecordEntity)
}

@Dao
interface PersonalRecordCandidateDao {
    @Query("SELECT * FROM personal_record_candidates ORDER BY id DESC")
    fun observeAll(): Flow<List<PersonalRecordCandidateEntity>>

    @Query("SELECT * FROM personal_record_candidates ORDER BY id DESC")
    suspend fun getAll(): List<PersonalRecordCandidateEntity>

    @Query("SELECT * FROM personal_record_candidates WHERE sessionId = :sessionId ORDER BY id ASC")
    fun observeForSession(sessionId: Long): Flow<List<PersonalRecordCandidateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PersonalRecordCandidateEntity>)

    @Query("DELETE FROM personal_record_candidates WHERE sessionId = :sessionId")
    suspend fun deleteForSession(sessionId: Long)
}
