package dev.backbench.client.transport

import kotlinx.coroutines.channels.ReceiveChannel

/**
 * A text-message connection to the lecturer's laptop. Abstracted so the reconnect and outbox logic
 * can be tested with a fake and so the Ktor dependency stays in one place.
 */
fun interface Transport {
    /**
     * Opens a connection to [url] and runs [session] while it is open. Returns when the connection
     * closes normally and throws when it cannot be established or fails.
     */
    suspend fun connect(url: String, session: suspend (Connection) -> Unit)
}

/** An open connection. */
interface Connection {
    /** Text messages from the server, closed when the connection ends. */
    val incoming: ReceiveChannel<String>

    /** Sends a text message to the server. */
    suspend fun send(text: String)
}
