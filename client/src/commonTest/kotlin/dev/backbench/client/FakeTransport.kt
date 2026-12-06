package dev.backbench.client

import dev.backbench.client.transport.Connection
import dev.backbench.client.transport.Transport
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.protocol.Protocol
import dev.backbench.core.protocol.ServerMessage
import kotlinx.coroutines.channels.Channel

/** A scriptable transport: each successful connect hands a [FakeConnection] to the test. */
class FakeTransport : Transport {
    val connections = Channel<FakeConnection>(Channel.UNLIMITED)
    var refuseNext = 0
    var attempts = 0
        private set

    override suspend fun connect(url: String, session: suspend (Connection) -> Unit) {
        attempts++
        if (refuseNext > 0) {
            refuseNext--
            error("connection refused")
        }
        val connection = FakeConnection()
        connections.send(connection)
        session(connection)
    }
}

class FakeConnection : Connection {
    override val incoming = Channel<String>(Channel.UNLIMITED)
    val sent = Channel<String>(Channel.UNLIMITED)

    override suspend fun send(text: String) {
        sent.send(text)
    }

    fun push(message: ServerMessage) {
        incoming.trySend(Protocol.encode(message))
    }

    fun drop() {
        incoming.close()
    }

    suspend fun nextSent(): ClientMessage = Protocol.decodeClient(sent.receive())

    fun drainSent(): List<ClientMessage> = generateSequence {
        sent.tryReceive().getOrNull()
    }.map(Protocol::decodeClient).toList()
}
