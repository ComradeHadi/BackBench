package dev.backbench.server.room

import dev.backbench.core.model.MemberId
import dev.backbench.core.protocol.Protocol
import dev.backbench.core.protocol.ServerMessage
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.StudentRedaction

/**
 * Encodes the batched [events] newer than [revision] in their student-safe form, or returns `null`
 * when there is nothing to send.
 */
internal fun encodeStudentEvents(events: List<Pair<Long, RoomEvent>>, revision: Long): String? {
    val visible = events.filter { it.first > revision }.mapNotNull { StudentRedaction.redact(it.second) }
    return if (visible.isEmpty()) null else Protocol.encode(ServerMessage.Events(visible))
}

/**
 * The server side of one student WebSocket. Outgoing messages are queued through [offer] and
 * written by the socket's own coroutine, so a slow phone never blocks the room.
 *
 * @property snapshotRevision revision of the snapshot sent in the welcome; older batched events are skipped.
 */
internal class StudentConnection(
    val memberId: MemberId,
    val snapshotRevision: Long,
    private val offer: (String) -> Boolean,
    private val kick: () -> Unit,
) {
    private val pendingAcks = mutableListOf<ServerMessage>()

    /** Queues an encoded message. Returns `false` when the client is too slow and should be dropped. */
    fun offer(text: String): Boolean = offer.invoke(text)

    /** Closes the socket. */
    fun kick() = kick.invoke()

    /** Delays an acknowledgement until the events it caused have been broadcast. */
    fun queueAck(message: ServerMessage) {
        pendingAcks += message
    }

    /** Removes and returns the queued acknowledgements. */
    fun drainAcks(): List<ServerMessage> = pendingAcks.toList().also { pendingAcks.clear() }
}
