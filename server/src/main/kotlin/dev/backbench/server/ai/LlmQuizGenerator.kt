package dev.backbench.server.ai

import dev.backbench.core.ai.QuizGenerator
import dev.backbench.core.ai.QuizRepair
import dev.backbench.core.ai.QuizRequest
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.util.RandomIds

/**
 * Writes quiz questions from lecture notes with a language model. Every question is repaired and
 * validated (four options, exactly one correct); if too few survive, the model is asked once more.
 */
class LlmQuizGenerator(private val llm: StructuredLlm) : QuizGenerator {
    override suspend fun generate(request: QuizRequest): List<QuizQuestion> {
        val accepted = mutableListOf<QuizQuestion>()
        repeat(ATTEMPTS) {
            if (accepted.size >= request.count) return accepted.take(request.count)
            val avoid = request.avoidPrompts + accepted.map { it.prompt }
            val answer =
                llm.ask(
                    SYSTEM,
                    userPrompt(request, request.count - accepted.size, avoid),
                    QuizAnswer.serializer(),
                    listOf(EXAMPLE),
                )
            accepted +=
                answer.questions.mapNotNull(::toQuestion).filter { candidate ->
                    avoid.none { it.equals(candidate.prompt, ignoreCase = true) }
                }
        }
        return accepted.take(request.count)
    }

    private fun toQuestion(item: QuizItem): QuizQuestion? = QuizRepair.repair(
        QuizQuestion(
            id = QuizQuestionId("ai-${RandomIds.next()}"),
            prompt = item.prompt,
            options = item.options,
            correctIndex = item.correctIndex,
            explanation = item.explanation,
            origin = ContentOrigin.Ai,
        ),
    )

    private fun userPrompt(request: QuizRequest, count: Int, avoid: List<String>): String = buildString {
        appendLine("Lecture topic: ${request.topic}")
        appendLine("Write $count multiple-choice questions that check understanding of these notes.")
        if (avoid.isNotEmpty()) appendLine("Do not repeat these questions: ${avoid.joinToString(" | ")}")
        appendLine("Notes:")
        append(request.notes.take(MAX_NOTES_CHARS))
    }

    private companion object {
        const val ATTEMPTS = 2
        const val MAX_NOTES_CHARS = 12_000

        val SYSTEM =
            """
            You write short concept-check questions for a live university lecture.
            Each question has exactly four plausible options and exactly one correct option.
            Questions must be answerable from the notes. No trick questions, no "all of the above".
            """.trimIndent()

        val EXAMPLE =
            QuizAnswer(
                listOf(
                    QuizItem(
                        prompt = "What happens to the call stack when a recursive function reaches its base case?",
                        options =
                        listOf(
                            "A new frame is pushed",
                            "Frames start popping and return values to callers",
                            "The whole stack is cleared at once",
                            "Control moves to the heap",
                        ),
                        correctIndex = 1,
                        explanation = "The base case stops the descent, so frames unwind in LIFO order.",
                    ),
                ),
            )
    }
}
