package com.example.workoutapp

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.workoutapp.core.model.AppLanguage
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val viewModel: MainActivityViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        applyInitialLanguage()
        super.onCreate(savedInstanceState)
        setContent {
            val uiState = viewModel.uiState.collectAsStateWithLifecycle()
            androidx.compose.runtime.LaunchedEffect(uiState.value.appLanguage) {
                AppCompatDelegate.setApplicationLocales(
                    when (uiState.value.appLanguage) {
                        AppLanguage.ZH_CN -> LocaleListCompat.forLanguageTags("zh-CN")
                        AppLanguage.EN -> LocaleListCompat.forLanguageTags("en")
                    },
                )
            }
            WorkoutApp(viewModel = viewModel)
        }
    }

    private fun applyInitialLanguage() {
        val prefs = getSharedPreferences("language_preferences_mirror", MODE_PRIVATE)
        val storedValue = prefs.getString("app_language", null)
        val appLanguage = AppLanguage.entries.firstOrNull { it.name == storedValue } ?: AppLanguage.ZH_CN
        AppCompatDelegate.setApplicationLocales(
            when (appLanguage) {
                AppLanguage.ZH_CN -> LocaleListCompat.forLanguageTags("zh-CN")
                AppLanguage.EN -> LocaleListCompat.forLanguageTags("en")
            },
        )
    }
}
