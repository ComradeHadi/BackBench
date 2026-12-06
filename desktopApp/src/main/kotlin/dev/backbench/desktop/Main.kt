package dev.backbench.desktop

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.application
import dev.backbench.desktop.windows.ControlPaletteWindow
import dev.backbench.desktop.windows.MainWindow
import dev.backbench.desktop.windows.MiniMonitorWindow
import dev.backbench.desktop.windows.PresenterWindow
import dev.backbench.desktop.windows.StudentDevWindow

/** Backbench for lecturers: hosts the session, serves the student web app and shows every window. */
fun main() {
    val graph = DesktopGraph()
    application {
        val controller = graph.controller
        val presenter by controller.presenter.collectAsState()
        val mini by controller.miniMonitor.collectAsState()
        val students by graph.platform.studentWindows.collectAsState()
        MainWindow(
            controller = controller,
            onExit = {
                graph.close()
                exitApplication()
            },
        )
        if (presenter.open) {
            PresenterWindow(controller)
            ControlPaletteWindow(controller)
        }
        if (mini) MiniMonitorWindow(controller)
        repeat(students) { index -> StudentDevWindow(index, graph) }
    }
}
