package dev.backbench.core.host

import dev.backbench.core.model.QuestionCluster
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.model.Recap
import dev.backbench.core.state.RoomState
import kotlinx.coroutines.flow.StateFlow

/**
 * The lecturer's in-process view of the room. The desktop UI talks to the authoritative room
 * directly through this interface; no loopback socket is involved.
 */
interface LecturerRoom {
    /** The complete, unredacted room, or `null` before a session starts. */
    val room: StateFlow<RoomState?>

    /** Starts a new session and returns its initial state. Any running session is ended first. */
    fun startSession(setup: SessionSetup): RoomState

    /** Ends the current session. Students stay connected so the recap can still reach them. */
    fun endSession()

    /** Marks a new topic; resets every lost signal. */
    fun changeTopic(title: String)

    /** Marks a question as answered or reopens it. */
    fun setAnswered(id: QuestionId, answered: Boolean)

    /** Pins a question to the projector or unpins it. */
    fun setPinned(id: QuestionId, pinned: Boolean)

    /** Hides a question from everyone. */
    fun hide(id: QuestionId)

    /** Merges [sources] into [target]. */
    fun merge(target: QuestionId, sources: List<QuestionId>)

    /** Pauses or resumes new questions. */
    fun setQuestionsPaused(paused: Boolean)

    /** Replaces the question groups. */
    fun updateClusters(clusters: List<QuestionCluster>)

    /** Starts a pulse check (closing the previous one). */
    fun startPulse()

    /** Closes the open pulse check. */
    fun closePulse()

    /** Launches [question] as question [index] of [total] with a countdown. The answer stays on this laptop. */
    fun launchQuizQuestion(quizId: String, question: QuizQuestion, index: Int, total: Int, durationSeconds: Int)

    /** Stops the countdown and locks the answers. */
    fun lockQuiz()

    /** Reveals the correct answer and the distribution. */
    fun revealQuiz()

    /** Closes the quiz takeover on every phone. */
    fun endQuiz()

    /** Sends the recap to every connected student. */
    fun publishRecap(recap: Recap)
}

/** What the lecturer fills in on the start screen. */
data class SessionSetup(
    val course: String,
    val title: String,
    val lecturerName: String,
    val topic: String,
    val roomCode: String? = null,
)
