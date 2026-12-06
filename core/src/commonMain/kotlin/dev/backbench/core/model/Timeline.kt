package dev.backbench.core.model

import kotlinx.serialization.Serializable

/**
 * One point of the lost-meter timeline.
 *
 * @property percent share of connected students who are lost, `0..100`.
 */
@Serializable
data class LostSample(val atMillis: Long, val percent: Int, val lost: Int, val connected: Int)

/** The moment the lecturer switched to a new topic. */
@Serializable
data class TopicMarker(val atMillis: Long, val title: String)
