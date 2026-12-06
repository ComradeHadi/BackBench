package dev.backbench.server.room

import dev.backbench.core.model.MemberId
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizPhase
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.protocol.RejectReason
import dev.backbench.core.rules.QuestionRules
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.RoomState
import dev.backbench.core.util.RandomIds

/** Result of validating a student request. */
internal sealed interface RequestOutcome {
    data class Accepted(val events: List<RoomEvent>, val questionId: QuestionId? = null) : RequestOutcome

    data class Rejected(val reason: RejectReason) : RequestOutcome
}

/** Turns student requests into room events, enforcing who may do what and when. */
internal object StudentRequests {
    fun evaluate(state: RoomState, member: MemberId, request: ClientMessage.Request, nowMillis: Long): RequestOutcome {
        if (!state.isLive) return RequestOutcome.Rejected(RejectReason.SessionEnded)
        return when (request) {
            is ClientMessage.SetLost -> {
                accept(RoomEvent.LostSignalled(member, request.lost, nowMillis))
            }

            is ClientMessage.Ask -> {
                ask(state, request, nowMillis)
            }

            is ClientMessage.Vote -> {
                if (state.question(request.questionId) == null) {
                    RequestOutcome.Rejected(RejectReason.Invalid)
                } else {
                    accept(RoomEvent.QuestionVoted(request.questionId, member, request.voted))
                }
            }

            is ClientMessage.AnswerPulse -> {
                if (state.pulse?.takeIf { it.open }?.id != request.pulseId) {
                    RequestOutcome.Rejected(RejectReason.Invalid)
                } else {
                    accept(RoomEvent.PulseAnswered(request.pulseId, member, request.answer))
                }
            }

            is ClientMessage.AnswerQuiz -> {
                answerQuiz(state, member, request)
            }
        }
    }

    private fun ask(state: RoomState, request: ClientMessage.Ask, nowMillis: Long): RequestOutcome {
        if (state.questionsPaused) return RequestOutcome.Rejected(RejectReason.QuestionsPaused)
        if (!QuestionRules.isValid(request.text)) return RequestOutcome.Rejected(RejectReason.Invalid)
        val question =
            Question(
                id = QuestionId("q-${RandomIds.next()}"),
                text = QuestionRules.sanitize(request.text),
                askedAtMillis = nowMillis,
                topic = state.topic,
            )
        return RequestOutcome.Accepted(listOf(RoomEvent.QuestionAsked(question)), question.id)
    }

    private fun answerQuiz(state: RoomState, member: MemberId, request: ClientMessage.AnswerQuiz): RequestOutcome {
        val run = state.quiz
        val valid =
            run != null &&
                run.question.id == request.questionId &&
                run.phase == QuizPhase.Answering &&
                request.optionIndex in run.question.options.indices &&
                member !in run.answers
        return if (valid) {
            val answered = RoomEvent.QuizAnswered(request.questionId, member, request.optionIndex)
            val everyoneAnswered = state.connectedMembers.all { it.id == member || it.id in run.answers }
            val lock = RoomEvent.QuizLocked(request.questionId).takeIf { everyoneAnswered }
            RequestOutcome.Accepted(listOfNotNull(answered, lock))
        } else {
            RequestOutcome.Rejected(RejectReason.Invalid)
        }
    }

    private fun accept(event: RoomEvent) = RequestOutcome.Accepted(listOf(event))
}
