package com.example.workoutapp.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.workoutapp.core.common.error.AppError
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.datastore.LanguagePreferencesRepository
import com.example.workoutapp.core.designsystem.component.AppContentState
import com.example.workoutapp.core.designsystem.component.AppEmptyState
import com.example.workoutapp.core.designsystem.component.AppErrorState
import com.example.workoutapp.core.designsystem.component.AppLoadingState
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.AppLanguage
import com.example.workoutapp.core.model.NutritionProfile
import com.example.workoutapp.core.model.NutritionRepository
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.UserProfileRepository
import com.example.workoutapp.core.model.labelRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ProfileUiState {
    data object Loading : ProfileUiState

    data object Empty : ProfileUiState

    data class Error(val error: AppError) : ProfileUiState

    data class Content(
        val displayName: String,
        val trainingGoal: TrainingGoal,
        val trainingScene: TrainingScene,
        val appLanguage: AppLanguage,
        val nutritionProfile: NutritionProfile,
    ) : ProfileUiState
}

@HiltViewModel
class ProfileViewModel
    @Inject
    constructor(
        private val languagePreferencesRepository: LanguagePreferencesRepository,
        userProfileRepository: UserProfileRepository,
        nutritionRepository: NutritionRepository,
    ) : ViewModel() {
        val uiState: StateFlow<ProfileUiState> =
            combine(
                userProfileRepository.userProfile,
                languagePreferencesRepository.appLanguage,
                nutritionRepository.observeNutritionProfile(),
            ) { profile, appLanguage, nutritionProfile ->
                when (profile) {
                    null -> ProfileUiState.Empty
                    else ->
                        ProfileUiState.Content(
                            displayName = profile.displayName,
                            trainingGoal = profile.goalProfile.trainingGoal,
                            trainingScene = profile.goalProfile.trainingScene,
                            appLanguage = appLanguage,
                            nutritionProfile = nutritionProfile ?: NutritionProfile(),
                        )
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ProfileUiState.Loading,
            )

        fun onLanguageSelected(appLanguage: AppLanguage) {
            viewModelScope.launch {
                languagePreferencesRepository.setAppLanguage(appLanguage)
            }
        }
    }

@Composable
fun ProfileRoute(
    viewModel: ProfileViewModel,
    onOpenNutrition: () -> Unit,
    onOpenDataAndDevice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileScreen(
        uiState = uiState,
        onLanguageSelected = viewModel::onLanguageSelected,
        onOpenNutrition = onOpenNutrition,
        onOpenDataAndDevice = onOpenDataAndDevice,
        modifier = modifier,
    )
}

@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onLanguageSelected: (AppLanguage) -> Unit,
    onOpenNutrition: () -> Unit,
    onOpenDataAndDevice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        ProfileUiState.Loading -> AppLoadingState(modifier = modifier, label = stringResource(R.string.profile_loading))
        ProfileUiState.Empty ->
            AppEmptyState(
                title = UiText.StringResource(R.string.profile_empty_title),
                message = UiText.StringResource(R.string.profile_empty_message),
                modifier = modifier,
            )

        is ProfileUiState.Error -> AppErrorState(error = uiState.error, modifier = modifier)
        is ProfileUiState.Content ->
            AppContentState(modifier = modifier) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp)
                                .padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                    ) {
                        Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = stringResource(R.string.profile_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ElevatedCard {
                            Column(
                                modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                            ) {
                                Text(
                                    text =
                                        stringResource(
                                            R.string.profile_item_display_name,
                                            uiState.displayName.ifBlank {
                                                stringResource(R.string.profile_default_name)
                                            },
                                        ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text =
                                        stringResource(
                                            R.string.profile_item_goal,
                                            stringResource(uiState.trainingGoal.labelRes),
                                        ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text =
                                        stringResource(
                                            R.string.profile_item_scene,
                                            stringResource(uiState.trainingScene.labelRes),
                                        ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        ElevatedCard {
                            Column(
                                modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_nutrition_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text =
                                        stringResource(
                                            R.string.profile_nutrition_tags,
                                            uiState.nutritionProfile.dietTags.summaryLabel(),
                                        ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text =
                                        stringResource(
                                            R.string.profile_nutrition_schedule,
                                            uiState.nutritionProfile.mealsPerDay,
                                            stringResource(uiState.nutritionProfile.diningMode.labelRes),
                                            stringResource(uiState.nutritionProfile.cookingEffort.labelRes),
                                        ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = onOpenNutrition,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.profile_nutrition_action))
                                }
                            }
                        }
                        ElevatedCard {
                            Column(
                                modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_data_device_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(R.string.profile_data_device_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = onOpenDataAndDevice,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.profile_data_device_action))
                                }
                            }
                        }
                        ElevatedCard {
                            Column(
                                modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_language_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(R.string.profile_language_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm)) {
                                    LanguageButton(
                                        selected = uiState.appLanguage == AppLanguage.ZH_CN,
                                        label = stringResource(R.string.profile_language_zh),
                                        onClick = { onLanguageSelected(AppLanguage.ZH_CN) },
                                    )
                                    LanguageButton(
                                        selected = uiState.appLanguage == AppLanguage.EN,
                                        label = stringResource(R.string.profile_language_en),
                                        onClick = { onLanguageSelected(AppLanguage.EN) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
    }
}

@Composable
private fun LanguageButton(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    if (selected) {
        Button(onClick = onClick) {
            Text(label)
        }
    } else {
        OutlinedButton(onClick = onClick) {
            Text(label)
        }
    }
}

@Composable
private fun Set<com.example.workoutapp.core.model.DietTag>.summaryLabel(): String {
    if (isEmpty()) {
        return stringResource(R.string.profile_nutrition_none)
    }
    val labels =
        buildList {
            for (tag in this@summaryLabel) {
                add(stringResource(tag.labelRes))
            }
        }
    return labels.joinToString(" / ")
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    WorkoutThemeHost.AppTheme {
        ProfileScreen(
            uiState =
                ProfileUiState.Content(
                    displayName = "Lin",
                    trainingGoal = TrainingGoal.BUILD_MUSCLE,
                    trainingScene = TrainingScene.HOME,
                    appLanguage = AppLanguage.ZH_CN,
                    nutritionProfile = NutritionProfile(),
                ),
            onLanguageSelected = {},
            onOpenNutrition = {},
            onOpenDataAndDevice = {},
        )
    }
}
