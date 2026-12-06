package dev.backbench.core.host

import dev.backbench.core.ai.AiMode
import dev.backbench.core.state.RoomState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable

/** Where students can reach the lecturer's laptop. */
data class HostNetwork(
    val addresses: List<HostAddress> = emptyList(),
    val selected: HostAddress? = null,
    val port: Int? = null,
    val error: String? = null,
) {
    /** Whether the embedded server is accepting students. */
    val isRunning: Boolean get() = port != null && error == null
}

/** A usable local-network address of this laptop. */
data class HostAddress(val interfaceName: String, val displayName: String, val ip: String)

/** Network state and choices, implemented by the embedded server. */
interface HostNetworkControl {
    /** Current addresses, the chosen one and the bound port. */
    val network: StateFlow<HostNetwork>

    /** Re-scans the network interfaces (for example after joining a hotspot). */
    fun refresh()

    /** Uses [ip] in the QR code. */
    fun select(ip: String)
}

/** What the AI pill shows. */
data class AiStatus(
    val mode: AiMode = AiMode.Basic,
    val model: String? = null,
    val busy: Boolean = false,
    val lastFallback: String? = null,
)

/** AI availability, implemented by the Koog-backed router on the desktop. */
interface AiControl {
    /** Current mode and activity. */
    val status: StateFlow<AiStatus>

    /** Checks again which mode is available (for example after starting Ollama). */
    fun refresh()
}

/** A finished (or running) session as stored on the lecturer's laptop. */
@Serializable
data class SessionRecord(
    val id: String,
    val state: RoomState,
    val endedAtMillis: Long? = null,
    val notesName: String? = null,
    val recapHeadline: String? = null,
    val recapTakeaways: List<String> = emptyList(),
    val recapSent: Boolean = false,
)

/** Past sessions, persisted on the desktop. */
interface SessionArchive {
    /** All stored sessions, newest first. */
    val sessions: StateFlow<List<SessionRecord>>

    /** Saves or replaces [record]. */
    fun save(record: SessionRecord)

    /** Deletes the session with [id]. */
    fun delete(id: String)
}

/** Lecture notes read from a PDF or text file. */
data class LectureNotes(val name: String, val text: String, val pages: Int, val sizeBytes: Long)

/** Reads notes attached on the start screen or dropped onto the quiz builder. */
fun interface NotesReader {
    /** Extracts the text of the file at [path]. Throws when the file cannot be read. */
    suspend fun read(path: String): LectureNotes
}

/** Exports the session summary, implemented with PDFBox on the desktop. */
fun interface SummaryExporter {
    /** Writes a PDF report of [record] to [path]. */
    suspend fun exportPdf(record: SessionRecord, path: String)
}
