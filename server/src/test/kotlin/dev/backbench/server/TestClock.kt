package dev.backbench.server

import dev.backbench.core.util.EpochClock

class TestClock(var now: Long = 1_700_000_000_000L) : EpochClock {
    override fun nowMillis(): Long = now

    fun advance(millis: Long) {
        now += millis
    }
}
