package dev.backbench.core.state

import dev.backbench.core.model.Member
import dev.backbench.core.model.MemberId
import dev.backbench.core.model.RoomPhase
import dev.backbench.core.model.TopicMarker

/**
 * Applies [event] to [state] and returns the new state.
 *
 * This single pure function is the rulebook of Backbench. The server runs it to decide the truth,
 * and every client (Android, iOS, web and the desktop lecturer view) runs it to stay in sync.
 * Events that do not apply to the current state (for example a vote for an unknown question)
 * leave the state unchanged apart from the [RoomState.revision].
 */
fun reduce(state: RoomState, event: RoomEvent): RoomState {
    val next =
        when (event) {
            is RoomEvent.MemberJoined -> state.onMemberJoined(event)
            is RoomEvent.MemberDisconnected -> state.updateMember(event.memberId) { it.copy(connected = false) }
            is RoomEvent.LostSignalled -> state.onLostSignalled(event)
            is RoomEvent.LostExpired -> state.clearLost { it.id in event.memberIds }
            is RoomEvent.LostSampled -> state.copy(lostSamples = state.lostSamples + event.sample)
            is RoomEvent.TopicChanged -> state.onTopicChanged(event)
            is RoomEvent.QuestionAsked -> state.onQuestionAsked(event)
            is RoomEvent.QuestionVoted -> state.onQuestionVoted(event)
            is RoomEvent.QuestionAnswered -> state.onQuestionAnswered(event)
            is RoomEvent.QuestionPinned -> state.updateQuestion(event.questionId) { it.copy(pinned = event.pinned) }
            is RoomEvent.QuestionHidden -> state.onQuestionHidden(event)
            is RoomEvent.QuestionsMerged -> state.onQuestionsMerged(event)
            is RoomEvent.ClustersUpdated -> state.copy(clusters = event.clusters)
            is RoomEvent.QuestionsPaused -> state.copy(questionsPaused = event.paused)
            is RoomEvent.PulseStarted -> state.onPulseStarted(event)
            is RoomEvent.PulseAnswered -> state.onPulseAnswered(event)
            is RoomEvent.PulseClosed -> state.onPulseClosed(event)
            is RoomEvent.QuizQuestionStarted -> state.onQuizStarted(event)
            is RoomEvent.QuizAnswered -> state.onQuizAnswered(event)
            is RoomEvent.QuizLocked -> state.onQuizLocked(event)
            is RoomEvent.QuizRevealed -> state.onQuizRevealed(event)
            RoomEvent.QuizEnded -> state.copy(quiz = null)
            is RoomEvent.RecapPublished -> state.copy(recap = event.recap)
            is RoomEvent.SessionEnded -> state.onSessionEnded()
        }
    return next.copy(revision = state.revision + 1)
}

/** Applies all [events] in order. */
fun reduceAll(state: RoomState, events: Iterable<RoomEvent>): RoomState = events.fold(state, ::reduce)

private fun RoomState.onMemberJoined(event: RoomEvent.MemberJoined): RoomState {
    val existing = members[event.memberId]
    val member =
        existing?.copy(connected = true, platform = event.platform)
            ?: Member(id = event.memberId, platform = event.platform, joinedAtMillis = event.atMillis)
    return copy(members = members + (member.id to member))
}

private fun RoomState.onLostSignalled(event: RoomEvent.LostSignalled): RoomState {
    if (!isLive) return this
    return updateMember(event.memberId) { member ->
        member.copy(lostSinceMillis = if (event.lost) event.atMillis else null)
    }
}

private fun RoomState.onTopicChanged(event: RoomEvent.TopicChanged): RoomState {
    val title = event.title.trim()
    if (title.isEmpty() || title == topic) return this
    return copy(
        topic = title,
        topicMarkers = topicMarkers + TopicMarker(event.atMillis, title),
    ).clearLost { true }
}

private fun RoomState.onSessionEnded(): RoomState = copy(
    phase = RoomPhase.Ended,
    quiz = null,
    pulse = pulse?.copy(open = false),
).clearLost { true }

internal inline fun RoomState.updateMember(id: MemberId, transform: (Member) -> Member): RoomState {
    val member = members[id] ?: return this
    return copy(members = members + (id to transform(member)))
}

internal inline fun RoomState.clearLost(predicate: (Member) -> Boolean): RoomState = copy(
    members =
    members.mapValues { (_, member) ->
        if (member.lostSinceMillis != null && predicate(member)) member.copy(lostSinceMillis = null) else member
    },
)
