package dev.backbench.core

import dev.backbench.core.text.KeywordExtractor
import dev.backbench.core.text.SimilarityIndex
import dev.backbench.core.text.TextNormalizer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TextTest {
    private val questions =
        mapOf(
            1 to "Why does recursion need a base case?",
            2 to "How does the return address get popped from the call stack?",
            3 to "Can every recursive algorithm be rewritten as a loop?",
            4 to "What is the difference between the heap and the stack?",
        )

    @Test
    fun normalizerDropsStopWordsAndStems() {
        assertEquals(listOf("recursion", "base", "case"), TextNormalizer.tokens("Why does recursion need a base case?"))
        assertEquals(TextNormalizer.stem("frames"), TextNormalizer.stem("frame"))
        assertEquals("box", TextNormalizer.stem("boxes"))
        assertEquals("dependency", TextNormalizer.stem("dependencies"))
    }

    @Test
    fun similarQuestionIsSuggestedWhileTyping() {
        val index = SimilarityIndex(questions)
        val matches = index.query("why do we need a base case if the function just stops")
        assertEquals(1, matches.first().key)
        assertTrue(matches.first().score > SimilarityIndex.DEFAULT_THRESHOLD)
    }

    @Test
    fun unrelatedTextIsNotSuggested() {
        val index = SimilarityIndex(questions)
        assertTrue(index.query("When is the midterm exam?").isEmpty())
        assertTrue(index.query("   ").isEmpty())
    }

    @Test
    fun cosineIsSymmetricAndBounded() {
        val a = mapOf("stack" to 1.0, "frame" to 2.0)
        val b = mapOf("stack" to 2.0, "heap" to 1.0)
        assertEquals(SimilarityIndex.cosine(a, b), SimilarityIndex.cosine(b, a))
        assertEquals(1.0, SimilarityIndex.cosine(a, a), 1e-9)
        assertEquals(0.0, SimilarityIndex.cosine(a, emptyMap()))
    }

    @Test
    fun keywordsAreMostFrequentMeaningfulWords() {
        val keywords =
            KeywordExtractor.keywords(
                "Stack frames. The stack grows. Each frame holds variables. Stack!",
                limit = 2,
            )
        assertEquals(listOf("Stack", "frames"), keywords)
    }
}
