package dev.backbench.client

import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.MemberId
import dev.backbench.core.model.SessionInfo
import dev.backbench.core.protocol.JoinTarget
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.RoomState
import dev.backbench.core.state.reduce

object ClientFixtures {
    const val NOW = 1_700_000_000_000L
    val me = MemberId("m-me")
    val target = JoinTarget("192.168.0.12", 8080, "K7M2QX")

    val room: RoomState =
        reduce(
            RoomState.start(SessionInfo("K7M2QX", "CS 204", "Recursion", "Dr. Ruiz", NOW), "Call stack"),
            RoomEvent.MemberJoined(me, ClientPlatform.Android, NOW),
        )
}
