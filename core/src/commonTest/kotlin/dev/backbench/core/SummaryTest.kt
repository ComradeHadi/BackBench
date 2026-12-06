package dev.backbench.core

import dev.backbench.core.Fixtures.START
import dev.backbench.core.Fixtures.alice
import dev.backbench.core.model.LostSample
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizReveal
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.reduceAll
import dev.backbench.core.summary.SessionSummary
import kotlin.test.Test
import kotlin.test.assertEquals

class SummaryTest {
    private val minute = 60_000L

    @Test
    fun spikesAreAnnotatedWithTheTopicOfTheirTime() {
        val percents = listOf(0, 5, 32, 10, 8, 8, 10, 12, 26, 12, 3)
        val events =
            buildList {
                add(RoomEvent.TopicChanged("Frames", START + 2 * minute))
                add(RoomEvent.TopicChanged("Base cases", START + 7 * minute))
                percents.forEachIndexed { index, percent ->
                    add(RoomEvent.LostSampled(LostSample(START + index * minute, percent, percent, 100)))
                }
            }
        val summary = SessionSummary.of(reduceAll(Fixtures.room(), events), START + 11 * minute)
        assertEquals(listOf(32, 26), summary.spikes.map { it.sample.percent })
        assertEquals(listOf("Frames", "Base cases"), summary.spikes.map { it.topic })
        assertEquals(11 * minute, summary.durationMillis)
        assertEquals(100, summary.peakConnected)
    }

    @Test
    fun topQuestionsAndQuizAccuracy() {
        val q1 = QuestionId("q1")
        val state =
            reduceAll(
                Fixtures.room(Fixtures.ALICE),
                listOf(
                    RoomEvent.QuestionAsked(Fixtures.question("q1")),
                    RoomEvent.QuestionAsked(Fixtures.question("q2", "Other?")),
                    RoomEvent.QuestionVoted(QuestionId("q2"), alice, true),
                    RoomEvent.QuestionAnswered(q1, true, START),
                    Fixtures.quizStarted(),
                    RoomEvent.QuizRevealed(Fixtures.quizQuestion.id, QuizReveal(1, "", listOf(1, 3, 0, 0))),
                ),
            )
        val summary = SessionSummary.of(state, START)
        assertEquals(listOf("q2", "q1"), summary.topQuestions.map { it.question.id.value })
        assertEquals(1, summary.answeredCount)
        assertEquals(75, summary.averageAccuracyPercent)
        val input = summary.recapInput(state)
        assertEquals(listOf("Why do we need a base case?"), input.answeredQuestions)
        assertEquals(75, input.quizOutcomes.single().accuracyPercent)
    }
}
