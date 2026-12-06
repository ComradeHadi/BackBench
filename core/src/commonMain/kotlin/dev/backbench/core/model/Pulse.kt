package dev.backbench.core.model

import kotlinx.serialization.Serializable

/** The three answers of a pulse check. */
@Serializable
enum class PulseAnswer {
    GotIt,
    KindOf,
    Lost,
}

/**
 * A quick "how are we doing?" poll.
 *
 * @property responses latest answer per member; members may change their answer while the pulse is open.
 */
@Serializable
data class PulseCheck(
    val id: String,
    val startedAtMillis: Long,
    val open: Boolean = true,
    val responses: Map<MemberId, PulseAnswer> = emptyMap(),
) {
    /** Number of members who gave [answer]. */
    fun count(answer: PulseAnswer): Int = responses.values.count { it == answer }
}
