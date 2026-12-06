package dev.backbench.core.text

/**
 * Turns free text into comparable tokens: lower-case words without punctuation, stop words or
 * common English suffixes. Pure Kotlin, so it runs instantly and offline on every platform.
 */
object TextNormalizer {
    private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")
    private const val MIN_TOKEN_LENGTH = 2
    private const val MIN_STEM_LENGTH = 3

    private val SUFFIXES = listOf("ations", "ation", "ingly", "ing", "edly", "ed", "ly")
    private val SIBILANT_ENDINGS = listOf("s", "x", "z", "ch", "sh")

    /** Splits [text] into normalized, stemmed tokens with stop words removed. */
    fun tokens(text: String): List<String> = text
        .lowercase()
        .split(NON_WORD)
        .filter { it.length >= MIN_TOKEN_LENGTH && it !in StopWords.ENGLISH }
        .map(::stem)

    /** A very small suffix-stripping stemmer: "recursions" and "recursion" become the same token. */
    fun stem(word: String): String {
        val singular = singular(word)
        val suffix = SUFFIXES.firstOrNull { singular.endsWith(it) && singular.length - it.length >= MIN_STEM_LENGTH }
        return if (suffix == null) singular else singular.dropLast(suffix.length)
    }

    private fun singular(word: String): String = when {
        word.endsWith("ies") && word.length > MIN_STEM_LENGTH + "ies".length -> word.removeSuffix("ies") + "y"
        word.endsWith("es") && SIBILANT_ENDINGS.any { word.removeSuffix("es").endsWith(it) } -> word.removeSuffix("es")
        word.endsWith("s") && !word.endsWith("ss") && word.length > MIN_STEM_LENGTH -> word.dropLast(1)
        else -> word
    }
}
