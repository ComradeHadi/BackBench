package dev.backbench.client.transport

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.launch

/** [Transport] backed by a Ktor WebSocket. The engine is picked from the platform's dependencies. */
class KtorTransport(private val client: HttpClient = createHttpClient()) : Transport {
    override suspend fun connect(url: String, session: suspend (Connection) -> Unit) {
        client.webSocket(url) {
            val texts = Channel<String>(Channel.BUFFERED)
            launch {
                try {
                    for (frame in incoming) {
                        if (frame is Frame.Text) texts.send(frame.readText())
                    }
                } finally {
                    texts.close()
                }
            }
            session(
                object : Connection {
                    override val incoming: ReceiveChannel<String> = texts

                    override suspend fun send(text: String) = outgoing.send(Frame.Text(text))
                },
            )
        }
    }

    companion object {
        /** Creates an HTTP client with WebSocket support on the platform's engine. */
        fun createHttpClient(): HttpClient = HttpClient(platformEngine) {
            install(WebSockets)
            expectSuccess = true
        }
    }
}
