package dev.backbench.desktop

import dev.backbench.server.ai.AiRouter
import dev.backbench.server.archive.JsonSessionArchive
import dev.backbench.server.export.PdfSummaryExporter
import dev.backbench.server.http.BackbenchServer
import dev.backbench.server.net.HostNetworkService
import dev.backbench.server.notes.PdfNotesReader
import dev.backbench.server.room.RoomHost
import dev.backbench.server.settings.FileHostSettingsStore
import dev.backbench.ui.lecturer.state.LecturerController
import dev.backbench.ui.lecturer.state.LecturerServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException

/**
 * The desktop composition root. Everything is created here with plain constructor injection:
 * no DI framework, no global singletons, one structured [scope] that is cancelled on exit.
 */
class DesktopGraph(home: File = File(System.getProperty("user.home"), ".backbench")) {
    /** Lives as long as the app; cancelled by [close]. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val settingsStore = FileHostSettingsStore(home)
    private val room = RoomHost(scope)
    private val server = BackbenchServer(room)
    private val network = HostNetworkService(settingsStore.settings.value.preferredInterface)
    private val ai = AiRouter(scope, settingsStore.settings, cloudKey = settingsStore::cloudKey)

    /** Desktop integrations (dialogs, clipboard, drag and drop, developer student windows). */
    val platform = DesktopPlatform()

    /** The shared lecturer state holder used by every window. */
    val controller = LecturerController(
        services = LecturerServices(
            room = room,
            network = network,
            ai = ai,
            clusterer = ai,
            quizGenerator = ai,
            recapWriter = ai,
            archive = JsonSessionArchive(File(home, "sessions")),
            settings = settingsStore,
            notesReader = PdfNotesReader(),
            exporter = PdfSummaryExporter(),
            platform = platform,
        ),
        scope = scope,
    )

    init {
        ai.start()
        startServer()
        autostart(System.getenv(AUTOSTART_VARIABLE))
    }

    /**
     * Starts a session immediately when `BACKBENCH_AUTOSTART="Course|Title|Lecturer|Topic|NotesFile"` is
     * set, for scripted demos and kiosks. Lecturer, topic and notes file are optional.
     */
    private fun autostart(spec: String?) {
        val parts = spec?.split('|')?.map(String::trim) ?: return
        if (parts.size < 2 || !server.isRunning) return
        val (course, title) = parts
        controller.updateSetup { form ->
            form.copy(
                course = course,
                title = title,
                lecturerName = parts.drop(2).firstOrNull() ?: form.lecturerName,
                topic = parts.drop(2).drop(1).firstOrNull().orEmpty(),
            )
        }
        controller.startSession()
        parts.getOrNull(NOTES_PART)?.takeIf(String::isNotEmpty)?.let(controller::attachNotes)
    }

    /** Join details for developer student windows. */
    fun localJoin(): Pair<String, String>? {
        val port = server.port ?: return null
        val code = room.room.value?.session?.roomCode ?: return null
        return "127.0.0.1:$port" to code
    }

    private fun startServer() {
        try {
            val port = server.start(settingsStore.settings.value.port)
            network.serverStarted(port)
            log.info(
                "Serving students on port {} (web client bundled: {})",
                port,
                javaClass.classLoader.getResource("web/index.html") != null,
            )
        } catch (error: IOException) {
            log.error("Could not start the server", error)
            network.serverStarted(null, error.message)
        }
    }

    /** Stops the server and cancels all background work. */
    fun close() {
        server.stop()
        scope.cancel()
    }

    private companion object {
        val log = LoggerFactory.getLogger(DesktopGraph::class.java)
        const val AUTOSTART_VARIABLE = "BACKBENCH_AUTOSTART"
        const val NOTES_PART = 4
    }
}
