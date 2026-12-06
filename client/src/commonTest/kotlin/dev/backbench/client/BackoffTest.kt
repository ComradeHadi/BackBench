package dev.backbench.client

import dev.backbench.client.transport.Backoff
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BackoffTest {
    @Test
    fun growsExponentiallyWithinJitterAndCaps() {
        val backoff = Backoff(initialMillis = 500, maxMillis = 15_000, jitter = 0.2, random = Random(1))
        val first = backoff.delayFor(1)
        assertTrue(first in 400..600, "first=$first")
        val fourth = backoff.delayFor(4)
        assertTrue(fourth in 3_200..4_800, "fourth=$fourth")
        assertTrue(backoff.delayFor(30) <= 15_000)
    }

    @Test
    fun withoutJitterIsDeterministic() {
        val backoff = Backoff(initialMillis = 100, maxMillis = 1_000, jitter = 0.0)
        assertEquals(listOf(100L, 200L, 400L, 800L, 1_000L), (1..5).map(backoff::delayFor))
        assertFailsWith<IllegalArgumentException> { backoff.delayFor(0) }
    }
}
