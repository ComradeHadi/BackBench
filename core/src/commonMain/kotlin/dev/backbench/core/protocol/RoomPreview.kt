package dev.backbench.core.protocol

import kotlinx.serialization.Serializable

/**
 * What a student sees on the join screen before joining: served as JSON at [PATH].
 */
@Serializable
data class RoomPreview(
    val roomCode: String,
    val course: String,
    val title: String,
    val lecturerName: String,
    val topic: String,
    val connected: Int,
    val live: Boolean,
) {
    companion object {
        /** HTTP path of the preview endpoint. */
        const val PATH: String = "/api/room"
    }
}
