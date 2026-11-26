package com.inpenso.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

/**
 * Minimal vertical bar chart drawn on a Canvas.
 *
 * @param labelEvery draw an x-axis label under every n-th bar (use >1 for dense charts like a whole month).
 * @param averageLine optional horizontal dashed reference line, drawn in [averageColor].
 */
@Composable
fun BarChart(
    values: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    barColor: Color = MaterialTheme.colorScheme.primary,
    barColors: List<Color>? = null,
    averageLine: Double? = null,
    averageColor: Color = Color(0xFF34C759),
    labelEvery: Int = 1,
    maxLabel: String? = null,
) {
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = TextStyle(fontSize = 10.sp, color = labelColor)

    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        if (values.isEmpty()) return@Canvas

        val labelBand = 18.dp.toPx()
        val topPad = 14.dp.toPx()
        val chartHeight = size.height - labelBand - topPad
        val ceiling = max(max(values.max(), averageLine ?: 0.0) * 1.2, 1.0)

        // baseline
        drawLine(gridColor, Offset(0f, topPad + chartHeight), Offset(size.width, topPad + chartHeight), strokeWidth = 1.dp.toPx())

        val slot = size.width / values.size
        val barWidth = slot * 0.62f
        values.forEachIndexed { index, value ->
            val barHeight = (value / ceiling * chartHeight).toFloat()
            val left = index * slot + (slot - barWidth) / 2f
            if (barHeight > 0f) {
                drawRoundRect(
                    color = barColors?.getOrNull(index) ?: barColor,
                    topLeft = Offset(left, topPad + chartHeight - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(minOf(6.dp.toPx(), barWidth / 2f)),
                )
            }
            if (labelEvery > 0 && index % labelEvery == 0) {
                val text = labels.getOrNull(index).orEmpty()
                val layout = measurer.measure(text, labelStyle)
                drawText(
                    layout,
                    topLeft = Offset(
                        (left + barWidth / 2f - layout.size.width / 2f).coerceIn(0f, size.width - layout.size.width),
                        topPad + chartHeight + 3.dp.toPx(),
                    ),
                )
            }
        }

        if (averageLine != null && averageLine > 0) {
            val y = topPad + chartHeight - (averageLine / ceiling * chartHeight).toFloat()
            drawLine(
                color = averageColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
            )
        }

        if (maxLabel != null) {
            drawText(measurer.measure(maxLabel, labelStyle), topLeft = Offset(0f, 0f))
        }
    }
}

/** Smooth line with a soft gradient fill underneath, one point per value. */
@Composable
fun LineChart(
    values: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    lineColor: Color = MaterialTheme.colorScheme.primary,
) {
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = TextStyle(fontSize = 10.sp, color = labelColor)

    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        if (values.isEmpty()) return@Canvas

        val labelBand = 18.dp.toPx()
        val topPad = 12.dp.toPx()
        val chartHeight = size.height - labelBand - topPad
        val baseline = topPad + chartHeight
        val ceiling = max(values.max() * 1.2, 1.0)
        val slot = size.width / values.size

        fun x(index: Int) = index * slot + slot / 2f
        fun y(value: Double) = baseline - (value / ceiling * chartHeight).toFloat()

        drawLine(gridColor, Offset(0f, baseline), Offset(size.width, baseline), strokeWidth = 1.dp.toPx())

        val line = androidx.compose.ui.graphics.Path()
        values.forEachIndexed { i, v ->
            if (i == 0) line.moveTo(x(0), y(v)) else {
                val midX = (x(i - 1) + x(i)) / 2f
                line.cubicTo(midX, y(values[i - 1]), midX, y(v), x(i), y(v))
            }
        }

        val area = androidx.compose.ui.graphics.Path().apply {
            addPath(line)
            lineTo(x(values.lastIndex), baseline)
            lineTo(x(0), baseline)
            close()
        }
        drawPath(
            area,
            androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.30f), lineColor.copy(alpha = 0f)),
                startY = topPad,
                endY = baseline,
            ),
        )
        drawPath(line, lineColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))

        values.forEachIndexed { i, v ->
            drawCircle(lineColor, radius = 4.dp.toPx(), center = Offset(x(i), y(v)))
            val layout = measurer.measure(labels.getOrNull(i).orEmpty(), labelStyle)
            drawText(
                layout,
                topLeft = Offset(
                    (x(i) - layout.size.width / 2f).coerceIn(0f, size.width - layout.size.width),
                    baseline + 3.dp.toPx(),
                ),
            )
        }
    }
}

data class DonutSlice(val value: Double, val color: Color)

/** Ring chart; slices are proportional to their share of the total. */
@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 22.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    Canvas(modifier = modifier) {
        val stroke = strokeWidth.toPx()
        val diameter = minOf(size.width, size.height) - stroke
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        val total = slices.sumOf { it.value }

        drawArc(trackColor, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        if (total <= 0.0) return@Canvas

        var start = -90f
        val gap = if (slices.size > 1) 2f else 0f
        for (slice in slices) {
            val sweep = (slice.value / total * 360.0).toFloat()
            drawArc(
                color = slice.color,
                startAngle = start + gap / 2f,
                sweepAngle = max(sweep - gap, 0.5f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Butt),
            )
            start += sweep
        }
    }
}
