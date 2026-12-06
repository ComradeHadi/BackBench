package dev.backbench.core

import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.LiveQuizQuestion
import dev.backbench.core.model.MemberId
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.model.SessionInfo
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.RoomState
import dev.backbench.core.state.reduceAll

object Fixtures {
    const val START = 1_700_000_000_000L

    const val ALICE = "m-alice"
    val alice = MemberId(ALICE)
    const val BOB = "m-bob"
    val bob = MemberId(BOB)
    const val CAROL = "m-carol"
    val carol = MemberId(CAROL)

    val session =
        SessionInfo(
            roomCode = "K7M2QX",
            course = "CS 204 · Data Structures",
            title = "Recursion & the Call Stack",
            lecturerName = "Dr. Ruiz",
            startedAtMillis = START,
        )

    fun room(vararg members: String): RoomState = reduceAll(
        RoomState.start(session, "Call stack basics"),
        members.mapIndexed { index, id ->
            RoomEvent.MemberJoined(
                MemberId(id),
                ClientPlatform.entries[index % 3],
                START + index,
            )
        },
    )

    fun question(id: String, text: String = "Why do we need a base case?", at: Long = START) =
        Question(id = QuestionId(id), text = text, askedAtMillis = at)

    val quizQuestion =
        QuizQuestion(
            id = QuizQuestionId("q1"),
            prompt = "What happens when a recursive function reaches its base case?",
            options = listOf("A frame is pushed", "The frame is popped", "The stack is cleared", "The heap grows"),
            correctIndex = 1,
            explanation = "The base case stops the descent and frames pop in LIFO order.",
        )

    fun quizStarted(question: LiveQuizQuestion = quizQuestion.toLive(), at: Long = START) =
        RoomEvent.QuizQuestionStarted("quiz-1", 0, 3, question, 30, at)
}
