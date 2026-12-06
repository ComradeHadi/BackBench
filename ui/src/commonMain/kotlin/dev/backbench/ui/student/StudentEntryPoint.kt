package dev.backbench.ui.student

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.russhwolf.settings.Settings
import dev.backbench.client.store.StudentStore
import dev.backbench.client.transport.HttpRoomPreviewLoader
import dev.backbench.client.transport.KtorTransport
import dev.backbench.core.model.ClientPlatform

/** Builds the student object graph by plain constructor injection. */
fun studentDependencies(settings: Settings, platform: ClientPlatform): StudentDependencies {
    val http = KtorTransport.createHttpClient()
    return StudentDependencies(
        transport = KtorTransport(http),
        store = StudentStore(settings),
        previewLoader = HttpRoomPreviewLoader(http),
        platform = platform,
    )
}

/**
 * The single entry point every student platform calls: creates (or restores) the view model and
 * shows the app. [entry] pre-fills the join form, for example from the browser URL.
 */
@Composable
fun StudentRoot(settings: () -> Settings, platform: ClientPlatform, entry: StudentEntry = StudentEntry()) {
    val viewModel = viewModel { StudentViewModel(studentDependencies(settings(), platform), entry) }
    StudentApp(viewModel)
}
