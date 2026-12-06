package dev.backbench.core.state

import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.LiveQuizQuestion
import dev.backbench.core.model.LostSample
import dev.backbench.core.model.MemberId
import dev.backbench.core.model.PulseAnswer
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionCluster
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.model.QuizReveal
import dev.backbench.core.model.Recap
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Everything that can happen in a room. Events are facts decided by the server; they carry their
 * own timestamps so that [reduce] stays a pure function.
 */
@Serializable
sealed interface RoomEvent {
    /** A student connected (or reconnected) to the room. */
    @Serializable
    @SerialName("member_joined")
    data class MemberJoined(val memberId: MemberId, val platform: ClientPlatform, val atMillis: Long) : RoomEvent

    /** A student's connection dropped. Their votes stay; their lost signal stops counting. */
    @Serializable
    @SerialName("member_disconnected")
    data class MemberDisconnected(val memberId: MemberId) : RoomEvent

    /** A student toggled "I'm lost". */
    @Serializable
    @SerialName("lost_signalled")
    data class LostSignalled(val memberId: MemberId, val lost: Boolean, val atMillis: Long) : RoomEvent

    /** Lost signals that are older than the auto-reset window were cleared. */
    @Serializable
    @SerialName("lost_expired")
    data class LostExpired(val memberIds: Set<MemberId>) : RoomEvent

    /** The server recorded a point of the lost-meter timeline. */
    @Serializable
    @SerialName("lost_sampled")
    data class LostSampled(val sample: LostSample) : RoomEvent

    /** The lecturer moved on to a new topic; every lost signal resets. */
    @Serializable
    @SerialName("topic_changed")
    data class TopicChanged(val title: String, val atMillis: Long) : RoomEvent

    /** A new anonymous question was posted. */
    @Serializable
    @SerialName("question_asked")
    data class QuestionAsked(val question: Question) : RoomEvent

    /** A student added or removed their upvote. */
    @Serializable
    @SerialName("question_voted")
    data class QuestionVoted(val questionId: QuestionId, val memberId: MemberId, val voted: Boolean) : RoomEvent

    /** The lecturer marked a question as answered (or reopened it). */
    @Serializable
    @SerialName("question_answered")
    data class QuestionAnswered(val questionId: QuestionId, val answered: Boolean, val atMillis: Long) : RoomEvent

    /** The lecturer pinned a question to the projector (or unpinned it). */
    @Serializable
    @SerialName("question_pinned")
    data class QuestionPinned(val questionId: QuestionId, val pinned: Boolean) : RoomEvent

    /** The lecturer hid a question from everyone. */
    @Serializable
    @SerialName("question_hidden")
    data class QuestionHidden(val questionId: QuestionId) : RoomEvent

    /** The lecturer merged [sourceIds] into [targetId]; their voters are combined. */
    @Serializable
    @SerialName("questions_merged")
    data class QuestionsMerged(val targetId: QuestionId, val sourceIds: List<QuestionId>) : RoomEvent

    /** The question groups were recomputed. */
    @Serializable
    @SerialName("clusters_updated")
    data class ClustersUpdated(val clusters: List<QuestionCluster>) : RoomEvent

    /** The lecturer paused or resumed new questions. */
    @Serializable
    @SerialName("questions_paused")
    data class QuestionsPaused(val paused: Boolean) : RoomEvent

    /** A pulse check started. */
    @Serializable
    @SerialName("pulse_started")
    data class PulseStarted(val pulseId: String, val atMillis: Long) : RoomEvent

    /** A student answered the pulse check. */
    @Serializable
    @SerialName("pulse_answered")
    data class PulseAnswered(val pulseId: String, val memberId: MemberId, val answer: PulseAnswer) : RoomEvent

    /** The pulse check closed. */
    @Serializable
    @SerialName("pulse_closed")
    data class PulseClosed(val pulseId: String) : RoomEvent

    /** A quiz question went live with a countdown. */
    @Serializable
    @SerialName("quiz_question_started")
    data class QuizQuestionStarted(
        val quizId: String,
        val index: Int,
        val total: Int,
        val question: LiveQuizQuestion,
        val durationSeconds: Int,
        val atMillis: Long,
    ) : RoomEvent

    /**
     * A student answered the live quiz question. [optionIndex] is `null` in the copy sent to
     * students, so the distribution stays private until the reveal.
     */
    @Serializable
    @SerialName("quiz_answered")
    data class QuizAnswered(val questionId: QuizQuestionId, val memberId: MemberId, val optionIndex: Int?) : RoomEvent

    /** Time ran out (or the lecturer stopped the timer); answers are locked. */
    @Serializable
    @SerialName("quiz_locked")
    data class QuizLocked(val questionId: QuizQuestionId) : RoomEvent

    /** The correct answer and the distribution were revealed. */
    @Serializable
    @SerialName("quiz_revealed")
    data class QuizRevealed(val questionId: QuizQuestionId, val reveal: QuizReveal) : RoomEvent

    /** The quiz was closed and students return to the class view. */
    @Serializable
    @SerialName("quiz_ended")
    data object QuizEnded : RoomEvent

    /** The lecturer sent the recap to every student. */
    @Serializable
    @SerialName("recap_published")
    data class RecapPublished(val recap: Recap) : RoomEvent

    /** The lecturer ended the session. */
    @Serializable
    @SerialName("session_ended")
    data class SessionEnded(val atMillis: Long) : RoomEvent
}
