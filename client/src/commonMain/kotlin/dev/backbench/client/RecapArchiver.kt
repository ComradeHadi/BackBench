package dev.backbench.client

import dev.backbench.client.store.LostMoment
import dev.backbench.client.store.RecapQuestion
import dev.backbench.client.store.RoomMemory
import dev.backbench.client.store.StoredRecap
import dev.backbench.core.state.RoomState
import kotlin.math.roundToInt

/** Turns the room state at the moment a recap arrives into a [StoredRecap] for the Recap tab. */
object RecapArchiver {
    private const val MILLIS_PER_MINUTE = 60_000.0
    private const val PERCENT = 100.0
    private const val MAX_QUESTIONS = 10

    /** Builds the stored recap, or `null` if [room] has no recap yet. */
    fun archive(room: RoomState, memory: RoomMemory, lostMoments: List<LostMoment>, nowMillis: Long): StoredRecap? {
        val recap = room.recap ?: return null
        val classSize = maxOf(room.members.size, room.lostSamples.maxOfOrNull { it.connected } ?: 0)
        val endMillis = room.lostSamples.lastOrNull()?.atMillis ?: recap.publishedAtMillis
        return StoredRecap(
            roomCode = room.session.roomCode,
            course = room.session.course,
            title = room.session.title,
            lecturerName = room.session.lecturerName,
            startedAtMillis = room.session.startedAtMillis,
            durationMinutes =
            ((endMillis - room.session.startedAtMillis) / MILLIS_PER_MINUTE)
                .roundToInt()
                .coerceAtLeast(
                    1,
                ),
            classSize = classSize,
            engagementPercent = if (classSize == 0) 0 else (room.connectedCount * PERCENT / classSize).roundToInt(),
            headline = recap.headline,
            takeaways = recap.takeaways,
            origin = recap.origin,
            questions =
            room.visibleQuestions
                .filter { it.isAnswered }
                .sortedByDescending { it.votes }
                .take(MAX_QUESTIONS)
                .map { RecapQuestion(it.text, it.votes, it.answeredAtMillis, it.id in memory.ownQuestionIds) },
            quizResults = room.quizHistory,
            myQuizAnswers = memory.quizAnswers.filterKeys { id -> room.quizHistory.any { it.questionId == id } },
            lostTopics =
            lostMoments
                .filter {
                    it.roomCode == room.session.roomCode
                }.map { it.topic }
                .filter { it.isNotBlank() }
                .distinct(),
            receivedAtMillis = nowMillis,
        )
    }
}
