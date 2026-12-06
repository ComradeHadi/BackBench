package dev.backbench.core.ai

import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionCluster
import dev.backbench.core.model.QuestionId
import dev.backbench.core.text.SimilarityIndex

/**
 * Offline question grouping: greedy clustering around the most upvoted questions using TF-IDF
 * cosine similarity.
 */
class HeuristicQuestionClusterer(private val threshold: Double = CLUSTER_THRESHOLD) : QuestionClusterer {
    override suspend fun cluster(questions: List<Question>): List<QuestionCluster> = clusterNow(questions)

    /** Synchronous variant of [cluster]. */
    fun clusterNow(questions: List<Question>): List<QuestionCluster> {
        val candidates = questions.filter { it.isVisible && !it.isAnswered }
        if (candidates.size < 2) return emptyList()
        val index = SimilarityIndex(candidates.associate { it.id to it.text })
        val unassigned =
            candidates
                .sortedWith(compareByDescending<Question> { it.votes }.thenBy { it.askedAtMillis })
                .toMutableList()
        val clusters = mutableListOf<QuestionCluster>()
        while (unassigned.isNotEmpty()) {
            val seed = unassigned.removeAt(0)
            val members = unassigned.filter { index.similarity(seed.id, it.id) >= threshold }
            if (members.isEmpty()) continue
            unassigned.removeAll(members.toSet())
            clusters +=
                QuestionCluster(
                    id = clusterId(seed.id),
                    summary = summarize(seed.text),
                    questionIds = listOf(seed.id) + members.map { it.id },
                    origin = ContentOrigin.Heuristic,
                )
        }
        return clusters
    }

    companion object {
        /** Minimum similarity to the seed question to join its group. */
        const val CLUSTER_THRESHOLD: Double = 0.34

        private const val SUMMARY_LENGTH = 72

        /** Stable cluster ID derived from its seed question. */
        fun clusterId(seed: QuestionId): String = "c-${seed.value}"

        /** Shortens a question to a summary title, cutting at a word boundary. */
        fun summarize(text: String, maxLength: Int = SUMMARY_LENGTH): String {
            val clean = text.trim()
            if (clean.length <= maxLength) return clean
            val cut = clean.take(maxLength).substringBeforeLast(' ')
            return "$cut…"
        }
    }
}
