package dev.backbench.core.util

import kotlin.random.Random

/** Random identifiers for requests, questions and devices. */
object RandomIds {
    private const val ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"

    /** A random lower-case alphanumeric ID of [length] characters (default about 62 bits). */
    fun next(length: Int = DEFAULT_LENGTH, random: Random = Random.Default): String = buildString {
        repeat(length) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
    }

    /** Default ID length. */
    const val DEFAULT_LENGTH: Int = 12
}
