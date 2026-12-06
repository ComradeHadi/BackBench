package dev.backbench.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import dev.backbench.client.ClientState
import dev.backbench.client.ConnectionStatus
import dev.backbench.client.store.RecapQuestion
import dev.backbench.client.store.StoredRecap
import dev.backbench.core.ai.HeuristicQuestionClusterer
import dev.backbench.core.host.AiStatus
import dev.backbench.core.host.HostAddress
import dev.backbench.core.host.HostNetwork
import dev.backbench.core.host.HostSettings
import dev.backbench.core.host.LectureNotes
import dev.backbench.core.host.SessionRecord
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.LostSample
import dev.backbench.core.model.MemberId
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.model.QuizReveal
import dev.backbench.core.model.Recap
import dev.backbench.core.model.SessionInfo
import dev.backbench.core.protocol.JoinTarget
import dev.backbench.core.rules.QuizScoring
import dev.backbench.core.state.RoomEvent
import dev.backbench.core.state.RoomState
import dev.backbench.core.state.reduceAll
import dev.backbench.ui.lecturer.components.QuestionActions
import dev.backbench.ui.lecturer.screens.LiveCommands
import dev.backbench.ui.lecturer.screens.LiveDashboardScreen
import dev.backbench.ui.lecturer.screens.MiniCommands
import dev.backbench.ui.lecturer.screens.MiniMonitor
import dev.backbench.ui.lecturer.screens.PresenterScreen
import dev.backbench.ui.lecturer.screens.QuizBuilderCommands
import dev.backbench.ui.lecturer.screens.QuizBuilderScreen
import dev.backbench.ui.lecturer.screens.SessionSummaryScreen
import dev.backbench.ui.lecturer.screens.SettingsCommands
import dev.backbench.ui.lecturer.screens.SettingsScreen
import dev.backbench.ui.lecturer.screens.StartCommands
import dev.backbench.ui.lecturer.screens.StartSessionScreen
import dev.backbench.ui.lecturer.screens.SummaryCommands
import dev.backbench.ui.lecturer.state.NotesState
import dev.backbench.ui.lecturer.state.PresenterMode
import dev.backbench.ui.lecturer.state.PresenterState
import dev.backbench.ui.lecturer.state.QuizDeckState
import dev.backbench.ui.lecturer.state.RecapDraftState
import dev.backbench.ui.lecturer.state.SetupForm
import dev.backbench.ui.student.ClassTab
import dev.backbench.ui.student.QuestionsTab
import dev.backbench.ui.student.QuizTakeover
import dev.backbench.ui.student.RecapTab
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.BackbenchTheme
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Renders every screen offscreen with representative state built through the real reducer.
 * It proves each screen composes without crashing and writes PNGs to `ui/build/screenshots`
 * (the README's shared student screens are taken from there). Presenter screens render at the
 * real projector window size, so content that would not fit on a 1280×800 projector shows up here.
 */
class ScreenRenderTest {
    private val start = 1_794_900_000_000L
    private val minute = 60_000L
    private val now = start + 42 * minute
    private val members = (1..38).map { MemberId("m$it") }
    private val quiz = QuizQuestion(
        QuizQuestionId("q1"),
        "What happens to the call stack when a recursive function reaches its base case?",
        listOf(
            "A new frame is pushed",
            "The active frame is popped and execution unwinds",
            "The stack is cleared",
            "Execution moves to the heap",
        ),
        1,
        "The base case stops the descent; frames pop in LIFO order.",
        ContentOrigin.Ai,
    )

    private val room: RoomState = reduceAll(
        RoomState.start(
            SessionInfo("K7M2QX", "CS 204 · Data Structures", "Recursion & the Call Stack", "Prof Osman", start),
            "Call stack basics",
        ),
        buildList {
            members.forEachIndexed { index, id ->
                add(RoomEvent.MemberJoined(id, ClientPlatform.entries[index % 3], start))
            }
            add(RoomEvent.TopicChanged("Stack frames & activation records", start + 20 * minute))
            val percents = listOf(4, 6, 10, 18, 26, 32, 22, 12, 8, 9, 14, 20, 26, 24, 18, 12, 10, 8, 12, 16, 24)
            percents.forEachIndexed { index, percent ->
                add(RoomEvent.LostSampled(LostSample(start + index * 2 * minute, percent, percent * 38 / 100, 38)))
            }
            members.take(9).forEach { add(RoomEvent.LostSignalled(it, true, now - 2 * minute)) }
            val questions = listOf(
                "Why does recursion cause stack overflow if the base case is missing?",
                "What happens without a base case in recursion?",
                "How does the return address get popped from the call stack?",
                "Can every recursive algorithm be rewritten as an iterative loop?",
                "Is the maximum recursion depth fixed by the compiler?",
            )
            questions.forEachIndexed { index, text ->
                add(
                    RoomEvent.QuestionAsked(
                        Question(QuestionId("q$index"), text, now - (12 - index * 2) * minute, "Stack frames"),
                    ),
                )
            }
            members.take(14).forEach { add(RoomEvent.QuestionVoted(QuestionId("q0"), it, true)) }
            members.drop(14).take(8).forEach { add(RoomEvent.QuestionVoted(QuestionId("q2"), it, true)) }
            members.drop(22).take(5).forEach { add(RoomEvent.QuestionVoted(QuestionId("q3"), it, true)) }
            add(RoomEvent.QuestionAnswered(QuestionId("q4"), true, now - minute))
            add(RoomEvent.QuestionPinned(QuestionId("q2"), true))
        },
    ).let { state ->
        reduceAll(
            state,
            listOf(
                RoomEvent.ClustersUpdated(
                    HeuristicQuestionClusterer().clusterNow(state.questions).map {
                        it.copy(origin = ContentOrigin.Ai)
                    },
                ),
            ),
        )
    }

    private val quizRoom = reduceAll(
        room,
        buildList {
            add(RoomEvent.QuizQuestionStarted("quiz", 1, 3, quiz.toLive(), 30, now))
            members.forEachIndexed { index, id ->
                add(
                    RoomEvent.QuizAnswered(
                        quiz.id,
                        id,
                        if (index % 5 ==
                            0
                        ) {
                            index % 4
                        } else {
                            1
                        },
                    ),
                )
            }
        },
    ).let { state ->
        reduceAll(state, listOf(RoomEvent.QuizRevealed(quiz.id, QuizScoring.reveal(quiz, requireNotNull(state.quiz)))))
    }

    private val network =
        HostNetwork(
            listOf(HostAddress("en0", "Wi-Fi", "192.168.0.12")),
            HostAddress("en0", "Wi-Fi", "192.168.0.12"),
            8080,
        )
    private val noQuestionActions = QuestionActions({ _, _ -> }, { _, _ -> }, {}, {}, {})

    private fun render(name: String, width: Int, height: Int, dark: Boolean, content: @Composable () -> Unit) {
        val bytes = ImageComposeScene(width, height, Density(1f)) {
            BackbenchTheme(dark = dark) {
                Surface(color = Backbench.colors.canvas, modifier = Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }.use { scene ->
            scene.render(0)
            scene.render(SETTLE_NANOS)
            requireNotNull(scene.render(SETTLE_NANOS * 2).encodeToData(EncodedImageFormat.PNG)).bytes
        }
        val file = File("build/screenshots/$name.png").apply { parentFile.mkdirs() }
        file.writeBytes(bytes)
        assertTrue(file.length() > 0)
    }

    @Test
    fun lecturerScreens() {
        render("desktop-live", 1440, 900, dark = false) {
            LiveDashboardScreen(
                room,
                now,
                quiz,
                30,
                presenterOpen = true,
                shortcutPrefix = "⌘",
                commands = LiveCommands(noQuestionActions, {}, {}, {}, {}, {}, {}, {}, {}, {}),
            )
        }
        render("desktop-presenter", 1280, 772, dark = false) {
            PresenterScreen(
                room,
                PresenterState(
                    open = true,
                    mode = PresenterMode.Join,
                ),
                "192.168.0.12",
                8080,
                "Wi-Fi",
                now,
                {
                },
            )
        }
        render("desktop-quiz-results", 1280, 772, dark = false) {
            PresenterScreen(
                quizRoom,
                PresenterState(
                    open = true,
                    mode = PresenterMode.Quiz,
                    showExplanation = true,
                ),
                "192.168.0.12",
                8080,
                "Wi-Fi",
                now,
                {
                },
            )
        }
        render("desktop-quiz-builder", 1440, 900, dark = false) {
            QuizBuilderScreen(
                QuizDeckState(
                    questions = listOf(quiz, quiz.copy(id = QuizQuestionId("q2"), origin = ContentOrigin.Heuristic)),
                ),
                NotesState.Loaded(
                    LectureNotes(
                        "lecture_08_recursion.pdf",
                        "Each recursive call pushes a new activation record onto the call stack. ".repeat(12),
                        36,
                        2_400_000,
                    ),
                ),
                "⌘",
                { _, _ -> this },
                QuizBuilderCommands({}, {}, {}, {}, { _, _ -> }, {}, {}, {}, {}, {}),
            )
        }
        val record =
            SessionRecord(
                "rec",
                reduceAll(quizRoom, listOf(RoomEvent.QuizEnded, RoomEvent.SessionEnded(now))),
                endedAtMillis = now,
            )
        render("desktop-summary", 1440, 1000, dark = false) {
            SessionSummaryScreen(
                record,
                RecapDraftState(
                    "rec",
                    "Recursion & the call stack",
                    listOf("Every recursive call pushes a stack frame.", "Without a base case the stack overflows."),
                    ContentOrigin.Ai,
                ),
                canSend = true,
                nowMillis = now,
                shortcutPrefix = "⌘",
                commands = SummaryCommands({}, {}, {}, {}, {}, {}),
            )
        }
        render("desktop-start", 1440, 900, dark = false) {
            StartSessionScreen(
                SetupForm(
                    "CS 204 · Data Structures",
                    "Recursion & the Call Stack",
                    "Prof Osman",
                    "Stack frames",
                    "K7M2QX",
                ),
                NotesState.None,
                HostSettings(),
                network,
                listOf(record),
                null,
                now,
                StartCommands({}, {}, {}, {}, {}, {}, {}, {}, {}),
            )
        }
        render("desktop-settings", 1200, 900, dark = true) {
            SettingsScreen(
                HostSettings(),
                hasCloudKey = false,
                ai = AiStatus(),
                network = network,
                commands = SettingsCommands({
                }, {}, {}, {}, {}),
            )
        }
        render("desktop-mini", 320, 236, dark = false) {
            MiniMonitor(room, now, "192.168.0.12", "⌘", MiniCommands({}, {}, {}), {})
        }
    }

    @Test
    fun studentScreens() {
        val me = members.first()
        val state = ClientState(
            target = JoinTarget("192.168.0.12", 8080, "K7M2QX"),
            connection = ConnectionStatus.Connected,
            memberId = me,
            room = room,
            ownQuestionIds = setOf(QuestionId("q1")),
        )
        render("student-class", 390, 844, dark = true) { ClassTab(state, now, {}, {}, {}, {}, {}) }
        render("student-questions", 390, 844, dark = true) { QuestionsTab(state, now, {}, {}) }
        render("student-quiz", 390, 844, dark = true) {
            QuizTakeover(quizRoom, requireNotNull(quizRoom.quiz), 1, now, {}, {})
        }
        val recap = StoredRecap(
            roomCode = "K7M2QX",
            course = "CS 204 · Data Structures",
            title = "Recursion & the Call Stack",
            lecturerName = "Prof Osman",
            startedAtMillis = start,
            durationMinutes = 50,
            classSize = 38,
            engagementPercent = 94,
            headline = "Recursion",
            takeaways = listOf(
                "Every recursive call pushes a stack frame.",
                "Base cases unwind the stack.",
                "Tail calls can reuse frames.",
            ),
            origin = ContentOrigin.Ai,
            questions = listOf(
                RecapQuestion("Why does recursion need a base case?", 14, now, askedByMe = true),
            ),
            quizResults = quizRoom.quizHistory,
            myQuizAnswers = mapOf(
                quiz.id to 1,
            ),
            lostTopics = listOf("Stack frames"), receivedAtMillis = now,
        )
        render("student-recap", 390, 844, dark = true) { RecapTab(listOf(recap)) }
        render("student-class-light", 390, 844, dark = false) { ClassTab(state, now, {}, {}, {}, {}, {}) }
        assertTrue(Recap("x", emptyList(), ContentOrigin.Human, 0).takeaways.isEmpty())
    }

    private companion object {
        const val SETTLE_NANOS = 2_000_000_000L
    }
}
