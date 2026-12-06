package dev.backbench.server.room

import dev.backbench.core.host.LecturerRoom
import dev.backbench.core.host.SessionSetup
import dev.backbench.core.model.QuestionCluster
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizPhase
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.model.Recap
import dev.backbench.core.model.SessionInfo
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.protocol.Protocol
import dev.backbench.core.protocol.RejectReason
import dev.backbench.core.protocol.RoomPreview
import dev.backbench.core.protocol.ServerMessage
import dev.backbench.core.rules.LostMeter
import dev.backbench.core.rules.QuizScoring
import dev.backbench.core.rules.RoomCode
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.RoomState
import dev.backbench.core.state.StudentRedaction
import dev.backbench.core.state.reduce
import dev.backbench.core.util.EpochClock
import dev.backbench.core.util.RandomIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * The authoritative room. Every change, whether it comes from the lecturer UI or from a student
 * socket, becomes a [RoomEvent] that is applied with the shared [reduce] function and queued for
 * broadcast. Broadcasts are batched every [flushIntervalMillis] (4 per second by default), which
 * keeps 150 phones in sync without flooding the Wi-Fi when everybody taps at once.
 */
class RoomHost(
    private val scope: CoroutineScope,
    private val clock: EpochClock = EpochClock.System,
    private val flushIntervalMillis: Long = DEFAULT_FLUSH_MILLIS,
    private val autoStartTimers: Boolean = true,
) : LecturerRoom {
    private val lock = Any()
    private val mutableRoom = MutableStateFlow<RoomState?>(null)
    private val registry = MemberRegistry()
    private val connections = LinkedHashSet<StudentConnection>()
    private val batch = mutableListOf<Pair<Long, RoomEvent>>()
    private var activeQuizQuestion: QuizQuestion? = null
    private var lastSampleMillis = 0L
    private var lastHeartbeatMillis = 0L

    override val room: StateFlow<RoomState?> = mutableRoom.asStateFlow()

    init {
        if (autoStartTimers) {
            scope.launch {
                while (isActive) {
                    delay(flushIntervalMillis)
                    flush()
                }
            }
            scope.launch {
                while (isActive) {
                    delay(TICK_MILLIS)
                    tick()
                }
            }
        }
    }

    // region Lecturer commands

    override fun startSession(setup: SessionSetup): RoomState = synchronized(lock) {
        connections.toList().forEach { it.offer(Protocol.encode(ServerMessage.Rejected(RejectReason.UnknownRoom))) }
        connections.toList().forEach(StudentConnection::kick)
        connections.clear()
        registry.clear()
        batch.clear()
        activeQuizQuestion = null
        val now = clock.nowMillis()
        val session =
            SessionInfo(
                roomCode =
                setup.roomCode
                    ?.let(
                        RoomCode::normalize,
                    )?.takeIf { it.length == RoomCode.LENGTH } ?: RoomCode.generate(),
                course = setup.course.trim(),
                title = setup.title.trim(),
                lecturerName = setup.lecturerName.trim(),
                startedAtMillis = now,
            )
        lastSampleMillis = now
        RoomState.start(session, setup.topic.trim()).also { mutableRoom.value = it }
    }

    override fun endSession() = command { RoomEvent.SessionEnded(clock.nowMillis()) }

    override fun changeTopic(title: String) = command { RoomEvent.TopicChanged(title, clock.nowMillis()) }

    override fun setAnswered(id: QuestionId, answered: Boolean) = command {
        RoomEvent.QuestionAnswered(id, answered, clock.nowMillis())
    }

    override fun setPinned(id: QuestionId, pinned: Boolean) = command { RoomEvent.QuestionPinned(id, pinned) }

    override fun hide(id: QuestionId) = command { RoomEvent.QuestionHidden(id) }

    override fun merge(target: QuestionId, sources: List<QuestionId>) = command {
        RoomEvent.QuestionsMerged(target, sources)
    }

    override fun setQuestionsPaused(paused: Boolean) = command { RoomEvent.QuestionsPaused(paused) }

    override fun updateClusters(clusters: List<QuestionCluster>) = command { state ->
        RoomEvent.ClustersUpdated(clusters).takeIf { state.clusters != clusters }
    }

    override fun startPulse() = command { RoomEvent.PulseStarted("p-${RandomIds.next()}", clock.nowMillis()) }

    override fun closePulse() =
        command { state -> state.pulse?.takeIf { it.open }?.let { RoomEvent.PulseClosed(it.id) } }

    override fun launchQuizQuestion(
        quizId: String,
        question: QuizQuestion,
        index: Int,
        total: Int,
        durationSeconds: Int,
    ) = command {
        activeQuizQuestion = question
        RoomEvent.QuizQuestionStarted(quizId, index, total, question.toLive(), durationSeconds, clock.nowMillis())
    }

    override fun lockQuiz() = command { state ->
        state.quiz?.takeIf { it.phase == QuizPhase.Answering }?.let { RoomEvent.QuizLocked(it.question.id) }
    }

    override fun revealQuiz() = command { state ->
        val run = state.quiz
        val question = activeQuizQuestion
        if (run == null || question == null ||
            run.question.id != question.id
        ) {
            null
        } else {
            RoomEvent.QuizRevealed(question.id, QuizScoring.reveal(question, run))
        }
    }

    override fun endQuiz() = command { state ->
        activeQuizQuestion = null
        RoomEvent.QuizEnded.takeIf { state.quiz != null }
    }

    override fun publishRecap(recap: Recap) = command { RoomEvent.RecapPublished(recap) }

    // endregion

    // region Student connections

    /** Short public description of the room for the join screen, or `null` when no session runs. */
    fun preview(): RoomPreview? = mutableRoom.value?.let { state ->
        RoomPreview(
            roomCode = state.session.roomCode,
            course = state.session.course,
            title = state.session.title,
            lecturerName = state.session.lecturerName,
            topic = state.topic,
            connected = state.connectedCount,
            live = state.isLive,
        )
    }

    /**
     * Admits a student. On success the [ServerMessage.Welcome] is already queued in [offer].
     * Returns `null` and queues a [ServerMessage.Rejected] when the student cannot join.
     */
    internal fun connect(
        hello: ClientMessage.Hello,
        offer: (String) -> Boolean,
        kick: () -> Unit,
    ): StudentConnection? = synchronized(lock) {
        val state = mutableRoom.value
        val rejection =
            when {
                hello.protocolVersion != Protocol.VERSION -> RejectReason.ProtocolMismatch

                state == null || state.session.roomCode !=
                    RoomCode.normalize(
                        hello.roomCode,
                    )
                -> RejectReason.UnknownRoom

                else -> null
            }
        if (rejection != null || state == null) {
            offer(Protocol.encode(ServerMessage.Rejected(rejection ?: RejectReason.UnknownRoom)))
            return null
        }
        val member = registry.memberFor(hello.deviceId)
        registry.connected(member)
        val joined = apply(state, RoomEvent.MemberJoined(member, hello.platform, clock.nowMillis()))
        val connection = StudentConnection(member, joined.revision, offer, kick)
        connections += connection
        connection.offer(Protocol.encode(ServerMessage.Welcome(member, StudentRedaction.redact(joined))))
        connection
    }

    /** Forgets a closed connection; the member is marked disconnected when it was their last one. */
    internal fun disconnect(connection: StudentConnection) = synchronized(lock) {
        if (!connections.remove(connection)) return@synchronized
        val state = mutableRoom.value ?: return@synchronized
        if (registry.disconnected(connection.memberId) ==
            0
        ) {
            apply(state, RoomEvent.MemberDisconnected(connection.memberId))
        }
    }

    /** Applies a request from a student and queues its acknowledgement. */
    internal fun handle(connection: StudentConnection, request: ClientMessage.Request) = synchronized(lock) {
        val member = connection.memberId
        if (registry.isDuplicate(member, request.requestId)) {
            connection.queueAck(ServerMessage.Ack(request.requestId, registry.questionOf(member, request.requestId)))
            return@synchronized
        }
        val state = mutableRoom.value ?: return@synchronized
        when (val outcome = StudentRequests.evaluate(state, member, request, clock.nowMillis())) {
            is RequestOutcome.Accepted -> {
                outcome.events.fold(state, ::apply)
                registry.remember(member, request.requestId, outcome.questionId)
                connection.queueAck(ServerMessage.Ack(request.requestId, outcome.questionId))
            }

            is RequestOutcome.Rejected -> {
                registry.remember(member, request.requestId)
                connection.queueAck(ServerMessage.Rejected(outcome.reason, request.requestId))
            }
        }
    }

    // endregion

    // region Timers and broadcasting

    /** Sends the queued events and acknowledgements to every student. Called 4 times per second. */
    fun flush() = synchronized(lock) {
        val events = batch.toList()
        batch.clear()
        val payloads = HashMap<Long, String?>()
        connections.toList().forEach { connection ->
            val text =
                payloads.getOrPut(connection.snapshotRevision) {
                    encodeStudentEvents(events, connection.snapshotRevision)
                }
            val acks = connection.drainAcks()
            val delivered =
                (text == null || connection.offer(text)) && acks.all { connection.offer(Protocol.encode(it)) }
            if (!delivered) {
                connections.remove(connection)
                connection.kick()
            }
        }
    }

    /** Runs the room clocks: quiz countdown, lost auto-reset, timeline sampling and heartbeats. */
    fun tick() = synchronized(lock) {
        val state = mutableRoom.value ?: return@synchronized
        val now = clock.nowMillis()
        var next = state
        next.quiz?.takeIf { it.phase == QuizPhase.Answering && now >= it.endsAtMillis }?.let {
            next = apply(next, RoomEvent.QuizLocked(it.question.id))
        }
        LostMeter.expiredMembers(next, now).takeIf { it.isNotEmpty() }?.let {
            next =
                apply(next, RoomEvent.LostExpired(it))
        }
        if (next.isLive && now - lastSampleMillis >= LostMeter.SAMPLE_INTERVAL_MILLIS) {
            lastSampleMillis = now
            next = apply(next, RoomEvent.LostSampled(LostMeter.sample(next, now)))
        }
        if (!next.isLive && now - lastHeartbeatMillis >= LostMeter.SAMPLE_INTERVAL_MILLIS) {
            lastHeartbeatMillis = now
            val heartbeat = Protocol.encode(ServerMessage.Events(emptyList()))
            connections.forEach { it.offer(heartbeat) }
        }
    }

    // endregion

    private inline fun command(crossinline event: (RoomState) -> RoomEvent?) {
        synchronized(lock) {
            val state = mutableRoom.value ?: return
            event(state)?.let { apply(state, it) }
        }
    }

    private fun apply(state: RoomState, event: RoomEvent): RoomState {
        val next = reduce(state, event)
        batch += next.revision to event
        mutableRoom.value = next
        return next
    }

    private companion object {
        const val DEFAULT_FLUSH_MILLIS = 250L
        const val TICK_MILLIS = 1_000L
    }
}
