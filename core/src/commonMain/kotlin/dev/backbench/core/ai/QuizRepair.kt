package dev.backbench.core.ai

import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.rules.QuizScoring

/**
 * Repairs small mistakes in model-generated quiz questions (stray whitespace, letter prefixes such
 * as "A) ", a fifth option) and rejects anything that still breaks the rules afterwards.
 */
object QuizRepair {
    private val LETTER_PREFIX = Regex("^\\s*(?:[A-Da-d][).:]|\\([A-Da-d]\\))\\s+")

    /** Returns a valid version of [question], or `null` if it cannot be repaired. */
    fun repair(question: QuizQuestion): QuizQuestion? {
        val options = question.options.map { it.replace(LETTER_PREFIX, "").trim() }
        val correct = options.getOrNull(question.correctIndex) ?: return null
        val trimmed =
            if (options.size > QuizQuestion.OPTION_COUNT) {
                (options.filter { it != correct }.take(QuizQuestion.OPTION_COUNT - 1) + correct)
                    .let { list -> list.sortedBy { options.indexOf(it) } }
            } else {
                options
            }
        val repaired =
            question.copy(
                prompt = question.prompt.trim(),
                options = trimmed,
                correctIndex = trimmed.indexOf(correct),
                explanation = question.explanation.trim(),
            )
        return repaired.takeIf { QuizScoring.validate(it).isEmpty() }
    }
}
