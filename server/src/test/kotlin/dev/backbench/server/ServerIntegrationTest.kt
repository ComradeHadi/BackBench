package dev.backbench.server

import dev.backbench.core.host.SessionSetup
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.model.Recap
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.protocol.Protocol
import dev.backbench.core.protocol.RoomPreview
import dev.backbench.core.protocol.ServerMessage
import dev.backbench.core.state.RoomState
import dev.backbench.core.state.reduceAll
import dev.backbench.server.http.WebAssets
import dev.backbench.server.http.backbenchModule
import dev.backbench.server.room.RoomHost
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ServerIntegrationTest {
    private val clock = TestClock()
    private val host = RoomHost(CoroutineScope(SupervisorJob() + Dispatchers.Default), clock, autoStartTimers = false)
    private val code =
        host
            .startSession(
                SessionSetup("CS 204", "Recursion", "Dr. Ruiz", "Call stack", "K7M2QX"),
            ).session.roomCode

    private fun serve(block: suspend ApplicationTestBuilder.(HttpClient) -> Unit) = testApplication {
        application { backbenchModule(host, WebAssets("web-test")) }
        block(createClient { install(WebSockets) })
    }

    private suspend fun DefaultClientWebSocketSession.sendMessage(message: ClientMessage) =
        send(Frame.Text(Protocol.encode(message)))

    private suspend fun DefaultClientWebSocketSession.next(): ServerMessage = withTimeout(5_000) {
        Protocol.decodeServer((incoming.receive() as Frame.Text).readText())
    }

    private suspend fun DefaultClientWebSocketSession.hello(device: String = "phone-1"): ServerMessage.Welcome {
        sendMessage(ClientMessage.Hello(Protocol.VERSION, code, device, ClientPlatform.Android))
        return assertIs<ServerMessage.Welcome>(next())
    }

    /** Flushes the host and reads messages until [predicate] matches, applying events to [state]. */
    private suspend fun DefaultClientWebSocketSession.awaitState(
        state: RoomState,
        predicate: (RoomState) -> Boolean,
    ): RoomState {
        var current = state
        withTimeout(5_000) {
            while (!predicate(current)) {
                host.flush()
                val frame = withTimeoutOrNull(POLL_MILLIS) { incoming.receive() } as? Frame.Text ?: continue
                val message = Protocol.decodeServer(frame.readText())
                if (message is ServerMessage.Events) current = reduceAll(current, message.events)
            }
        }
        return current
    }

    @Test
    fun previewDescribesTheRoom() = serve { client ->
        val preview =
            Protocol.json.decodeFromString(
                RoomPreview.serializer(),
                client.get(RoomPreview.PATH).bodyAsText(),
            )
        assertEquals("K7M2QX", preview.roomCode)
        assertEquals("Dr. Ruiz", preview.lecturerName)
    }

    @Test
    fun joinReceivesSnapshotThenAskAndVoteRoundTrip() = serve { client ->
        client.webSocket(Protocol.WEBSOCKET_PATH) {
            val welcome = hello()
            assertEquals("Call stack", welcome.state.topic)
            sendMessage(ClientMessage.Ask("r1", "Why do we need a base case?"))
            var state = awaitState(welcome.state) { it.questions.isNotEmpty() }
            val question = state.questions.single()
            sendMessage(ClientMessage.Vote("r2", question.id, true))
            state = awaitState(state) { it.question(question.id)?.votes == 1 }
            assertTrue(welcome.memberId in assertNotNull(state.question(question.id)).voters)
        }
        assertEquals(
            1,
            host.room.value
                ?.questions
                ?.single()
                ?.votes,
        )
    }

    @Test
    fun quizFlowEndToEnd() = serve { client ->
        client.webSocket(Protocol.WEBSOCKET_PATH) {
            var state = hello().state
            val question =
                QuizQuestion(QuizQuestionId("q1"), "Base case?", listOf("push", "pop", "clear", "heap"), 1, "LIFO")
            host.launchQuizQuestion("quiz", question, 0, 1, 30)
            state = awaitState(state) { it.quiz != null }
            sendMessage(ClientMessage.AnswerQuiz("r1", question.id, 1))
            state = awaitState(state) { it.quiz?.answers?.isNotEmpty() == true }
            host.revealQuiz()
            state = awaitState(state) { it.quizHistory.isNotEmpty() }
            assertEquals(1.0, state.quizHistory.single().accuracy)
            host.endQuiz()
            state = awaitState(state) { it.quiz == null }
        }
    }

    @Test
    fun reconnectGetsAFreshSnapshotWithTheSameMember() = serve { client ->
        var memberId = ""
        client.webSocket(Protocol.WEBSOCKET_PATH) {
            val welcome = hello("phone-7")
            memberId = welcome.memberId.value
            sendMessage(ClientMessage.SetLost("r1", true))
            awaitState(welcome.state) { it.lostCount == 1 }
        }
        host.changeTopic("Tail calls")
        client.webSocket(Protocol.WEBSOCKET_PATH) {
            val welcome = hello("phone-7")
            assertEquals(memberId, welcome.memberId.value)
            assertEquals("Tail calls", welcome.state.topic)
            assertTrue(welcome.state.topicMarkers.any { it.title == "Tail calls" })
        }
    }

    @Test
    fun recapReachesStudentsAfterTheSessionEnds() = serve { client ->
        client.webSocket(Protocol.WEBSOCKET_PATH) {
            val state = hello().state
            host.endSession()
            host.publishRecap(Recap("Recursion", listOf("Frames pop."), ContentOrigin.Human, clock.now))
            val final = awaitState(state) { it.recap != null }
            assertTrue(!final.isLive)
            assertEquals(listOf("Frames pop."), final.recap?.takeaways)
        }
    }

    @Test
    fun staticWebClientIsServedWithWasmMimeTypeAndEtags() = serve { client ->
        val wasm = client.get("/app.wasm")
        assertEquals("application/wasm", wasm.headers[HttpHeaders.ContentType])
        assertEquals("no-cache", wasm.headers[HttpHeaders.CacheControl])
        val etag = assertNotNull(wasm.headers[HttpHeaders.ETag])
        val cached = client.get("/app.wasm") { header(HttpHeaders.IfNoneMatch, etag) }
        assertEquals(HttpStatusCode.NotModified, cached.status)
        assertTrue(client.get("/?room=$code").bodyAsText().startsWith("<!doctype html>"))
        assertTrue(
            client
                .get("/app.js")
                .headers[HttpHeaders.ContentType]
                .orEmpty()
                .contains("javascript"),
        )
        assertEquals(HttpStatusCode.NotFound, client.get("/missing.js").status)
    }

    private companion object {
        const val POLL_MILLIS = 50L
    }
}
