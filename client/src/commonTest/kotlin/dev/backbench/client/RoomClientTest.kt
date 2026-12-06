package dev.backbench.client

import com.russhwolf.settings.MapSettings
import dev.backbench.client.ClientFixtures.NOW
import dev.backbench.client.ClientFixtures.me
import dev.backbench.client.ClientFixtures.room
import dev.backbench.client.ClientFixtures.target
import dev.backbench.client.store.StudentStore
import dev.backbench.client.transport.Backoff
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.Recap
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.protocol.Protocol
import dev.backbench.core.protocol.RejectReason
import dev.backbench.core.protocol.ServerMessage
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.util.EpochClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RoomClientTest {
    private val settings = MapSettings()
    private val store = StudentStore(settings)
    private val transport = FakeTransport()

    private fun TestScope.client() = RoomClient(
        transport = transport,
        store = store,
        platform = ClientPlatform.Android,
        scope = backgroundScope,
        clock = EpochClock { NOW },
        backoff = Backoff(initialMillis = 1_000, jitter = 0.0),
    )

    @Test
    fun joinSendsHelloAndAppliesSnapshotThenEvents() = runTest {
        val client = client()
        client.join(target)
        runCurrent()
        val connection = transport.connections.receive()
        val hello = assertIs<ClientMessage.Hello>(connection.nextSent())
        assertEquals(Protocol.VERSION, hello.protocolVersion)
        assertEquals(store.deviceId, hello.deviceId)
        assertEquals(ConnectionStatus.Connecting, client.state.value.connection)

        connection.push(ServerMessage.Welcome(me, room))
        connection.push(ServerMessage.Events(listOf(RoomEvent.TopicChanged("Base cases", NOW + 1))))
        runCurrent()
        assertEquals(ConnectionStatus.Connected, client.state.value.connection)
        assertEquals(
            "Base cases",
            client.state.value.room
                ?.topic,
        )
    }

    @Test
    fun actionsAreOptimisticAndQueuedWhileOfflineThenFlushedOnReconnect() = runTest {
        val client = client()
        client.join(target)
        runCurrent()
        val first = transport.connections.receive()
        first.push(ServerMessage.Welcome(me, room))
        runCurrent()
        first.drainSent()

        first.drop()
        runCurrent()
        assertIs<ConnectionStatus.Reconnecting>(client.state.value.connection)

        client.setLost(true)
        client.ask("Why do we need a base case?")
        assertTrue(client.state.value.isLost, "optimistic lost while offline")
        assertEquals(1, client.state.value.pendingQuestions.size)

        advanceTimeBy(1_001)
        runCurrent()
        val second = transport.connections.receive()
        assertIs<ClientMessage.Hello>(second.nextSent())
        second.push(ServerMessage.Welcome(me, room))
        runCurrent()
        val flushed = second.drainSent()
        val ask = flushed.filterIsInstance<ClientMessage.Ask>().single()
        assertEquals(1, flushed.filterIsInstance<ClientMessage.SetLost>().size)

        second.push(ServerMessage.Ack(ask.requestId, QuestionId("q-1")))
        second.push(
            ServerMessage.Events(
                listOf(RoomEvent.QuestionAsked(Question(QuestionId("q-1"), ask.text, NOW))),
            ),
        )
        runCurrent()
        val state = client.state.value
        assertTrue(state.pendingQuestions.isEmpty())
        assertTrue(state.isMine(state.room?.questions?.single() ?: error("question missing")))
        assertEquals(setOf(QuestionId("q-1")), store.memory(target.roomCode).ownQuestionIds)
    }

    @Test
    fun failedConnectsBackOffAndRetry() = runTest {
        transport.refuseNext = 2
        val client = client()
        client.join(target)
        runCurrent()
        assertEquals(1, transport.attempts)
        advanceTimeBy(1_001)
        runCurrent()
        assertEquals(2, transport.attempts)
        advanceTimeBy(2_001)
        runCurrent()
        assertEquals(3, transport.attempts)
        transport.connections.receive().push(ServerMessage.Welcome(me, room))
        runCurrent()
        assertEquals(ConnectionStatus.Connected, client.state.value.connection)
    }

    @Test
    fun connectionRejectionIsTerminal() = runTest {
        val client = client()
        client.join(target)
        runCurrent()
        transport.connections.receive().push(ServerMessage.Rejected(RejectReason.UnknownRoom))
        runCurrent()
        assertEquals(ConnectionStatus.Rejected(RejectReason.UnknownRoom), client.state.value.connection)
        advanceTimeBy(60_000)
        runCurrent()
        assertEquals(1, transport.attempts)
    }

    @Test
    fun rejectedRequestIsDroppedAndReported() = runTest {
        val client = client()
        client.join(target)
        runCurrent()
        val connection = transport.connections.receive()
        connection.push(ServerMessage.Welcome(me, room))
        runCurrent()
        client.ask("Can we have a break?")
        runCurrent()
        val ask = connection.drainSent().filterIsInstance<ClientMessage.Ask>().single()
        connection.push(ServerMessage.Rejected(RejectReason.QuestionsPaused, ask.requestId))
        runCurrent()
        assertTrue(
            client.state.value.outbox
                .isEmpty(),
        )
    }

    @Test
    fun silentConnectionIsRecycledByTheWatchdog() = runTest {
        val client = client()
        client.join(target)
        runCurrent()
        transport.connections.receive().push(ServerMessage.Welcome(me, room))
        runCurrent()
        advanceTimeBy(30_001)
        runCurrent()
        assertIs<ConnectionStatus.Reconnecting>(client.state.value.connection)
    }

    @Test
    fun publishedRecapIsStoredLocally() = runTest {
        val client = client()
        client.join(target)
        runCurrent()
        val connection = transport.connections.receive()
        connection.push(ServerMessage.Welcome(me, room))
        val recap = Recap("Recursion", listOf("Frames pop in LIFO order."), ContentOrigin.Ai, NOW + 10)
        connection.push(
            ServerMessage.Events(listOf(RoomEvent.SessionEnded(NOW + 5), RoomEvent.RecapPublished(recap))),
        )
        runCurrent()
        val stored = store.recaps.value.single()
        assertEquals("Recursion", stored.headline)
        assertEquals(listOf("Frames pop in LIFO order."), stored.takeaways)
        assertEquals(1, StudentStore(settings).recaps.value.size)
        assertTrue(
            client.state.value.room
                ?.isLive == false,
        )
    }
}
