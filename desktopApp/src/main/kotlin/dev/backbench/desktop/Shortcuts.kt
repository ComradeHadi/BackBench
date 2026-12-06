package dev.backbench.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import dev.backbench.core.model.QuizPhase
import dev.backbench.ui.lecturer.state.LecturerController
import dev.backbench.ui.lecturer.state.LecturerDestination

/** Keyboard shortcuts: ⌘ on macOS, Ctrl on Windows and Linux. */
object Shortcuts {
    private fun KeyEvent.isShortcut(): Boolean =
        type == KeyEventType.KeyDown && (if (DesktopPlatform.isMac) isMetaPressed else isCtrlPressed)

    /** Shortcuts of the main window. Returns `true` when the event was handled. */
    fun main(event: KeyEvent, controller: LecturerController): Boolean {
        val live = controller.room.value?.isLive == true
        val action: (() -> Unit)? = when (event.key) {
            Key.L -> controller::launchQuiz.takeIf { live }
            Key.K -> controller::startPulse.takeIf { live }
            Key.P -> { -> controller.setPresenterOpen(!controller.presenter.value.open) }
            Key.M -> { -> controller.setMiniMonitor(!controller.miniMonitor.value) }
            Key.G -> { -> controller.quiz.generate(controller.notesText, controller.quizTopic) }
            Key.One -> { -> controller.navigate(LecturerDestination.Live) }
            Key.Two -> { -> controller.navigate(LecturerDestination.Quizzes) }
            Key.Three -> { -> controller.navigate(LecturerDestination.Sessions) }
            Key.Comma -> { -> controller.navigate(LecturerDestination.Settings) }
            else -> null
        }
        if (!event.isShortcut() || action == null) return false
        action()
        return true
    }

    /** Shortcuts of the control palette: Space advances the quiz, E toggles the explanation, Esc ends it. */
    fun palette(event: KeyEvent, controller: LecturerController): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        val run = controller.room.value?.quiz ?: return main(event, controller)
        when {
            event.key == Key.Spacebar -> when (run.phase) {
                QuizPhase.Answering -> controller.quiz.lock()
                QuizPhase.Locked -> controller.quiz.reveal()
                QuizPhase.Revealed -> controller.quiz.next()
            }

            event.key == Key.DirectionRight && event.isShortcut() -> controller.quiz.next()

            event.key == Key.E -> controller.toggleExplanation()

            event.key == Key.Escape -> controller.endQuiz()

            else -> return main(event, controller)
        }
        return true
    }
}
