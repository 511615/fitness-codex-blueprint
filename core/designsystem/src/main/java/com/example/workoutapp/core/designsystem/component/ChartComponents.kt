package com.example.workoutapp.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme

data class LineChartPoint(
    val label: String,
    val value: Double,
)

data class BarChartPoint(
    val label: String,
    val value: Double,
)

@Composable
fun MetricSummaryCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SimpleLineChart(
    points: List<LineChartPoint>,
    modifier: Modifier = Modifier,
) {
    val normalizedValues = normalizeChartValues(points.map(LineChartPoint::value))
    val primaryColor = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
    ) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(180.dp),
        ) {
            if (normalizedValues.size < 2) return@Canvas

            val xStep = size.width / (normalizedValues.lastIndex.coerceAtLeast(1))
            val path = Path()
            normalizedValues.forEachIndexed { index, value ->
                val offset =
                    Offset(
                        x = xStep * index,
                        y = size.height - (value.toFloat() * size.height),
                    )
                if (index == 0) {
                    path.moveTo(offset.x, offset.y)
                } else {
                    path.lineTo(offset.x, offset.y)
                }
                drawCircle(
                    color = primaryColor,
                    radius = 6.dp.toPx(),
                    center = offset,
                )
            }
            drawPath(
                path = path,
                color = primaryColor,
                style = Stroke(width = 4.dp.toPx()),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { point ->
                Text(
                    text = point.label,
                    modifier = Modifier.width(48.dp),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = labelColor,
                )
            }
        }
    }
}

@Composable
fun SimpleBarChart(
    points: List<BarChartPoint>,
    modifier: Modifier = Modifier,
) {
    val normalizedValues = normalizeChartValues(points.map(BarChartPoint::value))
    val primaryColor = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
    ) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(180.dp),
        ) {
            if (points.isEmpty()) return@Canvas

            val slotWidth = size.width / points.size
            val barWidth = (slotWidth - 12.dp.toPx()).coerceAtLeast(12.dp.toPx())
            points.forEachIndexed { index, _ ->
                val barHeight = size.height * normalizedValues[index].toFloat()
                val left = (slotWidth * index) + ((slotWidth - barWidth) / 2f)
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(left, size.height - barHeight),
                    size =
                        androidx.compose.ui.geometry.Size(
                            width = barWidth,
                            height = barHeight,
                        ),
                    cornerRadius =
                        androidx.compose.ui.geometry.CornerRadius(
                            x = 10.dp.toPx(),
                            y = 10.dp.toPx(),
                        ),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { point ->
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = labelColor,
                    modifier = Modifier.width(48.dp),
                )
            }
        }
    }
}

internal fun normalizeChartValues(values: List<Double>): List<Double> {
    if (values.isEmpty()) return emptyList()
    val maxValue = values.maxOrNull()?.takeIf { it > 0.0 } ?: return List(values.size) { 0.0 }
    return values.map { value -> (value / maxValue).coerceIn(0.0, 1.0) }
}
