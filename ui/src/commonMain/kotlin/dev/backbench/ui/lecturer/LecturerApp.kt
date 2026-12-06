package dev.backbench.ui.lecturer

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.backbench.core.host.ThemePreference
import dev.backbench.core.state.RoomState
import dev.backbench.ui.components.EmptyState
import dev.backbench.ui.lecturer.components.LecturerRail
import dev.backbench.ui.lecturer.components.LecturerStatusBar
import dev.backbench.ui.lecturer.components.QuestionActions
import dev.backbench.ui.lecturer.components.ToolbarButton
import dev.backbench.ui.lecturer.components.VerticalHairline
import dev.backbench.ui.lecturer.screens.LiveCommands
import dev.backbench.ui.lecturer.screens.LiveDashboardScreen
import dev.backbench.ui.lecturer.screens.QuizBuilderCommands
import dev.backbench.ui.lecturer.screens.QuizBuilderScreen
import dev.backbench.ui.lecturer.screens.SessionSummaryScreen
import dev.backbench.ui.lecturer.screens.SettingsCommands
import dev.backbench.ui.lecturer.screens.SettingsScreen
import dev.backbench.ui.lecturer.screens.StartCommands
import dev.backbench.ui.lecturer.screens.StartSessionScreen
import dev.backbench.ui.lecturer.screens.SummaryCommands
import dev.backbench.ui.lecturer.state.LecturerController
import dev.backbench.ui.lecturer.state.LecturerDestination
import dev.backbench.ui.lecturer.state.PresenterMode
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.action_cancel
import dev.backbench.ui.resources.end_session
import dev.backbench.ui.resources.end_session_confirm
import dev.backbench.ui.resources.launch_quiz
import dev.backbench.ui.resources.mini_monitor
import dev.backbench.ui.resources.mirror_display
import dev.backbench.ui.resources.pulse_check
import dev.backbench.ui.resources.start_session
import dev.backbench.ui.resources.status_autosaved
import dev.backbench.ui.resources.status_no_session
import dev.backbench.ui.resources.status_participation
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.BackbenchTheme
import dev.backbench.ui.util.TimeText
import dev.backbench.ui.util.rememberNow
import org.jetbrains.compose.resources.stringResource

/** Whether the lecturer console should be dark, following the setting or the system. */
@Composable
fun lecturerDarkTheme(controller: LecturerController): Boolean {
    val settings by controller.services.settings.settings.collectAsStateWithLifecycle()
    return when (settings.theme) {
        ThemePreference.System -> isSystemInDarkTheme()
        ThemePreference.Light -> false
        ThemePreference.Dark -> true
    }
}

/**
 * The lecturer console. [titleBar] is supplied by the desktop window (it owns dragging and the
 * window buttons); everything else is shared Compose code.
 */
@Composable
fun LecturerApp(controller: LecturerController, titleBar: @Composable () -> Unit) {
    BackbenchTheme(dark = lecturerDarkTheme(controller)) {
        Surface(color = Backbench.colors.canvas, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                titleBar()
                HorizontalDivider(color = Backbench.colors.border)
                Row(Modifier.weight(1f)) {
                    val destination by controller.destination.collectAsStateWithLifecycle()
                    LecturerRail(destination, controller::navigate)
                    VerticalHairline()
                    Column(Modifier.weight(1f)) {
                        MainToolbar(controller)
                        HorizontalDivider(color = Backbench.colors.border)
                        Box(Modifier.weight(1f)) { Destination(controller, destination) }
                    }
                }
                StatusBar(controller)
            }
        }
    }
}

@Composable
private fun MainToolbar(controller: LecturerController) {
    val room by controller.room.collectAsStateWithLifecycle()
    val presenter by controller.presenter.collectAsStateWithLifecycle()
    val shortcut = controller.services.platform.shortcutPrefix
    val now by rememberNow()
    var confirmEnd by rememberSaveable { mutableStateOf(false) }
    val live = room?.isLive == true
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (live) {
            ToolbarButton(
                stringResource(Res.string.launch_quiz),
                Icons.Rounded.Bolt,
                "${shortcut}L",
                controller::launchQuiz,
                primary = true,
            )
            ToolbarButton(
                stringResource(Res.string.pulse_check),
                Icons.Rounded.TouchApp,
                "${shortcut}K",
                controller::startPulse,
            )
        } else {
            ToolbarButton(stringResource(Res.string.start_session), Icons.Rounded.PlayArrow, null, {
                controller.navigate(LecturerDestination.Sessions)
            }, primary = true)
        }
        ToolbarButton(stringResource(Res.string.mirror_display), Icons.Rounded.Tv, "${shortcut}P", {
            controller.setPresenterOpen(!presenter.open)
        })
        ToolbarButton(stringResource(Res.string.mini_monitor), Icons.Rounded.PictureInPicture, "${shortcut}M", {
            controller.setMiniMonitor(!controller.miniMonitor.value)
        })
        Spacer(Modifier.weight(1f))
        room?.takeIf { it.isLive }?.let {
            Text(
                TimeText.elapsed(now - it.session.startedAtMillis),
                style = MaterialTheme.typography.titleSmall,
                color = Backbench.colors.coralText,
            )
            ToolbarButton(stringResource(Res.string.end_session), Icons.Rounded.Stop, null, { confirmEnd = true })
        }
    }
    if (confirmEnd) {
        AlertDialog(
            onDismissRequest = { confirmEnd = false },
            title = { Text(stringResource(Res.string.end_session)) },
            text = { Text(stringResource(Res.string.end_session_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmEnd = false
                    controller.endSession()
                }) { Text(stringResource(Res.string.end_session)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmEnd = false }) { Text(stringResource(Res.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun Destination(controller: LecturerController, destination: LecturerDestination) {
    Crossfade(destination, label = "destination") { current ->
        when (current) {
            LecturerDestination.Live -> LiveDestination(controller)
            LecturerDestination.Quizzes -> QuizDestination(controller)
            LecturerDestination.Sessions -> SessionsDestination(controller)
            LecturerDestination.Settings -> SettingsDestination(controller)
            is LecturerDestination.Summary -> SummaryDestination(controller, current.sessionId)
        }
    }
}

@Composable
private fun LiveDestination(controller: LecturerController) {
    val room by controller.room.collectAsStateWithLifecycle()
    val deck by controller.quiz.state.collectAsStateWithLifecycle()
    val presenter by controller.presenter.collectAsStateWithLifecycle()
    val now by rememberNow()
    val current = room
    if (current == null || !current.isLive) {
        EmptyState(
            title = stringResource(Res.string.status_no_session),
            body = stringResource(Res.string.start_session),
            action = {
                TextButton(onClick = {
                    controller.navigate(LecturerDestination.Sessions)
                }) { Text(stringResource(Res.string.start_session)) }
            },
        )
        return
    }
    val services = controller.services
    LiveDashboardScreen(
        room = current,
        nowMillis = now,
        nextQuestion = deck.questions.firstOrNull(),
        timerSeconds = deck.timerSeconds,
        presenterOpen = presenter.open,
        shortcutPrefix = services.platform.shortcutPrefix,
        commands = LiveCommands(
            questionActions = QuestionActions(
                onAnswered = { question, answered -> services.room.setAnswered(question.id, answered) },
                onPin = { question, pinned ->
                    services.room.setPinned(question.id, pinned)
                    if (pinned) controller.present(PresenterMode.Questions)
                },
                onHide = { services.room.hide(it.id) },
                onCopy = { services.platform.copyToClipboard(it.text) },
                onMergeCluster = { cluster ->
                    services.room.merge(cluster.questionIds.first(), cluster.questionIds.drop(1))
                },
            ),
            onChangeTopic = controller::changeTopic,
            onLaunchQuiz = controller::launchQuiz,
            onLaunchSingle = { question ->
                controller.quiz.launchSingle(question)
                controller.present(PresenterMode.Quiz)
            },
            onOpenBuilder = { controller.navigate(LecturerDestination.Quizzes) },
            onPulse = controller::startPulse,
            onClosePulse = services.room::closePulse,
            onTogglePresenter = { controller.setPresenterOpen(!presenter.open) },
            onToggleMiniMonitor = { controller.setMiniMonitor(!controller.miniMonitor.value) },
            onTogglePause = { services.room.setQuestionsPaused(!current.questionsPaused) },
        ),
    )
}

@Composable
private fun QuizDestination(controller: LecturerController) {
    val deck by controller.quiz.state.collectAsStateWithLifecycle()
    val notes by controller.notes.collectAsStateWithLifecycle()
    val platform = controller.services.platform
    QuizBuilderScreen(
        deck = deck,
        notes = notes,
        shortcutPrefix = platform.shortcutPrefix,
        dropTarget = { onHover, onFiles -> with(platform) { fileDropTarget(onHover, onFiles) } },
        commands = QuizBuilderCommands(
            onGenerate = { controller.quiz.generate(controller.notesText, controller.quizTopic) },
            onRegenerate = { controller.quiz.regenerate(it.id, controller.notesText, controller.quizTopic) },
            onUpdate = controller.quiz::update,
            onDelete = { controller.quiz.delete(it.id) },
            onMove = { question, delta -> controller.quiz.move(question.id, delta) },
            onAddOwn = controller.quiz::addOwn,
            onTimer = controller.quiz::setTimer,
            onLaunch = controller::launchQuiz,
            onBrowse = controller::browseNotes,
            onFiles = { files -> files.firstOrNull()?.let(controller::attachNotes) },
        ),
    )
}

@Composable
private fun SessionsDestination(controller: LecturerController) {
    val form by controller.setup.collectAsStateWithLifecycle()
    val notes by controller.notes.collectAsStateWithLifecycle()
    val settings by controller.services.settings.settings.collectAsStateWithLifecycle()
    val network by controller.services.network.network.collectAsStateWithLifecycle()
    val sessions by controller.services.archive.sessions.collectAsStateWithLifecycle()
    val room by controller.room.collectAsStateWithLifecycle()
    val now by rememberNow(intervalMillis = 60_000L)
    StartSessionScreen(
        form = form,
        notes = notes,
        settings = settings,
        network = network,
        sessions = sessions.filterNot { record ->
            room?.takeIf { it.isLive }?.let {
                record.state.session.startedAtMillis ==
                    it.session.startedAtMillis
            } ==
                true
        },
        liveTitle = room?.takeIf(RoomState::isLive)?.session?.title,
        nowMillis = now,
        commands = StartCommands(
            onForm = controller::updateSetup,
            onRandomizeCode = controller::randomizeCode,
            onAttachNotes = controller::browseNotes,
            onClearNotes = controller::clearNotes,
            onSettings = controller.services.settings::update,
            onStart = controller::startSession,
            onReturnToLive = { controller.navigate(LecturerDestination.Live) },
            onOpenSession = { controller.openSummary(it.id) },
            onJoinAsStudent = controller.services.platform::openStudentWindow,
        ),
    )
}

@Composable
private fun SettingsDestination(controller: LecturerController) {
    val services = controller.services
    val settings by services.settings.settings.collectAsStateWithLifecycle()
    val hasKey by services.settings.hasCloudKey.collectAsStateWithLifecycle()
    val ai by services.ai.status.collectAsStateWithLifecycle()
    val network by services.network.network.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        hasCloudKey = hasKey,
        ai = ai,
        network = network,
        commands = SettingsCommands(
            onUpdate = services.settings::update,
            onSaveKey = { key ->
                services.settings.saveCloudKey(key)
                services.ai.refresh()
            },
            onRefreshAi = services.ai::refresh,
            onRefreshNetwork = services.network::refresh,
            onSelectAddress = services.network::select,
        ),
    )
}

@Composable
private fun SummaryDestination(controller: LecturerController, sessionId: String) {
    val sessions by controller.services.archive.sessions.collectAsStateWithLifecycle()
    val recap by controller.recap.collectAsStateWithLifecycle()
    controller.room.collectAsStateWithLifecycle().value
    val now by rememberNow()
    val record = sessions.firstOrNull { it.id == sessionId } ?: return
    SessionSummaryScreen(
        record = record,
        recap = recap,
        canSend = controller.canSendRecap(record),
        nowMillis = now,
        shortcutPrefix = controller.services.platform.shortcutPrefix,
        commands = SummaryCommands(
            onBack = { controller.navigate(LecturerDestination.Sessions) },
            onRegenerate = { controller.draftRecap(record) },
            onEdit = controller::editRecap,
            onSend = { controller.sendRecap(record) },
            onExport = { controller.exportPdf(record) },
            onDelete = { controller.deleteSession(record.id) },
        ),
    )
}

@Composable
private fun StatusBar(controller: LecturerController) {
    val network by controller.services.network.network.collectAsStateWithLifecycle()
    val room by controller.room.collectAsStateWithLifecycle()
    val center = room?.takeIf { it.isLive }?.let { state ->
        val total = state.members.size
        val active = state.connectedCount
        stringResource(Res.string.status_participation, if (total == 0) 0 else active * PERCENT / total, active, total)
    } ?: stringResource(Res.string.status_no_session)
    LecturerStatusBar(network, center, stringResource(Res.string.status_autosaved))
}

private const val PERCENT = 100
