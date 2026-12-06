package dev.backbench.client.transport

import dev.backbench.core.protocol.JoinTarget
import dev.backbench.core.protocol.Protocol
import dev.backbench.core.protocol.RoomPreview
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText

/** Loads the [RoomPreview] shown on the join screen. */
fun interface RoomPreviewLoader {
    /** Fetches the preview of [target]'s room; throws when the laptop cannot be reached. */
    suspend fun load(target: JoinTarget): RoomPreview
}

/** [RoomPreviewLoader] over plain HTTP. */
class HttpRoomPreviewLoader(private val client: HttpClient) : RoomPreviewLoader {
    override suspend fun load(target: JoinTarget): RoomPreview {
        val text = client.get(target.baseUrl + RoomPreview.PATH).bodyAsText()
        return Protocol.json.decodeFromString(RoomPreview.serializer(), text)
    }
}
