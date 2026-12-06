package dev.backbench.core.protocol

import kotlinx.serialization.json.Json

/** Wire-format constants shared by the server and every client. */
object Protocol {
    /** Bumped on every incompatible change of [ClientMessage] or [ServerMessage]. */
    const val VERSION: Int = 1

    /** WebSocket endpoint path. */
    const val WEBSOCKET_PATH: String = "/ws"

    /** Default HTTP port of the lecturer's laptop. */
    const val DEFAULT_PORT: Int = 8080

    /** Query parameter that carries the room code in join links. */
    const val ROOM_PARAMETER: String = "room"

    /** JSON configuration used on both ends of the socket. */
    val json: Json =
        Json {
            classDiscriminator = "type"
            ignoreUnknownKeys = true
            encodeDefaults = false
        }

    /** Serializes a client message. */
    fun encode(message: ClientMessage): String = json.encodeToString(ClientMessage.serializer(), message)

    /** Serializes a server message. */
    fun encode(message: ServerMessage): String = json.encodeToString(ServerMessage.serializer(), message)

    /** Parses a client message. Throws [kotlinx.serialization.SerializationException] on malformed input. */
    fun decodeClient(text: String): ClientMessage = json.decodeFromString(ClientMessage.serializer(), text)

    /** Parses a server message. Throws [kotlinx.serialization.SerializationException] on malformed input. */
    fun decodeServer(text: String): ServerMessage = json.decodeFromString(ServerMessage.serializer(), text)
}
