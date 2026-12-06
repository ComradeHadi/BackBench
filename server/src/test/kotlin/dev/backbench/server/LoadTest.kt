package dev.backbench.server

import com.russhwolf.settings.MapSettings
import dev.backbench.client.ConnectionStatus
import dev.backbench.client.RoomClient
import dev.backbench.client.store.StudentStore
import dev.backbench.client.transport.KtorTransport
import dev.backbench.core.host.SessionSetup
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.protocol.JoinTarget
import dev.backbench.server.http.BackbenchServer
import dev.backbench.server.room.RoomHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 150 students on one room over real WebSockets: everyone joins, signals lost and upvotes, and every replica converges. */
class LoadTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val host = RoomHost(scope)
    private val server = BackbenchServer(host)

    @AfterTest
    fun tearDown() {
        server.stop()
        scope.cancel()
    }

    @Test
    fun hundredFiftyStudentsConverge() = runBlocking {
        val code = host.startSession(SessionSetup("CS 204", "Load", "Dr. Ruiz", "Stack")).session.roomCode
        val port = server.start(PORT)
        val target = JoinTarget("127.0.0.1", port, code)
        // One HTTP client per student, as on real phones.
        val clients =
            List(STUDENTS) { RoomClient(KtorTransport(), StudentStore(MapSettings()), ClientPlatform.Web, scope) }
        clients.forEach { it.join(target) }
        await({
            "connected: " +
                clients.groupingBy {
                    it.state.value.connection::class.simpleName + " " + it.state.value.lastError
                }.eachCount() +
                ", host: ${host.room.value?.connectedCount}"
        }) {
            clients.all { it.state.value.connection == ConnectionStatus.Connected }
        }

        clients.first().ask("Why do we need a base case?")
        await { host.room.value?.questions?.size == 1 }
        val question = requireNotNull(host.room.value).questions.single()
        clients.forEachIndexed { index, client ->
            if (index % 2 == 0) client.setLost(true)
            client.vote(question.id, true)
        }

        await {
            val room = host.room.value
            room != null && room.lostCount == STUDENTS / 2 && room.question(question.id)?.votes == STUDENTS
        }
        await {
            clients.all { client ->
                val room = client.state.value.room
                room != null && room.lostCount == STUDENTS / 2 && room.question(question.id)?.votes == STUDENTS &&
                    client.state.value.outbox.isEmpty()
            }
        }
        assertEquals(STUDENTS, host.room.value?.connectedCount)
        assertTrue(
            clients.first().state.value.isMine(requireNotNull(clients.first().state.value.room).questions.single()),
        )
    }

    private suspend fun await(describe: () -> String = { "" }, condition: () -> Boolean) {
        val done = withTimeoutOrNull(TIMEOUT_MILLIS) {
            while (!condition()) delay(POLL_MILLIS)
            true
        }
        assertTrue(done == true, "Timed out: ${describe()}")
    }

    private companion object {
        const val STUDENTS = 150
        const val PORT = 18_080
        const val TIMEOUT_MILLIS = 30_000L
        const val POLL_MILLIS = 100L
    }
}
