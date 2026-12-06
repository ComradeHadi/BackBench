package dev.backbench.ui.lecturer.state

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.backbench.core.ai.QuestionClusterer
import dev.backbench.core.ai.QuizGenerator
import dev.backbench.core.ai.RecapWriter
import dev.backbench.core.host.AiControl
import dev.backbench.core.host.HostNetworkControl
import dev.backbench.core.host.HostSettingsStore
import dev.backbench.core.host.LecturerRoom
import dev.backbench.core.host.NotesReader
import dev.backbench.core.host.SessionArchive
import dev.backbench.core.host.SummaryExporter
import dev.backbench.core.util.EpochClock

/**
 * Everything the lecturer console needs from the host platform. The desktop app wires the embedded
 * server, Koog AI, PDFBox and the file system into this; the screens themselves are shared code.
 */
class LecturerServices(
    val room: LecturerRoom,
    val network: HostNetworkControl,
    val ai: AiControl,
    val clusterer: QuestionClusterer,
    val quizGenerator: QuizGenerator,
    val recapWriter: RecapWriter,
    val archive: SessionArchive,
    val settings: HostSettingsStore,
    val notesReader: NotesReader,
    val exporter: SummaryExporter,
    val platform: LecturerPlatform,
    val clock: EpochClock = EpochClock.System,
)

/** Desktop integrations the shared lecturer screens call into. */
interface LecturerPlatform {
    /** Label of the shortcut modifier: "⌘" on macOS, "Ctrl+" elsewhere. */
    val shortcutPrefix: String

    /** Asks the lecturer for a notes file; returns its path or `null` if cancelled. */
    suspend fun pickNotesFile(): String?

    /** Asks where to save a PDF; returns the path or `null` if cancelled. */
    suspend fun pickExportPath(suggestedName: String): String?

    /** Copies [text] to the clipboard. */
    fun copyToClipboard(text: String)

    /** Opens a local student window (developer mode) connected to this laptop. */
    fun openStudentWindow()

    /** Makes [this] a drop target for files; [onHover] reports drag-over state. */
    @Composable
    fun Modifier.fileDropTarget(onHover: (Boolean) -> Unit, onFiles: (List<String>) -> Unit): Modifier
}
