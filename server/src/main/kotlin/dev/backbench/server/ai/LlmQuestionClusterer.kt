package dev.backbench.server.ai

import dev.backbench.core.ai.HeuristicQuestionClusterer
import dev.backbench.core.ai.QuestionClusterer
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionCluster

/** Groups questions with a language model. Output is validated: unknown or reused numbers are dropped. */
class LlmQuestionClusterer(private val llm: StructuredLlm) : QuestionClusterer {
    override suspend fun cluster(questions: List<Question>): List<QuestionCluster> {
        val candidates = questions.filter { it.isVisible && !it.isAnswered }
        if (candidates.size < 2) return emptyList()
        val listing = candidates.mapIndexed { index, question -> "${index + 1}. ${question.text}" }.joinToString("\n")
        val answer =
            llm.ask(
                system = SYSTEM,
                user = "Student questions:\n$listing",
                serializer = ClusterAnswer.serializer(),
                examples = listOf(EXAMPLE),
            )
        val used = mutableSetOf<Int>()
        return answer.groups.mapNotNull { group ->
            val members =
                group.questionNumbers.filter { it in 1..candidates.size && used.add(it) }.map {
                    candidates[
                        it -
                            1,
                    ]
                }
            if (members.size < 2 || group.summary.isBlank()) return@mapNotNull null
            val seed = members.maxBy { it.votes }
            QuestionCluster(
                id = HeuristicQuestionClusterer.clusterId(seed.id),
                summary = HeuristicQuestionClusterer.summarize(group.summary.trim().trimEnd('.')),
                questionIds = listOf(seed.id) + members.filter { it != seed }.map { it.id },
                origin = ContentOrigin.Ai,
            )
        }
    }

    private companion object {
        val SYSTEM =
            """
            You help a university lecturer during a live lecture. Students post anonymous questions.
            Group questions that ask essentially the same thing. Only group questions that clearly overlap.
            Never invent questions. Keep summaries neutral and short.
            """.trimIndent()

        val EXAMPLE = ClusterAnswer(listOf(ClusterGroup("Why recursion needs a base case", listOf(1, 3))))
    }
}
