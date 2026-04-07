package com.example.workoutapp.feature.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.common.error.AppError
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.model.NutritionOverview
import com.example.workoutapp.core.model.NutritionProfile
import com.example.workoutapp.core.model.NutritionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface NutritionUiState {
    data object Loading : NutritionUiState

    data object Empty : NutritionUiState

    data class Error(val error: AppError) : NutritionUiState

    data class Content(
        val overview: NutritionOverview,
        val isSaving: Boolean = false,
    ) : NutritionUiState
}

@HiltViewModel
class NutritionViewModel
    @Inject
    constructor(
        private val nutritionRepository: NutritionRepository,
    ) : ViewModel() {
        private val isSaving = MutableStateFlow(false)

        val uiState: StateFlow<NutritionUiState> =
            combine(
                nutritionRepository.observeNutritionOverview(),
                isSaving,
            ) { overview, saving ->
                when (overview) {
                    null -> NutritionUiState.Empty
                    else -> NutritionUiState.Content(overview = overview, isSaving = saving)
                }
            }.catch {
                emit(
                    NutritionUiState.Error(
                        AppError(
                            title = UiText.StringResource(R.string.nutrition_error_title),
                            message = UiText.StringResource(R.string.nutrition_error_message),
                        ),
                    ),
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = NutritionUiState.Loading,
            )

        fun saveProfile(profile: NutritionProfile) {
            viewModelScope.launch {
                isSaving.value = true
                runCatching {
                    nutritionRepository.updateNutritionProfile(profile)
                }
                isSaving.value = false
            }
        }
    }
