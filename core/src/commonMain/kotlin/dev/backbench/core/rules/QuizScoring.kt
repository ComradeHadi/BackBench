package dev.backbench.core.rules

import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.model.QuizQuestionResult
import dev.backbench.core.model.QuizReveal
import dev.backbench.core.model.QuizRun
import kotlin.math.roundToInt

/** Scoring and validation for quizzes. */
object QuizScoring {
    /** Number of answers per option of [run]; answers that are redacted or out of range are ignored. */
    fun counts(run: QuizRun): List<Int> {
        val counts = IntArray(run.question.options.size)
        run.answers.values
            .filterNotNull()
            .filter { it in counts.indices }
            .forEach { counts[it]++ }
        return counts.toList()
    }

    /** The reveal of [question] given the live [run]. */
    fun reveal(question: QuizQuestion, run: QuizRun): QuizReveal = QuizReveal(
        correctIndex = question.correctIndex,
        explanation = question.explanation,
        counts = counts(run),
    )

    /** Percentage `0..100` of correct answers across [results], or `null` when nobody answered. */
    fun averageAccuracyPercent(results: List<QuizQuestionResult>): Int? {
        val answered = results.sumOf { it.answered }
        if (answered == 0) return null
        val correct = results.sumOf { it.counts.getOrElse(it.correctIndex) { 0 } }
        return (correct * PERCENT / answered).roundToInt()
    }

    /** A student's own score: how many of their [ownAnswers] match the revealed answers. */
    fun personalScore(results: List<QuizQuestionResult>, ownAnswers: Map<QuizQuestionId, Int>): PersonalScore {
        val attempted = results.filter { it.questionId in ownAnswers }
        val correct = attempted.count { ownAnswers[it.questionId] == it.correctIndex }
        return PersonalScore(correct = correct, total = results.size, answered = attempted.size)
    }

    /** Checks the structural rules every quiz question must satisfy. */
    fun validate(question: QuizQuestion): List<QuizProblem> = buildList {
        if (question.prompt.isBlank()) add(QuizProblem.EmptyPrompt)
        if (question.options.size != QuizQuestion.OPTION_COUNT) add(QuizProblem.WrongOptionCount)
        if (question.options.any { it.isBlank() }) add(QuizProblem.EmptyOption)
        if (question.options
                .map { it.trim().lowercase() }
                .toSet()
                .size != question.options.size
        ) {
            add(QuizProblem.DuplicateOptions)
        }
        if (question.correctIndex !in question.options.indices) add(QuizProblem.NoCorrectOption)
    }
}

/** A student's personal quiz result. */
data class PersonalScore(val correct: Int, val total: Int, val answered: Int) {
    /** Percentage `0..100` of correct answers out of all questions. */
    val percent: Int get() = if (total == 0) 0 else (correct * PERCENT / total).roundToInt()
}

private const val PERCENT = 100.0

/** Reasons a quiz question is not valid. */
enum class QuizProblem {
    EmptyPrompt,
    WrongOptionCount,
    EmptyOption,
    DuplicateOptions,
    NoCorrectOption,
}
