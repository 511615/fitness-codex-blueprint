package com.example.workoutapp.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.workoutapp.core.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface ThemePreferencesRepository {
    val themePreference: Flow<ThemePreference>

    suspend fun setThemePreference(themePreference: ThemePreference)
}

private val Context.themeDataStore by preferencesDataStore(name = "theme_preferences")

class DefaultThemePreferencesRepository(
    private val context: Context,
) : ThemePreferencesRepository {
    override val themePreference: Flow<ThemePreference> =
        context.themeDataStore.data.map { preferences -> preferences.toThemePreference() }

    override suspend fun setThemePreference(themePreference: ThemePreference) {
        context.themeDataStore.edit { preferences ->
            preferences[ThemeKeys.themePreference] = themePreference.name
        }
    }
}

private object ThemeKeys {
    val themePreference = stringPreferencesKey("theme_preference")
}

private fun Preferences.toThemePreference(): ThemePreference {
    val storedValue = this[ThemeKeys.themePreference]
    return ThemePreference.entries.firstOrNull { it.name == storedValue } ?: ThemePreference.SYSTEM
}
