package dev.backbench.desktop.windows

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.backbench.desktop.Shortcuts
import dev.backbench.ui.lecturer.screens.MiniCommands
import dev.backbench.ui.lecturer.screens.MiniMonitor
import dev.backbench.ui.lecturer.state.LecturerController
import dev.backbench.ui.lecturer.state.LecturerDestination
import dev.backbench.ui.theme.BackbenchTheme
import dev.backbench.ui.util.rememberNow

/** A compact, always-on-top window that keeps the lost meter visible over full-screen slides. */
@Composable
fun MiniMonitorWindow(controller: LecturerController) {
    val usable = remember { Screens.primaryUsable() }
    val size = DpSize(320.dp, 236.dp)
    val state =
        rememberWindowState(
            size = size,
            position = WindowPosition((usable.x + usable.width).dp - size.width - 24.dp, usable.y.dp + 24.dp),
        )
    Window(
        onCloseRequest = { controller.setMiniMonitor(false) },
        state = state,
        title = "Backbench mini",
        undecorated = true,
        transparent = true,
        alwaysOnTop = true,
        resizable = false,
        onPreviewKeyEvent = { Shortcuts.main(it, controller) },
    ) {
        val room by controller.room.collectAsStateWithLifecycle()
        val network by controller.services.network.network.collectAsStateWithLifecycle()
        val now by rememberNow()
        BackbenchTheme(dark = false) {
            MiniMonitor(
                room = room,
                nowMillis = now,
                host = network.selected?.ip,
                shortcutPrefix = controller.services.platform.shortcutPrefix,
                commands = MiniCommands(
                    onOpenMain = { controller.navigate(LecturerDestination.Live) },
                    onPulse = controller::startPulse,
                    onClose = { controller.setMiniMonitor(false) },
                ),
                dragHandle = { WindowDraggableArea { Box(Modifier.fillMaxWidth().height(40.dp)) } },
            )
        }
    }
}
