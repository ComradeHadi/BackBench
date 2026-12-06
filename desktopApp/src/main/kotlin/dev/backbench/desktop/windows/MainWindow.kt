package dev.backbench.desktop.windows

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.backbench.desktop.DesktopPlatform
import dev.backbench.desktop.Shortcuts
import dev.backbench.ui.lecturer.LecturerApp
import dev.backbench.ui.lecturer.components.TitleBarPills
import dev.backbench.ui.lecturer.state.LecturerController
import dev.backbench.ui.theme.Backbench

/** The main lecturer window: undecorated, with an integrated, draggable title bar. */
@Composable
fun ApplicationScope.MainWindow(controller: LecturerController, onExit: () -> Unit) {
    val state = rememberWindowState(size = DpSize(1440.dp, 920.dp))
    Window(
        onCloseRequest = onExit,
        state = state,
        title = "Backbench",
        icon = rememberVectorPainter(Icons.Rounded.Sensors),
        undecorated = true,
        onPreviewKeyEvent = { Shortcuts.main(it, controller) },
    ) {
        LecturerApp(controller) { TitleBar(controller, state, onExit) }
    }
}

@Composable
private fun WindowScope.TitleBar(controller: LecturerController, state: WindowState, onExit: () -> Unit) {
    val room by controller.room.collectAsStateWithLifecycle()
    val network by controller.services.network.network.collectAsStateWithLifecycle()
    val ai by controller.services.ai.status.collectAsStateWithLifecycle()
    WindowDraggableArea {
        Row(
            Modifier.fillMaxWidth().height(44.dp).background(Backbench.colors.canvas).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (DesktopPlatform.isMac) TrafficLights(state, onExit)
            Icon(
                Icons.Rounded.Sensors,
                contentDescription = null,
                tint = Backbench.colors.brand,
                modifier = Modifier.size(18.dp),
            )
            Text("Backbench", style = MaterialTheme.typography.titleSmall, color = Backbench.colors.ink)
            room?.let {
                Text(
                    "—  ${it.session.course} · ${it.session.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Backbench.colors.inkMuted,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.weight(1f))
            TitleBarPills(network, ai, room?.takeIf { it.isLive }?.connectedCount)
            if (!DesktopPlatform.isMac) WindowButtons(state, onExit)
        }
    }
}

@Composable
private fun WindowScope.TrafficLights(state: WindowState, onExit: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(end = 8.dp)) {
        Light(Color(0xFFFF5F57), "Close", onExit)
        Light(Color(0xFFFEBC2E), "Minimise") { state.isMinimized = true }
        Light(Color(0xFF28C840), "Maximise") { toggleMaximized(state) }
    }
}

@Composable
private fun Light(color: Color, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(13.dp)
            .background(color, CircleShape)
            .semantics { contentDescription = description }
            .clickableNoRipple(onClick),
    )
}

@Composable
private fun WindowScope.WindowButtons(state: WindowState, onExit: () -> Unit) {
    IconButton(onClick = { state.isMinimized = true }) { Icon(Icons.Rounded.Remove, contentDescription = "Minimise") }
    IconButton(onClick = { toggleMaximized(state) }) { Icon(Icons.Rounded.CropSquare, contentDescription = "Maximise") }
    IconButton(onClick = onExit) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
}

private fun toggleMaximized(state: WindowState) {
    state.placement =
        if (state.placement == WindowPlacement.Maximized) WindowPlacement.Floating else WindowPlacement.Maximized
}
