package com.example.workoutapp.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme

data class CatalogBrowsePosition(
    val currentIndex: Int,
    val totalCount: Int,
    val progressFraction: Float,
)

fun calculateCatalogBrowsePosition(
    totalCount: Int,
    firstVisibleItemIndex: Int,
    contentStartIndex: Int = 0,
): CatalogBrowsePosition? {
    if (totalCount <= 0) return null

    val resolvedIndex = (firstVisibleItemIndex - contentStartIndex).coerceIn(0, totalCount - 1)
    val progress =
        if (totalCount == 1) {
            1f
        } else {
            resolvedIndex.toFloat() / (totalCount - 1).toFloat()
        }

    return CatalogBrowsePosition(
        currentIndex = resolvedIndex + 1,
        totalCount = totalCount,
        progressFraction = progress,
    )
}

@Composable
fun CatalogBrowsePositionBar(
    position: CatalogBrowsePosition,
    modifier: Modifier = Modifier,
) {
    val railShape = MaterialTheme.shapes.extraLarge
    val barTouchWidth = 54.dp
    val barVisualWidth = 42.dp
    val resolvedProgress =
        if (position.totalCount == 1) {
            1f
        } else {
            (0.1f + (position.progressFraction.coerceIn(0f, 1f) * 0.9f)).coerceIn(0.1f, 1f)
        }

    Box(
        modifier = modifier.width(barTouchWidth),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.width(barVisualWidth),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = WorkoutTheme.spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            ) {
                Text(
                    text = "${position.currentIndex} / ${position.totalCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier =
                        Modifier
                            .width(4.dp)
                            .height(88.dp)
                            .clip(railShape)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(resolvedProgress)
                                .clip(railShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)),
                    )
                }
            }
        }
    }
}
