package dev.backbench.client.store

import dev.backbench.core.protocol.ClientMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Requests that have not been acknowledged by the server yet. Survives disconnects and app
 * restarts, so a question typed in a Wi-Fi dead spot is posted as soon as the phone reconnects.
 *
 * Only the latest "I'm lost" toggle and the latest vote per question are kept: older ones
 * would be overwritten anyway.
 */
class Outbox(private val store: StudentStore) {
    private val entries = MutableStateFlow(store.loadOutbox())

    /** All pending entries, oldest first. */
    val pending: StateFlow<List<OutboxEntry>> = entries.asStateFlow()

    /** Adds [request] for [roomCode], replacing requests it supersedes. */
    fun enqueue(roomCode: String, request: ClientMessage.Request) = mutate { current ->
        current.filterNot { it.roomCode == roomCode && supersedes(request, it.request) } +
            OutboxEntry(roomCode, request)
    }

    /** Removes the request with [requestId] after the server processed it. */
    fun acknowledge(requestId: String) = mutate { current -> current.filterNot { it.request.requestId == requestId } }

    /** Pending requests of [roomCode]. */
    fun pendingFor(roomCode: String): List<ClientMessage.Request> =
        entries.value.filter { it.roomCode == roomCode }.map { it.request }

    private fun mutate(transform: (List<OutboxEntry>) -> List<OutboxEntry>) {
        entries.update { current -> transform(current).also(store::saveOutbox) }
    }

    private fun supersedes(new: ClientMessage.Request, old: ClientMessage.Request): Boolean = when (new) {
        is ClientMessage.SetLost -> old is ClientMessage.SetLost
        is ClientMessage.Vote -> old is ClientMessage.Vote && old.questionId == new.questionId
        is ClientMessage.AnswerPulse -> old is ClientMessage.AnswerPulse && old.pulseId == new.pulseId
        is ClientMessage.Ask, is ClientMessage.AnswerQuiz -> false
    }
}
