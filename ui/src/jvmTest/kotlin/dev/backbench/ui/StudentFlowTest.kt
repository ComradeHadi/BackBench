package dev.backbench.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.russhwolf.settings.MapSettings
import dev.backbench.client.store.StudentStore
import dev.backbench.client.transport.Connection
import dev.backbench.client.transport.RoomPreviewLoader
import dev.backbench.client.transport.Transport
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.MemberId
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.model.SessionInfo
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.protocol.Protocol
import dev.backbench.core.protocol.RoomPreview
import dev.backbench.core.protocol.ServerMessage
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.RoomState
import dev.backbench.core.state.reduce
import dev.backbench.ui.student.StudentApp
import dev.backbench.ui.student.StudentDependencies
import dev.backbench.ui.student.StudentEntry
import dev.backbench.ui.student.StudentViewModel
import kotlinx.coroutines.channels.Channel
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The critical student journey, end to end through the real view model and client, with a scripted laptop. */
@OptIn(ExperimentalTestApi::class)
class StudentFlowTest {
    private val now = System.currentTimeMillis()
    private val me = MemberId("m-me")
    private val session = SessionInfo("K7M2QX", "CS 204", "Recursion", "Dr. Ruiz", now)
    private val room =
        reduce(RoomState.start(session, "Stack frames"), RoomEvent.MemberJoined(me, ClientPlatform.Web, now))
    private val sent = CopyOnWriteArrayList<ClientMessage>()
    private val incoming = Channel<String>(Channel.UNLIMITED)

    private val transport = Transport { _, session ->
        session(
            object : Connection {
                override val incoming = this@StudentFlowTest.incoming

                override suspend fun send(text: String) {
                    val message = Protocol.decodeClient(text)
                    sent += message
                    if (message is ClientMessage.Hello) push(ServerMessage.Welcome(me, room))
                }
            },
        )
    }

    private val preview =
        RoomPreviewLoader { RoomPreview("K7M2QX", "CS 204", "Recursion", "Dr. Ruiz", "Stack frames", 1, live = true) }

    private fun push(message: ServerMessage) {
        incoming.trySend(Protocol.encode(message))
    }

    @Test
    fun joinSignalLostAskAndAnswerTheQuiz() = runComposeUiTest {
        val viewModel = StudentViewModel(
            StudentDependencies(transport, StudentStore(MapSettings()), preview, ClientPlatform.Web),
            StudentEntry(host = "192.168.0.12:8080", roomCode = "K7M2QX"),
        )
        setContent { StudentApp(viewModel) }

        waitUntil(timeoutMillis = TIMEOUT) { onAllNodes(hasText("Join class")).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Join class").performClick()
        waitUntil(timeoutMillis = TIMEOUT) { onAllNodes(hasText("I’m lost")).fetchSemanticsNodes().isNotEmpty() }

        onNode(hasContentDescription("I’m lost signal", substring = true)).performScrollTo().performClick()
        waitUntil(timeoutMillis = TIMEOUT) { sent.any { it is ClientMessage.SetLost && it.lost } }
        waitUntil(timeoutMillis = TIMEOUT) { onAllNodes(hasText("You’re lost")).fetchSemanticsNodes().isNotEmpty() }

        onNodeWithText("Ask a discreet question").performScrollTo().performClick()
        waitUntil(timeoutMillis = TIMEOUT) { onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        onNode(hasSetTextAction()).performTextInput("Why do we need a base case?")
        onNodeWithText("Send question").performClick()
        waitUntil(timeoutMillis = TIMEOUT) { sent.any { it is ClientMessage.Ask } }
        assertEquals("Why do we need a base case?", sent.filterIsInstance<ClientMessage.Ask>().single().text)

        val question =
            QuizQuestion(
                QuizQuestionId("q1"),
                "What stops recursion?",
                listOf("A loop", "The base case", "The heap", "A thread"),
                1,
            )
        push(
            ServerMessage.Events(
                listOf(RoomEvent.QuizQuestionStarted("quiz", 0, 1, question.toLive(), 30, System.currentTimeMillis())),
            ),
        )
        waitUntil(timeoutMillis = TIMEOUT) {
            onAllNodes(hasText("What stops recursion?")).fetchSemanticsNodes().isNotEmpty()
        }
        onNode(hasContentDescription("Option B: The base case")).performScrollTo().performClick()
        onNodeWithText("Submit answer").performScrollTo().performClick()
        waitUntil(timeoutMillis = TIMEOUT) { sent.any { it is ClientMessage.AnswerQuiz } }
        assertEquals(1, sent.filterIsInstance<ClientMessage.AnswerQuiz>().single().optionIndex)
        assertTrue(onAllNodes(hasText("Answer locked in")).fetchSemanticsNodes().isNotEmpty())
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
