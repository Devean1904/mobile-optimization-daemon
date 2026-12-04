package com.pbl.mobileopt.feature.battery

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private const val VERTICAL_PADDING_DP = 4
private const val VERTICAL_PAD_MULTIPLIER = 2
private const val STROKE_WIDTH_DP = 2.5f
private const val MIN_SPARKLINE_POINTS = 2
private const val DEFAULT_MAX_VALUE = 100.0

/**
 * Hand-rolled Compose Canvas sparkline (ADR-011: no third-party charting library).
 */
@Composable
fun SparklineChart(
    values: List<Double>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(96.dp),
    ) {
        val midY = size.height / 2f
        drawLine(
            color = gridColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx(),
        )
        if (values.size < MIN_SPARKLINE_POINTS) return@Canvas

        val minVal = values.minOrNull() ?: 0.0
        val maxVal = values.maxOrNull() ?: DEFAULT_MAX_VALUE
        val span = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val stepX = size.width / (values.size - 1).toFloat()
        val padPx = VERTICAL_PADDING_DP.dp.toPx()

        val path = Path()
        values.forEachIndexed { index, v ->
            val x = index * stepX
            val normalized = ((v - minVal) / span).toFloat()
            val y = size.height - (normalized * (size.height - padPx * VERTICAL_PAD_MULTIPLIER) + padPx)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = STROKE_WIDTH_DP.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
