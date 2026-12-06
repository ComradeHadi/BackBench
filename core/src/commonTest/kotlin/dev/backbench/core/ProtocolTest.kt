package dev.backbench.core

import dev.backbench.core.Fixtures.START
import dev.backbench.core.Fixtures.alice
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.LostSample
import dev.backbench.core.model.PulseAnswer
import dev.backbench.core.model.QuestionId
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.protocol.JoinLink
import dev.backbench.core.protocol.Protocol
import dev.backbench.core.protocol.RejectReason
import dev.backbench.core.protocol.ServerMessage
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.StudentRedaction
import dev.backbench.core.state.reduce
import dev.backbench.core.state.reduceAll
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProtocolTest {
    @Test
    fun clientMessagesRoundTrip() {
        val messages =
            listOf(
                ClientMessage.Hello(Protocol.VERSION, "K7M2QX", "device", ClientPlatform.Web),
                ClientMessage.SetLost("r1", true),
                ClientMessage.Ask("r2", "Why?"),
                ClientMessage.Vote("r3", QuestionId("q1"), true),
                ClientMessage.AnswerPulse("r4", "p1", PulseAnswer.KindOf),
                ClientMessage.AnswerQuiz("r5", Fixtures.quizQuestion.id, 2),
            )
        messages.forEach { assertEquals(it, Protocol.decodeClient(Protocol.encode(it))) }
    }

    @Test
    fun serverMessagesRoundTripWithFullState() {
        var state =
            reduceAll(
                Fixtures.room(Fixtures.ALICE),
                listOf(
                    RoomEvent.QuestionAsked(Fixtures.question("q1")),
                    RoomEvent.QuestionVoted(QuestionId("q1"), alice, true),
                    RoomEvent.LostSampled(LostSample(START, 10, 1, 10)),
                    Fixtures.quizStarted(),
                ),
            )
        state = reduce(state, RoomEvent.QuizEnded)
        val messages =
            listOf(
                ServerMessage.Welcome(alice, state),
                ServerMessage.Events(
                    listOf(RoomEvent.QuizEnded, RoomEvent.SessionEnded(START), Fixtures.quizStarted()),
                ),
                ServerMessage.Ack("r1", QuestionId("q1")),
                ServerMessage.Rejected(RejectReason.QuestionsPaused, "r2"),
            )
        messages.forEach { assertEquals(it, Protocol.decodeServer(Protocol.encode(it))) }
    }

    @Test
    fun unknownFieldsAreIgnoredForForwardCompatibility() {
        val text = """{"type":"set_lost","requestId":"r1","lost":true,"future":42}"""
        assertEquals(ClientMessage.SetLost("r1", true), Protocol.decodeClient(text))
    }

    @Test
    fun joinLinksRoundTrip() {
        val url = JoinLink.build("192.168.0.12", 8080, "K7M2QX")
        assertEquals("http://192.168.0.12:8080/?room=K7M2QX", url)
        val target = JoinLink.parse(url)
        assertEquals("192.168.0.12", target?.host)
        assertEquals(8080, target?.port)
        assertEquals("K7M2QX", target?.roomCode)
        assertEquals("ws://192.168.0.12:8080/ws", target?.webSocketUrl)
    }

    @Test
    fun manualHostEntryUsesFallbackCodeAndDefaultPort() {
        val target = JoinLink.parse("10.0.0.5", fallbackRoomCode = "k7m-2qx")
        assertEquals(8080, target?.port)
        assertEquals("K7M2QX", target?.roomCode)
        assertNull(JoinLink.parse("10.0.0.5:99999", "K7M2QX"))
        assertNull(JoinLink.parse("10.0.0.5"))
        assertEquals("K7M2QX", JoinLink.roomCodeFromQuery("?room=K7M2QX"))
    }

    @Test
    fun studentsNeverSeeQuizAnswersBeforeTheReveal() {
        val event = RoomEvent.QuizAnswered(Fixtures.quizQuestion.id, alice, 1)
        assertEquals(event.copy(optionIndex = null), StudentRedaction.redact(event))
        val state =
            reduceAll(
                Fixtures.room(Fixtures.ALICE),
                listOf(Fixtures.quizStarted(), event, RoomEvent.QuestionAsked(Fixtures.question("h"))),
            )
        val hidden = reduce(state, RoomEvent.QuestionHidden(QuestionId("h")))
        val redacted = StudentRedaction.redact(hidden)
        assertEquals(mapOf(alice to null), redacted.quiz?.answers)
        assertTrue(redacted.questions.isEmpty())
    }
}
