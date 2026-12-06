package dev.backbench.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.tabular

/** A ring that empties as the quiz countdown runs out, with the remaining seconds in the middle. */
@Composable
fun CountdownRing(
    remainingSeconds: Int,
    totalSeconds: Int,
    unit: String,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
) {
    val fraction by animateFloatAsState(
        if (totalSeconds <= 0) 0f else remainingSeconds.coerceAtLeast(0) / totalSeconds.toFloat(),
        tween(TICK_MILLIS),
        label = "countdown",
    )
    val track = Backbench.colors.border
    val color = if (remainingSeconds <= WARNING_SECONDS) Backbench.colors.lost else Backbench.colors.brand
    Box(
        modifier = modifier.size(size).clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, 0f, FULL_CIRCLE, false, style = stroke)
            drawArc(color, START_ANGLE, FULL_CIRCLE * fraction, false, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${remainingSeconds.coerceAtLeast(0)}",
                style = MaterialTheme.typography.titleLarge.tabular(),
                color = Backbench.colors.ink,
            )
            Text(unit, style = MaterialTheme.typography.labelSmall, color = Backbench.colors.inkMuted)
        }
    }
}

private const val TICK_MILLIS = 900
private const val WARNING_SECONDS = 5
private const val FULL_CIRCLE = 360f
private const val START_ANGLE = -90f
