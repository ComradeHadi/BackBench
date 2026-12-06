package dev.backbench.core.rules

import dev.backbench.core.model.MemberId
import dev.backbench.core.model.Question
import dev.backbench.core.state.RoomState

/** The upvote rules: one vote per member, never on hidden questions, merged questions forward their votes. */
object VoteRules {
    /**
     * Returns the question that a vote on [question] really counts for: the question itself, or the
     * question it was merged into. Returns `null` when the question cannot be voted on.
     */
    fun voteTarget(state: RoomState, question: Question): Question? {
        val target = question.mergedInto?.let(state::question) ?: question
        return target.takeUnless { it.hidden }
    }

    /** Adds or removes [memberId]'s vote. Adding twice is a no-op, so retries are safe. */
    fun applyVote(question: Question, memberId: MemberId, voted: Boolean): Question {
        val voters = if (voted) question.voters + memberId else question.voters - memberId
        return if (voters == question.voters) question else question.copy(voters = voters)
    }

    /** Whether [memberId] currently upvotes [question]. */
    fun hasVoted(question: Question, memberId: MemberId?): Boolean = memberId != null && memberId in question.voters
}
