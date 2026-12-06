package dev.backbench.client

import dev.backbench.core.model.Question
import dev.backbench.core.text.SimilarityIndex
import dev.backbench.core.text.TextNormalizer

/**
 * Suggests an existing question while the student types, so the wall collects upvotes instead of
 * duplicates. Runs entirely on the device: build it once per question list, query on every keystroke.
 */
class QuestionSuggestions(questions: List<Question>) {
    private val candidates = questions.filter { it.isVisible }.associateBy { it.id }
    private val index = SimilarityIndex(candidates.mapValues { (_, question) -> question.text })

    /** The most similar existing question to [draft], or `null` if nothing is close enough. */
    fun suggest(draft: String): Question? {
        if (TextNormalizer.tokens(draft).size < MIN_TOKENS) return null
        return index.query(draft, limit = 1).firstOrNull()?.let { candidates[it.key] }
    }

    private companion object {
        /** Two meaningful words are needed before suggesting anything. */
        const val MIN_TOKENS = 2
    }
}
