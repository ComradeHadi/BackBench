package dev.backbench.core.state

import dev.backbench.core.model.PulseCheck
import dev.backbench.core.model.QuizPhase
import dev.backbench.core.model.QuizQuestionResult
import dev.backbench.core.model.QuizRun

internal fun RoomState.onPulseStarted(event: RoomEvent.PulseStarted): RoomState {
    if (!isLive) return this
    return copy(pulse = PulseCheck(id = event.pulseId, startedAtMillis = event.atMillis))
}

internal fun RoomState.onPulseAnswered(event: RoomEvent.PulseAnswered): RoomState {
    val current = pulse ?: return this
    if (current.id != event.pulseId || !current.open) return this
    return copy(pulse = current.copy(responses = current.responses + (event.memberId to event.answer)))
}

internal fun RoomState.onPulseClosed(event: RoomEvent.PulseClosed): RoomState {
    val current = pulse ?: return this
    if (current.id != event.pulseId) return this
    return copy(pulse = current.copy(open = false))
}

internal fun RoomState.onQuizStarted(event: RoomEvent.QuizQuestionStarted): RoomState {
    if (!isLive) return this
    return copy(
        quiz =
        QuizRun(
            quizId = event.quizId,
            index = event.index,
            total = event.total,
            question = event.question,
            durationSeconds = event.durationSeconds,
            startedAtMillis = event.atMillis,
        ),
    )
}

internal fun RoomState.onQuizAnswered(event: RoomEvent.QuizAnswered): RoomState {
    val run = quiz ?: return this
    val accepts =
        run.question.id == event.questionId &&
            run.phase == QuizPhase.Answering &&
            event.memberId !in run.answers
    if (!accepts) return this
    return copy(quiz = run.copy(answers = run.answers + (event.memberId to event.optionIndex)))
}

internal fun RoomState.onQuizLocked(event: RoomEvent.QuizLocked): RoomState {
    val run = quiz ?: return this
    if (run.question.id != event.questionId || run.phase != QuizPhase.Answering) return this
    return copy(quiz = run.copy(phase = QuizPhase.Locked))
}

internal fun RoomState.onQuizRevealed(event: RoomEvent.QuizRevealed): RoomState {
    val run = quiz ?: return this
    if (run.question.id != event.questionId) return this
    val result =
        QuizQuestionResult(
            questionId = run.question.id,
            prompt = run.question.prompt,
            options = run.question.options,
            correctIndex = event.reveal.correctIndex,
            explanation = event.reveal.explanation,
            counts = event.reveal.counts,
        )
    return copy(
        quiz = run.copy(phase = QuizPhase.Revealed, reveal = event.reveal),
        quizHistory = quizHistory.filterNot { it.questionId == result.questionId } + result,
    )
}
