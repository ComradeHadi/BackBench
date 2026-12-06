package dev.backbench.core

import dev.backbench.core.Fixtures.START
import dev.backbench.core.Fixtures.alice
import dev.backbench.core.Fixtures.bob
import dev.backbench.core.Fixtures.carol
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.LostSample
import dev.backbench.core.model.PulseAnswer
import dev.backbench.core.model.QuestionCluster
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizPhase
import dev.backbench.core.model.QuizReveal
import dev.backbench.core.model.Recap
import dev.backbench.core.model.RoomPhase
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.reduce
import dev.backbench.core.state.reduceAll
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReducerTest {
    private val q1 = QuestionId("q1")
    private val q2 = QuestionId("q2")

    @Test
    fun everyEventIncrementsTheRevision() {
        val room = Fixtures.room()
        val next = reduce(room, RoomEvent.QuestionsPaused(true))
        assertEquals(room.revision + 1, next.revision)
    }

    @Test
    fun memberJoinedAddsMemberAndReconnectKeepsLostSignal() {
        var room = Fixtures.room(Fixtures.ALICE)
        room = reduce(room, RoomEvent.LostSignalled(alice, true, START + 10))
        room = reduce(room, RoomEvent.MemberDisconnected(alice))
        assertEquals(0, room.connectedCount)
        assertEquals(0, room.lostCount)
        room = reduce(room, RoomEvent.MemberJoined(alice, ClientPlatform.Ios, START + 20))
        assertEquals(1, room.connectedCount)
        assertEquals(1, room.lostCount)
        assertEquals(ClientPlatform.Ios, room.members.getValue(alice).platform)
    }

    @Test
    fun lostSignalTogglesAndExpires() {
        var room = Fixtures.room(Fixtures.ALICE, Fixtures.BOB)
        room = reduce(room, RoomEvent.LostSignalled(alice, true, START))
        room = reduce(room, RoomEvent.LostSignalled(bob, true, START))
        assertEquals(2, room.lostCount)
        room = reduce(room, RoomEvent.LostSignalled(bob, false, START + 5))
        assertEquals(1, room.lostCount)
        room = reduce(room, RoomEvent.LostExpired(setOf(alice)))
        assertEquals(0, room.lostCount)
    }

    @Test
    fun lostSignalFromUnknownMemberIsIgnored() {
        val room = Fixtures.room(Fixtures.ALICE)
        val next = reduce(room, RoomEvent.LostSignalled(carol, true, START))
        assertEquals(room.members, next.members)
    }

    @Test
    fun lostSampleIsAppended() {
        val sample = LostSample(START, 25, 1, 4)
        val room = reduce(Fixtures.room(), RoomEvent.LostSampled(sample))
        assertEquals(listOf(sample), room.lostSamples)
    }

    @Test
    fun topicChangeResetsLostAndAddsMarker() {
        var room = Fixtures.room(Fixtures.ALICE, Fixtures.BOB)
        room = reduce(room, RoomEvent.LostSignalled(alice, true, START))
        room = reduce(room, RoomEvent.TopicChanged("Tail recursion", START + 100))
        assertEquals("Tail recursion", room.topic)
        assertEquals(0, room.lostCount)
        assertEquals("Tail recursion", room.topicMarkers.last().title)
        val same = reduce(room, RoomEvent.TopicChanged("Tail recursion", START + 200))
        assertEquals(room.topicMarkers, same.topicMarkers)
    }

    @Test
    fun questionAskedIsIdempotent() {
        val question = Fixtures.question("q1")
        val room =
            reduceAll(Fixtures.room(), listOf(RoomEvent.QuestionAsked(question), RoomEvent.QuestionAsked(question)))
        assertEquals(1, room.questions.size)
    }

    @Test
    fun votesAreOnePerMemberAndCanBeWithdrawn() {
        var room = reduce(Fixtures.room(Fixtures.ALICE, Fixtures.BOB), RoomEvent.QuestionAsked(Fixtures.question("q1")))
        room =
            reduceAll(
                room,
                listOf(
                    RoomEvent.QuestionVoted(q1, alice, true),
                    RoomEvent.QuestionVoted(q1, alice, true),
                    RoomEvent.QuestionVoted(q1, bob, true),
                ),
            )
        assertEquals(2, room.question(q1)?.votes)
        room = reduce(room, RoomEvent.QuestionVoted(q1, bob, false))
        assertEquals(1, room.question(q1)?.votes)
    }

    @Test
    fun answeredKeepsFirstTimestampAndCanReopen() {
        var room = reduce(Fixtures.room(), RoomEvent.QuestionAsked(Fixtures.question("q1")))
        room = reduce(room, RoomEvent.QuestionAnswered(q1, true, START + 1))
        room = reduce(room, RoomEvent.QuestionAnswered(q1, true, START + 2))
        assertEquals(START + 1, room.question(q1)?.answeredAtMillis)
        room = reduce(room, RoomEvent.QuestionAnswered(q1, false, START + 3))
        assertFalse(room.question(q1)?.isAnswered ?: true)
    }

    @Test
    fun pinAndHide() {
        var room = reduce(Fixtures.room(), RoomEvent.QuestionAsked(Fixtures.question("q1")))
        room = reduce(room, RoomEvent.QuestionPinned(q1, true))
        assertTrue(room.question(q1)?.pinned ?: false)
        room = reduce(room, RoomEvent.QuestionHidden(q1))
        assertTrue(room.question(q1)?.hidden ?: false)
        assertFalse(room.question(q1)?.pinned ?: true)
        assertTrue(room.visibleQuestions.isEmpty())
    }

    @Test
    fun mergeCombinesVotersAndForwardsLaterVotes() {
        var room =
            reduceAll(
                Fixtures.room(Fixtures.ALICE, Fixtures.BOB, Fixtures.CAROL),
                listOf(
                    RoomEvent.QuestionAsked(Fixtures.question("q1")),
                    RoomEvent.QuestionAsked(Fixtures.question("q2", "Why is a base case needed?")),
                    RoomEvent.QuestionVoted(q1, alice, true),
                    RoomEvent.QuestionVoted(q2, alice, true),
                    RoomEvent.QuestionVoted(q2, bob, true),
                    RoomEvent.QuestionsMerged(q1, listOf(q2)),
                ),
            )
        assertEquals(2, room.question(q1)?.votes)
        assertEquals(q1, room.question(q2)?.mergedInto)
        room = reduce(room, RoomEvent.QuestionVoted(q2, carol, true))
        assertEquals(3, room.question(q1)?.votes)
        assertEquals(listOf(q2), room.mergedInto(q1).map { it.id })
    }

    @Test
    fun clustersAreReplacedAndHiddenQuestionsLeaveThem() {
        val cluster = QuestionCluster("c1", "Base cases", listOf(q1, q2), ContentOrigin.Ai)
        var room =
            reduceAll(
                Fixtures.room(),
                listOf(
                    RoomEvent.QuestionAsked(Fixtures.question("q1")),
                    RoomEvent.QuestionAsked(Fixtures.question("q2")),
                    RoomEvent.ClustersUpdated(listOf(cluster)),
                ),
            )
        assertEquals(listOf(cluster), room.clusters)
        room = reduce(room, RoomEvent.QuestionHidden(q2))
        assertTrue(room.clusters.isEmpty())
    }

    @Test
    fun questionsCanBePaused() {
        val room = reduce(Fixtures.room(), RoomEvent.QuestionsPaused(true))
        assertTrue(room.questionsPaused)
    }

    @Test
    fun pulseCollectsLatestAnswerPerMember() {
        var room =
            reduceAll(
                Fixtures.room(Fixtures.ALICE, Fixtures.BOB),
                listOf(
                    RoomEvent.PulseStarted("p1", START),
                    RoomEvent.PulseAnswered("p1", alice, PulseAnswer.Lost),
                    RoomEvent.PulseAnswered("p1", alice, PulseAnswer.GotIt),
                    RoomEvent.PulseAnswered("p1", bob, PulseAnswer.KindOf),
                    RoomEvent.PulseAnswered("other", bob, PulseAnswer.Lost),
                ),
            )
        val pulse = assertNotNull(room.pulse)
        assertEquals(1, pulse.count(PulseAnswer.GotIt))
        assertEquals(1, pulse.count(PulseAnswer.KindOf))
        assertEquals(0, pulse.count(PulseAnswer.Lost))
        room = reduce(room, RoomEvent.PulseClosed("p1"))
        room = reduce(room, RoomEvent.PulseAnswered("p1", bob, PulseAnswer.Lost))
        val closed = assertNotNull(room.pulse)
        assertFalse(closed.open)
        assertEquals(1, closed.count(PulseAnswer.KindOf))
    }

    @Test
    fun quizFlowLocksAnswersAndArchivesResult() {
        val question = Fixtures.quizQuestion
        var room =
            reduceAll(
                Fixtures.room(Fixtures.ALICE, Fixtures.BOB, Fixtures.CAROL),
                listOf(
                    Fixtures.quizStarted(),
                    RoomEvent.QuizAnswered(question.id, alice, 1),
                    RoomEvent.QuizAnswered(question.id, alice, 2),
                    RoomEvent.QuizAnswered(question.id, bob, 0),
                    RoomEvent.QuizLocked(question.id),
                    RoomEvent.QuizAnswered(question.id, carol, 1),
                ),
            )
        val run = assertNotNull(room.quiz)
        assertEquals(QuizPhase.Locked, run.phase)
        assertEquals(mapOf(alice to 1, bob to 0), run.answers)
        room = reduce(room, RoomEvent.QuizRevealed(question.id, QuizReveal(1, "why", listOf(1, 1, 0, 0))))
        assertEquals(QuizPhase.Revealed, room.quiz?.phase)
        assertEquals(0.5, room.quizHistory.single().accuracy)
        room = reduce(room, RoomEvent.QuizEnded)
        assertNull(room.quiz)
        assertEquals(1, room.quizHistory.size)
    }

    @Test
    fun repollReplacesArchivedResult() {
        val id = Fixtures.quizQuestion.id
        val room =
            reduceAll(
                Fixtures.room(Fixtures.ALICE),
                listOf(
                    Fixtures.quizStarted(),
                    RoomEvent.QuizRevealed(id, QuizReveal(1, "", listOf(1, 0, 0, 0))),
                    Fixtures.quizStarted(at = START + 1),
                    RoomEvent.QuizRevealed(id, QuizReveal(1, "", listOf(0, 1, 0, 0))),
                ),
            )
        assertEquals(1.0, room.quizHistory.single().accuracy)
    }

    @Test
    fun recapIsStored() {
        val recap = Recap("Recursion", listOf("Frames pop in LIFO order."), ContentOrigin.Ai, START)
        assertEquals(recap, reduce(Fixtures.room(), RoomEvent.RecapPublished(recap)).recap)
    }

    @Test
    fun endingTheSessionStopsActivities() {
        var room =
            reduceAll(
                Fixtures.room(Fixtures.ALICE),
                listOf(
                    RoomEvent.LostSignalled(alice, true, START),
                    RoomEvent.PulseStarted("p1", START),
                    Fixtures.quizStarted(),
                    RoomEvent.SessionEnded(START + 1000),
                ),
            )
        assertEquals(RoomPhase.Ended, room.phase)
        assertNull(room.quiz)
        assertEquals(0, room.lostCount)
        assertFalse(room.pulse?.open ?: true)
        room = reduce(room, RoomEvent.LostSignalled(alice, true, START + 2000))
        assertEquals(0, room.lostCount)
    }
}
