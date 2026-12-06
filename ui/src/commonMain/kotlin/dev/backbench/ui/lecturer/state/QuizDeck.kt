package dev.backbench.ui.lecturer.state

import dev.backbench.core.ai.QuizGenerator
import dev.backbench.core.ai.QuizRequest
import dev.backbench.core.host.LecturerRoom
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.QuizPhase
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.rules.QuizScoring
import dev.backbench.core.util.RandomIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the quiz builder shows. */
data class QuizDeckState(
    val questions: List<QuizQuestion> = emptyList(),
    val generating: Set<String> = emptySet(),
    val timerSeconds: Int = DEFAULT_TIMER,
    val message: QuizMessage? = null,
    val quizId: String? = null,
    val index: Int = 0,
) {
    /** Whether every question is valid and the quiz can be launched. */
    val launchable: Boolean get() = questions.isNotEmpty() && questions.all { QuizScoring.validate(it).isEmpty() }

    /** Whether a new batch is being generated. */
    val generatingBatch: Boolean get() = BATCH in generating

    companion object {
        /** Timer options of the builder. */
        val TIMER_OPTIONS = listOf(20, 30, 60)
        const val DEFAULT_TIMER = 30

        /** Key of the whole-batch generation in [generating]. */
        const val BATCH = "batch"
    }
}

/** Messages the builder shows after an action. */
enum class QuizMessage {
    NothingGenerated,
    Invalid,
    NeedsSession,
}

/**
 * The lecturer's quiz: generation (AI or heuristic), editing, and running it question by question.
 * The correct answers stay in this object until each question is revealed.
 */
class QuizDeck(
    private val scope: CoroutineScope,
    private val generator: QuizGenerator,
    private val room: LecturerRoom,
) {
    private val mutableState = MutableStateFlow(QuizDeckState())

    /** Current deck. */
    val state: StateFlow<QuizDeckState> = mutableState.asStateFlow()

    /** Sets the countdown used for launches. */
    fun setTimer(seconds: Int) = mutableState.update { it.copy(timerSeconds = seconds) }

    /** Generates [QuizRequest.DEFAULT_COUNT] new questions from [notes] and appends them. */
    fun generate(notes: String, topic: String) {
        if (QuizDeckState.BATCH in mutableState.value.generating) return
        mutableState.update { it.copy(generating = it.generating + QuizDeckState.BATCH, message = null) }
        scope.launch {
            val existing = mutableState.value.questions.map { it.prompt }
            val created = generator.generate(QuizRequest(notes, topic, avoidPrompts = existing, seed = existing.size))
            mutableState.update {
                it.copy(
                    questions = it.questions + created,
                    generating = it.generating - QuizDeckState.BATCH,
                    message = if (created.isEmpty()) QuizMessage.NothingGenerated else null,
                )
            }
        }
    }

    /** Replaces one question with a freshly generated one. */
    fun regenerate(id: QuizQuestionId, notes: String, topic: String) {
        mutableState.update { it.copy(generating = it.generating + id.value) }
        scope.launch {
            val existing = mutableState.value.questions.map { it.prompt }
            val replacement = generator.generate(
                QuizRequest(
                    notes,
                    topic,
                    count = 1,
                    avoidPrompts = existing,
                    seed =
                    existing.size + id.hashCode(),
                ),
            )
                .firstOrNull()
            mutableState.update { state ->
                state.copy(
                    questions = state.questions.map { if (it.id == id && replacement != null) replacement else it },
                    generating = state.generating - id.value,
                    message = if (replacement == null) QuizMessage.NothingGenerated else null,
                )
            }
        }
    }

    /** Saves the lecturer's edit; edited questions count as written by a person. */
    fun update(question: QuizQuestion) = mutableState.update { state ->
        state.copy(
            questions = state.questions.map {
                if (it.id ==
                    question.id
                ) {
                    question.copy(origin = ContentOrigin.Human)
                } else {
                    it
                }
            },
        )
    }

    /** Adds an empty question for the lecturer to write. */
    fun addOwn() = mutableState.update { state ->
        val blank =
            QuizQuestion(QuizQuestionId("own-${RandomIds.next()}"), "", List(QuizQuestion.OPTION_COUNT) { "" }, 0)
        state.copy(questions = state.questions + blank)
    }

    /** Deletes a question. */
    fun delete(id: QuizQuestionId) = mutableState.update { state ->
        state.copy(
            questions = state.questions.filterNot {
                it.id ==
                    id
            },
        )
    }

    /** Moves a question up (negative [delta]) or down. */
    fun move(id: QuizQuestionId, delta: Int) = mutableState.update { state ->
        val from = state.questions.indexOfFirst { it.id == id }
        val to = (from + delta).coerceIn(state.questions.indices)
        if (from < 0 || from == to) return@update state
        state.copy(questions = state.questions.toMutableList().apply { add(to, removeAt(from)) })
    }

    /** Launches the quiz from its first question. */
    fun launch() {
        val state = mutableState.value
        when {
            room.room.value?.isLive != true -> mutableState.update { it.copy(message = QuizMessage.NeedsSession) }

            !state.launchable -> mutableState.update { it.copy(message = QuizMessage.Invalid) }

            else -> {
                val quizId = "quiz-${RandomIds.next()}"
                mutableState.update { it.copy(quizId = quizId, index = 0, message = null) }
                launchCurrent()
            }
        }
    }

    /** Launches a single question on its own (for "next concept check" on the dashboard). */
    fun launchSingle(question: QuizQuestion) {
        if (room.room.value?.isLive != true || QuizScoring.validate(question).isNotEmpty()) return
        mutableState.update { state ->
            val ordered = listOf(question) + state.questions.filterNot { it.id == question.id }
            state.copy(questions = ordered, quizId = "quiz-${RandomIds.next()}", index = 0)
        }
        launchCurrent()
    }

    /** Re-runs the current question with a fresh countdown. */
    fun repoll() = launchCurrent()

    /** Stops the countdown. */
    fun lock() = room.lockQuiz()

    /** Reveals the current answer. */
    fun reveal() = room.revealQuiz()

    /** Moves to the next question, or ends the quiz after the last one. */
    fun next() {
        val state = mutableState.value
        if (state.index + 1 >= state.questions.size) {
            end()
        } else {
            mutableState.update { it.copy(index = it.index + 1) }
            launchCurrent()
        }
    }

    /** Ends the quiz on every phone. */
    fun end() {
        room.endQuiz()
        mutableState.update { it.copy(quizId = null, index = 0) }
    }

    /** Whether the live question is still collecting answers. */
    fun isAnswering(): Boolean = room.room.value?.quiz?.phase == QuizPhase.Answering

    /** Clears a shown message. */
    fun dismissMessage() = mutableState.update { it.copy(message = null) }

    private fun launchCurrent() {
        val state = mutableState.value
        val question = state.questions.getOrNull(state.index) ?: return
        room.launchQuizQuestion(state.quizId ?: return, question, state.index, state.questions.size, state.timerSeconds)
    }
}
