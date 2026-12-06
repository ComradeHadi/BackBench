package dev.backbench.core

import dev.backbench.core.Fixtures.START
import dev.backbench.core.Fixtures.alice
import dev.backbench.core.Fixtures.bob
import dev.backbench.core.Fixtures.carol
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.model.QuizQuestionResult
import dev.backbench.core.rules.FrictionLevel
import dev.backbench.core.rules.LostMeter
import dev.backbench.core.rules.QuestionRules
import dev.backbench.core.rules.QuizProblem
import dev.backbench.core.rules.QuizScoring
import dev.backbench.core.rules.RoomCode
import dev.backbench.core.rules.VoteRules
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.reduce
import dev.backbench.core.state.reduceAll
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class RulesTest {
    @Test
    fun lostPercentageIsRoundedAndSafeForEmptyRooms() {
        assertEquals(0, LostMeter.percent(0, 0))
        assertEquals(24, LostMeter.percent(9, 38))
        assertEquals(100, LostMeter.percent(5, 5))
        assertEquals(33, LostMeter.percent(1, 3))
    }

    @Test
    fun disconnectedMembersDoNotCountTowardsTheMeter() {
        var room = Fixtures.room(Fixtures.ALICE, Fixtures.BOB)
        room = reduce(room, RoomEvent.LostSignalled(alice, true, START))
        assertEquals(50, LostMeter.percent(room))
        room = reduce(room, RoomEvent.MemberDisconnected(bob))
        assertEquals(100, LostMeter.percent(room))
    }

    @Test
    fun lostSignalsExpireAfterThreeMinutes() {
        val room =
            reduceAll(
                Fixtures.room(Fixtures.ALICE, Fixtures.BOB),
                listOf(RoomEvent.LostSignalled(alice, true, START), RoomEvent.LostSignalled(bob, true, START + 60_000)),
            )
        assertEquals(emptySet(), LostMeter.expiredMembers(room, START + LostMeter.AUTO_RESET_MILLIS - 1))
        assertEquals(setOf(alice), LostMeter.expiredMembers(room, START + LostMeter.AUTO_RESET_MILLIS))
        assertEquals(60_000, LostMeter.remainingMillis(START + 60_000, START + LostMeter.AUTO_RESET_MILLIS))
        assertEquals(0, LostMeter.remainingMillis(START, START + 10 * LostMeter.AUTO_RESET_MILLIS))
    }

    @Test
    fun sampleAndWindow() {
        val room =
            reduce(
                Fixtures.room(Fixtures.ALICE, Fixtures.BOB, Fixtures.CAROL),
                RoomEvent.LostSignalled(alice, true, START),
            )
        val sample = LostMeter.sample(room, START + 5)
        assertEquals(33, sample.percent)
        assertEquals(3, sample.connected)
        val old = sample.copy(atMillis = START - LostMeter.SPARKLINE_WINDOW_MILLIS - 1)
        assertEquals(listOf(sample), LostMeter.window(listOf(old, sample), START + 5))
    }

    @Test
    fun frictionLevels() {
        assertEquals(FrictionLevel.Calm, LostMeter.level(5))
        assertEquals(FrictionLevel.Some, LostMeter.level(24))
        assertEquals(FrictionLevel.High, LostMeter.level(30))
    }

    @Test
    fun voteRulesForwardToMergedTargetAndRejectHidden() {
        val room =
            reduceAll(
                Fixtures.room(Fixtures.ALICE),
                listOf(
                    RoomEvent.QuestionAsked(Fixtures.question("q1")),
                    RoomEvent.QuestionAsked(Fixtures.question("q2")),
                    RoomEvent.QuestionAsked(Fixtures.question("q3")),
                    RoomEvent.QuestionsMerged(QuestionId("q1"), listOf(QuestionId("q2"))),
                    RoomEvent.QuestionHidden(QuestionId("q3")),
                ),
            )
        assertEquals(QuestionId("q1"), VoteRules.voteTarget(room, room.questions[1])?.id)
        assertNull(VoteRules.voteTarget(room, room.questions[2]))
        val question = Fixtures.question("q9")
        assertSame(question, VoteRules.applyVote(question, alice, false))
        assertTrue(VoteRules.hasVoted(VoteRules.applyVote(question, alice, true), alice))
        assertFalse(VoteRules.hasVoted(question, null))
    }

    @Test
    fun quizCountsIgnoreRedactedAnswers() {
        val room =
            reduceAll(
                Fixtures.room(Fixtures.ALICE, Fixtures.BOB, Fixtures.CAROL),
                listOf(
                    Fixtures.quizStarted(),
                    RoomEvent.QuizAnswered(Fixtures.quizQuestion.id, alice, 1),
                    RoomEvent.QuizAnswered(Fixtures.quizQuestion.id, bob, null),
                    RoomEvent.QuizAnswered(Fixtures.quizQuestion.id, carol, 3),
                ),
            )
        val run = assertNotNull(room.quiz)
        assertEquals(listOf(0, 1, 0, 1), QuizScoring.counts(run))
        assertEquals(1, QuizScoring.reveal(Fixtures.quizQuestion, run).correctIndex)
    }

    @Test
    fun accuracyAndPersonalScore() {
        val first = QuizQuestionResult(QuizQuestionId("a"), "?", listOf("1", "2", "3", "4"), 0, "", listOf(3, 1, 0, 0))
        val second = QuizQuestionResult(QuizQuestionId("b"), "?", listOf("1", "2", "3", "4"), 2, "", listOf(1, 1, 2, 0))
        assertEquals(63, QuizScoring.averageAccuracyPercent(listOf(first, second)))
        assertNull(QuizScoring.averageAccuracyPercent(emptyList()))
        val score = QuizScoring.personalScore(listOf(first, second), mapOf(QuizQuestionId("a") to 0))
        assertEquals(1, score.correct)
        assertEquals(2, score.total)
        assertEquals(50, score.percent)
    }

    @Test
    fun quizValidation() {
        assertTrue(QuizScoring.validate(Fixtures.quizQuestion).isEmpty())
        val broken = Fixtures.quizQuestion.copy(prompt = " ", options = listOf("a", "A", ""), correctIndex = 5)
        assertEquals(
            setOf(
                QuizProblem.EmptyPrompt,
                QuizProblem.WrongOptionCount,
                QuizProblem.EmptyOption,
                QuizProblem.DuplicateOptions,
                QuizProblem.NoCorrectOption,
            ),
            QuizScoring.validate(broken).toSet(),
        )
    }

    @Test
    fun questionTextIsSanitized() {
        assertEquals("why is it so", QuestionRules.sanitize("  why   is it so  "))
        assertEquals("a b", QuestionRules.sanitize(" a \n\t b "))
        assertEquals(QuestionRules.MAX_LENGTH, QuestionRules.sanitize("x".repeat(500)).length)
        assertFalse(QuestionRules.isValid("  ?  "))
        assertTrue(QuestionRules.isValid("Why?"))
    }

    @Test
    fun roomCodes() {
        val code = RoomCode.generate(Random(42))
        assertEquals(RoomCode.LENGTH, code.length)
        assertTrue(code.all { it in RoomCode.ALPHABET })
        assertEquals("K7M2QX", RoomCode.normalize("k7m-2qx"))
        assertTrue(RoomCode.isValid("K7M-2QX"))
        assertFalse(RoomCode.isValid("K7M-2Q0"))
        assertEquals("K7M-2QX", RoomCode.format("K7M2QX"))
    }
}
