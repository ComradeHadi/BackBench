package dev.backbench.ui.lecturer.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.backbench.core.model.QuizPhase
import dev.backbench.core.rules.LostMeter
import dev.backbench.core.state.RoomState
import dev.backbench.ui.components.KeyHint
import dev.backbench.ui.components.LostMeterGauge
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.lecturer.components.Dot
import dev.backbench.ui.lecturer.state.PresenterMode
import dev.backbench.ui.lecturer.state.PresenterState
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.action_close
import dev.backbench.ui.resources.devices_connected
import dev.backbench.ui.resources.end_quiz
import dev.backbench.ui.resources.explanation
import dev.backbench.ui.resources.in_queue
import dev.backbench.ui.resources.launch_quiz
import dev.backbench.ui.resources.lecturer_controls
import dev.backbench.ui.resources.live_badge
import dev.backbench.ui.resources.lock_answers
import dev.backbench.ui.resources.lost_meter
import dev.backbench.ui.resources.mini_title
import dev.backbench.ui.resources.new_questions
import dev.backbench.ui.resources.next_question
import dev.backbench.ui.resources.no_top_question
import dev.backbench.ui.resources.open_backbench
import dev.backbench.ui.resources.phones_synced
import dev.backbench.ui.resources.projector_live
import dev.backbench.ui.resources.pulse_check
import dev.backbench.ui.resources.question_of
import dev.backbench.ui.resources.repoll
import dev.backbench.ui.resources.responses_locked
import dev.backbench.ui.resources.reveal_answer
import dev.backbench.ui.resources.show_join
import dev.backbench.ui.resources.show_questions
import dev.backbench.ui.resources.show_quiz
import dev.backbench.ui.resources.students_confused
import dev.backbench.ui.resources.votes_count
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.tabular
import org.jetbrains.compose.resources.stringResource

/** Commands of the floating control palette. */
class PaletteCommands(
    val onPresent: (PresenterMode) -> Unit,
    val onLaunchQuiz: () -> Unit,
    val onLock: () -> Unit,
    val onReveal: () -> Unit,
    val onNext: () -> Unit,
    val onRepoll: () -> Unit,
    val onExplanation: () -> Unit,
    val onEndQuiz: () -> Unit,
    val onPulse: () -> Unit,
)

/**
 * The lecturer's remote: a small dark palette that stays on the laptop screen while the projector
 * shows the presenter window. Its actions follow the quiz phase.
 */
@Composable
fun ControlPalette(
    room: RoomState,
    presenter: PresenterState,
    timerSeconds: Int,
    shortcutPrefix: String,
    commands: PaletteCommands,
    modifier: Modifier = Modifier,
) {
    val palette = Backbench.colors
    Surface(modifier.fillMaxSize(), color = palette.hud, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Dot(palette.positive)
                Spacer(Modifier.size(8.dp))
                Text(
                    stringResource(Res.string.lecturer_controls),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.onHud,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(stringResource(Res.string.projector_live), tone = PillTone.Brand)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ModeButton(
                    Icons.Rounded.QrCode2,
                    stringResource(Res.string.show_join),
                    presenter.mode == PresenterMode.Join,
                ) { commands.onPresent(PresenterMode.Join) }
                ModeButton(
                    Icons.Rounded.Forum,
                    stringResource(Res.string.show_questions),
                    presenter.mode == PresenterMode.Questions,
                ) { commands.onPresent(PresenterMode.Questions) }
                ModeButton(
                    Icons.Rounded.TaskAlt,
                    stringResource(Res.string.show_quiz),
                    presenter.mode == PresenterMode.Quiz,
                ) { commands.onPresent(PresenterMode.Quiz) }
                ModeButton(
                    Icons.Rounded.TouchApp,
                    stringResource(Res.string.pulse_check),
                    presenter.mode == PresenterMode.Pulse,
                ) { commands.onPulse() }
            }
            val run = room.quiz
            if (run == null) {
                HudButton(
                    stringResource(Res.string.launch_quiz),
                    Icons.Rounded.Bolt,
                    "${shortcutPrefix}L",
                    primary = true,
                    onClick = commands.onLaunchQuiz,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.question_of, run.index + 1, run.total),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.hudMuted,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        stringResource(Res.string.responses_locked, run.answers.size, room.connectedCount),
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = palette.brandStrong,
                    )
                }
                when (run.phase) {
                    QuizPhase.Answering -> HudButton(
                        stringResource(Res.string.lock_answers),
                        Icons.Rounded.StopCircle,
                        "Space",
                        primary = true,
                        onClick = commands.onLock,
                    )

                    QuizPhase.Locked -> HudButton(
                        stringResource(Res.string.reveal_answer),
                        Icons.Rounded.Visibility,
                        "Space",
                        primary = true,
                        onClick = commands.onReveal,
                    )

                    QuizPhase.Revealed -> HudButton(
                        stringResource(Res.string.next_question),
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        "$shortcutPrefix→",
                        primary = true,
                        onClick = commands.onNext,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HudButton(
                        stringResource(Res.string.explanation),
                        Icons.AutoMirrored.Rounded.MenuBook,
                        "E",
                        Modifier.weight(1f),
                        enabled =
                        run.phase == QuizPhase.Revealed,
                        onClick = commands.onExplanation,
                    )
                    HudButton(
                        stringResource(Res.string.repoll, timerSeconds),
                        Icons.Rounded.Refresh,
                        null,
                        Modifier.weight(1f),
                        onClick = commands.onRepoll,
                    )
                }
                HudButton(
                    stringResource(Res.string.end_quiz),
                    Icons.Rounded.StopCircle,
                    "Esc",
                    onClick = commands.onEndQuiz,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(Res.string.devices_connected, room.connectedCount, room.lostCount),
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = palette.hudMuted,
            )
        }
    }
}

@Composable
private fun ModeButton(icon: ImageVector, description: String, selected: Boolean, onClick: () -> Unit) {
    val palette = Backbench.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier.background(
            if (selected) palette.brand else palette.onHud.copy(alpha = 0.08f),
            MaterialTheme.shapes.medium,
        ),
    ) {
        Icon(icon, contentDescription = description, tint = if (selected) palette.onBrand else palette.onHud)
    }
}

@Composable
private fun HudButton(
    text: String,
    icon: ImageVector,
    shortcut: String?,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = Backbench.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 44.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (primary) palette.brand else palette.onHud.copy(alpha = 0.08f),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            val tint = if (primary) palette.onBrand else palette.onHud.copy(alpha = if (enabled) 1f else DISABLED_ALPHA)
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(10.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = tint,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (shortcut != null) KeyHint(shortcut, dark = true, onBrand = primary)
        }
    }
}

/** Commands of the mini monitor. */
class MiniCommands(val onOpenMain: () -> Unit, val onPulse: () -> Unit, val onClose: () -> Unit)

/**
 * The always-on-top mini monitor (about 300×180) for when slides are full screen: the lost meter,
 * new questions, the top question and two quick actions.
 */
@Composable
fun MiniMonitor(
    room: RoomState?,
    nowMillis: Long,
    host: String?,
    shortcutPrefix: String,
    commands: MiniCommands,
    dragHandle: @Composable () -> Unit,
) {
    val palette = Backbench.colors
    Surface(
        Modifier.fillMaxSize(),
        color = palette.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().background(palette.canvas).padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    dragHandle()
                    Row(
                        Modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.DragIndicator,
                            contentDescription = null,
                            tint = palette.inkFaint,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            stringResource(Res.string.mini_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink,
                        )
                        Spacer(Modifier.size(8.dp))
                        if (room?.isLive ==
                            true
                        ) {
                            StatusPill(
                                stringResource(Res.string.live_badge).uppercase(),
                                tone = PillTone.Positive,
                                dot = true,
                            )
                        }
                    }
                }
                IconButton(onClick = commands.onClose, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.action_close),
                        tint = palette.inkMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (room == null) return@Column
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MeterRow(room, nowMillis)
                TopQuestionRow(room)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniButton(
                        stringResource(Res.string.open_backbench),
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        false,
                        Modifier.weight(1f),
                        commands.onOpenMain,
                    )
                    MiniButton(
                        stringResource(Res.string.pulse_check) + "  ${shortcutPrefix}K",
                        Icons.Rounded.Bolt,
                        true,
                        Modifier.weight(1f),
                        commands.onPulse,
                    )
                }
                Row {
                    Text(
                        host.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        stringResource(Res.string.phones_synced, room.connectedCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.positiveText,
                    )
                }
            }
        }
    }
}

@Composable
private fun MeterRow(room: RoomState, nowMillis: Long) {
    val palette = Backbench.colors
    val fresh = room.visibleQuestions.count { !it.isAnswered && nowMillis - it.askedAtMillis < NEW_WINDOW_MILLIS }
    val queue = room.visibleQuestions.count { !it.isAnswered }
    Row(verticalAlignment = Alignment.CenterVertically) {
        LostMeterGauge(
            LostMeter.percent(room),
            stringResource(Res.string.lost_meter),
            Modifier.width(64.dp),
            strokeWidth = 6.dp,
            compact = true,
        )
        Spacer(Modifier.size(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.lost_meter),
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
            )
            Text(
                stringResource(Res.string.students_confused, room.lostCount, room.connectedCount),
                style = MaterialTheme.typography.labelMedium,
                color = palette.inkMuted,
            )
        }
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = palette.aiContainer,
            border = BorderStroke(1.dp, palette.aiBorder),
        ) {
            Column(
                Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.ai,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(
                        stringResource(Res.string.new_questions, fresh),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.aiText,
                    )
                }
                Text(
                    stringResource(Res.string.in_queue, queue),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.aiText,
                )
            }
        }
    }
}

@Composable
private fun TopQuestionRow(room: RoomState) {
    val palette = Backbench.colors
    val top = orderedOpenQuestions(room, WallSort.Top).firstOrNull()
    Surface(shape = MaterialTheme.shapes.medium, color = palette.sunken, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                top?.let { "“${it.text}”" } ?: stringResource(Res.string.no_top_question),
                style = MaterialTheme.typography.bodySmall,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (top != null) {
                Icon(
                    Icons.Rounded.ArrowDropUp,
                    contentDescription = null,
                    tint = palette.positive,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    stringResource(Res.string.votes_count, top.votes),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = palette.positiveText,
                )
            }
        }
    }
}

@Composable
private fun MiniButton(text: String, icon: ImageVector, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val palette = Backbench.colors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 34.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (primary) palette.brand else palette.surface,
        border = if (primary) null else BorderStroke(1.dp, palette.border),
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (primary) palette.onBrand else palette.ink,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                color = if (primary) palette.onBrand else palette.ink,
                maxLines = 1,
            )
        }
    }
}

private const val DISABLED_ALPHA = 0.4f
private const val NEW_WINDOW_MILLIS = 5 * 60 * 1_000L
