package dev.backbench.client

import dev.backbench.client.store.OutboxEntry
import dev.backbench.core.model.Member
import dev.backbench.core.model.MemberId
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.protocol.JoinTarget
import dev.backbench.core.protocol.RejectReason
import dev.backbench.core.state.RoomState

/** Connection lifecycle as shown to the student. */
sealed interface ConnectionStatus {
    /** Not joined to any room. */
    data object Idle : ConnectionStatus

    /** First connection attempt in progress. */
    data object Connecting : ConnectionStatus

    /** Live and in sync. */
    data object Connected : ConnectionStatus

    /** Lost the connection; retrying [attempt] at [retryAtMillis]. */
    data class Reconnecting(val attempt: Int, val retryAtMillis: Long) : ConnectionStatus

    /** The laptop refused the connection for good. */
    data class Rejected(val reason: RejectReason) : ConnectionStatus
}

/**
 * Everything the student UI renders.
 *
 * @property room the replica of the room, including this device's not-yet-acknowledged actions.
 * @property outbox requests waiting to be delivered.
 * @property lastError description of the last network problem, for diagnostics.
 */
data class ClientState(
    val target: JoinTarget? = null,
    val connection: ConnectionStatus = ConnectionStatus.Idle,
    val memberId: MemberId? = null,
    val room: RoomState? = null,
    val outbox: List<OutboxEntry> = emptyList(),
    val ownQuestionIds: Set<QuestionId> = emptySet(),
    val ownQuizAnswers: Map<QuizQuestionId, Int> = emptyMap(),
    val lastError: String? = null,
) {
    /** This device's member record. */
    val me: Member? get() = memberId?.let { room?.members?.get(it) }

    /** Whether this student currently signals "I'm lost". */
    val isLost: Boolean get() = me?.lostSinceMillis != null

    /** Questions typed while offline that are still waiting to be posted. */
    val pendingQuestions: List<ClientMessage.Ask>
        get() =
            outbox
                .filter { it.roomCode == target?.roomCode }
                .map { it.request }
                .filterIsInstance<ClientMessage.Ask>()

    /** Whether this device asked [question]. */
    fun isMine(question: Question): Boolean = question.id in ownQuestionIds

    /** Whether this device upvoted [question]. */
    fun hasVoted(question: Question): Boolean = memberId != null && memberId in question.voters
}
