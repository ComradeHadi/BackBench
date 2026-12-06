package dev.backbench.core.model

import kotlinx.serialization.Serializable

/**
 * An anonymous question on the wall. The author is never stored: students remember their own
 * question IDs locally on their device.
 *
 * @property voters members who upvoted; one vote per member, enforced by the reducer.
 * @property mergedInto when set, this question was merged into another one and is shown as part of it.
 * @property topic the lecture topic that was current when the question was asked.
 */
@Serializable
data class Question(
    val id: QuestionId,
    val text: String,
    val askedAtMillis: Long,
    val topic: String = "",
    val voters: Set<MemberId> = emptySet(),
    val answeredAtMillis: Long? = null,
    val pinned: Boolean = false,
    val hidden: Boolean = false,
    val mergedInto: QuestionId? = null,
) {
    /** Number of upvotes. */
    val votes: Int get() = voters.size

    /** Whether the lecturer marked the question as answered. */
    val isAnswered: Boolean get() = answeredAtMillis != null

    /** Whether the question should be listed on its own (not hidden, not merged away). */
    val isVisible: Boolean get() = !hidden && mergedInto == null
}

/**
 * A group of similar questions.
 *
 * @property summary short title describing what the students in the group are asking.
 * @property origin whether the grouping came from an AI model or from the offline heuristics.
 */
@Serializable
data class QuestionCluster(
    val id: String,
    val summary: String,
    val questionIds: List<QuestionId>,
    val origin: ContentOrigin,
)
