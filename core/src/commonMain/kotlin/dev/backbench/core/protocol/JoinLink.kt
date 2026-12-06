package dev.backbench.core.protocol

import dev.backbench.core.rules.RoomCode

/**
 * Where a student should connect: the lecturer's laptop on the local network and the room code.
 */
data class JoinTarget(val host: String, val port: Int, val roomCode: String) {
    /** The link encoded in the QR code, for example `http://192.168.0.12:8080/?room=K7M2QX`. */
    val url: String get() = JoinLink.build(host, port, roomCode)

    /** The HTTP origin of the lecturer's laptop, for example `http://192.168.0.12:8080`. */
    val baseUrl: String get() = "http://${hostForUrl()}:$port"

    /** The WebSocket URL of the room. */
    val webSocketUrl: String get() = "ws://${hostForUrl()}:$port${Protocol.WEBSOCKET_PATH}"

    private fun hostForUrl(): String = if (':' in host && !host.startsWith("[")) "[$host]" else host
}

/** Builds and parses join links, the content of the projector QR code. */
object JoinLink {
    /** Builds the join link for [host], [port] and [roomCode]. */
    fun build(host: String, port: Int, roomCode: String): String =
        "http://$host:$port/?${Protocol.ROOM_PARAMETER}=$roomCode"

    /**
     * Parses a scanned or typed link. Accepts the full link, a link without scheme, or `host:port`
     * together with a separately entered code. Returns `null` when no valid target can be found.
     */
    fun parse(text: String, fallbackRoomCode: String? = null): JoinTarget? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val withoutScheme = trimmed.substringAfter("://")
        val authority = withoutScheme.substringBefore('/').substringBefore('?')
        val query = withoutScheme.substringAfter('?', missingDelimiterValue = "")
        val code =
            queryParameter(query, Protocol.ROOM_PARAMETER)?.let(RoomCode::normalize)
                ?: fallbackRoomCode?.let(RoomCode::normalize)
        val (host, port) = splitAuthority(authority) ?: return null
        if (code == null || code.length != RoomCode.LENGTH) return null
        return JoinTarget(host = host, port = port, roomCode = code)
    }

    /** Extracts the room code from a query string such as `?room=K7M2QX`, or `null`. */
    fun roomCodeFromQuery(query: String): String? =
        queryParameter(query.removePrefix("?"), Protocol.ROOM_PARAMETER)?.let(RoomCode::normalize)?.takeIf {
            it.length == RoomCode.LENGTH
        }

    private fun queryParameter(query: String, name: String): String? = query
        .split('&')
        .map { it.split('=', limit = 2) }
        .firstOrNull { it.size == 2 && it[0] == name }
        ?.get(1)

    private fun splitAuthority(authority: String): Pair<String, Int>? {
        if (authority.isBlank()) return null
        if (authority.startsWith("[")) {
            val host = authority.substringAfter('[').substringBefore(']')
            val port = authority.substringAfter("]:", missingDelimiterValue = "").toIntOrNull() ?: Protocol.DEFAULT_PORT
            return host to port
        }
        val parts = authority.split(':')
        return when (parts.size) {
            1 -> parts[0] to Protocol.DEFAULT_PORT
            2 -> parts[1].toIntOrNull()?.takeIf { it in VALID_PORTS }?.let { parts[0] to it }
            else -> null
        }
    }

    private val VALID_PORTS = 1..65_535
}
