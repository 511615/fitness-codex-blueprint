package com.example.workoutapp.feature.onboarding

import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.common.text.resolve
import com.example.workoutapp.core.designsystem.component.AppContentState
import com.example.workoutapp.core.designsystem.component.AppLoadingState
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.DietTag
import com.example.workoutapp.core.model.EquipmentOption
import com.example.workoutapp.core.model.Gender
import com.example.workoutapp.core.model.InitialRecommendationSummary
import com.example.workoutapp.core.model.OnboardingDraft
import com.example.workoutapp.core.model.OnboardingStep
import com.example.workoutapp.core.model.TrainingGoal
import com.example.workoutapp.core.model.TrainingLevel
import com.example.workoutapp.core.model.TrainingScene
import com.example.workoutapp.core.model.labelRes

@Composable fun SplashScreen(modifier: Modifier = Modifier) = AppLoadingState(modifier, stringResource(R.string.onboarding_splash_loading))

@Composable
fun WelcomeRoute(
    viewModel: WelcomeViewModel,
    onNavigateToOnboarding: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.navigation.collect { onNavigateToOnboarding() } }
    WelcomeScreen(uiState, viewModel::onNicknameChanged, viewModel::startFresh, viewModel::resumeDraft, modifier)
}

@Composable
fun WelcomeScreen(
    uiState: WelcomeUiState,
    onNicknameChanged: (String) -> Unit,
    onStartFresh: () -> Unit,
    onResumeDraft: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.isLoading) return AppLoadingState(modifier, stringResource(R.string.onboarding_welcome_loading))
    AppContentState(modifier) {
        Container(
            stringResource(R.string.onboarding_welcome_badge),
            stringResource(R.string.onboarding_welcome_title),
            stringResource(R.string.onboarding_welcome_subtitle),
            stringResource(R.string.onboarding_welcome_helper),
        ) {
            Card(
                stringResource(R.string.onboarding_welcome_name_title),
                stringResource(R.string.onboarding_welcome_name_subtitle),
                stringResource(R.string.onboarding_optional),
            ) {
                AppField(
                    uiState.nickname,
                    onNicknameChanged,
                    stringResource(R.string.onboarding_display_name_label),
                    stringResource(R.string.onboarding_display_name_placeholder),
                )
            }
            if (uiState.hasRestorableDraft) {
                Card(
                    stringResource(R.string.onboarding_welcome_resume_title),
                    stringResource(R.string.onboarding_welcome_resume_subtitle),
                    stringResource(R.string.onboarding_restorable),
                ) {
                    Text(stringResource(R.string.onboarding_welcome_resume_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            PrimaryButton(
                stringResource(if (uiState.hasRestorableDraft) R.string.onboarding_action_resume else R.string.onboarding_action_start),
                if (uiState.hasRestorableDraft) onResumeDraft else onStartFresh,
            )
            if (uiState.hasRestorableDraft) SecondaryButton(stringResource(R.string.onboarding_action_restart), onStartFresh)
        }
    }
}

@Composable
fun OnboardingRoute(
    viewModel: OnboardingViewModel,
    onCompleted: () -> Unit,
    onExitToWelcome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.navigation.collect { if (it == OnboardingNavigation.Completed) onCompleted() else onExitToWelcome() }
    }
    OnboardingScreen(uiState, viewModel::onEvent, modifier)
}

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.isLoading) return AppLoadingState(modifier, stringResource(R.string.onboarding_loading))
    AppContentState(modifier) {
        when (uiState.currentStep) {
            OnboardingStep.GOAL -> GoalStep(uiState, onEvent)
            OnboardingStep.BODY_INFO -> BodyStep(uiState, onEvent)
            OnboardingStep.TRAINING_PROFILE -> TrainingStep(uiState, onEvent)
            OnboardingStep.EQUIPMENT -> EquipmentStep(uiState, onEvent)
            OnboardingStep.DIET_PREFERENCE -> DietStep(uiState, onEvent)
            OnboardingStep.SUMMARY -> SummaryStep(uiState, onEvent)
        }
    }
}

@Composable
private fun Step(
    step: OnboardingStep,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onNext: () -> Unit,
    nextLabel: String = stringResource(R.string.onboarding_action_next),
    content: @Composable ColumnScope.() -> Unit,
) {
    Container(
        stringResource(R.string.onboarding_step_badge, stepIndex(step), OnboardingStep.entries.size),
        title,
        subtitle,
        helperText(step),
        step,
    ) {
        content()
        Card(stringResource(R.string.onboarding_action_card_title), "", "") {
            PrimaryButton(nextLabel, onNext)
            SecondaryButton(stringResource(R.string.onboarding_action_back), onBack)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalStep(
    ui: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) = Step(ui.currentStep, stringResource(R.string.onboarding_goal_title), stringResource(R.string.onboarding_goal_subtitle), {
    onEvent(OnboardingEvent.BackClicked)
}, { onEvent(OnboardingEvent.NextClicked) }) {
    Card(
        stringResource(R.string.onboarding_goal_section_title),
        stringResource(R.string.onboarding_goal_section_subtitle),
        stringResource(R.string.onboarding_required),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TrainingGoal.entries.forEach {
                    g ->
                Chip(ui.draft.trainingGoal == g, stringResource(g.labelRes)) { onEvent(OnboardingEvent.TrainingGoalChanged(g)) }
            }
        }
        ErrorText(ui.fieldErrors[OnboardingField.GOAL])
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BodyStep(
    ui: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) = Step(ui.currentStep, stringResource(R.string.onboarding_body_title), stringResource(R.string.onboarding_body_subtitle), {
    onEvent(OnboardingEvent.BackClicked)
}, { onEvent(OnboardingEvent.NextClicked) }) {
    val done = listOf(ui.draft.age, ui.draft.heightCm, ui.draft.weightKg).count { it != null }
    Card(
        stringResource(R.string.onboarding_body_profile_title),
        stringResource(R.string.onboarding_body_profile_subtitle),
        stringResource(R.string.onboarding_light_fill),
    ) {
        AppField(ui.draft.nickname, {
            onEvent(OnboardingEvent.NicknameChanged(it))
        }, stringResource(R.string.onboarding_display_name_label), stringResource(R.string.onboarding_display_name_placeholder))
        Text(stringResource(R.string.onboarding_gender_label), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Gender.entries.forEach {
                    g ->
                Chip(
                    ui.draft.gender == g,
                    stringResource(g.labelRes),
                ) { onEvent(OnboardingEvent.GenderChanged(if (ui.draft.gender == g) null else g)) }
            }
        }
    }
    Card(
        stringResource(R.string.onboarding_body_metrics_title),
        stringResource(R.string.onboarding_body_metrics_subtitle),
        stringResource(R.string.onboarding_metric_progress, done, 3),
    ) {
        Meter(done, 3)
        NumberField(
            stringResource(
                R.string.onboarding_age_label,
            ),
            ui.draft.age?.toString().orEmpty(),
            stringResource(R.string.onboarding_age_placeholder),
            {
                onEvent(OnboardingEvent.AgeChanged(it))
            },
            ui.fieldErrors[OnboardingField.AGE],
        )
        NumberField(
            stringResource(
                R.string.onboarding_height_label,
            ),
            ui.draft.heightCm?.toString().orEmpty(),
            stringResource(R.string.onboarding_height_placeholder),
            {
                onEvent(OnboardingEvent.HeightChanged(it))
            },
            ui.fieldErrors[OnboardingField.HEIGHT],
        )
        NumberField(
            stringResource(
                R.string.onboarding_weight_label,
            ),
            ui.draft.weightKg?.toString().orEmpty(),
            stringResource(R.string.onboarding_weight_placeholder),
            {
                onEvent(OnboardingEvent.WeightChanged(it))
            },
            ui.fieldErrors[OnboardingField.WEIGHT],
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrainingStep(
    ui: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) = Step(ui.currentStep, stringResource(R.string.onboarding_training_title), stringResource(R.string.onboarding_training_subtitle), {
    onEvent(OnboardingEvent.BackClicked)
}, { onEvent(OnboardingEvent.NextClicked) }) {
    Card(
        stringResource(R.string.onboarding_training_section_title),
        stringResource(R.string.onboarding_training_section_subtitle),
        stringResource(R.string.onboarding_core_info),
    ) {
        Text(stringResource(R.string.onboarding_level_label), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TrainingLevel.entries.forEach {
                    l ->
                Chip(ui.draft.trainingLevel == l, stringResource(l.labelRes)) { onEvent(OnboardingEvent.TrainingLevelChanged(l)) }
            }
        }
        ErrorText(ui.fieldErrors[OnboardingField.TRAINING_LEVEL])
        NumberField(
            stringResource(
                R.string.onboarding_days_label,
            ),
            ui.draft.trainingDaysPerWeek?.toString().orEmpty(),
            stringResource(R.string.onboarding_days_placeholder),
            {
                onEvent(OnboardingEvent.TrainingDaysChanged(it))
            },
            ui.fieldErrors[OnboardingField.TRAINING_DAYS],
        )
        NumberField(
            stringResource(
                R.string.onboarding_duration_label,
            ),
            ui.draft.sessionDurationMinutes?.toString().orEmpty(),
            stringResource(R.string.onboarding_duration_placeholder),
            {
                onEvent(OnboardingEvent.SessionDurationChanged(it))
            },
            ui.fieldErrors[OnboardingField.SESSION_DURATION],
        )
        Text(stringResource(R.string.onboarding_scene_label), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TrainingScene.entries.forEach {
                    s ->
                Chip(ui.draft.trainingScene == s, stringResource(s.labelRes)) { onEvent(OnboardingEvent.TrainingSceneChanged(s)) }
            }
        }
        ErrorText(ui.fieldErrors[OnboardingField.TRAINING_SCENE])
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EquipmentStep(
    ui: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) = Step(ui.currentStep, stringResource(R.string.onboarding_equipment_title), stringResource(R.string.onboarding_equipment_subtitle), {
    onEvent(OnboardingEvent.BackClicked)
}, { onEvent(OnboardingEvent.NextClicked) }) {
    Card(
        stringResource(R.string.onboarding_equipment_section_title),
        stringResource(R.string.onboarding_equipment_section_subtitle),
        stringResource(R.string.onboarding_optional),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EquipmentOption.entries.forEach {
                    e ->
                Chip(ui.draft.availableEquipment.contains(e), stringResource(e.labelRes)) { onEvent(OnboardingEvent.EquipmentToggled(e)) }
            }
        }
        AppField(ui.draft.equipmentNotes, {
            onEvent(OnboardingEvent.EquipmentNotesChanged(it))
        }, stringResource(R.string.onboarding_equipment_notes_label), stringResource(R.string.onboarding_equipment_notes_placeholder), 3)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DietStep(
    ui: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) = Step(ui.currentStep, stringResource(R.string.onboarding_diet_title), stringResource(R.string.onboarding_diet_subtitle), {
    onEvent(OnboardingEvent.BackClicked)
}, { onEvent(OnboardingEvent.NextClicked) }) {
    Card(
        stringResource(R.string.onboarding_diet_section_title),
        stringResource(R.string.onboarding_diet_section_subtitle),
        stringResource(R.string.onboarding_optional),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DietTag.entries.forEach {
                    d ->
                Chip(ui.draft.dietTags.contains(d), stringResource(d.labelRes)) { onEvent(OnboardingEvent.DietTagToggled(d)) }
            }
        }
        AppField(ui.draft.dietNotes, {
            onEvent(OnboardingEvent.DietNotesChanged(it))
        }, stringResource(R.string.onboarding_diet_notes_label), stringResource(R.string.onboarding_diet_notes_placeholder), 3)
    }
}

@Composable
private fun SummaryStep(
    ui: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) = Step(ui.currentStep, stringResource(R.string.onboarding_summary_title), stringResource(R.string.onboarding_summary_subtitle), {
    onEvent(OnboardingEvent.BackClicked)
}, { onEvent(OnboardingEvent.NextClicked) }, stringResource(R.string.onboarding_action_finish)) {
    Card(
        stringResource(R.string.onboarding_summary_section_title),
        stringResource(R.string.onboarding_summary_section_subtitle),
        stringResource(R.string.onboarding_ready_finish),
    ) {
        Text(
            ui.summary?.greetingText() ?: stringResource(R.string.onboarding_summary_fallback_greeting),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            ui.summary?.profileLineText() ?: stringResource(R.string.onboarding_summary_fallback_profile),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ui.summary?.highlightTexts().orEmpty().forEachIndexed {
                i,
                t,
            ->
            Text(stringResource(R.string.onboarding_highlight_title, i + 1) + " · " + t)
        }
    }
}

@Composable
private fun Container(
    badge: String,
    title: String,
    subtitle: String,
    helper: String,
    step: OnboardingStep? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
            ),
        ),
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(
                rememberScrollState(),
            ).padding(horizontal = WorkoutTheme.spacing.lg, vertical = WorkoutTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.lg),
        ) {
            Column(Modifier.fillMaxWidth().widthIn(max = 760.dp), verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.lg)) {
                Card(
                    badge,
                    title,
                    helper,
                    progress =
                        step?.let {
                            stepIndex(it).toFloat() / OnboardingStep.entries.size.toFloat()
                        },
                ) { Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                content()
            }
        }
    }
}

@Composable
private fun Card(
    badge: String,
    title: String,
    subtitle: String,
    progress: Float? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
    ) {
        Column(Modifier.padding(WorkoutTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md)) {
            if (badge.isNotBlank()) Text(badge, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (subtitle.isNotBlank()) Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            progress?.let {
                Text(
                    stringResource(R.string.onboarding_progress_label, (it * 100).toInt()),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            content()
        }
    }
}

@Composable private fun Chip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
) = FilterChip(selected, onClick, label = { Text(label) })

@Composable private fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
) = androidx.compose.material3.Button(
    onClick,
    Modifier.fillMaxWidth(),
) {
    Text(label)
}

@Composable private fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
) = OutlinedButton(onClick, Modifier.fillMaxWidth()) {
    Text(label)
}

@Composable
private fun AppField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    minLines: Int = 1,
) {
    OutlinedTextField(value, onValueChange, modifier = Modifier.fillMaxWidth(), label = {
        Text(label)
    }, placeholder = { Text(placeholder) }, minLines = minLines, singleLine = minLines == 1, colors = fieldColors())
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun NumberField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    error: UiText?,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit)) },
        modifier =
            Modifier
                .fillMaxWidth()
                .pointerInteropFilter { event ->
                    if (event.action == MotionEvent.ACTION_UP) {
                        keyboard?.show()
                    }
                    false
                }.onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        keyboard?.show()
                    }
                },
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        keyboardOptions =
            KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
            ),
        singleLine = true,
        isError = error != null,
        colors = fieldColors(),
    )
    ErrorText(error)
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors()

@Composable
private fun ErrorText(text: UiText?) {
    if (text != null) {
        Text(
            text = text.resolve(LocalContext.current),
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun Meter(
    done: Int,
    total: Int,
) = Text(
    text =
        if (done == total) {
            stringResource(R.string.onboarding_completion_done)
        } else {
            stringResource(R.string.onboarding_completion_remaining, total - done)
        },
    color = MaterialTheme.colorScheme.primary,
)

private fun stepIndex(step: OnboardingStep) =
    when (step) {
        OnboardingStep.GOAL -> 1
        OnboardingStep.BODY_INFO -> 2
        OnboardingStep.TRAINING_PROFILE -> 3
        OnboardingStep.EQUIPMENT -> 4
        OnboardingStep.DIET_PREFERENCE -> 5
        OnboardingStep.SUMMARY -> 6
    }

@Composable
private fun helperText(step: OnboardingStep) =
    when (step) {
        OnboardingStep.GOAL -> stringResource(R.string.onboarding_helper_goal)
        OnboardingStep.BODY_INFO -> stringResource(R.string.onboarding_helper_body)
        OnboardingStep.TRAINING_PROFILE -> stringResource(R.string.onboarding_helper_training)
        OnboardingStep.EQUIPMENT -> stringResource(R.string.onboarding_helper_equipment)
        OnboardingStep.DIET_PREFERENCE -> stringResource(R.string.onboarding_helper_diet)
        OnboardingStep.SUMMARY -> stringResource(R.string.onboarding_helper_summary)
    }

@Composable
private fun InitialRecommendationSummary.greetingText() =
    stringResource(
        R.string.onboarding_summary_greeting,
        displayName.ifBlank { stringResource(R.string.onboarding_default_name) },
    )

@Composable
private fun InitialRecommendationSummary.profileLineText() =
    stringResource(
        R.string.onboarding_summary_profile_line,
        stringResource(goal.labelRes),
        stringResource(level.labelRes),
    )

@Composable
private fun InitialRecommendationSummary.highlightTexts() =
    listOf(
        if (trainingDaysPerWeek <= 2) {
            stringResource(R.string.onboarding_summary_days_low, trainingDaysPerWeek)
        } else {
            stringResource(R.string.onboarding_summary_days_high, trainingDaysPerWeek)
        },
        if (sessionDurationMinutes < 45) {
            stringResource(R.string.onboarding_summary_duration_short)
        } else {
            stringResource(R.string.onboarding_summary_duration_long)
        },
        if (hasEquipment) {
            stringResource(R.string.onboarding_summary_equipment_ready)
        } else {
            stringResource(
                R.string.onboarding_summary_equipment_open,
                stringResource(scene.labelRes),
            )
        },
    )

@Preview(showBackground = true)
@Composable
private fun WelcomePreview() {
    WorkoutThemeHost.AppTheme { WelcomeScreen(WelcomeUiState(isLoading = false, nickname = "小林", hasRestorableDraft = true), {}, {}, {}) }
}

@Preview(showBackground = true)
@Composable
private fun SummaryPreview() {
    WorkoutThemeHost.AppTheme {
        OnboardingScreen(
            OnboardingUiState(
                isLoading = false,
                currentStep = OnboardingStep.SUMMARY,
                draft = OnboardingDraft(),
                summary =
                    InitialRecommendationSummary(
                        "训练者",
                        TrainingGoal.BUILD_MUSCLE,
                        TrainingLevel.BEGINNER,
                        TrainingScene.HOME,
                        3,
                        45,
                        false,
                    ),
            ),
            {
            },
        )
    }
}
