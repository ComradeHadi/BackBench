package dev.backbench.server.http

import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.protocol.Protocol
import dev.backbench.server.room.RoomHost
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger("dev.backbench.server.StudentSocket")

/** Size of the per-student send queue; a phone that falls this far behind is disconnected and resyncs. */
private const val SEND_QUEUE = 256

/** Runs the protocol for one student WebSocket. */
internal suspend fun DefaultWebSocketServerSession.serveStudent(host: RoomHost) {
    val hello =
        (incoming.receiveCatching().getOrNull() as? Frame.Text)?.let {
            decode(it.readText())
        } as? ClientMessage.Hello
    if (hello == null) {
        close(CloseReason(CloseReason.Codes.CANNOT_ACCEPT, "Expected hello"))
        return
    }
    val queue = Channel<String>(SEND_QUEUE)
    val writer =
        launch {
            for (text in queue) send(Frame.Text(text))
            // The queue closes when the student leaves or when the room kicks them; end the socket too.
            // Ktor's close() is a no-op on a socket that is already closed.
            close(CloseReason(CloseReason.Codes.NORMAL, "Closed by host"))
        }
    val connection = host.connect(hello, offer = { queue.trySend(it).isSuccess }, kick = { queue.close() })
    if (connection == null) {
        queue.close()
        writer.join()
        return
    }
    try {
        for (frame in incoming) {
            val message = (frame as? Frame.Text)?.let { decode(it.readText()) }
            if (message is ClientMessage.Request) host.handle(connection, message)
        }
    } finally {
        host.disconnect(connection)
        queue.close()
    }
    writer.join()
}

private fun decode(text: String): ClientMessage? = try {
    Protocol.decodeClient(text)
} catch (error: SerializationException) {
    log.debug("Ignoring malformed message: {}", error.message)
    null
}
