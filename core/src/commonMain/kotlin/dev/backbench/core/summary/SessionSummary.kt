package dev.backbench.core.summary

import dev.backbench.core.ai.QuizOutcome
import dev.backbench.core.ai.RecapInput
import dev.backbench.core.model.LostSample
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuizQuestionResult
import dev.backbench.core.rules.QuizScoring
import dev.backbench.core.state.RoomState
import kotlin.math.roundToInt

/**
 * Everything the session summary screen shows, derived purely from a [RoomState].
 *
 * @property spikes the highest peaks of the lost meter, each annotated with the topic at that time.
 */
data class SessionSummary(
    val durationMillis: Long,
    val peakConnected: Int,
    val questionCount: Int,
    val answeredCount: Int,
    val averageAccuracyPercent: Int?,
    val timeline: List<LostSample>,
    val spikes: List<LostSpike>,
    val topQuestions: List<RankedQuestion>,
    val quizResults: List<QuizQuestionResult>,
) {
    companion object {
        /** Builds the summary of [state] as of [endMillis]. */
        fun of(state: RoomState, endMillis: Long): SessionSummary = SessionSummary(
            durationMillis = (endMillis - state.session.startedAtMillis).coerceAtLeast(0),
            peakConnected = maxOf(state.lostSamples.maxOfOrNull { it.connected } ?: 0, state.connectedCount),
            questionCount = state.questions.count { !it.hidden },
            answeredCount = state.questions.count { !it.hidden && it.isAnswered },
            averageAccuracyPercent = QuizScoring.averageAccuracyPercent(state.quizHistory),
            timeline = state.lostSamples,
            spikes = SpikeDetector.spikes(state),
            topQuestions = rankQuestions(state),
            quizResults = state.quizHistory,
        )

        private const val TOP_QUESTIONS = 5

        private fun rankQuestions(state: RoomState): List<RankedQuestion> = state.visibleQuestions
            .map { RankedQuestion(it, mergedCount = state.mergedInto(it.id).size) }
            .sortedWith(
                compareByDescending<RankedQuestion> { it.question.votes }.thenBy { it.question.askedAtMillis },
            ).take(TOP_QUESTIONS)
    }

    /** The facts a recap is written from. */
    fun recapInput(state: RoomState): RecapInput = RecapInput(
        course = state.session.course,
        title = state.session.title,
        topics = state.topicMarkers.map { it.title }.distinct(),
        answeredQuestions = topQuestions.filter { it.question.isAnswered }.map { it.question.text },
        openQuestions = topQuestions.filterNot { it.question.isAnswered }.map { it.question.text },
        quizOutcomes =
        quizResults.map {
            QuizOutcome(
                prompt = it.prompt,
                correctAnswer = it.options.getOrElse(it.correctIndex) { "" },
                accuracyPercent = (it.accuracy * PERCENT).roundToInt(),
            )
        },
        confusingTopics = spikes.mapNotNull { it.topic.takeIf(String::isNotBlank) }.distinct(),
    )
}

private const val PERCENT = 100

/** A question with how many similar questions were merged into it. */
data class RankedQuestion(val question: Question, val mergedCount: Int)

/** A peak of the lost meter. */
data class LostSpike(val sample: LostSample, val topic: String)
