package dev.backbench.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.backbench.core.model.LostSample
import dev.backbench.ui.theme.Backbench

/** A vertical marker on a chart, such as a topic change or a spike. */
data class ChartMarker(val atMillis: Long, val color: Color)

/**
 * A smooth area chart of lost-meter samples between [startMillis] and [endMillis], used for the
 * 20-minute sparkline and the whole-session timeline. Topic changes and spikes are drawn as dashed
 * vertical [markers].
 */
@Composable
fun LostTimelineChart(
    samples: List<LostSample>,
    startMillis: Long,
    endMillis: Long,
    description: String,
    modifier: Modifier = Modifier,
    height: Dp = 96.dp,
    markers: List<ChartMarker> = emptyList(),
    minScalePercent: Int = 20,
    lineColor: Color = Backbench.colors.brand,
) {
    val fill = lineColor.copy(alpha = 0.16f)
    val grid = Backbench.colors.border
    Canvas(modifier = modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        val span = (endMillis - startMillis).coerceAtLeast(1).toFloat()
        val maxPercent = maxOf(samples.maxOfOrNull { it.percent } ?: 0, minScalePercent).toFloat()
        fun x(at: Long) = ((at - startMillis) / span).coerceIn(0f, 1f) * size.width
        fun y(percent: Int) = size.height - percent / maxPercent * size.height * PLOT_HEIGHT
        drawGrid(grid)
        markers.forEach { marker ->
            drawLine(
                marker.color,
                Offset(x(marker.atMillis), 0f),
                Offset(x(marker.atMillis), size.height),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
        }
        if (samples.size < 2) return@Canvas
        val points = samples.map { Offset(x(it.atMillis), y(it.percent)) }
        val line = smoothPath(points)
        val area = Path().apply {
            addPath(line)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }
        drawPath(area, Brush.verticalGradient(listOf(fill, Color.Transparent)))
        drawPath(line, lineColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawGrid(color: Color) {
    repeat(GRID_LINES) { index ->
        val y = size.height * (index + 1) / (GRID_LINES + 1)
        drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
    }
}

/** A Catmull-Rom style smoothed path through [points]. */
private fun smoothPath(points: List<Offset>): Path = Path().apply {
    moveTo(points.first().x, points.first().y)
    for (index in 1 until points.size) {
        val previous = points[index - 1]
        val current = points[index]
        val midX = (previous.x + current.x) / 2
        cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
    }
}

private const val PLOT_HEIGHT = 0.9f
private const val GRID_LINES = 3
