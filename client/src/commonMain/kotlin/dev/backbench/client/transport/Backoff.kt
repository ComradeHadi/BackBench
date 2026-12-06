package dev.backbench.client.transport

import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * Exponential backoff with jitter for reconnects: 0.5 s, 1 s, 2 s, 4 s … capped at [maxMillis].
 * Jitter keeps 150 phones from hammering the laptop in lock-step after a Wi-Fi hiccup.
 */
class Backoff(
    private val initialMillis: Long = 500,
    private val maxMillis: Long = 15_000,
    private val factor: Double = 2.0,
    private val jitter: Double = 0.2,
    private val random: Random = Random.Default,
) {
    /** Delay before reconnect [attempt] (1-based). */
    fun delayFor(attempt: Int): Long {
        require(attempt >= 1) { "attempt starts at 1" }
        val base = min(maxMillis.toDouble(), initialMillis * factor.pow(attempt - 1))
        val spread = base * jitter
        return (base - spread + random.nextDouble() * 2 * spread).toLong().coerceIn(0, maxMillis)
    }
}
