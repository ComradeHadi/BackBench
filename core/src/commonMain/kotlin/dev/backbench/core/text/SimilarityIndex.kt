package dev.backbench.core.text

import kotlin.math.ln
import kotlin.math.sqrt

/**
 * TF-IDF cosine similarity over a small set of documents (the questions a device already has).
 *
 * Building the index is linear in the number of tokens and a query is linear in the number of
 * documents, so suggestions can be recomputed on every keystroke without any network call.
 */
class SimilarityIndex<K>(documents: Map<K, String>) {
    private val vectors: Map<K, Map<String, Double>>
    private val idf: Map<String, Double>

    init {
        val tokenized = documents.mapValues { (_, text) -> TextNormalizer.tokens(text) }
        val documentFrequency = HashMap<String, Int>()
        tokenized.values.forEach { tokens ->
            tokens.toSet().forEach {
                documentFrequency[it] =
                    (documentFrequency[it] ?: 0) + 1
            }
        }
        val count = tokenized.size
        idf = documentFrequency.mapValues { (_, df) -> ln((1.0 + count) / (1.0 + df)) + 1.0 }
        vectors = tokenized.mapValues { (_, tokens) -> weigh(tokens) }
    }

    /** Documents most similar to [text], best first, with a score in `0.0..1.0`. */
    fun query(text: String, limit: Int = 3, threshold: Double = DEFAULT_THRESHOLD): List<Match<K>> {
        val queryVector = weigh(TextNormalizer.tokens(text))
        if (queryVector.isEmpty()) return emptyList()
        return vectors
            .map { (key, vector) -> Match(key, cosine(queryVector, vector)) }
            .filter { it.score >= threshold }
            .sortedByDescending { it.score }
            .take(limit)
    }

    /** Similarity between two indexed documents, or `0.0` if either is unknown. */
    fun similarity(first: K, second: K): Double {
        val a = vectors[first] ?: return 0.0
        val b = vectors[second] ?: return 0.0
        return cosine(a, b)
    }

    private fun weigh(tokens: List<String>): Map<String, Double> {
        if (tokens.isEmpty()) return emptyMap()
        val frequencies = tokens.groupingBy { it }.eachCount()
        return frequencies.mapValues { (token, frequency) -> frequency * (idf[token] ?: UNKNOWN_TOKEN_IDF) }
    }

    /** A query result. */
    data class Match<K>(val key: K, val score: Double)

    companion object {
        /** Scores below this are not considered similar. Tuned on real lecture questions. */
        const val DEFAULT_THRESHOLD: Double = 0.42

        private const val UNKNOWN_TOKEN_IDF = 2.0

        /** Cosine similarity of two sparse vectors. */
        fun cosine(a: Map<String, Double>, b: Map<String, Double>): Double {
            if (a.isEmpty() || b.isEmpty()) return 0.0
            val (small, large) = if (a.size <= b.size) a to b else b to a
            val dot = small.entries.sumOf { (token, weight) -> weight * (large[token] ?: 0.0) }
            val norm = sqrt(a.values.sumOf { it * it }) * sqrt(b.values.sumOf { it * it })
            return if (norm == 0.0) 0.0 else dot / norm
        }
    }
}
