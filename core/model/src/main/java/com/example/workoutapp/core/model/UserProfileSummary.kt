package com.example.workoutapp.core.model

import androidx.annotation.StringRes
import com.example.workoutapp.core.common.R

data class InitialRecommendationSummary(
    val displayName: String,
    val goal: TrainingGoal,
    val level: TrainingLevel,
    val scene: TrainingScene,
    val trainingDaysPerWeek: Int,
    val sessionDurationMinutes: Int,
    val hasEquipment: Boolean,
)

fun UserProfile.toInitialRecommendationSummary(): InitialRecommendationSummary =
    InitialRecommendationSummary(
        displayName = displayName,
        goal = goalProfile.trainingGoal,
        level = goalProfile.trainingLevel,
        scene = goalProfile.trainingScene,
        trainingDaysPerWeek = goalProfile.trainingDaysPerWeek,
        sessionDurationMinutes = goalProfile.sessionDurationMinutes,
        hasEquipment = equipmentProfile.availableEquipment.isNotEmpty(),
    )

@get:StringRes
val TrainingGoal.labelRes: Int
    get() =
        when (this) {
            TrainingGoal.BUILD_MUSCLE -> R.string.label_training_goal_build_muscle
            TrainingGoal.LOSE_FAT -> R.string.label_training_goal_lose_fat
            TrainingGoal.TONING -> R.string.label_training_goal_toning
            TrainingGoal.PERFORMANCE -> R.string.label_training_goal_performance
            TrainingGoal.MAINTAIN -> R.string.label_training_goal_maintain
        }

@get:StringRes
val TrainingLevel.labelRes: Int
    get() =
        when (this) {
            TrainingLevel.BEGINNER -> R.string.label_training_level_beginner
            TrainingLevel.INTERMEDIATE -> R.string.label_training_level_intermediate
            TrainingLevel.ADVANCED -> R.string.label_training_level_advanced
        }

@get:StringRes
val TrainingScene.labelRes: Int
    get() =
        when (this) {
            TrainingScene.GYM -> R.string.label_training_scene_gym
            TrainingScene.HOME -> R.string.label_training_scene_home
            TrainingScene.HYBRID -> R.string.label_training_scene_hybrid
        }

@get:StringRes
val Gender.labelRes: Int
    get() =
        when (this) {
            Gender.FEMALE -> R.string.label_gender_female
            Gender.MALE -> R.string.label_gender_male
            Gender.NON_BINARY -> R.string.label_gender_non_binary
            Gender.PREFER_NOT_TO_SAY -> R.string.label_gender_prefer_not_to_say
        }

@get:StringRes
val EquipmentOption.labelRes: Int
    get() =
        when (this) {
            EquipmentOption.DUMBBELLS -> R.string.label_equipment_dumbbells
            EquipmentOption.RESISTANCE_BANDS -> R.string.label_equipment_resistance_bands
            EquipmentOption.BENCH -> R.string.label_equipment_bench
            EquipmentOption.BARBELL -> R.string.label_equipment_barbell
            EquipmentOption.CARDIO_MACHINE -> R.string.label_equipment_cardio_machine
        }

@get:StringRes
val DietTag.labelRes: Int
    get() =
        when (this) {
            DietTag.HIGH_PROTEIN -> R.string.label_diet_high_protein
            DietTag.VEGETARIAN -> R.string.label_diet_vegetarian
            DietTag.LOW_CARB -> R.string.label_diet_low_carb
            DietTag.LACTOSE_FREE -> R.string.label_diet_lactose_free
            DietTag.NO_BEEF -> R.string.label_diet_no_beef
        }

@get:StringRes
val DiningMode.labelRes: Int
    get() =
        when (this) {
            DiningMode.HOME -> R.string.label_dining_mode_home
            DiningMode.EAT_OUT -> R.string.label_dining_mode_eat_out
            DiningMode.MIXED -> R.string.label_dining_mode_mixed
        }

@get:StringRes
val CookingEffort.labelRes: Int
    get() =
        when (this) {
            CookingEffort.LOW -> R.string.label_cooking_effort_low
            CookingEffort.MEDIUM -> R.string.label_cooking_effort_medium
            CookingEffort.HIGH -> R.string.label_cooking_effort_high
        }
