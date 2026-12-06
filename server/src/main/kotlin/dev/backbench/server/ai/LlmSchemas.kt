package dev.backbench.server.ai

import ai.koog.agents.core.tools.annotations.LLMDescription
import kotlinx.serialization.Serializable

/** Structured output of the clustering prompt. */
@Serializable
@LLMDescription("Groups of student questions that ask about the same thing")
data class ClusterAnswer(
    @property:LLMDescription("Groups with at least two questions each. Leave unrelated questions out.")
    val groups: List<ClusterGroup>,
)

/** One group of similar questions. */
@Serializable
data class ClusterGroup(
    @property:LLMDescription("A short neutral title (max 8 words) summarising what these students ask")
    val summary: String,
    @property:LLMDescription("Numbers of the questions in this group, as listed in the prompt")
    val questionNumbers: List<Int>,
)

/** Structured output of the quiz prompt. */
@Serializable
data class QuizAnswer(
    @property:LLMDescription("The multiple-choice questions")
    val questions: List<QuizItem>,
)

/** One generated multiple-choice question. */
@Serializable
data class QuizItem(
    @property:LLMDescription("The question, answerable from the notes, one sentence")
    val prompt: String,
    @property:LLMDescription("Exactly four short answer options without letter prefixes")
    val options: List<String>,
    @property:LLMDescription("Zero-based index (0-3) of the single correct option")
    val correctIndex: Int,
    @property:LLMDescription("One or two sentences explaining why the answer is correct")
    val explanation: String,
)

/** Structured output of the recap prompt. */
@Serializable
data class RecapAnswer(
    @property:LLMDescription("A short title for the recap")
    val headline: String,
    @property:LLMDescription("Three to five key takeaways for students, one sentence each")
    val takeaways: List<String>,
)
