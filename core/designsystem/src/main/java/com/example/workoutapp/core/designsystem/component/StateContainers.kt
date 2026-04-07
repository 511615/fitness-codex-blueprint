package com.example.workoutapp.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.workoutapp.core.common.error.AppError
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.common.text.resolve
import com.example.workoutapp.core.designsystem.R
import com.example.workoutapp.core.designsystem.theme.WorkoutAppTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme

@Composable
fun AppLoadingState(
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.state_loading_default_label),
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(
                    brush =
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    MaterialTheme.colorScheme.background,
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                ),
                        ),
                ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .padding(horizontal = WorkoutTheme.spacing.lg),
            shape = MaterialTheme.shapes.extraLarge,
            shadowElevation = 10.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier =
                    Modifier.padding(
                        horizontal = WorkoutTheme.spacing.lg,
                        vertical = WorkoutTheme.spacing.xl,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.state_loading_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun AppEmptyState(
    title: UiText,
    message: UiText,
    modifier: Modifier = Modifier,
    actionLabel: UiText? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    StateMessageCard(
        title = title.resolve(context),
        message = message.resolve(context),
        modifier = modifier,
        actionLabel = actionLabel?.resolve(context),
        onActionClick = onActionClick,
    )
}

@Composable
fun AppErrorState(
    error: AppError,
    modifier: Modifier = Modifier,
    onRetryClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    StateMessageCard(
        title = error.title.resolve(context),
        message = error.message.resolve(context),
        modifier = modifier,
        actionLabel = error.primaryActionLabel?.resolve(context),
        onActionClick = onRetryClick,
    )
}

@Composable
fun AppContentState(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .padding(contentPadding),
    ) {
        content()
    }
}

@Composable
private fun StateMessageCard(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(
                    brush =
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    MaterialTheme.colorScheme.background,
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                ),
                        ),
                ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .padding(horizontal = WorkoutTheme.spacing.lg),
            shape = MaterialTheme.shapes.extraLarge,
            shadowElevation = 10.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier =
                    Modifier.padding(
                        horizontal = WorkoutTheme.spacing.lg,
                        vertical = WorkoutTheme.spacing.md,
                    ),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            ) {
                Box(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(
                                horizontal = WorkoutTheme.spacing.md,
                                vertical = WorkoutTheme.spacing.sm,
                            ),
                ) {
                    Text(
                        text = stringResource(R.string.state_card_badge),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(0.55f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    brush =
                                        Brush.horizontalGradient(
                                            colors =
                                                listOf(
                                                    MaterialTheme.colorScheme.primary,
                                                    MaterialTheme.colorScheme.tertiary,
                                                ),
                                        ),
                                ),
                    )
                }
                Text(text = title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (actionLabel != null && onActionClick != null) {
                    Spacer(modifier = Modifier.height(WorkoutTheme.spacing.xs))
                    Button(
                        onClick = onActionClick,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = actionLabel)
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun LoadingStatePreview() {
    WorkoutAppTheme {
        AppLoadingState()
    }
}

@Preview
@Composable
private fun EmptyStatePreview() {
    WorkoutAppTheme {
        AppEmptyState(
            title = UiText.DynamicString("Empty state"),
            message = UiText.DynamicString("This preview keeps the component contract visible."),
            actionLabel = UiText.DynamicString("Review"),
            onActionClick = {},
        )
    }
}

@Preview
@Composable
private fun ErrorStatePreview() {
    WorkoutAppTheme {
        AppErrorState(
            error =
                AppError(
                    title = UiText.DynamicString("Load failed"),
                    message = UiText.DynamicString("This preview shows the shared error layout."),
                    primaryActionLabel = UiText.DynamicString("Retry"),
                ),
            onRetryClick = {},
        )
    }
}
