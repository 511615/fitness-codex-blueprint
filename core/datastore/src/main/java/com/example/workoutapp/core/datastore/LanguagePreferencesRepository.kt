package com.example.workoutapp.core.datastore

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.workoutapp.core.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface LanguagePreferencesRepository {
    val appLanguage: Flow<AppLanguage>

    suspend fun setAppLanguage(appLanguage: AppLanguage)
}

private val Context.languageDataStore by preferencesDataStore(name = "language_preferences")

class DefaultLanguagePreferencesRepository(
    private val context: Context,
) : LanguagePreferencesRepository {
    override val appLanguage: Flow<AppLanguage> =
        context.languageDataStore.data.map { preferences -> preferences.toAppLanguage() }

    override suspend fun setAppLanguage(appLanguage: AppLanguage) {
        context.languageDataStore.edit { preferences ->
            preferences[LanguageKeys.appLanguage] = appLanguage.name
        }
        context.getSharedPreferences("language_preferences_mirror", Context.MODE_PRIVATE).edit {
            putString("app_language", appLanguage.name)
        }
    }
}

private object LanguageKeys {
    val appLanguage = stringPreferencesKey("app_language")
}

private fun Preferences.toAppLanguage(): AppLanguage {
    val storedValue = this[LanguageKeys.appLanguage]
    return AppLanguage.entries.firstOrNull { it.name == storedValue } ?: AppLanguage.ZH_CN
}
