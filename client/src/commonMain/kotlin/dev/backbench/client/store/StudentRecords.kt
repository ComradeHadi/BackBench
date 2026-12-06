package dev.backbench.client.store

import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.model.QuizQuestionResult
import dev.backbench.core.protocol.ClientMessage
import kotlinx.serialization.Serializable

/** A request waiting in the outbox, tagged with the room it belongs to. */
@Serializable
data class OutboxEntry(val roomCode: String, val request: ClientMessage.Request)

/** A moment when this student tapped "I'm lost", kept only on the device. */
@Serializable
data class LostMoment(val roomCode: String, val atMillis: Long, val topic: String)

/** A private note the student wrote during a lecture. Never leaves the device. */
@Serializable
data class SavedNote(
    val id: String,
    val roomCode: String,
    val course: String,
    val topic: String,
    val atMillis: Long,
    val text: String,
)

/** An answered question as remembered in a stored recap. */
@Serializable
data class RecapQuestion(val text: String, val votes: Int, val answeredAtMillis: Long?, val askedByMe: Boolean)

/**
 * A lecture recap stored on the student's device after the lecturer sent it, so the Recap tab
 * works long after the laptop is gone.
 */
@Serializable
data class StoredRecap(
    val roomCode: String,
    val course: String,
    val title: String,
    val lecturerName: String,
    val startedAtMillis: Long,
    val durationMinutes: Int,
    val classSize: Int,
    val engagementPercent: Int,
    val headline: String,
    val takeaways: List<String>,
    val origin: ContentOrigin,
    val questions: List<RecapQuestion>,
    val quizResults: List<QuizQuestionResult>,
    val myQuizAnswers: Map<QuizQuestionId, Int>,
    val lostTopics: List<String>,
    val receivedAtMillis: Long,
)

/** Per-room facts remembered locally: the student's own question IDs and quiz answers. */
@Serializable
data class RoomMemory(
    val ownQuestionIds: Set<QuestionId> = emptySet(),
    val quizAnswers: Map<QuizQuestionId, Int> = emptyMap(),
)
