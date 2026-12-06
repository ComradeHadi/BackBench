package dev.backbench.ui.student

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.backbench.client.ClientNotice
import dev.backbench.core.protocol.RejectReason
import dev.backbench.ui.components.CenteredColumn
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.action_back
import dev.backbench.ui.resources.questions_paused
import dev.backbench.ui.resources.quiz_live_banner
import dev.backbench.ui.resources.rejected_generic
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.BackbenchTheme
import dev.backbench.ui.util.rememberNow
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * The student app, shared by Android, iOS and the browser. It defaults to the dark theme so a phone
 * on a lecture-hall desk stays discreet, and centres itself in a 480 dp column on wide screens.
 */
@Composable
fun StudentApp(viewModel: StudentViewModel, dark: Boolean = true) {
    BackbenchTheme(dark = dark) {
        Surface(color = Backbench.colors.canvas, modifier = Modifier.fillMaxSize()) {
            CenteredColumn(Modifier.fillMaxSize()) { StudentContent(viewModel) }
        }
    }
}

@Composable
private fun StudentContent(viewModel: StudentViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val join by viewModel.join.collectAsStateWithLifecycle()
    val recaps by viewModel.recaps.collectAsStateWithLifecycle()
    val nickname by viewModel.nickname.collectAsStateWithLifecycle()
    var browsingRecaps by rememberSaveable { mutableStateOf(false) }
    when {
        state.target != null -> ClassroomShell(viewModel)

        browsingRecaps -> StandaloneRecaps(recaps.isNotEmpty(), onBack = {
            browsingRecaps = false
        }) { RecapTab(recaps) }

        else -> JoinScreen(
            form = join,
            nickname = nickname,
            recapCount = recaps.size,
            onCodeChange = viewModel::onCodeChange,
            onHostChange = viewModel::onHostChange,
            onScanned = viewModel::onScanned,
            onNicknameChange = viewModel::setNickname,
            onJoin = viewModel::joinClass,
            onOpenRecaps = { browsingRecaps = true },
        )
    }
}

@Composable
private fun StandaloneRecaps(hasRecaps: Boolean, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(8.dp)) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                    tint = Backbench.colors.ink,
                )
            }
        }
        if (hasRecaps) content()
    }
}

@Composable
private fun ClassroomShell(viewModel: StudentViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recaps by viewModel.recaps.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val lostMoments by viewModel.lostMoments.collectAsStateWithLifecycle()
    val nickname by viewModel.nickname.collectAsStateWithLifecycle()
    val now by rememberNow()
    var tab by rememberSaveable { mutableStateOf(StudentTab.Class) }
    var asking by rememberSaveable { mutableStateOf(false) }
    var showingNotes by rememberSaveable { mutableStateOf(false) }
    var minimizedQuiz by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.notices.collect { notice ->
            if (notice is ClientNotice.RequestRejected) {
                snackbar.showSnackbar(
                    getString(
                        if (notice.reason ==
                            RejectReason.QuestionsPaused
                        ) {
                            Res.string.questions_paused
                        } else {
                            Res.string.rejected_generic
                        },
                    ),
                )
            }
        }
    }
    val room = state.room
    val run = room?.quiz
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Backbench.colors.canvas,
            topBar = { StudentTopBar(state, onProfile = { showingNotes = true }) },
            bottomBar = { StudentNavigationBar(tab) { tab = it } },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            Column(Modifier.padding(padding)) {
                if (run != null && minimizedQuiz == run.question.id.value) {
                    QuizBanner { minimizedQuiz = null }
                }
                Crossfade(tab, label = "tab") { current ->
                    when (current) {
                        StudentTab.Class -> ClassTab(
                            state = state,
                            nowMillis = now,
                            onToggleLost = viewModel::toggleLost,
                            onAsk = { asking = true },
                            onPulse = viewModel::answerPulse,
                            onOpenRecap = { tab = StudentTab.Recap },
                            onLeave = viewModel::leave,
                        )

                        StudentTab.Questions -> QuestionsTab(state, now, onVote = viewModel::toggleVote, onAsk = {
                            asking =
                                true
                        })

                        StudentTab.Recap -> RecapTab(recaps)
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = room != null && run != null && minimizedQuiz != run.question.id.value,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            if (room != null && run != null) {
                QuizTakeover(
                    room = room,
                    run = run,
                    myAnswer = state.ownQuizAnswers[run.question.id],
                    nowMillis = now,
                    onSubmit = viewModel::answerQuiz,
                    onMinimize = { minimizedQuiz = run.question.id.value },
                )
            }
        }
        if (showingNotes) {
            Surface(Modifier.fillMaxSize(), color = Backbench.colors.canvas) {
                SavedNotesScreen(
                    nickname = nickname,
                    currentTopic = room?.topic,
                    lostMoments = lostMoments,
                    notes = notes,
                    onAddNote = viewModel::addNote,
                    onDeleteNote = viewModel::deleteNote,
                    onBack = { showingNotes = false },
                )
            }
        }
    }
    if (asking && room != null) {
        AskSheet(state, onDismiss = { asking = false }, onSend = viewModel::ask, onUpvote = viewModel::upvote)
    }
}

@Composable
private fun QuizBanner(onOpen: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Backbench.colors.lostContainer)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = Backbench.colors.lostText)
        Spacer(Modifier.size(10.dp))
        Text(
            stringResource(Res.string.quiz_live_banner),
            style = MaterialTheme.typography.titleSmall,
            color = Backbench.colors.lostText,
        )
    }
}
