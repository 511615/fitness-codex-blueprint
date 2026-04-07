package com.example.workoutapp.core.model

@JvmInline
value class ExerciseId(val value: String)

enum class MuscleGroup {
    CHEST,
    BACK,
    SHOULDERS,
    BICEPS,
    TRICEPS,
    QUADS,
    HAMSTRINGS,
    GLUTES,
    CALVES,
    CORE,
    FULL_BODY,
}

enum class EquipmentType {
    BODYWEIGHT,
    DUMBBELL,
    BARBELL,
    KETTLEBELL,
    RESISTANCE_BAND,
    MACHINE,
    CABLE,
    BENCH,
    PULL_UP_BAR,
    CARDIO_MACHINE,
}

enum class ExerciseDifficulty {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED,
}

enum class ExercisePattern {
    PUSH,
    PULL,
    SQUAT,
    HINGE,
    LUNGE,
    CARRY,
    ROTATION,
    ISOLATION,
    CARDIO,
    MOBILITY,
}

enum class TrainingSceneTag {
    GYM,
    HOME,
    HYBRID,
}

enum class ExerciseTag {
    COMPOUND,
    ISOLATION,
    UNILATERAL,
    CORE_STABILITY,
    MOBILITY,
    LOW_IMPACT,
    STRENGTH,
    HYPERTROPHY,
    CONDITIONING,
    BEGINNER_FRIENDLY,
    ACTIVATION,
    POWER,
}

data class ExerciseMedia(
    val imageAssetName: String? = null,
    val animationAssetName: String? = null,
    val videoUrl: String? = null,
    val placeholderLabel: String = "",
)

data class ExerciseAlternative(
    val exerciseId: ExerciseId,
    val name: String,
    val reason: String,
)

data class ExerciseDefaultRecommendation(
    val sets: Int,
    val reps: String,
    val restSeconds: Int,
)

data class Exercise(
    val id: ExerciseId,
    val name: String,
    val aliases: List<String> = emptyList(),
    val shortDescription: String,
    val primaryMuscleGroups: List<MuscleGroup>,
    val secondaryMuscleGroups: List<MuscleGroup> = emptyList(),
    val equipmentTypes: List<EquipmentType>,
    val difficulty: ExerciseDifficulty,
    val pattern: ExercisePattern,
    val trainingScenes: List<TrainingSceneTag>,
    val tags: List<ExerciseTag> = emptyList(),
    val media: ExerciseMedia = ExerciseMedia(),
    val steps: List<String>,
    val breathing: String,
    val commonMistakes: List<String>,
    val defaultRecommendation: ExerciseDefaultRecommendation,
    val alternatives: List<ExerciseAlternative> = emptyList(),
    val isFavorite: Boolean = false,
    val lastUsedAtEpochMillis: Long? = null,
)

data class ExerciseFilter(
    val muscleGroups: Set<MuscleGroup> = emptySet(),
    val equipmentTypes: Set<EquipmentType> = emptySet(),
    val difficulties: Set<ExerciseDifficulty> = emptySet(),
    val patterns: Set<ExercisePattern> = emptySet(),
    val trainingScenes: Set<TrainingSceneTag> = emptySet(),
    val favoritesOnly: Boolean = false,
)

enum class ExerciseSortOrder {
    NAME,
    FAVORITES_FIRST,
    RECENTLY_USED,
}

data class ExerciseQuery(
    val keyword: String = "",
    val filter: ExerciseFilter = ExerciseFilter(),
    val sortOrder: ExerciseSortOrder = ExerciseSortOrder.NAME,
)

data class RecentExercise(
    val exerciseId: ExerciseId,
    val name: String,
    val lastUsedAtEpochMillis: Long,
)
