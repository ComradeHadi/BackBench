package dev.backbench.core.rules

/** Limits that keep the question wall readable. */
object QuestionRules {
    /** Maximum length of a question, as in the ask sheet counter. */
    const val MAX_LENGTH: Int = 280

    /** Minimum number of non-blank characters for a question. */
    const val MIN_LENGTH: Int = 3

    /** Trims and collapses whitespace, and cuts the text to [MAX_LENGTH]. */
    fun sanitize(text: String): String = text.trim().replace(WHITESPACE, " ").take(MAX_LENGTH)

    /** Whether [text] can be posted. */
    fun isValid(text: String): Boolean = sanitize(text).length >= MIN_LENGTH

    private val WHITESPACE = Regex("\\s+")
}
