package dev.backbench.core.ai

import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.rules.QuizScoring
import dev.backbench.core.text.KeywordExtractor
import dev.backbench.core.text.TextNormalizer
import kotlin.random.Random

/**
 * Offline quiz generation: turns key sentences of the notes into "fill in the term" questions,
 * using the other key terms of the notes as distractors.
 */
class HeuristicQuizGenerator : QuizGenerator {
    override suspend fun generate(request: QuizRequest): List<QuizQuestion> = generateNow(request)

    /** Synchronous variant of [generate]. */
    fun generateNow(request: QuizRequest): List<QuizQuestion> {
        val keywords = KeywordExtractor.keywords(request.notes, limit = KEYWORD_POOL)
        if (keywords.size < QuizQuestion.OPTION_COUNT) return emptyList()
        val random = Random(request.seed)
        val avoid = request.avoidPrompts.toSet()
        val usedAnswers = mutableSetOf<String>()
        val questions = mutableListOf<QuizQuestion>()
        sentences(request.notes).shuffled(random).forEach { sentence ->
            if (questions.size < request.count) {
                questionFor(sentence, keywords, usedAnswers, random)
                    ?.takeIf { it.prompt !in avoid && QuizScoring.validate(it).isEmpty() }
                    ?.let { question ->
                        usedAnswers += question.options[question.correctIndex].lowercase()
                        questions += question
                    }
            }
        }
        return questions
    }

    private fun questionFor(
        sentence: String,
        keywords: List<String>,
        usedAnswers: Set<String>,
        random: Random,
    ): QuizQuestion? {
        val answer =
            keywords.firstOrNull { it.lowercase() !in usedAnswers && wordPattern(it).containsMatchIn(sentence) }
                ?: return null
        val answerStem = TextNormalizer.stem(answer.lowercase())
        val distractors =
            keywords
                .filter { TextNormalizer.stem(it.lowercase()) != answerStem }
                .shuffled(random)
                .take(QuizQuestion.OPTION_COUNT - 1)
        if (distractors.size < QuizQuestion.OPTION_COUNT - 1) return null
        val options = (distractors + answer).shuffled(random)
        val blanked = sentence.replace(wordPattern(answer), BLANK)
        return QuizQuestion(
            id = QuizQuestionId("h-${sentence.hashCode().toUInt().toString(RADIX)}"),
            prompt = "Which term completes the statement? “$blanked”",
            options = options.map { it.replaceFirstChar(Char::uppercaseChar) },
            correctIndex = options.indexOf(answer),
            explanation = sentence,
            origin = ContentOrigin.Heuristic,
        )
    }

    private companion object {
        const val KEYWORD_POOL = 16
        const val MIN_SENTENCE = 40
        const val MAX_SENTENCE = 240
        const val BLANK = "_____"
        const val RADIX = 36
        val SENTENCE_END = Regex("(?<=[.!?])\\s+|\\n+")

        fun wordPattern(word: String) = Regex("\\b${Regex.escape(word)}\\b", RegexOption.IGNORE_CASE)

        fun sentences(notes: String): List<String> = notes
            .split(SENTENCE_END)
            .map { it.trim() }
            .filter { it.length in MIN_SENTENCE..MAX_SENTENCE }
            .distinct()
    }
}
