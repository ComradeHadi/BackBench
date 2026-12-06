package dev.backbench.server.room

import dev.backbench.core.model.MemberId
import dev.backbench.core.model.QuestionId
import dev.backbench.core.util.RandomIds

/**
 * The only place where device IDs exist on the laptop. Maps each device to an anonymous
 * [MemberId] for the current session and remembers processed request IDs so that requests
 * re-sent after a reconnect are not applied twice. Never exposed to the lecturer UI.
 */
internal class MemberRegistry {
    private val members = HashMap<String, MemberId>()
    private val processed = HashMap<MemberId, LinkedHashMap<String, QuestionId?>>()
    private val openConnections = HashMap<MemberId, Int>()

    /** The member of [deviceId], created on first sight. */
    fun memberFor(deviceId: String): MemberId = members.getOrPut(deviceId) { MemberId("m-${RandomIds.next()}") }

    /** Registers an open connection; returns the number of open connections of [member]. */
    fun connected(member: MemberId): Int = (openConnections.getOrDefault(member, 0) + 1).also {
        openConnections[member] =
            it
    }

    /** Unregisters a connection; returns the number of connections [member] still has open. */
    fun disconnected(member: MemberId): Int =
        (openConnections.getOrDefault(member, 1) - 1).coerceAtLeast(0).also { openConnections[member] = it }

    /** Whether [requestId] of [member] was processed already. */
    fun isDuplicate(member: MemberId, requestId: String): Boolean = processed[member]?.containsKey(requestId) == true

    /** The question created by an already processed ask request, if any. */
    fun questionOf(member: MemberId, requestId: String): QuestionId? = processed[member]?.get(requestId)

    /** Remembers that [requestId] was processed (bounded per member). */
    fun remember(member: MemberId, requestId: String, questionId: QuestionId? = null) {
        val log = processed.getOrPut(member) { LinkedHashMap() }
        log[requestId] = questionId
        if (log.size > MAX_REMEMBERED) log.remove(log.keys.first())
    }

    /** Forgets everything; called when a new session starts. */
    fun clear() {
        members.clear()
        processed.clear()
        openConnections.clear()
    }

    private companion object {
        const val MAX_REMEMBERED = 500
    }
}
