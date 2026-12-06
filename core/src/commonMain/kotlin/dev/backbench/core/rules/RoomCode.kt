package dev.backbench.core.rules

import kotlin.random.Random

/**
 * Six-character room codes such as `K7M2QX`, displayed as `K7M-2QX`.
 * The alphabet leaves out characters that are easy to confuse on a projector (0/O, 1/I/L).
 */
object RoomCode {
    /** Number of characters in a room code. */
    const val LENGTH: Int = 6

    /** Characters a room code may contain. */
    const val ALPHABET: String = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

    /** Generates a fresh random code. */
    fun generate(random: Random = Random.Default): String = buildString {
        repeat(LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
    }

    /** Upper-cases [input], drops separators and characters outside the alphabet. */
    fun normalize(input: String): String = input.uppercase().filter { it in ALPHABET }.take(LENGTH)

    /** Whether [input] is a complete, valid code once normalized. */
    fun isValid(input: String): Boolean =
        normalize(input).length == LENGTH && input.uppercase().count { it.isLetterOrDigit() } == LENGTH

    /** Formats a code for display: `K7M-2QX`. */
    fun format(code: String): String = if (code.length ==
        LENGTH
    ) {
        "${code.take(LENGTH / 2)}-${code.drop(LENGTH / 2)}"
    } else {
        code
    }
}
