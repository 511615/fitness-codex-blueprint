package com.example.workoutapp.core.database

import com.example.workoutapp.core.model.BodyMetrics
import com.example.workoutapp.core.model.DietPreference
import com.example.workoutapp.core.model.DietTag
import com.example.workoutapp.core.model.EquipmentOption
import com.example.workoutapp.core.model.EquipmentProfile
import com.example.workoutapp.core.model.Gender
import com.example.workoutapp.core.model.GoalProfile
import com.example.workoutapp.core.model.SyncEntityType
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.UserProfile
import com.example.workoutapp.core.model.UserProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock

class UserProfileRoomRepository(
    private val userProfileDao: UserProfileDao,
    private val syncQueueDao: SyncQueueDao? = null,
    private val clock: Clock = Clock.systemDefaultZone(),
) : UserProfileRepository {
    override val userProfile: Flow<UserProfile?> =
        userProfileDao.observeUserProfile()
            .map { entity -> entity?.toDomainModel() }

    override suspend fun saveUserProfile(userProfile: UserProfile) {
        userProfileDao.upsertUserProfile(userProfile.toEntity())
        syncQueueDao?.enqueue(
            entityType = SyncEntityType.PROFILE,
            entityId = USER_PROFILE_ID.toString(),
            nowEpochMillis = clock.instant().toEpochMilli(),
        )
    }

    override suspend fun clearUserProfile() {
        userProfileDao.clearUserProfile()
    }
}

internal fun UserProfileEntity.toDomainModel(): UserProfile =
    UserProfile(
        nickname = nickname,
        bodyMetrics =
            BodyMetrics(
                age = age,
                heightCm = heightCm,
                weightKg = weightKg,
                gender = gender?.let(Gender::valueOf),
            ),
        goalProfile =
            GoalProfile(
                trainingGoal = TrainingGoal.valueOf(trainingGoal),
                trainingLevel = TrainingLevel.valueOf(trainingLevel),
                trainingDaysPerWeek = trainingDaysPerWeek,
                sessionDurationMinutes = sessionDurationMinutes,
                trainingScene = TrainingScene.valueOf(trainingScene),
            ),
        equipmentProfile =
            EquipmentProfile(
                availableEquipment = availableEquipment.decodeEnumSet(EquipmentOption::valueOf),
                notes = equipmentNotes,
            ),
        dietPreference =
            DietPreference(
                tags = dietTags.decodeEnumSet(DietTag::valueOf),
                notes = dietNotes,
            ),
        onboardingCompletedAtEpochMillis = onboardingCompletedAtEpochMillis,
    )

private fun UserProfile.toEntity(): UserProfileEntity =
    UserProfileEntity(
        nickname = nickname,
        gender = bodyMetrics.gender?.name,
        age = bodyMetrics.age,
        heightCm = bodyMetrics.heightCm,
        weightKg = bodyMetrics.weightKg,
        trainingGoal = goalProfile.trainingGoal.name,
        trainingLevel = goalProfile.trainingLevel.name,
        trainingDaysPerWeek = goalProfile.trainingDaysPerWeek,
        sessionDurationMinutes = goalProfile.sessionDurationMinutes,
        trainingScene = goalProfile.trainingScene.name,
        availableEquipment = equipmentProfile.availableEquipment.encodeEnumSet(),
        equipmentNotes = equipmentProfile.notes,
        dietTags = dietPreference.tags.encodeEnumSet(),
        dietNotes = dietPreference.notes,
        onboardingCompletedAtEpochMillis = onboardingCompletedAtEpochMillis,
    )
