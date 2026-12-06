package dev.backbench.core.text

/** Finds the most characteristic words of a text, used for summaries and quiz distractors. */
object KeywordExtractor {
    private val WORD = Regex("[\\p{L}][\\p{L}\\p{N}'-]+")
    private const val MIN_KEYWORD_LENGTH = 4

    /**
     * The [limit] most frequent meaningful words of [text], in their original spelling, most
     * frequent first. Words of the same stem are counted together.
     */
    fun keywords(text: String, limit: Int = 8): List<String> {
        val byStem = LinkedHashMap<String, MutableList<String>>()
        WORD
            .findAll(text)
            .map { it.value }
            .filter { it.length >= MIN_KEYWORD_LENGTH && it.lowercase() !in StopWords.ENGLISH }
            .forEach { word -> byStem.getOrPut(TextNormalizer.stem(word.lowercase())) { mutableListOf() }.add(word) }
        return byStem.values
            .sortedByDescending { it.size }
            .take(limit)
            .map { spellings ->
                spellings
                    .groupingBy { it }
                    .eachCount()
                    .maxBy { it.value }
                    .key
            }
    }
}
