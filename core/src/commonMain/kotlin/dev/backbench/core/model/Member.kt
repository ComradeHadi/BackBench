package dev.backbench.core.model

import kotlinx.serialization.Serializable

/**
 * A student in the room, known only by an anonymous [id].
 *
 * @property lostSinceMillis when the student last signalled "I'm lost", or `null` when they are not lost.
 */
@Serializable
data class Member(
    val id: MemberId,
    val platform: ClientPlatform,
    val joinedAtMillis: Long,
    val connected: Boolean = true,
    val lostSinceMillis: Long? = null,
) {
    /** Whether this member currently counts towards the lost meter. */
    val isLost: Boolean get() = connected && lostSinceMillis != null
}
