package com.example.workoutapp.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.workoutapp.core.model.DietTag
import com.example.workoutapp.core.model.EquipmentOption
import com.example.workoutapp.core.model.Gender
import com.example.workoutapp.core.model.OnboardingDraft
import com.example.workoutapp.core.model.OnboardingDraftRepository
import com.example.workoutapp.core.model.OnboardingStep
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.onboardingDraftStore by preferencesDataStore(name = "onboarding_draft")

class OnboardingDraftDataStoreRepository(
    private val context: Context,
) : OnboardingDraftRepository {
    override val onboardingDraft: Flow<OnboardingDraft?> =
        context.onboardingDraftStore.data.map { preferences ->
            preferences.toOnboardingDraft()
        }

    override suspend fun saveDraft(draft: OnboardingDraft) {
        context.onboardingDraftStore.edit { preferences ->
            preferences[OnboardingDraftKeys.currentStep] = draft.currentStep.name
            preferences[OnboardingDraftKeys.nickname] = draft.nickname
            preferences[OnboardingDraftKeys.gender] = draft.gender?.name ?: ""
            draft.age.putOrRemove(preferences, OnboardingDraftKeys.age)
            draft.heightCm.putOrRemove(preferences, OnboardingDraftKeys.heightCm)
            draft.weightKg.putOrRemove(preferences, OnboardingDraftKeys.weightKg)
            preferences[OnboardingDraftKeys.trainingGoal] = draft.trainingGoal?.name ?: ""
            preferences[OnboardingDraftKeys.trainingLevel] = draft.trainingLevel?.name ?: ""
            draft.trainingDaysPerWeek.putOrRemove(preferences, OnboardingDraftKeys.trainingDaysPerWeek)
            draft.sessionDurationMinutes.putOrRemove(preferences, OnboardingDraftKeys.sessionDurationMinutes)
            preferences[OnboardingDraftKeys.trainingScene] = draft.trainingScene?.name ?: ""
            preferences[OnboardingDraftKeys.availableEquipment] = draft.availableEquipment.mapTo(mutableSetOf()) { it.name }
            preferences[OnboardingDraftKeys.equipmentNotes] = draft.equipmentNotes
            preferences[OnboardingDraftKeys.dietTags] = draft.dietTags.mapTo(mutableSetOf()) { it.name }
            preferences[OnboardingDraftKeys.dietNotes] = draft.dietNotes
        }
    }

    override suspend fun clearDraft() {
        context.onboardingDraftStore.edit { preferences ->
            preferences.clear()
        }
    }
}

private object OnboardingDraftKeys {
    val currentStep = stringPreferencesKey("current_step")
    val nickname = stringPreferencesKey("nickname")
    val gender = stringPreferencesKey("gender")
    val age = intPreferencesKey("age")
    val heightCm = intPreferencesKey("height_cm")
    val weightKg = intPreferencesKey("weight_kg")
    val trainingGoal = stringPreferencesKey("training_goal")
    val trainingLevel = stringPreferencesKey("training_level")
    val trainingDaysPerWeek = intPreferencesKey("training_days_per_week")
    val sessionDurationMinutes = intPreferencesKey("session_duration_minutes")
    val trainingScene = stringPreferencesKey("training_scene")
    val availableEquipment = stringSetPreferencesKey("available_equipment")
    val equipmentNotes = stringPreferencesKey("equipment_notes")
    val dietTags = stringSetPreferencesKey("diet_tags")
    val dietNotes = stringPreferencesKey("diet_notes")
}

private fun Preferences.toOnboardingDraft(): OnboardingDraft? {
    val draft =
        OnboardingDraft(
            currentStep =
                this[OnboardingDraftKeys.currentStep]
                    ?.let(OnboardingStep::valueOf)
                    ?: OnboardingStep.GOAL,
            nickname = this[OnboardingDraftKeys.nickname].orEmpty(),
            gender =
                this[OnboardingDraftKeys.gender]
                    ?.takeIf { it.isNotBlank() }
                    ?.let(Gender::valueOf),
            age = this[OnboardingDraftKeys.age],
            heightCm = this[OnboardingDraftKeys.heightCm],
            weightKg = this[OnboardingDraftKeys.weightKg],
            trainingGoal =
                this[OnboardingDraftKeys.trainingGoal]
                    ?.takeIf { it.isNotBlank() }
                    ?.let(TrainingGoal::valueOf),
            trainingLevel =
                this[OnboardingDraftKeys.trainingLevel]
                    ?.takeIf { it.isNotBlank() }
                    ?.let(TrainingLevel::valueOf),
            trainingDaysPerWeek = this[OnboardingDraftKeys.trainingDaysPerWeek],
            sessionDurationMinutes = this[OnboardingDraftKeys.sessionDurationMinutes],
            trainingScene =
                this[OnboardingDraftKeys.trainingScene]
                    ?.takeIf { it.isNotBlank() }
                    ?.let(TrainingScene::valueOf),
            availableEquipment =
                this[OnboardingDraftKeys.availableEquipment]
                    ?.map(EquipmentOption::valueOf)
                    ?.toSet()
                    ?: emptySet(),
            equipmentNotes = this[OnboardingDraftKeys.equipmentNotes].orEmpty(),
            dietTags =
                this[OnboardingDraftKeys.dietTags]
                    ?.map(DietTag::valueOf)
                    ?.toSet()
                    ?: emptySet(),
            dietNotes = this[OnboardingDraftKeys.dietNotes].orEmpty(),
        )

    return draft.takeIf { it.hasMeaningfulData }
}

private fun Int?.putOrRemove(
    preferences: MutablePreferences,
    key: Preferences.Key<Int>,
) {
    if (this == null) {
        preferences.remove(key)
    } else {
        preferences[key] = this
    }
}
