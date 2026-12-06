package dev.backbench.client

import dev.backbench.core.model.MemberId
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.RoomState

/**
 * Translates requests that are still in the outbox into the events the server will produce for
 * them, so the student sees the effect of a tap immediately, even while offline.
 */
internal object OptimisticEvents {
    fun of(pending: List<ClientMessage.Request>, me: MemberId, room: RoomState, nowMillis: Long): List<RoomEvent> =
        pending.mapNotNull { request ->
            when (request) {
                is ClientMessage.SetLost -> {
                    val alreadyLost = room.members[me]?.lostSinceMillis != null
                    if (request.lost && alreadyLost) null else RoomEvent.LostSignalled(me, request.lost, nowMillis)
                }

                is ClientMessage.Vote -> {
                    RoomEvent.QuestionVoted(request.questionId, me, request.voted)
                }

                is ClientMessage.AnswerPulse -> {
                    RoomEvent.PulseAnswered(request.pulseId, me, request.answer)
                }

                is ClientMessage.AnswerQuiz -> {
                    RoomEvent.QuizAnswered(request.questionId, me, request.optionIndex)
                }

                is ClientMessage.Ask -> {
                    null
                }
            }
        }
}
