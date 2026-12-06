package dev.backbench.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.backbench.core.rules.FrictionLevel
import dev.backbench.core.rules.LostMeter
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.tabular

/** The colour of the meter at a friction [level]: ink when calm, amber with some friction, coral when high. */
@Composable
fun frictionColor(level: FrictionLevel): Color = when (level) {
    FrictionLevel.Calm -> Backbench.colors.inkMuted
    FrictionLevel.Some -> Backbench.colors.lost
    FrictionLevel.High -> Backbench.colors.coral
}

/**
 * The semicircular lost meter. The arc and the number glide to new values over 600 ms, so the
 * lecturer sees a calm trend instead of a twitching needle.
 */
@Composable
fun LostMeterGauge(
    percent: Int,
    label: String,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 14.dp,
    compact: Boolean = false,
) {
    val animated by animateFloatAsState(percent.coerceIn(0, 100) / 100f, tween(MOTION_MILLIS), label = "lost")
    val color by animateColorAsState(frictionColor(LostMeter.level(percent)), tween(MOTION_MILLIS), label = "lostColor")
    val track = Backbench.colors.border
    val description = "$label $percent%"
    Box(
        modifier = modifier.semantics { contentDescription = description },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(2f).padding(strokeWidth / 2)) {
            val stroke = strokeWidth.toPx()
            val diameter = size.width
            val arcSize = Size(diameter, diameter)
            val topLeft = Offset(0f, 0f)
            drawArc(track, START_ANGLE, SWEEP, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (animated > 0f) {
                drawArc(
                    color,
                    START_ANGLE,
                    SWEEP * animated,
                    false,
                    topLeft,
                    arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(animated * 100).toInt()}%",
                style = MaterialTheme.typography.run { if (compact) titleMedium else displayMedium }.tabular(),
                color = Backbench.colors.ink,
            )
            if (!compact) {
                Text(
                    label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Backbench.colors.inkMuted,
                )
            }
        }
    }
}

private const val START_ANGLE = 180f
private const val SWEEP = 180f
private const val MOTION_MILLIS = 600
