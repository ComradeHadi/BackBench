package dev.backbench.core.util

import kotlin.time.Clock

/** Source of the current time in epoch milliseconds; injected so tests can control time. */
fun interface EpochClock {
    /** Current time in epoch milliseconds. */
    fun nowMillis(): Long

    companion object {
        /** The real wall clock. */
        val System: EpochClock = EpochClock { Clock.System.now().toEpochMilliseconds() }
    }
}
