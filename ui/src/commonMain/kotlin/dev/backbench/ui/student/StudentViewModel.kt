package dev.backbench.ui.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.backbench.client.ClientNotice
import dev.backbench.client.ClientState
import dev.backbench.client.RoomClient
import dev.backbench.client.store.LostMoment
import dev.backbench.client.store.SavedNote
import dev.backbench.client.store.StoredRecap
import dev.backbench.client.store.StudentStore
import dev.backbench.client.transport.RoomPreviewLoader
import dev.backbench.client.transport.Transport
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.PulseAnswer
import dev.backbench.core.model.Question
import dev.backbench.core.protocol.JoinLink
import dev.backbench.core.protocol.JoinTarget
import dev.backbench.core.protocol.RoomPreview
import dev.backbench.core.rules.RoomCode
import dev.backbench.core.util.EpochClock
import dev.backbench.core.util.RandomIds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything a student app needs, created by each platform's entry point. */
class StudentDependencies(
    val transport: Transport,
    val store: StudentStore,
    val previewLoader: RoomPreviewLoader,
    val platform: ClientPlatform,
    val clock: EpochClock = EpochClock.System,
)

/**
 * Where the student app starts. The web client already knows the laptop (it was served by it) and
 * usually the room code (from the QR link), so the host field is locked there.
 */
data class StudentEntry(val host: String? = null, val roomCode: String? = null)

/** Result of looking up the room before joining. */
sealed interface PreviewState {
    data object Idle : PreviewState

    data object Loading : PreviewState

    data class Found(val preview: RoomPreview, val target: JoinTarget) : PreviewState

    data object Unreachable : PreviewState
}

/** The join form. */
data class JoinForm(
    val code: String = "",
    val host: String = "",
    val hostLocked: Boolean = false,
    val preview: PreviewState = PreviewState.Idle,
) {
    /** The parsed target, or `null` while the form is incomplete. */
    val target: JoinTarget? get() = if (code.length ==
        RoomCode.LENGTH
    ) {
        JoinLink.parse(host, fallbackRoomCode = code)
    } else {
        null
    }
}

/**
 * State holder of the student app, shared by Android, iOS and the web client. All rules live in
 * [RoomClient] and the shared reducer; this class only adapts them to the screens.
 */
class StudentViewModel(dependencies: StudentDependencies, entry: StudentEntry) : ViewModel() {
    private val store = dependencies.store
    private val clock = dependencies.clock
    private val previewLoader = dependencies.previewLoader
    private val client = RoomClient(dependencies.transport, store, dependencies.platform, viewModelScope, clock)
    private val mutableJoin = MutableStateFlow(
        JoinForm(
            code = entry.roomCode?.let(RoomCode::normalize).orEmpty(),
            host = entry.host ?: store.lastHost,
            hostLocked = entry.host != null,
        ),
    )
    private val mutableNickname = MutableStateFlow(store.nickname)

    /** Live connection and room replica. */
    val state: StateFlow<ClientState> = client.state

    /** One-off notices such as "questions are paused". */
    val notices: SharedFlow<ClientNotice> = client.notices

    /** The join form. */
    val join: StateFlow<JoinForm> = mutableJoin.asStateFlow()

    /** Recaps stored on this device. */
    val recaps: StateFlow<List<StoredRecap>> = store.recaps

    /** Private notes. */
    val notes: StateFlow<List<SavedNote>> = store.notes

    /** Moments this student signalled "I'm lost". */
    val lostMoments: StateFlow<List<LostMoment>> = store.lostMoments

    /** Private nickname. */
    val nickname: StateFlow<String> = mutableNickname.asStateFlow()

    init {
        viewModelScope.launch {
            mutableJoin.map { it.target }.distinctUntilChanged().collectLatest(::loadPreview)
        }
    }

    /** Updates the room code as the student types. */
    fun onCodeChange(code: String) = mutableJoin.update { it.copy(code = RoomCode.normalize(code)) }

    /** Updates the laptop address as the student types. */
    fun onHostChange(host: String) = mutableJoin.update { if (it.hostLocked) it else it.copy(host = host.trim()) }

    /** Fills the form from a scanned QR code. Returns `false` when the code is not a Backbench link. */
    fun onScanned(text: String): Boolean {
        val target = JoinLink.parse(text) ?: return false
        mutableJoin.update { it.copy(code = target.roomCode, host = "${target.host}:${target.port}") }
        return true
    }

    /** Joins the previewed room. */
    fun joinClass() {
        val found = mutableJoin.value.preview as? PreviewState.Found ?: return
        if (!mutableJoin.value.hostLocked) store.lastHost = mutableJoin.value.host
        client.join(found.target)
    }

    /** Leaves the current room. */
    fun leave() = client.leave()

    /** Saves the private nickname. */
    fun setNickname(value: String) {
        store.nickname = value
        mutableNickname.value = store.nickname
    }

    /** Toggles "I'm lost". */
    fun toggleLost() = client.setLost(!state.value.isLost)

    /** Posts a question; returns `false` if the text is too short. */
    fun ask(text: String): Boolean = client.ask(text)

    /** Upvotes or withdraws the upvote of [question]. */
    fun toggleVote(question: Question) {
        if (!state.value.isMine(question)) client.vote(question.id, !state.value.hasVoted(question))
    }

    /** Upvotes [question] (used by "Upvote that instead"). */
    fun upvote(question: Question) {
        if (!state.value.hasVoted(question) && !state.value.isMine(question)) client.vote(question.id, true)
    }

    /** Answers the pulse check. */
    fun answerPulse(answer: PulseAnswer) = client.answerPulse(answer)

    /** Locks in a quiz answer. */
    fun answerQuiz(optionIndex: Int) = client.answerQuiz(optionIndex)

    /** Saves a private note about the current topic. */
    fun addNote(text: String) {
        val room = state.value.room
        if (text.isBlank()) return
        store.addNote(
            SavedNote(
                id = RandomIds.next(),
                roomCode = room?.session?.roomCode.orEmpty(),
                course = room?.session?.course.orEmpty(),
                topic = room?.topic.orEmpty(),
                atMillis = clock.nowMillis(),
                text = text.trim(),
            ),
        )
    }

    /** Deletes a private note. */
    fun deleteNote(id: String) = store.deleteNote(id)

    private suspend fun loadPreview(target: JoinTarget?) {
        if (target == null) {
            mutableJoin.update { it.copy(preview = PreviewState.Idle) }
            return
        }
        mutableJoin.update { it.copy(preview = PreviewState.Loading) }
        delay(PREVIEW_DEBOUNCE_MILLIS)
        val result = runCatching { previewLoader.load(target) }
        val error = result.exceptionOrNull()
        if (error is CancellationException) throw error
        val preview = result.getOrNull()?.takeIf { it.roomCode == target.roomCode }
        mutableJoin.update { form ->
            form.copy(preview = if (preview == null) PreviewState.Unreachable else PreviewState.Found(preview, target))
        }
    }

    private companion object {
        const val PREVIEW_DEBOUNCE_MILLIS = 300L
    }
}
