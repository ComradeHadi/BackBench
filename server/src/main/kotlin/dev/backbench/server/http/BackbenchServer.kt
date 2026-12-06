package dev.backbench.server.http

import dev.backbench.core.protocol.Protocol
import dev.backbench.core.protocol.RoomPreview
import dev.backbench.server.room.RoomHost
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.compression.Compression
import io.ktor.server.plugins.compression.gzip
import io.ktor.server.plugins.compression.minimumSize
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.pingPeriod
import io.ktor.server.websocket.timeout
import io.ktor.server.websocket.webSocket
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import kotlin.time.Duration.Companion.seconds

/** Installs the Backbench routes: the room preview, the student WebSocket and the web client. */
fun Application.backbenchModule(host: RoomHost, assets: WebAssets) {
    install(Compression) {
        gzip { minimumSize(MIN_COMPRESSED_BYTES) }
    }
    install(WebSockets) {
        pingPeriod = PING_SECONDS.seconds
        timeout = TIMEOUT_SECONDS.seconds
        maxFrameSize = MAX_FRAME_BYTES
    }
    routing {
        get(RoomPreview.PATH) {
            val preview = host.preview()
            if (preview == null) {
                call.respond(HttpStatusCode.NotFound)
            } else {
                call.respondText(
                    Protocol.json.encodeToString(RoomPreview.serializer(), preview),
                    ContentType.Application.Json,
                )
            }
        }
        webSocket(Protocol.WEBSOCKET_PATH) { serveStudent(host) }
        get("/{path...}") {
            assets.respond(
                call,
                call.parameters
                    .getAll("path")
                    .orEmpty()
                    .joinToString("/"),
            )
        }
    }
}

/**
 * The embedded HTTP server on the lecturer's laptop. Listens on all interfaces so phones on the
 * same Wi-Fi (or the laptop's hotspot) can reach it.
 */
class BackbenchServer(private val host: RoomHost, private val assets: WebAssets = WebAssets()) {
    private var server: EmbeddedServer<*, *>? = null

    /** The port the server listens on, or `null` when stopped. */
    var port: Int? = null
        private set

    /**
     * Starts on [preferredPort], or on the next free port if it is taken. Returns the bound port.
     * Throws [IOException] when no port in the range is free.
     */
    fun start(preferredPort: Int = Protocol.DEFAULT_PORT): Int {
        stop()
        val chosen =
            (preferredPort until preferredPort + PORT_ATTEMPTS).firstOrNull(::isFree)
                ?: throw IOException("No free port between $preferredPort and ${preferredPort + PORT_ATTEMPTS - 1}")
        server =
            embeddedServer(CIO, port = chosen, host = "0.0.0.0") { backbenchModule(host, assets) }.start(wait = false)
        port = chosen
        return chosen
    }

    /** Whether the server is listening. */
    val isRunning: Boolean get() = port != null

    /** Stops the server. */
    fun stop() {
        server?.stop(GRACE_MILLIS, GRACE_MILLIS)
        server = null
        port = null
    }

    private fun isFree(port: Int): Boolean = runCatching {
        ServerSocket().use { socket ->
            socket.reuseAddress = false
            socket.bind(InetSocketAddress("0.0.0.0", port))
        }
    }.isSuccess

    private companion object {
        const val PORT_ATTEMPTS = 20
        const val GRACE_MILLIS = 500L
    }
}

private const val PING_SECONDS = 15
private const val TIMEOUT_SECONDS = 30
private const val MAX_FRAME_BYTES = 64L * 1024
private const val MIN_COMPRESSED_BYTES = 1_024L
