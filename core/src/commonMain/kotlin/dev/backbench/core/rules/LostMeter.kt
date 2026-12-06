package dev.backbench.core.rules

import dev.backbench.core.model.LostSample
import dev.backbench.core.model.MemberId
import dev.backbench.core.state.RoomState
import kotlin.math.roundToInt

/** Maths behind the "I'm lost" meter. */
object LostMeter {
    private const val FULL = 100

    /** A lost signal resets on its own after this long. */
    const val AUTO_RESET_MILLIS: Long = 3 * 60 * 1_000L

    /** The server samples the meter this often for the timeline. */
    const val SAMPLE_INTERVAL_MILLIS: Long = 10_000L

    /** The live sparkline shows this much history. */
    const val SPARKLINE_WINDOW_MILLIS: Long = 20 * 60 * 1_000L

    /** At or above this percentage the meter turns from amber to coral. */
    const val HIGH_FRICTION_PERCENT: Int = 30

    /** At or above this percentage the lecturer sees "some friction". */
    const val FRICTION_PERCENT: Int = 10

    /** Share of connected students who are lost, rounded to a whole percentage `0..100`. */
    fun percent(lost: Int, connected: Int): Int = if (connected <=
        0
    ) {
        0
    } else {
        (lost * FULL.toDouble() / connected).roundToInt().coerceIn(0, FULL)
    }

    /** The current percentage of [state]. */
    fun percent(state: RoomState): Int = percent(state.lostCount, state.connectedCount)

    /** Members whose lost signal is older than [AUTO_RESET_MILLIS] at [nowMillis]. */
    fun expiredMembers(state: RoomState, nowMillis: Long): Set<MemberId> = state.members.values
        .filter { member -> member.lostSinceMillis?.let { nowMillis - it >= AUTO_RESET_MILLIS } == true }
        .map { it.id }
        .toSet()

    /** Milliseconds left until a lost signal raised at [lostSinceMillis] resets, never negative. */
    fun remainingMillis(lostSinceMillis: Long, nowMillis: Long): Long =
        (lostSinceMillis + AUTO_RESET_MILLIS - nowMillis).coerceAtLeast(0)

    /** A timeline sample of [state] taken at [nowMillis]. */
    fun sample(state: RoomState, nowMillis: Long): LostSample = LostSample(
        atMillis = nowMillis,
        percent = percent(state),
        lost = state.lostCount,
        connected = state.connectedCount,
    )

    /** Samples from the last [windowMillis] before [nowMillis]. */
    fun window(
        samples: List<LostSample>,
        nowMillis: Long,
        windowMillis: Long = SPARKLINE_WINDOW_MILLIS,
    ): List<LostSample> = samples.filter { it.atMillis >= nowMillis - windowMillis }

    /** How the meter should be described at [percent]. */
    fun level(percent: Int): FrictionLevel = when {
        percent >= HIGH_FRICTION_PERCENT -> FrictionLevel.High
        percent >= FRICTION_PERCENT -> FrictionLevel.Some
        else -> FrictionLevel.Calm
    }
}

/** Qualitative reading of the lost meter. */
enum class FrictionLevel {
    Calm,
    Some,
    High,
}
