package dev.backbench.core.state

import dev.backbench.core.model.QuizPhase

/**
 * What students are allowed to see. The lecturer's replica is complete; the copy sent to students
 * hides quiz answers until the reveal and drops hidden questions entirely.
 */
object StudentRedaction {
    /** Returns the student-safe copy of [state]. */
    fun redact(state: RoomState): RoomState = state.copy(
        questions = state.questions.filterNot { it.hidden },
        quiz =
        state.quiz?.let { run ->
            if (run.phase == QuizPhase.Revealed) run else run.copy(answers = run.answers.mapValues { null })
        },
    )

    /** Returns the student-safe copy of [event], or `null` when students must not receive it at all. */
    fun redact(event: RoomEvent): RoomEvent? = when (event) {
        is RoomEvent.QuizAnswered -> event.copy(optionIndex = null)
        else -> event
    }
}
