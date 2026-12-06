package dev.backbench.ui.lecturer.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.backbench.ui.theme.Backbench

/**
 * Three resizable panes: drag either divider to give the question wall or the side panels more room.
 * Widths are clamped so no pane collapses.
 */
@Composable
fun ThreePanes(
    left: @Composable () -> Unit,
    center: @Composable () -> Unit,
    right: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    initialLeft: Dp = 320.dp,
    initialRight: Dp = 360.dp,
    minSide: Dp = 240.dp,
    maxSide: Dp = 520.dp,
) {
    var leftWidth by rememberSaveable(stateSaver = DpSaver) { mutableStateOf(initialLeft) }
    var rightWidth by rememberSaveable(stateSaver = DpSaver) { mutableStateOf(initialRight) }
    Row(modifier.fillMaxSize()) {
        Box(Modifier.width(leftWidth).fillMaxHeight()) { left() }
        Divider { delta -> leftWidth = (leftWidth + delta).coerceIn(minSide, maxSide) }
        Box(Modifier.weight(1f).fillMaxHeight()) { center() }
        Divider { delta -> rightWidth = (rightWidth - delta).coerceIn(minSide, maxSide) }
        Box(Modifier.width(rightWidth).fillMaxHeight()) { right() }
    }
}

/** Two resizable panes. */
@Composable
fun TwoPanes(
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    initialLeft: Dp = 560.dp,
    minLeft: Dp = 320.dp,
    maxLeft: Dp = 900.dp,
) {
    var leftWidth by rememberSaveable(stateSaver = DpSaver) { mutableStateOf(initialLeft) }
    Row(modifier.fillMaxSize()) {
        Box(Modifier.width(leftWidth).fillMaxHeight()) { left() }
        Divider { delta -> leftWidth = (leftWidth + delta).coerceIn(minLeft, maxLeft) }
        Box(Modifier.weight(1f).fillMaxHeight()) { right() }
    }
}

@Composable
private fun Divider(onDrag: (Dp) -> Unit) {
    val density = LocalDensity.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        Modifier
            .width(9.dp)
            .fillMaxHeight()
            .hoverable(interaction)
            .draggable(
                state = rememberDraggableState { pixels -> onDrag(with(density) { pixels.toDp() }) },
                orientation = Orientation.Horizontal,
                interactionSource = interaction,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.width(
                if (hovered) 3.dp else 1.dp,
            ).fillMaxHeight().background(if (hovered) Backbench.colors.brand else Backbench.colors.border),
        )
    }
}

private val DpSaver = Saver<Dp, Float>(save = { it.value }, restore = { it.dp })
