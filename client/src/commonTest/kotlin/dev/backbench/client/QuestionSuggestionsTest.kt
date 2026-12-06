package dev.backbench.client

import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QuestionSuggestionsTest {
    private val questions = listOf(
        Question(QuestionId("1"), "Why does recursion need a base case?", 0),
        Question(QuestionId("2"), "How does the return address get popped from the call stack?", 0),
        Question(QuestionId("3"), "Why do we need a base case at all?", 0, hidden = true),
    )

    @Test
    fun suggestsTheClosestVisibleQuestion() {
        val suggestion = QuestionSuggestions(questions).suggest("why do we need a base case if the function just stops")
        assertEquals(QuestionId("1"), suggestion?.id)
    }

    @Test
    fun staysQuietForShortOrUnrelatedDrafts() {
        val suggestions = QuestionSuggestions(questions)
        assertNull(suggestions.suggest("why"))
        assertNull(suggestions.suggest("When is the exam going to happen?"))
    }
}
