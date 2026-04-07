package com.example.workoutapp.core.model

enum class Gender {
    FEMALE,
    MALE,
    NON_BINARY,
    PREFER_NOT_TO_SAY,
}

enum class TrainingGoal {
    BUILD_MUSCLE,
    LOSE_FAT,
    TONING,
    PERFORMANCE,
    MAINTAIN,
}

enum class TrainingLevel {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED,
}

enum class TrainingScene {
    GYM,
    HOME,
    HYBRID,
}

enum class EquipmentOption {
    DUMBBELLS,
    RESISTANCE_BANDS,
    BENCH,
    BARBELL,
    CARDIO_MACHINE,
}

enum class DietTag {
    HIGH_PROTEIN,
    VEGETARIAN,
    LOW_CARB,
    LACTOSE_FREE,
    NO_BEEF,
}

enum class OnboardingStep {
    GOAL,
    BODY_INFO,
    TRAINING_PROFILE,
    EQUIPMENT,
    DIET_PREFERENCE,
    SUMMARY,
}

data class BodyMetrics(
    val age: Int,
    val heightCm: Int,
    val weightKg: Int,
    val gender: Gender? = null,
)

data class GoalProfile(
    val trainingGoal: TrainingGoal,
    val trainingLevel: TrainingLevel,
    val trainingDaysPerWeek: Int,
    val sessionDurationMinutes: Int,
    val trainingScene: TrainingScene,
)

data class EquipmentProfile(
    val availableEquipment: Set<EquipmentOption> = emptySet(),
    val notes: String = "",
)

data class DietPreference(
    val tags: Set<DietTag> = emptySet(),
    val notes: String = "",
)

data class UserProfile(
    val nickname: String? = null,
    val bodyMetrics: BodyMetrics,
    val goalProfile: GoalProfile,
    val equipmentProfile: EquipmentProfile,
    val dietPreference: DietPreference,
    val onboardingCompletedAtEpochMillis: Long,
) {
    val displayName: String
        get() = nickname?.takeIf { it.isNotBlank() }.orEmpty()
}

data class OnboardingDraft(
    val currentStep: OnboardingStep = OnboardingStep.GOAL,
    val nickname: String = "",
    val gender: Gender? = null,
    val age: Int? = null,
    val heightCm: Int? = null,
    val weightKg: Int? = null,
    val trainingGoal: TrainingGoal? = null,
    val trainingLevel: TrainingLevel? = null,
    val trainingDaysPerWeek: Int? = null,
    val sessionDurationMinutes: Int? = null,
    val trainingScene: TrainingScene? = null,
    val availableEquipment: Set<EquipmentOption> = emptySet(),
    val equipmentNotes: String = "",
    val dietTags: Set<DietTag> = emptySet(),
    val dietNotes: String = "",
) {
    val hasMeaningfulData: Boolean
        get() =
            nickname.isNotBlank() ||
                gender != null ||
                age != null ||
                heightCm != null ||
                weightKg != null ||
                trainingGoal != null ||
                trainingLevel != null ||
                trainingDaysPerWeek != null ||
                sessionDurationMinutes != null ||
                trainingScene != null ||
                availableEquipment.isNotEmpty() ||
                equipmentNotes.isNotBlank() ||
                dietTags.isNotEmpty() ||
                dietNotes.isNotBlank()
}

fun OnboardingDraft.toUserProfile(completedAtEpochMillis: Long): UserProfile =
    UserProfile(
        nickname = nickname.takeIf { it.isNotBlank() },
        bodyMetrics =
            BodyMetrics(
                age = age ?: error("Age is required"),
                heightCm = heightCm ?: error("Height is required"),
                weightKg = weightKg ?: error("Weight is required"),
                gender = gender,
            ),
        goalProfile =
            GoalProfile(
                trainingGoal = trainingGoal ?: error("Goal is required"),
                trainingLevel = trainingLevel ?: error("Training level is required"),
                trainingDaysPerWeek = trainingDaysPerWeek ?: error("Training days are required"),
                sessionDurationMinutes = sessionDurationMinutes ?: error("Session duration is required"),
                trainingScene = trainingScene ?: error("Training scene is required"),
            ),
        equipmentProfile =
            EquipmentProfile(
                availableEquipment = availableEquipment,
                notes = equipmentNotes,
            ),
        dietPreference =
            DietPreference(
                tags = dietTags,
                notes = dietNotes,
            ),
        onboardingCompletedAtEpochMillis = completedAtEpochMillis,
    )
