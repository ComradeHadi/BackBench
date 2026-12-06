package dev.backbench.core.protocol

import dev.backbench.core.model.MemberId
import dev.backbench.core.model.QuestionId
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.RoomState
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Messages the lecturer's laptop sends to students. */
@Serializable
sealed interface ServerMessage {
    /**
     * Reply to [ClientMessage.Hello]: who you are in this room and the full current state.
     * Sent again after every reconnect, so a client never has to replay missed events.
     */
    @Serializable
    @SerialName("welcome")
    data class Welcome(val memberId: MemberId, val state: RoomState) : ServerMessage

    /** Events to apply in order with the shared reducer. Batched to at most a few messages per second. */
    @Serializable
    @SerialName("events")
    data class Events(val events: List<RoomEvent>) : ServerMessage

    /** A request from the outbox was processed and can be dropped. */
    @Serializable
    @SerialName("ack")
    data class Ack(val requestId: String, val questionId: QuestionId? = null) : ServerMessage

    /** The request or the connection was refused. */
    @Serializable
    @SerialName("rejected")
    data class Rejected(val reason: RejectReason, val requestId: String? = null) : ServerMessage
}

/** Why the server refused something. */
@Serializable
enum class RejectReason {
    /** The client speaks an incompatible protocol version. */
    ProtocolMismatch,

    /** No live session with that room code. */
    UnknownRoom,

    /** The session has ended. */
    SessionEnded,

    /** The lecturer paused new questions. */
    QuestionsPaused,

    /** The request was malformed or not allowed right now. */
    Invalid,
}
