package dev.backbench.core.model

import kotlinx.serialization.Serializable

/**
 * A multiple-choice quiz question as the lecturer authors it. It holds the answer, so it never
 * leaves the lecturer's laptop until the answer is revealed.
 */
@Serializable
data class QuizQuestion(
    val id: QuizQuestionId,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String = "",
    val origin: ContentOrigin = ContentOrigin.Human,
) {
    /** The public part of the question that students may see while answering. */
    fun toLive(): LiveQuizQuestion = LiveQuizQuestion(id = id, prompt = prompt, options = options, origin = origin)

    companion object {
        /** Every quiz question has exactly this many options (A–D). */
        const val OPTION_COUNT = 4
    }
}

/** The student-visible part of a quiz question: no correct answer, no explanation. */
@Serializable
data class LiveQuizQuestion(
    val id: QuizQuestionId,
    val prompt: String,
    val options: List<String>,
    val origin: ContentOrigin = ContentOrigin.Human,
)

/** Phases of a single quiz question. */
@Serializable
enum class QuizPhase {
    /** The countdown is running and students can answer. */
    Answering,

    /** Time is up; answers are locked but the result is not public yet. */
    Locked,

    /** The correct answer and the distribution are shown. */
    Revealed,
}

/**
 * The answer and distribution of a question, published when the lecturer reveals it.
 *
 * @property counts number of students per option, indexed like the options.
 */
@Serializable
data class QuizReveal(val correctIndex: Int, val explanation: String, val counts: List<Int>)

/**
 * The quiz question that is currently live.
 *
 * @property answers answer per member. For students the option is redacted to `null` until the reveal,
 *   so nobody can see the class distribution early.
 */
@Serializable
data class QuizRun(
    val quizId: String,
    val index: Int,
    val total: Int,
    val question: LiveQuizQuestion,
    val durationSeconds: Int,
    val startedAtMillis: Long,
    val phase: QuizPhase = QuizPhase.Answering,
    val answers: Map<MemberId, Int?> = emptyMap(),
    val reveal: QuizReveal? = null,
) {
    /** Epoch milliseconds when answering closes. */
    val endsAtMillis: Long get() = startedAtMillis + durationSeconds * MILLIS_PER_SECOND

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}

/** The archived outcome of one revealed quiz question, kept for the summary and the recap. */
@Serializable
data class QuizQuestionResult(
    val questionId: QuizQuestionId,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val counts: List<Int>,
) {
    /** Number of students who answered. */
    val answered: Int get() = counts.sum()

    /** Share of correct answers in `0.0..1.0`, or `0.0` when nobody answered. */
    val accuracy: Double get() = if (answered == 0) 0.0 else counts.getOrElse(correctIndex) { 0 }.toDouble() / answered
}
