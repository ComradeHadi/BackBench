package dev.backbench.desktop.windows

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.backbench.desktop.Shortcuts
import dev.backbench.ui.lecturer.screens.ControlPalette
import dev.backbench.ui.lecturer.screens.PaletteCommands
import dev.backbench.ui.lecturer.screens.PresenterScreen
import dev.backbench.ui.lecturer.state.LecturerController
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.BackbenchTheme
import dev.backbench.ui.util.rememberNow

/**
 * The projector window: borderless and full screen on a second display when one is connected,
 * otherwise a normal window that can be dragged to wherever the projector is mirrored.
 */
@Composable
fun PresenterWindow(controller: LecturerController) {
    val projector = remember { Screens.secondary() }
    val state = rememberWindowState(
        placement = if (projector != null) WindowPlacement.Maximized else WindowPlacement.Floating,
        position = projector?.let { WindowPosition(it.x.dp, it.y.dp) } ?: WindowPosition.PlatformDefault,
        size = projector?.let { DpSize(it.width.dp, it.height.dp) } ?: DpSize(1280.dp, 800.dp),
    )
    Window(
        onCloseRequest = { controller.setPresenterOpen(false) },
        state = state,
        title = "Backbench presenter",
        icon = rememberVectorPainter(Icons.Rounded.Tv),
        undecorated = projector != null,
        onPreviewKeyEvent = { Shortcuts.palette(it, controller) },
    ) {
        val room by controller.room.collectAsStateWithLifecycle()
        val presenter by controller.presenter.collectAsStateWithLifecycle()
        val network by controller.services.network.network.collectAsStateWithLifecycle()
        val now by rememberNow()
        BackbenchTheme(dark = false) {
            val current = room
            if (current == null) {
                Box(Modifier.fillMaxSize().background(Backbench.colors.canvas))
            } else {
                PresenterScreen(
                    room = current,
                    presenter = presenter,
                    host = network.selected?.ip,
                    port = network.port,
                    networkName = network.selected?.displayName,
                    nowMillis = now,
                    onCopy = controller.services.platform::copyToClipboard,
                )
            }
        }
    }
}

/** The floating lecturer remote, kept on top on the laptop screen while the projector shows the presenter. */
@Composable
fun ControlPaletteWindow(controller: LecturerController) {
    val usable = remember { Screens.primaryUsable() }
    val size = DpSize(380.dp, 380.dp)
    val state = rememberWindowState(
        size = size,
        position = WindowPosition(
            (usable.x + usable.width).dp - size.width - 24.dp,
            (usable.y + usable.height).dp - size.height - 24.dp,
        ),
    )
    Window(
        onCloseRequest = { controller.setPresenterOpen(false) },
        state = state,
        title = "Backbench controls",
        undecorated = true,
        transparent = true,
        alwaysOnTop = true,
        resizable = false,
        focusable = true,
        onPreviewKeyEvent = { Shortcuts.palette(it, controller) },
    ) {
        val room by controller.room.collectAsStateWithLifecycle()
        val presenter by controller.presenter.collectAsStateWithLifecycle()
        val deck by controller.quiz.state.collectAsStateWithLifecycle()
        BackbenchTheme(dark = true) {
            Column {
                WindowDraggableArea {
                    Box(Modifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DragHandle, contentDescription = null, tint = Backbench.colors.hudMuted)
                    }
                }
                val current = room ?: return@Column
                ControlPalette(
                    room = current,
                    presenter = presenter,
                    timerSeconds = deck.timerSeconds,
                    shortcutPrefix = controller.services.platform.shortcutPrefix,
                    commands = PaletteCommands(
                        onPresent = controller::present,
                        onLaunchQuiz = controller::launchQuiz,
                        onLock = controller.quiz::lock,
                        onReveal = controller.quiz::reveal,
                        onNext = controller.quiz::next,
                        onRepoll = controller.quiz::repoll,
                        onExplanation = controller::toggleExplanation,
                        onEndQuiz = controller::endQuiz,
                        onPulse = controller::startPulse,
                    ),
                )
            }
        }
    }
}
