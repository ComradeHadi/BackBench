package dev.backbench.ui.lecturer.state

import dev.backbench.core.host.LectureNotes
import dev.backbench.core.host.SessionRecord
import dev.backbench.core.host.SessionSetup
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.Recap
import dev.backbench.core.rules.RoomCode
import dev.backbench.core.state.RoomState
import dev.backbench.core.summary.SessionSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Top-level destinations of the lecturer console. */
sealed interface LecturerDestination {
    data object Live : LecturerDestination

    data object Quizzes : LecturerDestination

    data object Sessions : LecturerDestination

    data object Settings : LecturerDestination

    /** The summary of an archived (or just ended) session. */
    data class Summary(val sessionId: String) : LecturerDestination
}

/** What the projector shows. */
enum class PresenterMode {
    Join,
    Questions,
    Quiz,
    Pulse,
}

/** Presenter window state. */
data class PresenterState(
    val open: Boolean = false,
    val mode: PresenterMode = PresenterMode.Join,
    val showExplanation: Boolean = false,
)

/** The start-session form. */
data class SetupForm(
    val course: String = "",
    val title: String = "",
    val lecturerName: String = "",
    val topic: String = "",
    val roomCode: String = RoomCode.generate(),
)

/** State of the notes attached to the session. */
sealed interface NotesState {
    data object None : NotesState

    data object Loading : NotesState

    data class Loaded(val notes: LectureNotes) : NotesState

    data class Failed(val reason: String) : NotesState
}

/** The recap being edited on the summary screen. */
data class RecapDraftState(
    val sessionId: String? = null,
    val headline: String = "",
    val takeaways: List<String> = emptyList(),
    val origin: ContentOrigin = ContentOrigin.Human,
    val generating: Boolean = false,
    val sentTo: Int? = null,
    val exportMessage: String? = null,
)

/**
 * The lecturer console's single source of truth, shared by the main window, the presenter window,
 * the control palette and the mini monitor. Pure state and commands; no UI and no platform code.
 */
class LecturerController(val services: LecturerServices, private val scope: CoroutineScope) {
    private val mutableDestination = MutableStateFlow<LecturerDestination>(LecturerDestination.Sessions)
    private val mutablePresenter = MutableStateFlow(PresenterState())
    private val mutableMiniMonitor = MutableStateFlow(false)
    private val mutableSetup = MutableStateFlow(initialForm())
    private val mutableNotes = MutableStateFlow<NotesState>(NotesState.None)
    private val mutableRecap = MutableStateFlow(RecapDraftState())

    /** The quiz deck. */
    val quiz = QuizDeck(scope, services.quizGenerator, services.room)

    /** Current destination of the main window. */
    val destination: StateFlow<LecturerDestination> = mutableDestination.asStateFlow()

    /** Presenter window state. */
    val presenter: StateFlow<PresenterState> = mutablePresenter.asStateFlow()

    /** Whether the mini monitor is open. */
    val miniMonitor: StateFlow<Boolean> = mutableMiniMonitor.asStateFlow()

    /** The start-session form. */
    val setup: StateFlow<SetupForm> = mutableSetup.asStateFlow()

    /** Attached lecture notes. */
    val notes: StateFlow<NotesState> = mutableNotes.asStateFlow()

    /** The recap draft. */
    val recap: StateFlow<RecapDraftState> = mutableRecap.asStateFlow()

    /** The live room. */
    val room: StateFlow<RoomState?> get() = services.room.room

    init {
        scope.launchReclustering(services.room, services.clusterer, services.settings)
        scope.launchAutosave(services.room, services.archive)
    }

    /** Navigates the main window. */
    fun navigate(destination: LecturerDestination) {
        mutableDestination.value = destination
    }

    // region Session

    /** Updates the start-session form. */
    fun updateSetup(transform: (SetupForm) -> SetupForm) = mutableSetup.update(transform)

    /** Draws a new room code. */
    fun randomizeCode() = mutableSetup.update { it.copy(roomCode = RoomCode.generate()) }

    /** Starts the session, shows the join screen on the projector and switches to the live view. */
    fun startSession() {
        val form = mutableSetup.value
        services.settings.update {
            it.copy(lecturerName = form.lecturerName.trim(), defaultCourse = form.course.trim())
        }
        services.room.startSession(SessionSetup(form.course, form.title, form.lecturerName, form.topic, form.roomCode))
        mutablePresenter.update { it.copy(open = true, mode = PresenterMode.Join) }
        mutableRecap.value = RecapDraftState()
        navigate(LecturerDestination.Live)
    }

    /** Ends the session and opens its summary with an AI recap draft. */
    fun endSession() {
        quiz.end()
        services.room.endSession()
        val state = room.value ?: return
        val record = recordOf(state, services.archive).copy(endedAtMillis = services.clock.nowMillis())
        services.archive.save(record)
        mutableSetup.update { it.copy(roomCode = RoomCode.generate()) }
        openSummary(record.id)
    }

    /** Marks a new topic. */
    fun changeTopic(title: String) {
        if (title.isNotBlank()) services.room.changeTopic(title.trim())
    }

    // endregion

    // region Notes

    /** Reads notes from [path] (PDF, Markdown or text). */
    fun attachNotes(path: String) {
        mutableNotes.value = NotesState.Loading
        scope.launch {
            val result = runCatching { services.notesReader.read(path) }
            val error = result.exceptionOrNull()
            if (error is CancellationException) throw error
            mutableNotes.value =
                result.getOrNull()?.let { NotesState.Loaded(it) } ?: NotesState.Failed(error?.message.orEmpty())
        }
    }

    /** Asks for a notes file and reads it. */
    fun browseNotes() {
        scope.launch { services.platform.pickNotesFile()?.let(::attachNotes) }
    }

    /** Removes the attached notes. */
    fun clearNotes() {
        mutableNotes.value = NotesState.None
    }

    /** Text of the attached notes, or an empty string. */
    val notesText: String get() = (mutableNotes.value as? NotesState.Loaded)?.notes?.text.orEmpty()

    /** Topic used for quiz generation. */
    val quizTopic: String get() = room.value?.topic?.takeIf { it.isNotBlank() } ?: mutableSetup.value.title

    // endregion

    // region Presenter and mini monitor

    /** Opens or closes the presenter window. */
    fun setPresenterOpen(open: Boolean) = mutablePresenter.update { it.copy(open = open) }

    /** Switches what the projector shows. */
    fun present(mode: PresenterMode) =
        mutablePresenter.update { it.copy(open = true, mode = mode, showExplanation = false) }

    /** Toggles the explanation on the quiz results screen. */
    fun toggleExplanation() = mutablePresenter.update { it.copy(showExplanation = !it.showExplanation) }

    /** Opens or closes the mini monitor. */
    fun setMiniMonitor(open: Boolean) {
        mutableMiniMonitor.value = open
    }

    /** Launches the quiz and puts it on the projector. */
    fun launchQuiz() {
        quiz.launch()
        if (room.value?.quiz != null) present(PresenterMode.Quiz)
    }

    /** Ends the quiz and returns the projector to the questions. */
    fun endQuiz() {
        quiz.end()
        present(PresenterMode.Questions)
    }

    /** Starts a pulse check and shows it on the projector. */
    fun startPulse() {
        services.room.startPulse()
        present(PresenterMode.Pulse)
    }

    // endregion

    // region Summary and recap

    /** Opens the summary of [sessionId] and drafts a recap if there is none yet. */
    fun openSummary(sessionId: String) {
        navigate(LecturerDestination.Summary(sessionId))
        val record = services.archive.sessions.value.firstOrNull { it.id == sessionId } ?: return
        if (mutableRecap.value.sessionId == sessionId) return
        if (record.recapTakeaways.isNotEmpty()) {
            mutableRecap.value =
                RecapDraftState(sessionId, record.recapHeadline.orEmpty(), record.recapTakeaways, ContentOrigin.Human)
        } else {
            draftRecap(record)
        }
    }

    /** Asks the AI (or the heuristics) for a fresh recap draft. */
    fun draftRecap(record: SessionRecord) {
        mutableRecap.value = RecapDraftState(sessionId = record.id, generating = true)
        scope.launch {
            val summary = SessionSummary.of(record.state, record.endedAtMillis ?: services.clock.nowMillis())
            val draft = services.recapWriter.write(summary.recapInput(record.state))
            mutableRecap.update { current ->
                if (current.sessionId !=
                    record.id
                ) {
                    current
                } else {
                    current.copy(
                        headline = draft.headline,
                        takeaways = draft.takeaways,
                        origin = draft.origin,
                        generating = false,
                    )
                }
            }
        }
    }

    /** Edits the recap draft; any edit makes it the lecturer's own text. */
    fun editRecap(transform: (RecapDraftState) -> RecapDraftState) =
        mutableRecap.update { transform(it).copy(origin = ContentOrigin.Human) }

    /** Whether the recap of [record] can still reach students (they are connected to that session). */
    fun canSendRecap(record: SessionRecord): Boolean = room.value?.let { sessionId(it) == record.id } == true

    /** Sends the recap to every connected student and stores it with the session. */
    fun sendRecap(record: SessionRecord) {
        val draft = mutableRecap.value
        val takeaways = draft.takeaways.map(String::trim).filter(String::isNotEmpty)
        if (!canSendRecap(record) || takeaways.isEmpty()) return
        val origin = if (draft.origin == ContentOrigin.Human) ContentOrigin.Human else draft.origin
        services.room.publishRecap(
            Recap(
                draft.headline.ifBlank {
                    record.state.session.title
                },
                takeaways,
                origin,
                services.clock.nowMillis(),
            ),
        )
        services.archive.save(record.copy(recapHeadline = draft.headline, recapTakeaways = takeaways, recapSent = true))
        mutableRecap.update { it.copy(sentTo = room.value?.connectedCount ?: 0) }
    }

    /** Exports the summary of [record] as a PDF. */
    fun exportPdf(record: SessionRecord) {
        scope.launch {
            val draft = mutableRecap.value
            val path =
                services.platform.pickExportPath("${record.state.session.title.ifBlank { "Backbench" }}.pdf")
                    ?: return@launch
            val withRecap = record.copy(recapHeadline = draft.headline, recapTakeaways = draft.takeaways)
            val result = runCatching { services.exporter.exportPdf(withRecap, path) }
            val error = result.exceptionOrNull()
            if (error is CancellationException) throw error
            mutableRecap.update { it.copy(exportMessage = if (error == null) path else "!" + error.message.orEmpty()) }
        }
    }

    /** Deletes an archived session. */
    fun deleteSession(id: String) {
        services.archive.delete(id)
        navigate(LecturerDestination.Sessions)
    }

    // endregion

    private fun initialForm(): SetupForm {
        val settings = services.settings.settings.value
        return SetupForm(course = settings.defaultCourse, lecturerName = settings.lecturerName)
    }
}
