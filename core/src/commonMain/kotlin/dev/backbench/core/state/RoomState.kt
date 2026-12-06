package dev.backbench.core.state

import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.LostSample
import dev.backbench.core.model.Member
import dev.backbench.core.model.MemberId
import dev.backbench.core.model.PulseCheck
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionCluster
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizQuestionResult
import dev.backbench.core.model.QuizRun
import dev.backbench.core.model.Recap
import dev.backbench.core.model.RoomPhase
import dev.backbench.core.model.SessionInfo
import dev.backbench.core.model.TopicMarker
import kotlinx.serialization.Serializable

/**
 * The complete, immutable state of a lecture room.
 *
 * The server owns the authoritative copy. Every client holds a replica that it keeps in sync by
 * applying the very same [RoomEvent]s with [reduce], so the two can never disagree about the rules.
 *
 * @property revision number of events applied so far; useful to detect stale replicas.
 */
@Serializable
data class RoomState(
    val session: SessionInfo,
    val phase: RoomPhase = RoomPhase.Live,
    val topic: String = "",
    val topicMarkers: List<TopicMarker> = emptyList(),
    val members: Map<MemberId, Member> = emptyMap(),
    val questions: List<Question> = emptyList(),
    val clusters: List<QuestionCluster> = emptyList(),
    val questionsPaused: Boolean = false,
    val pulse: PulseCheck? = null,
    val quiz: QuizRun? = null,
    val quizHistory: List<QuizQuestionResult> = emptyList(),
    val lostSamples: List<LostSample> = emptyList(),
    val recap: Recap? = null,
    val revision: Long = 0,
) {
    /** Members with an open connection. */
    val connectedMembers: List<Member> get() = members.values.filter { it.connected }

    /** Number of members with an open connection. */
    val connectedCount: Int get() = members.values.count { it.connected }

    /** Number of connected members who are currently lost. */
    val lostCount: Int get() = members.values.count { it.isLost }

    /** Connected members grouped by platform, for the joined-count icons. */
    val platformCounts: Map<ClientPlatform, Int>
        get() = connectedMembers.groupingBy { it.platform }.eachCount()

    /** Questions that are neither hidden nor merged into another question. */
    val visibleQuestions: List<Question> get() = questions.filter { it.isVisible }

    /** Looks up a question by [id]. */
    fun question(id: QuestionId): Question? = questions.firstOrNull { it.id == id }

    /** Questions that were merged into [id]. */
    fun mergedInto(id: QuestionId): List<Question> = questions.filter { it.mergedInto == id && !it.hidden }

    /** Whether the session is still accepting interaction. */
    val isLive: Boolean get() = phase == RoomPhase.Live

    companion object {
        /** Creates the initial state for a freshly started session. */
        fun start(session: SessionInfo, topic: String): RoomState = RoomState(
            session = session,
            topic = topic,
            topicMarkers =
            if (topic.isBlank()) {
                emptyList()
            } else {
                listOf(
                    TopicMarker(session.startedAtMillis, topic),
                )
            },
        )
    }
}
