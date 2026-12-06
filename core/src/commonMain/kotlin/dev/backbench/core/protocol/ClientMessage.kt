package dev.backbench.core.protocol

import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.PulseAnswer
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizQuestionId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Messages a student client sends to the lecturer's laptop over the WebSocket. */
@Serializable
sealed interface ClientMessage {
    /**
     * First message on every connection.
     *
     * @property deviceId random ID stored on the device. The server only uses it to recognise a
     *   reconnecting device and never shares it with anybody, the lecturer included.
     */
    @Serializable
    @SerialName("hello")
    data class Hello(
        val protocolVersion: Int,
        val roomCode: String,
        val deviceId: String,
        val platform: ClientPlatform,
    ) : ClientMessage

    /** Messages that come from the outbox and are acknowledged with [ServerMessage.Ack]. */
    @Serializable
    sealed interface Request : ClientMessage {
        /** Client-generated ID used to acknowledge the request and to drop duplicates after a reconnect. */
        val requestId: String
    }

    /** Toggle "I'm lost". */
    @Serializable
    @SerialName("set_lost")
    data class SetLost(override val requestId: String, val lost: Boolean) : Request

    /** Post a new anonymous question. */
    @Serializable
    @SerialName("ask")
    data class Ask(override val requestId: String, val text: String) : Request

    /** Add or remove an upvote. */
    @Serializable
    @SerialName("vote")
    data class Vote(override val requestId: String, val questionId: QuestionId, val voted: Boolean) : Request

    /** Answer the open pulse check. */
    @Serializable
    @SerialName("answer_pulse")
    data class AnswerPulse(override val requestId: String, val pulseId: String, val answer: PulseAnswer) : Request

    /** Lock in an answer to the live quiz question. */
    @Serializable
    @SerialName("answer_quiz")
    data class AnswerQuiz(override val requestId: String, val questionId: QuizQuestionId, val optionIndex: Int) :
        Request
}
