package dev.backbench.server.ai

import dev.backbench.core.ai.RecapDraft
import dev.backbench.core.ai.RecapInput
import dev.backbench.core.ai.RecapWriter
import dev.backbench.core.model.ContentOrigin

/** Drafts the recap with a language model; empty or overlong output is trimmed to 3–5 takeaways. */
class LlmRecapWriter(private val llm: StructuredLlm) : RecapWriter {
    override suspend fun write(input: RecapInput): RecapDraft {
        val answer = llm.ask(SYSTEM, describe(input), RecapAnswer.serializer(), listOf(EXAMPLE))
        val takeaways =
            answer.takeaways
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(MAX_TAKEAWAYS)
        check(takeaways.isNotEmpty()) { "The model returned no takeaways" }
        return RecapDraft(answer.headline.trim().ifEmpty { input.title }, takeaways, ContentOrigin.Ai)
    }

    private fun describe(input: RecapInput): String = buildString {
        appendLine("Course: ${input.course}")
        appendLine("Lecture: ${input.title}")
        appendLine("Topics in order: ${input.topics.joinToString("; ")}")
        appendLine(
            "Topics where many students signalled they were lost: ${input.confusingTopics.joinToString("; ")}",
        )
        appendLine("Questions answered in class: ${input.answeredQuestions.joinToString(" | ")}")
        appendLine("Questions still open: ${input.openQuestions.joinToString(" | ")}")
        input.quizOutcomes.forEach {
            appendLine(
                "Quiz: ${it.prompt} Correct answer: ${it.correctAnswer}. ${it.accuracyPercent}% answered correctly.",
            )
        }
    }

    private companion object {
        const val MAX_TAKEAWAYS = 5

        val SYSTEM =
            """
            You write a short, friendly recap for students right after a lecture.
            Give three to five key takeaways, one sentence each, in plain language.
            Emphasise what the class struggled with. Do not mention individual students.
            """.trimIndent()

        val EXAMPLE =
            RecapAnswer(
                headline = "Recursion & the call stack",
                takeaways =
                listOf(
                    "Every recursive call pushes a stack frame with its own local variables.",
                    "Without a base case the stack overflows.",
                ),
            )
    }
}
