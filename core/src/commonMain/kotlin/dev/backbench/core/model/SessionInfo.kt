package dev.backbench.core.model

import kotlinx.serialization.Serializable

/**
 * Static facts about a lecture session.
 *
 * @property roomCode six-character code students type or scan to join.
 * @property course course label, for example `CS 204 · Data Structures`.
 * @property title lecture title, for example `Recursion & the Call Stack`.
 * @property lecturerName display name of the lecturer (students only).
 * @property startedAtMillis epoch milliseconds when the session went live.
 */
@Serializable
data class SessionInfo(
    val roomCode: String,
    val course: String,
    val title: String,
    val lecturerName: String,
    val startedAtMillis: Long,
)

/** Lifecycle of a room. */
@Serializable
enum class RoomPhase {
    Live,
    Ended,
}
