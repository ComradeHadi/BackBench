package dev.backbench.core.ai

import dev.backbench.core.model.ContentOrigin

/** Offline recap: assembles takeaways from topics, answered questions, quiz outcomes and lost spikes. */
class HeuristicRecapWriter : RecapWriter {
    override suspend fun write(input: RecapInput): RecapDraft = writeNow(input)

    /** Synchronous variant of [write]. */
    fun writeNow(input: RecapInput): RecapDraft {
        val takeaways =
            buildList {
                if (input.topics.isNotEmpty()) add("We covered ${input.topics.joinToString(", ")}.")
                input.confusingTopics.firstOrNull()?.let {
                    add(
                        "Revisit “$it”: that's where the class felt most lost.",
                    )
                }
                input.quizOutcomes.filter { it.accuracyPercent < REVIEW_BELOW_PERCENT }.take(2).forEach {
                    add("Review: ${it.prompt.trimEnd('?')}? The answer is “${it.correctAnswer}”.")
                }
                input.answeredQuestions.take(2).forEach { add("Answered in class: “$it”") }
                input.openQuestions.firstOrNull()?.let { add("Still open, bring it to office hours: “$it”") }
            }.take(MAX_TAKEAWAYS)
        return RecapDraft(
            headline = input.title,
            takeaways = takeaways.ifEmpty { listOf("Thanks for joining ${input.title}.") },
            origin = ContentOrigin.Heuristic,
        )
    }

    private companion object {
        const val REVIEW_BELOW_PERCENT = 70
        const val MAX_TAKEAWAYS = 5
    }
}
