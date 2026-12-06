package dev.backbench.desktop

import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.dragData
import dev.backbench.ui.lecturer.state.LecturerPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI

/** [LecturerPlatform] for macOS, Windows and Linux. */
class DesktopPlatform : LecturerPlatform {
    private val mutableStudentWindows = MutableStateFlow(0)

    /** Number of developer student windows to show. */
    val studentWindows: StateFlow<Int> = mutableStudentWindows.asStateFlow()

    override val shortcutPrefix: String = if (isMac) "⌘" else "Ctrl+"

    override suspend fun pickNotesFile(): String? = withContext(Dispatchers.Main) {
        val dialog = FileDialog(null as Frame?, "Lecture notes", FileDialog.LOAD)
        dialog.setFilenameFilter { _, name -> name.substringAfterLast('.').lowercase() in NOTE_EXTENSIONS }
        dialog.isVisible = true
        dialog.file?.let { File(dialog.directory, it).absolutePath }
    }

    override suspend fun pickExportPath(suggestedName: String): String? = withContext(Dispatchers.Main) {
        val dialog = FileDialog(null as Frame?, "Export PDF", FileDialog.SAVE)
        dialog.file = suggestedName
        dialog.isVisible = true
        dialog.file?.let { name ->
            File(dialog.directory, if (name.endsWith(".pdf")) name else "$name.pdf").absolutePath
        }
    }

    override fun copyToClipboard(text: String) {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }

    override fun openStudentWindow() = mutableStudentWindows.update { it + 1 }

    /** Closes one developer student window. */
    fun closeStudentWindow() = mutableStudentWindows.update { (it - 1).coerceAtLeast(0) }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    override fun Modifier.fileDropTarget(onHover: (Boolean) -> Unit, onFiles: (List<String>) -> Unit): Modifier {
        val target = remember(onHover, onFiles) {
            object : DragAndDropTarget {
                override fun onEntered(event: DragAndDropEvent) = onHover(true)

                override fun onExited(event: DragAndDropEvent) = onHover(false)

                override fun onEnded(event: DragAndDropEvent) = onHover(false)

                override fun onDrop(event: DragAndDropEvent): Boolean {
                    onHover(false)
                    val files = (event.dragData() as? DragData.FilesList)?.readFiles().orEmpty()
                        .map { File(URI(it)).absolutePath }
                    if (files.isNotEmpty()) onFiles(files)
                    return files.isNotEmpty()
                }
            }
        }
        return dragAndDropTarget(shouldStartDragAndDrop = { true }, target = target)
    }

    companion object {
        /** Whether we run on macOS (⌘ shortcuts, traffic-light window buttons). */
        val isMac: Boolean = System.getProperty("os.name").lowercase().contains("mac")

        private val NOTE_EXTENSIONS = setOf("pdf", "txt", "md", "markdown")
    }
}
