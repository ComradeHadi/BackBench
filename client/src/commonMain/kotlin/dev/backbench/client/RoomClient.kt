package dev.backbench.client

import dev.backbench.client.store.LostMoment
import dev.backbench.client.store.Outbox
import dev.backbench.client.store.StudentStore
import dev.backbench.client.transport.Backoff
import dev.backbench.client.transport.Connection
import dev.backbench.client.transport.Transport
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.PulseAnswer
import dev.backbench.core.model.QuestionId
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.protocol.JoinTarget
import dev.backbench.core.protocol.Protocol
import dev.backbench.core.protocol.RejectReason
import dev.backbench.core.protocol.ServerMessage
import dev.backbench.core.rules.QuestionRules
import dev.backbench.core.state.RoomState
import dev.backbench.core.state.reduceAll
import dev.backbench.core.util.EpochClock
import dev.backbench.core.util.RandomIds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException

/**
 * The student side of a room: keeps a WebSocket to the lecturer's laptop alive, mirrors the room
 * with the shared reducer and delivers the student's actions through the persistent [Outbox].
 *
 * Every action is applied to the local replica straight away (optimistically) and queued; the
 * server's echo of the same event is idempotent, so the UI never flickers.
 */
class RoomClient(
    private val transport: Transport,
    private val store: StudentStore,
    private val platform: ClientPlatform,
    private val scope: CoroutineScope,
    private val clock: EpochClock = EpochClock.System,
    private val backoff: Backoff = Backoff(),
) {
    private val outbox = Outbox(store)
    private var confirmedRoom: RoomState? = null
    private var connectionJob: Job? = null
    private val mutableState = MutableStateFlow(ClientState(outbox = outbox.pending.value))
    private val mutableNotices = MutableSharedFlow<ClientNotice>(extraBufferCapacity = NOTICE_BUFFER)

    /** The state the student UI renders. */
    val state: StateFlow<ClientState> = mutableState.asStateFlow()

    /** One-off messages for the UI, such as "questions are paused". */
    val notices: SharedFlow<ClientNotice> = mutableNotices.asSharedFlow()

    /** Joins [target] and stays connected, reconnecting with backoff, until [leave] is called. */
    fun join(target: JoinTarget) {
        connectionJob?.cancel()
        confirmedRoom = null
        val memory = store.memory(target.roomCode)
        mutableState.value =
            ClientState(
                target = target,
                connection = ConnectionStatus.Connecting,
                outbox = outbox.pending.value,
                ownQuestionIds = memory.ownQuestionIds,
                ownQuizAnswers = memory.quizAnswers,
            )
        connectionJob = scope.launch { connectLoop(target) }
    }

    /** Leaves the room. Unsent requests stay in the outbox for the next time. */
    fun leave() {
        connectionJob?.cancel()
        connectionJob = null
        confirmedRoom = null
        mutableState.value = ClientState(outbox = outbox.pending.value)
    }

    /** Toggles "I'm lost". */
    fun setLost(lost: Boolean) {
        val current = state.value
        val room = current.room ?: return
        if (lost) store.addLostMoment(LostMoment(room.session.roomCode, clock.nowMillis(), room.topic))
        submit(ClientMessage.SetLost(RandomIds.next(), lost))
    }

    /** Posts a question. Returns `false` when the text is too short. */
    fun ask(text: String): Boolean {
        if (!QuestionRules.isValid(text)) return false
        submit(ClientMessage.Ask(RandomIds.next(), QuestionRules.sanitize(text)))
        return true
    }

    /** Adds or removes this device's upvote. */
    fun vote(questionId: QuestionId, voted: Boolean) = submit(ClientMessage.Vote(RandomIds.next(), questionId, voted))

    /** Answers the open pulse check. */
    fun answerPulse(answer: PulseAnswer) {
        val pulse = state.value.room?.pulse ?: return
        submit(ClientMessage.AnswerPulse(RandomIds.next(), pulse.id, answer))
    }

    /** Locks in an answer to the live quiz question. */
    fun answerQuiz(optionIndex: Int) {
        val current = state.value
        val target = current.target ?: return
        val run = current.room?.quiz ?: return
        if (run.question.id in current.ownQuizAnswers) return
        val memory = store.addQuizAnswer(target.roomCode, run.question.id, optionIndex)
        mutableState.update { it.copy(ownQuizAnswers = memory.quizAnswers) }
        submit(ClientMessage.AnswerQuiz(RandomIds.next(), run.question.id, optionIndex))
    }

    private fun submit(request: ClientMessage.Request) {
        val target = state.value.target ?: return
        outbox.enqueue(target.roomCode, request)
        publish()
    }

    private suspend fun connectLoop(target: JoinTarget) {
        var attempt = 0
        while (scope.isActive) {
            val error =
                runCatching {
                    transport.connect(target.webSocketUrl) { connection -> runSession(target, connection) }
                }.exceptionOrNull()
            when (error) {
                is CancellationException -> {
                    throw error
                }

                is RejectedException -> {
                    mutableState.update { it.copy(connection = ConnectionStatus.Rejected(error.reason)) }
                    return
                }
            }
            if (state.value.connection == ConnectionStatus.Connected) attempt = 0
            attempt++
            val wait = backoff.delayFor(attempt)
            mutableState.update {
                it.copy(
                    connection = ConnectionStatus.Reconnecting(attempt, clock.nowMillis() + wait),
                    lastError = error?.message ?: it.lastError,
                )
            }
            delay(wait)
        }
    }

    private suspend fun runSession(target: JoinTarget, connection: Connection) = coroutineScope {
        connection.send(
            Protocol.encode(ClientMessage.Hello(Protocol.VERSION, target.roomCode, store.deviceId, platform)),
        )
        var sender: Job? = null
        var open = true
        while (open) {
            val received = withTimeoutOrNull(WATCHDOG_MILLIS) { connection.incoming.receiveCatching() }
            open = received != null && !received.isClosed
            val message = received?.getOrNull()?.let(::decode)
            if (message is ServerMessage.Welcome && sender == null) sender = startSender(target, connection)
            if (message != null) handle(target, message)
        }
        sender?.cancel()
    }

    /** Sends every outbox entry of the room once per connection, including entries added later. */
    private fun CoroutineScope.startSender(target: JoinTarget, connection: Connection): Job = launch {
        val sent = mutableSetOf<String>()
        outbox.pending.collect { entries ->
            entries
                .filter { it.roomCode == target.roomCode && sent.add(it.request.requestId) }
                .forEach { connection.send(Protocol.encode(it.request)) }
        }
    }

    private fun decode(text: String): ServerMessage? = try {
        Protocol.decodeServer(text)
    } catch (error: SerializationException) {
        mutableState.update { it.copy(lastError = error.message) }
        null
    }

    private fun handle(target: JoinTarget, message: ServerMessage) {
        when (message) {
            is ServerMessage.Welcome -> {
                confirmedRoom = message.state
                mutableState.update { it.copy(connection = ConnectionStatus.Connected, memberId = message.memberId) }
            }

            is ServerMessage.Events -> {
                confirmedRoom = confirmedRoom?.let { reduceAll(it, message.events) }
            }

            is ServerMessage.Ack -> {
                outbox.acknowledge(message.requestId)
                message.questionId?.let { id ->
                    val memory = store.addOwnQuestion(target.roomCode, id)
                    mutableState.update { it.copy(ownQuestionIds = memory.ownQuestionIds) }
                }
            }

            is ServerMessage.Rejected -> {
                onRejected(message)
            }
        }
        publish()
        archiveRecap()
    }

    private fun onRejected(message: ServerMessage.Rejected) {
        val requestId = message.requestId ?: throw RejectedException(message.reason)
        outbox.acknowledge(requestId)
        mutableNotices.tryEmit(ClientNotice.RequestRejected(message.reason))
    }

    private fun publish() {
        mutableState.update { current ->
            val room = confirmedRoom
            val member = current.memberId
            val code = current.target?.roomCode
            val optimistic =
                if (room == null || member == null || code == null) {
                    room
                } else {
                    reduceAll(room, OptimisticEvents.of(outbox.pendingFor(code), member, room, clock.nowMillis()))
                }
            current.copy(room = optimistic, outbox = outbox.pending.value)
        }
    }

    private fun archiveRecap() {
        val room = confirmedRoom ?: return
        val recap = room.recap ?: return
        val stored =
            store.recaps.value.firstOrNull {
                it.roomCode == room.session.roomCode &&
                    it.startedAtMillis == room.session.startedAtMillis
            }
        if (stored != null && stored.receivedAtMillis >= recap.publishedAtMillis) return
        RecapArchiver
            .archive(room, store.memory(room.session.roomCode), store.lostMoments.value, clock.nowMillis())
            ?.let(store::saveRecap)
    }

    private class RejectedException(val reason: RejectReason) : Exception("Rejected: $reason")

    private companion object {
        /** The server sends a timeline sample every 10 s; silence for longer means the link is dead. */
        const val WATCHDOG_MILLIS = 30_000L
        const val NOTICE_BUFFER = 8
    }
}

/** One-off notifications from the client to the UI. */
sealed interface ClientNotice {
    /** The laptop refused a request, for example because questions are paused. */
    data class RequestRejected(val reason: RejectReason) : ClientNotice
}
