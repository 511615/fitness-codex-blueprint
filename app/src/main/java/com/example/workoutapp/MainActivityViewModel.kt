package com.example.workoutapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.datastore.LanguagePreferencesRepository
import com.example.workoutapp.core.datastore.ThemePreferencesRepository
import com.example.workoutapp.core.model.AppLanguage
import com.example.workoutapp.core.model.ThemePreference
import com.example.workoutapp.core.model.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface AppLaunchState {
    data object Loading : AppLaunchState

    data object Welcome : AppLaunchState

    data object Home : AppLaunchState
}

data class MainActivityUiState(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.ZH_CN,
    val launchState: AppLaunchState = AppLaunchState.Loading,
)

@HiltViewModel
class MainActivityViewModel
    @Inject
    constructor(
        languagePreferencesRepository: LanguagePreferencesRepository,
        themePreferencesRepository: ThemePreferencesRepository,
        userProfileRepository: UserProfileRepository,
    ) : ViewModel() {
        val uiState: StateFlow<MainActivityUiState> =
            combine(
                languagePreferencesRepository.appLanguage,
                themePreferencesRepository.themePreference,
                userProfileRepository.userProfile,
            ) { appLanguage, themePreference, userProfile ->
                MainActivityUiState(
                    appLanguage = appLanguage,
                    themePreference = themePreference,
                    launchState = if (userProfile == null) AppLaunchState.Welcome else AppLaunchState.Home,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = MainActivityUiState(),
            )
    }
