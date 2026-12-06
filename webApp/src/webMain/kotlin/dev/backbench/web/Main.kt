package dev.backbench.web

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.russhwolf.settings.StorageSettings
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.protocol.JoinLink
import dev.backbench.core.protocol.Protocol
import dev.backbench.ui.student.StudentEntry
import dev.backbench.ui.student.StudentRoot
import kotlinx.browser.window

/**
 * The student web client. It was served by the lecturer's laptop, so the laptop's address is simply
 * the page's own origin and the room code comes from the QR link (`/?room=K7M2QX`).
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val location = window.location
    val port = location.port.toIntOrNull() ?: Protocol.DEFAULT_PORT
    val entry =
        StudentEntry(host = "${location.hostname}:$port", roomCode = JoinLink.roomCodeFromQuery(location.search))
    ComposeViewport(viewportContainerId = "backbench") {
        StudentRoot(settings = { StorageSettings() }, platform = ClientPlatform.Web, entry = entry)
    }
}
