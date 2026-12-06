package dev.backbench.core

import dev.backbench.core.ai.HeuristicQuestionClusterer
import dev.backbench.core.ai.HeuristicQuizGenerator
import dev.backbench.core.ai.HeuristicRecapWriter
import dev.backbench.core.ai.QuizOutcome
import dev.backbench.core.ai.QuizRepair
import dev.backbench.core.ai.QuizRequest
import dev.backbench.core.ai.RecapInput
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.rules.QuizScoring
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AiHeuristicsTest {
    private val notes =
        """
        When a subroutine executes, the runtime constructs an activation record containing the return address and local variables.
        Each recursive call pushes a new activation record onto the call stack.
        When the base case evaluates to true, recursion stops and the stack unwinds by popping frames in LIFO order.
        Without a base case the recursion continues until the stack overflows and the program crashes.
        Tail recursion lets a compiler reuse the current activation record instead of allocating a new frame.
        The heap stores dynamically allocated objects, while the stack stores frames for active calls.
        """.trimIndent()

    @Test
    fun clustererGroupsSimilarQuestions() = runTest {
        val questions =
            listOf(
                Fixtures.question("1", "Why does recursion need a base case?"),
                Fixtures.question("2", "What happens without a base case in recursion?"),
                Fixtures.question("3", "Is the heap faster than the stack?"),
                Fixtures.question("4", "Why is a base case needed for recursion to stop?"),
            )
        val clusters = HeuristicQuestionClusterer().cluster(questions)
        assertEquals(1, clusters.size)
        assertEquals(
            setOf("1", "2", "4"),
            clusters
                .single()
                .questionIds
                .map(QuestionId::value)
                .toSet(),
        )
        assertEquals(ContentOrigin.Heuristic, clusters.single().origin)
    }

    @Test
    fun clustererIgnoresAnsweredAndSingleQuestions() {
        val clusterer = HeuristicQuestionClusterer()
        assertTrue(clusterer.clusterNow(listOf(Fixtures.question("1"))).isEmpty())
        val answered = Fixtures.question("2").copy(answeredAtMillis = 1)
        assertTrue(clusterer.clusterNow(listOf(Fixtures.question("1"), answered)).isEmpty())
    }

    @Test
    fun summariesAreCutAtWordBoundaries() {
        val summary = HeuristicQuestionClusterer.summarize("one two three four five", maxLength = 12)
        assertEquals("one two…", summary)
    }

    @Test
    fun quizGeneratorProducesValidQuestionsFromNotes() = runTest {
        val questions = HeuristicQuizGenerator().generate(QuizRequest(notes = notes, topic = "Recursion"))
        assertEquals(3, questions.size)
        questions.forEach { question ->
            assertTrue(QuizScoring.validate(question).isEmpty(), "invalid: $question")
            assertTrue(question.prompt.contains("_____"))
            assertEquals(ContentOrigin.Heuristic, question.origin)
        }
    }

    @Test
    fun quizGeneratorAvoidsExistingPromptsAndNeedsNotes() {
        val generator = HeuristicQuizGenerator()
        val first = generator.generateNow(QuizRequest(notes, "Recursion", count = 1))
        val second =
            generator.generateNow(
                QuizRequest(notes, "Recursion", count = 1, avoidPrompts = first.map { it.prompt }),
            )
        assertTrue(first.single().prompt != second.single().prompt)
        assertTrue(generator.generateNow(QuizRequest("", "Recursion")).isEmpty())
    }

    @Test
    fun recapWriterMentionsWeakQuizQuestions() {
        val draft =
            HeuristicRecapWriter().writeNow(
                RecapInput(
                    course = "CS 204",
                    title = "Recursion",
                    topics = listOf("Call stack", "Base cases"),
                    answeredQuestions = listOf("Why a base case?"),
                    openQuestions = listOf("Is the heap faster?"),
                    quizOutcomes = listOf(QuizOutcome("What pops a frame?", "Returning", 40)),
                    confusingTopics = listOf("Base cases"),
                ),
            )
        assertEquals("Recursion", draft.headline)
        assertTrue(draft.takeaways.any { it.contains("Returning") })
        assertTrue(draft.takeaways.size <= 5)
    }

    @Test
    fun repairStripsLetterPrefixesAndExtraOptions() {
        val raw =
            QuizQuestion(
                id = Fixtures.quizQuestion.id,
                prompt = "  What pops a frame? ",
                options = listOf("A) Return", "B) Call", "C) Loop", "D) Throw", "E) Sleep"),
                correctIndex = 0,
            )
        val repaired = QuizRepair.repair(raw)
        assertEquals(listOf("Return", "Call", "Loop", "Throw"), repaired?.options)
        assertEquals(0, repaired?.correctIndex)
        assertEquals("What pops a frame?", repaired?.prompt)
        assertNull(QuizRepair.repair(raw.copy(correctIndex = 9)))
        assertNull(QuizRepair.repair(raw.copy(options = listOf("a", "a", "b", "c"))))
    }
}
