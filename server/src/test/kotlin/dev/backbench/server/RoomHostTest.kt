package dev.backbench.server

import dev.backbench.core.host.SessionSetup
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.QuizPhase
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.protocol.Protocol
import dev.backbench.core.protocol.RejectReason
import dev.backbench.core.protocol.ServerMessage
import dev.backbench.core.rules.LostMeter
import dev.backbench.core.state.RoomEvent
import dev.backbench.server.room.RoomHost
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomHostTest {
    private val clock = TestClock()
    private val host = RoomHost(TestScope(), clock, autoStartTimers = false)
    private val code =
        host
            .startSession(
                SessionSetup("CS 204", "Recursion", "Dr. Ruiz", "Call stack", "K7M2QX"),
            ).session.roomCode

    private class Phone {
        val received = mutableListOf<ServerMessage>()
        var kicked = false
        val offer: (String) -> Boolean = {
            received += Protocol.decodeServer(it)
            true
        }
        val kick: () -> Unit = { kicked = true }

        inline fun <reified T : ServerMessage> all() = received.filterIsInstance<T>()

        fun events() = all<ServerMessage.Events>().flatMap { it.events }
    }

    private fun join(phone: Phone, device: String = "device-1") = assertNotNull(
        host.connect(
            ClientMessage.Hello(Protocol.VERSION, code, device, ClientPlatform.Web),
            phone.offer,
            phone.kick,
        ),
    )

    @Test
    fun wrongRoomAndProtocolAreRejected() {
        val phone = Phone()
        assertNull(
            host.connect(
                ClientMessage.Hello(Protocol.VERSION, "AAAAAA", "d", ClientPlatform.Ios),
                phone.offer,
                phone.kick,
            ),
        )
        assertNull(
            host.connect(
                ClientMessage.Hello(Protocol.VERSION + 1, code, "d", ClientPlatform.Ios),
                phone.offer,
                phone.kick,
            ),
        )
        assertEquals(
            listOf(RejectReason.UnknownRoom, RejectReason.ProtocolMismatch),
            phone.all<ServerMessage.Rejected>().map { it.reason },
        )
    }

    @Test
    fun sameDeviceKeepsItsAnonymousMemberAcrossReconnects() {
        val first = Phone()
        val connection = join(first)
        host.disconnect(connection)
        val second = Phone()
        join(second)
        assertEquals(
            first.all<ServerMessage.Welcome>().single().memberId,
            second.all<ServerMessage.Welcome>().single().memberId,
        )
        assertEquals(1, host.room.value?.connectedCount)
    }

    @Test
    fun broadcastsAreBatchedAndSkipEventsAlreadyInTheSnapshot() {
        val alice = Phone()
        val aliceConnection = join(alice, "a")
        val bob = Phone()
        join(bob, "b")
        host.handle(aliceConnection, ClientMessage.SetLost("r1", true))
        assertTrue(alice.events().isEmpty(), "nothing is sent before the flush")
        host.flush()
        assertEquals(1, alice.all<ServerMessage.Events>().size)
        assertEquals(listOf("MemberJoined", "LostSignalled"), alice.events().map { it::class.simpleName })
        assertEquals(listOf("LostSignalled"), bob.events().map { it::class.simpleName })
        assertEquals("r1", alice.all<ServerMessage.Ack>().single().requestId)
    }

    @Test
    fun duplicateRequestsAreAcknowledgedButAppliedOnce() {
        val phone = Phone()
        val connection = join(phone)
        host.handle(connection, ClientMessage.Ask("r1", "Why do we need a base case?"))
        host.handle(connection, ClientMessage.Ask("r1", "Why do we need a base case?"))
        host.flush()
        assertEquals(
            1,
            host.room.value
                ?.questions
                ?.size,
        )
        val acks = phone.all<ServerMessage.Ack>()
        assertEquals(2, acks.size)
        assertEquals(acks[0].questionId, acks[1].questionId)
    }

    @Test
    fun pausedQuestionsAndEndedSessionsRejectRequests() {
        val phone = Phone()
        val connection = join(phone)
        host.setQuestionsPaused(true)
        host.handle(connection, ClientMessage.Ask("r1", "Can I ask?"))
        host.endSession()
        host.handle(connection, ClientMessage.SetLost("r2", true))
        host.flush()
        assertEquals(
            listOf(RejectReason.QuestionsPaused, RejectReason.SessionEnded),
            phone.all<ServerMessage.Rejected>().map { it.reason },
        )
    }

    @Test
    fun quizAnswersStayPrivateUntilTheReveal() {
        val alice = Phone()
        val aliceConnection = join(alice, "a")
        val bob = Phone()
        join(bob, "b")
        val question =
            QuizQuestion(QuizQuestionId("q1"), "?", listOf("a", "b", "c", "d"), 2, "because", ContentOrigin.Ai)
        host.launchQuizQuestion("quiz", question, 0, 1, 30)
        host.handle(aliceConnection, ClientMessage.AnswerQuiz("r1", question.id, 2))
        host.flush()
        val answered = bob.events().filterIsInstance<RoomEvent.QuizAnswered>().single()
        assertNull(answered.optionIndex)
        assertTrue(
            bob
                .events()
                .filterIsInstance<RoomEvent.QuizQuestionStarted>()
                .single()
                .question.options
                .isNotEmpty(),
        )
        host.revealQuiz()
        host.flush()
        val reveal =
            bob
                .events()
                .filterIsInstance<RoomEvent.QuizRevealed>()
                .single()
                .reveal
        assertEquals(2, reveal.correctIndex)
        assertEquals(listOf(0, 0, 1, 0), reveal.counts)
    }

    @Test
    fun countdownLocksQuizAndEveryoneAnsweringLocksEarly() {
        val phone = Phone()
        val connection = join(phone)
        val question = QuizQuestion(QuizQuestionId("q1"), "?", listOf("a", "b", "c", "d"), 0)
        host.launchQuizQuestion("quiz", question, 0, 1, 20)
        clock.advance(20_000)
        host.tick()
        assertEquals(
            QuizPhase.Locked,
            host.room.value
                ?.quiz
                ?.phase,
        )
        host.launchQuizQuestion("quiz", question, 0, 1, 20)
        host.handle(connection, ClientMessage.AnswerQuiz("r9", question.id, 0))
        assertEquals(
            QuizPhase.Locked,
            host.room.value
                ?.quiz
                ?.phase,
        )
    }

    @Test
    fun ticksExpireLostSignalsAndSampleTheMeter() {
        val phone = Phone()
        val connection = join(phone)
        host.handle(connection, ClientMessage.SetLost("r1", true))
        clock.advance(LostMeter.SAMPLE_INTERVAL_MILLIS)
        host.tick()
        assertEquals(
            100,
            host.room.value
                ?.lostSamples
                ?.last()
                ?.percent,
        )
        clock.advance(LostMeter.AUTO_RESET_MILLIS)
        host.tick()
        assertEquals(0, host.room.value?.lostCount)
    }

    @Test
    fun startingANewSessionKicksOldStudents() {
        val phone = Phone()
        join(phone)
        host.startSession(SessionSetup("CS 204", "Trees", "Dr. Ruiz", "BSTs"))
        assertTrue(phone.kicked)
        assertIs<ServerMessage.Rejected>(phone.received.last())
        assertEquals(
            0,
            host.room.value
                ?.members
                ?.size,
        )
    }
}
