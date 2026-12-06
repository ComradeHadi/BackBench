package dev.backbench.core.summary

import dev.backbench.core.model.LostSample
import dev.backbench.core.state.RoomState
import kotlin.math.abs

/** Finds the moments when the class was most lost. */
object SpikeDetector {
    /** Peaks below this percentage are not worth mentioning. */
    const val MIN_SPIKE_PERCENT: Int = 15

    /** Two spikes closer than this are treated as one. */
    const val MIN_SEPARATION_MILLIS: Long = 5 * 60 * 1_000L

    private const val MAX_SPIKES = 3

    /** The highest, well separated local maxima of the timeline, in chronological order. */
    fun spikes(state: RoomState): List<LostSpike> {
        val peaks = localMaxima(state.lostSamples).sortedByDescending { it.percent }
        val chosen = mutableListOf<LostSample>()
        for (peak in peaks) {
            if (chosen.size == MAX_SPIKES) break
            if (chosen.none { abs(it.atMillis - peak.atMillis) < MIN_SEPARATION_MILLIS }) chosen += peak
        }
        return chosen.sortedBy { it.atMillis }.map { LostSpike(it, topicAt(state, it.atMillis)) }
    }

    /** The topic that was current at [atMillis]. */
    fun topicAt(state: RoomState, atMillis: Long): String =
        state.topicMarkers.lastOrNull { it.atMillis <= atMillis }?.title ?: state.topic

    private fun localMaxima(samples: List<LostSample>): List<LostSample> = samples.filterIndexed { index, sample ->
        val previous = samples.getOrNull(index - 1)?.percent ?: -1
        val next = samples.getOrNull(index + 1)?.percent ?: -1
        sample.percent >= MIN_SPIKE_PERCENT && sample.percent >= previous && sample.percent > next
    }
}
