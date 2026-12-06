package dev.backbench.desktop.windows

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.russhwolf.settings.PreferencesSettings
import dev.backbench.core.model.ClientPlatform
import dev.backbench.desktop.DesktopGraph
import dev.backbench.ui.student.StudentEntry
import dev.backbench.ui.student.StudentRoot
import java.util.prefs.Preferences

/**
 * Developer mode: a student window on the lecturer's laptop that joins through the real network
 * stack (WebSocket to this machine). Each window has its own device ID, so several can be opened.
 */
@Composable
fun StudentDevWindow(index: Int, graph: DesktopGraph) {
    val join = remember { graph.localJoin() }
    val owner = remember {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    Window(
        onCloseRequest = graph.platform::closeStudentWindow,
        state = rememberWindowState(size = DpSize(420.dp, 860.dp)),
        title = "Backbench student #${index + 1} (developer)",
    ) {
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
            StudentRoot(
                settings = { PreferencesSettings(Preferences.userRoot().node("backbench/dev-student-$index")) },
                platform = ClientPlatform.Desktop,
                entry = StudentEntry(host = join?.first, roomCode = join?.second),
            )
        }
    }
}
