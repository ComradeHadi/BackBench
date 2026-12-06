package dev.backbench.ui

import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.MemberId
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionCluster
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.SessionInfo
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.RoomState
import dev.backbench.core.state.reduceAll
import dev.backbench.ui.lecturer.screens.WallSort
import dev.backbench.ui.lecturer.screens.orderedOpenQuestions
import kotlin.test.Test
import kotlin.test.assertEquals

class QuestionWallOrderTest {
    private val voter = MemberId("m1")
    private val room = reduceAll(
        RoomState.start(SessionInfo("K7M2QX", "CS", "Recursion", "Dr. Ruiz", 0), "Stack"),
        listOf(
            RoomEvent.MemberJoined(voter, ClientPlatform.Web, 0),
            RoomEvent.QuestionAsked(Question(QuestionId("a"), "First", 1)),
            RoomEvent.QuestionAsked(Question(QuestionId("b"), "Second", 2)),
            RoomEvent.QuestionAsked(Question(QuestionId("c"), "Third", 3)),
            RoomEvent.QuestionVoted(QuestionId("c"), voter, true),
            RoomEvent.ClustersUpdated(
                listOf(QuestionCluster("g", "Group", listOf(QuestionId("a"), QuestionId("b")), ContentOrigin.Ai)),
            ),
        ),
    )

    @Test
    fun topFoldsClusterMembersAndRanksByStudentsAsking() {
        assertEquals(listOf("a", "c"), orderedOpenQuestions(room, WallSort.Top).map { it.id.value })
    }

    @Test
    fun recentShowsEverythingNewestFirst() {
        assertEquals(listOf("c", "b", "a"), orderedOpenQuestions(room, WallSort.Recent).map { it.id.value })
    }

    @Test
    fun groupedPutsClustersFirst() {
        assertEquals("a", orderedOpenQuestions(room, WallSort.Grouped).first().id.value)
    }
}
