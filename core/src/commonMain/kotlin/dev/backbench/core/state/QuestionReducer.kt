package dev.backbench.core.state

import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionId
import dev.backbench.core.rules.VoteRules

internal fun RoomState.onQuestionAsked(event: RoomEvent.QuestionAsked): RoomState {
    if (question(event.question.id) != null) return this
    return copy(questions = questions + event.question)
}

internal fun RoomState.onQuestionVoted(event: RoomEvent.QuestionVoted): RoomState {
    if (!isLive) return this
    val target = question(event.questionId)?.let { VoteRules.voteTarget(this, it) } ?: return this
    return updateQuestion(target.id) { VoteRules.applyVote(it, event.memberId, event.voted) }
}

internal fun RoomState.onQuestionAnswered(event: RoomEvent.QuestionAnswered): RoomState =
    updateQuestion(event.questionId) { question ->
        question.copy(answeredAtMillis = if (event.answered) question.answeredAtMillis ?: event.atMillis else null)
    }

internal fun RoomState.onQuestionHidden(event: RoomEvent.QuestionHidden): RoomState = copy(
    questions = questions.map { if (it.id == event.questionId) it.copy(hidden = true, pinned = false) else it },
    clusters =
    clusters.mapNotNull { cluster ->
        val remaining = cluster.questionIds - event.questionId
        if (remaining.size < 2) null else cluster.copy(questionIds = remaining)
    },
)

internal fun RoomState.onQuestionsMerged(event: RoomEvent.QuestionsMerged): RoomState {
    val target = question(event.targetId) ?: return this
    val sources = event.sourceIds.toSet() - target.id
    if (sources.isEmpty() || target.mergedInto != null) return this
    val absorbedVoters = questions.filter { it.id in sources }.flatMap { it.voters }
    val merged =
        questions.map { question ->
            when {
                question.id == target.id -> {
                    question.copy(voters = question.voters + absorbedVoters)
                }

                question.id in sources || question.mergedInto in sources -> {
                    question.copy(
                        mergedInto = target.id,
                        pinned = false,
                    )
                }

                else -> {
                    question
                }
            }
        }
    return copy(
        questions = merged,
        clusters =
        clusters.mapNotNull { cluster ->
            val remaining = cluster.questionIds.filterNot { it in sources }
            if (remaining.size < 2) null else cluster.copy(questionIds = remaining)
        },
    )
}

internal inline fun RoomState.updateQuestion(id: QuestionId, transform: (Question) -> Question): RoomState {
    if (questions.none { it.id == id }) return this
    return copy(questions = questions.map { if (it.id == id) transform(it) else it })
}
