package dev.backbench.client

import com.russhwolf.settings.MapSettings
import dev.backbench.client.store.Outbox
import dev.backbench.client.store.StudentStore
import dev.backbench.core.model.QuestionId
import dev.backbench.core.protocol.ClientMessage
import kotlin.test.Test
import kotlin.test.assertEquals

class OutboxTest {
    private val settings = MapSettings()

    @Test
    fun keepsOnlyLatestLostToggleAndVotePerQuestion() {
        val outbox = Outbox(StudentStore(settings))
        outbox.enqueue("ROOM", ClientMessage.SetLost("1", true))
        outbox.enqueue("ROOM", ClientMessage.Vote("2", QuestionId("q1"), true))
        outbox.enqueue("ROOM", ClientMessage.Vote("3", QuestionId("q2"), true))
        outbox.enqueue("ROOM", ClientMessage.SetLost("4", false))
        outbox.enqueue("ROOM", ClientMessage.Vote("5", QuestionId("q1"), false))
        outbox.enqueue("ROOM", ClientMessage.Ask("6", "Why?"))
        outbox.enqueue("ROOM", ClientMessage.Ask("7", "How?"))
        assertEquals(listOf("3", "4", "5", "6", "7"), outbox.pendingFor("ROOM").map { it.requestId })
    }

    @Test
    fun survivesRestartAndAcknowledges() {
        Outbox(StudentStore(settings)).enqueue("ROOM", ClientMessage.Ask("1", "Saved while offline"))
        val restored = Outbox(StudentStore(settings))
        assertEquals(listOf("1"), restored.pendingFor("ROOM").map { it.requestId })
        assertEquals(emptyList(), restored.pendingFor("OTHER"))
        restored.acknowledge("1")
        assertEquals(emptyList(), Outbox(StudentStore(settings)).pending.value)
    }

    @Test
    fun deviceIdIsStable() {
        assertEquals(StudentStore(settings).deviceId, StudentStore(settings).deviceId)
    }
}
