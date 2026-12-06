package dev.backbench.core.ai

import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionCluster
import dev.backbench.core.model.QuizQuestion

/** Groups similar student questions. */
fun interface QuestionClusterer {
    /** Returns groups of at least two questions each; questions may stay ungrouped. */
    suspend fun cluster(questions: List<Question>): List<QuestionCluster>
}

/** Writes multiple-choice questions from lecture notes. */
fun interface QuizGenerator {
    /** Generates up to [QuizRequest.count] valid questions. */
    suspend fun generate(request: QuizRequest): List<QuizQuestion>
}

/** Drafts the post-lecture recap. */
fun interface RecapWriter {
    /** Writes a recap the lecturer can edit before sending it. */
    suspend fun write(input: RecapInput): RecapDraft
}

/**
 * What to generate a quiz from.
 *
 * @property avoidPrompts prompts that already exist, so regenerated questions differ from them.
 * @property seed varies the output of deterministic generators between "regenerate" clicks.
 */
data class QuizRequest(
    val notes: String,
    val topic: String,
    val count: Int = DEFAULT_COUNT,
    val avoidPrompts: List<String> = emptyList(),
    val seed: Int = 0,
) {
    companion object {
        /** The quiz builder generates three questions at a time. */
        const val DEFAULT_COUNT: Int = 3
    }
}

/** The facts of a finished lecture that a recap is written from. */
data class RecapInput(
    val course: String,
    val title: String,
    val topics: List<String>,
    val answeredQuestions: List<String>,
    val openQuestions: List<String>,
    val quizOutcomes: List<QuizOutcome>,
    val confusingTopics: List<String>,
)

/** One quiz question and how the class did on it. */
data class QuizOutcome(val prompt: String, val correctAnswer: String, val accuracyPercent: Int)

/** A recap before the lecturer sends it. */
data class RecapDraft(val headline: String, val takeaways: List<String>, val origin: ContentOrigin)

/** How Backbench produces AI content right now; shown in the status pill. */
enum class AiMode {
    /** A local model served by Ollama on this laptop. Fully offline. */
    Local,

    /** A cloud model reached with the lecturer's own API key. */
    Cloud,

    /** Backbench's built-in heuristics. Always available. */
    Basic,
}
