package dev.backbench.ui.student

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.backbench.client.ClientState
import dev.backbench.core.model.PulseAnswer
import dev.backbench.core.rules.FrictionLevel
import dev.backbench.core.rules.LostMeter
import dev.backbench.core.state.RoomState
import dev.backbench.ui.components.BackbenchCard
import dev.backbench.ui.components.Eyebrow
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.ask_discreet
import dev.backbench.ui.resources.confused_count
import dev.backbench.ui.resources.im_lost
import dev.backbench.ui.resources.im_lost_hint
import dev.backbench.ui.resources.in_hall
import dev.backbench.ui.resources.leave_class
import dev.backbench.ui.resources.lost_active_alone
import dev.backbench.ui.resources.lost_active_body
import dev.backbench.ui.resources.lost_active_others
import dev.backbench.ui.resources.lost_auto_reset
import dev.backbench.ui.resources.lost_signal_description
import dev.backbench.ui.resources.no_topic_yet
import dev.backbench.ui.resources.now_covering
import dev.backbench.ui.resources.open_recap
import dev.backbench.ui.resources.pacing_calm
import dev.backbench.ui.resources.pacing_high
import dev.backbench.ui.resources.pacing_signal
import dev.backbench.ui.resources.pacing_some
import dev.backbench.ui.resources.pulse_got_it
import dev.backbench.ui.resources.pulse_kind_of
import dev.backbench.ui.resources.pulse_lost
import dev.backbench.ui.resources.pulse_question
import dev.backbench.ui.resources.pulse_thanks
import dev.backbench.ui.resources.pulse_title
import dev.backbench.ui.resources.recap_arrived
import dev.backbench.ui.resources.running_minutes
import dev.backbench.ui.resources.session_ended_body
import dev.backbench.ui.resources.session_ended_title
import dev.backbench.ui.resources.state_off
import dev.backbench.ui.resources.state_on
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.util.TimeText
import org.jetbrains.compose.resources.stringResource

/** The Class tab: what's being covered, the class pace, the "I'm lost" button and the pulse check. */
@Composable
fun ClassTab(
    state: ClientState,
    nowMillis: Long,
    onToggleLost: () -> Unit,
    onAsk: () -> Unit,
    onPulse: (PulseAnswer) -> Unit,
    onOpenRecap: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val room = state.room ?: return
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ClassHeader(room, onLeave)
        NowCard(room, nowMillis)
        PacingRow(room)
        val pulse = room.pulse
        if (pulse != null && pulse.open && room.isLive) {
            PulseCard(selected = state.memberId?.let { pulse.responses[it] }, onPulse = onPulse)
        }
        if (room.isLive) {
            LostButton(state, room, nowMillis, onToggleLost)
            OutlinedButton(
                onClick = onAsk,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = CircleShape,
                border = BorderStroke(1.dp, Backbench.colors.borderStrong),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, tint = Backbench.colors.brand)
                Spacer(Modifier.size(10.dp))
                Text(
                    stringResource(Res.string.ask_discreet),
                    style = MaterialTheme.typography.titleMedium,
                    color = Backbench.colors.brand,
                )
            }
        } else {
            EndedCard(room, onOpenRecap)
        }
    }
}

@Composable
private fun ClassHeader(room: RoomState, onLeave: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow(room.session.course, color = Backbench.colors.brand, modifier = Modifier.weight(1f))
            Icon(
                Icons.Outlined.Groups,
                contentDescription = null,
                tint = Backbench.colors.inkMuted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.size(4.dp))
            Text(
                stringResource(Res.string.in_hall, room.connectedCount),
                style = MaterialTheme.typography.labelLarge,
                color = Backbench.colors.inkMuted,
            )
        }
        Text(room.session.title, style = MaterialTheme.typography.headlineLarge, color = Backbench.colors.ink)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                room.session.lecturerName,
                style = MaterialTheme.typography.bodyLarge,
                color = Backbench.colors.inkMuted,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onLeave) {
                Text(stringResource(Res.string.leave_class), color = Backbench.colors.inkMuted)
            }
        }
    }
}

@Composable
private fun NowCard(room: RoomState, nowMillis: Long) {
    val since = room.topicMarkers.lastOrNull()?.atMillis ?: room.session.startedAtMillis
    BackbenchCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        contentPadding = PaddingValues(20.dp),
    ) {
        Eyebrow(stringResource(Res.string.now_covering))
        Spacer(Modifier.size(6.dp))
        AnimatedContent(room.topic, transitionSpec = {
            fadeIn(tween(400)) togetherWith fadeOut(tween(400))
        }, label = "topic") { topic ->
            Text(
                topic.ifBlank { stringResource(Res.string.no_topic_yet) },
                style = MaterialTheme.typography.headlineMedium,
                color = Backbench.colors.ink,
            )
        }
        Spacer(Modifier.size(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.Schedule,
                contentDescription = null,
                tint = Backbench.colors.inkMuted,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                stringResource(Res.string.running_minutes, TimeText.minutesBetween(since, nowMillis)),
                style = MaterialTheme.typography.labelLarge,
                color = Backbench.colors.inkMuted,
            )
        }
    }
}

@Composable
private fun PacingRow(room: RoomState) {
    val percent = LostMeter.percent(room)
    val (text, tone) = when (LostMeter.level(percent)) {
        FrictionLevel.Calm -> stringResource(Res.string.pacing_calm) to PillTone.Positive
        FrictionLevel.Some -> stringResource(Res.string.pacing_some) to PillTone.Lost
        FrictionLevel.High -> stringResource(Res.string.pacing_high) to PillTone.Coral
    }
    BackbenchCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(Icons.Rounded.Psychology, Backbench.colors.lost)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.pacing_signal),
                    style = MaterialTheme.typography.titleMedium,
                    color = Backbench.colors.ink,
                )
                Text(text, style = MaterialTheme.typography.bodySmall, color = Backbench.colors.inkMuted)
            }
            if (room.lostCount > 0) StatusPill(stringResource(Res.string.confused_count, room.lostCount), tone = tone)
        }
    }
}

/**
 * The oversized "I'm lost" toggle. When active it glows softly in amber (a slow breathing glow,
 * never a flash) and shows how many classmates feel the same and when the signal resets.
 */
@Composable
private fun LostButton(state: ClientState, room: RoomState, nowMillis: Long, onToggle: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val lost = state.isLost
    val since = state.me?.lostSinceMillis
    val palette = Backbench.colors
    val container by animateColorAsState(
        if (lost) palette.lostContainer else palette.raised,
        tween(400),
        label = "lostContainer",
    )
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = GLOW_MIN,
        targetValue = GLOW_MAX,
        animationSpec = infiniteRepeatable(tween(GLOW_PERIOD_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glowAlpha",
    )
    val stateText = stringResource(if (lost) Res.string.state_on else Res.string.state_off)
    val description = stringResource(Res.string.lost_signal_description, stateText)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (lost) Modifier.softGlow(palette.lost.copy(alpha = glow)) else Modifier)
            .semantics {
                contentDescription = description
                stateDescription = stateText
            }
            .toggleable(value = lost, role = Role.Switch) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onToggle()
            },
        shape = RoundedCornerShape(28.dp),
        color = container,
        border = BorderStroke(1.dp, if (lost) palette.lost.copy(alpha = 0.4f) else palette.border),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(72.dp).background(palette.lost.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Waves,
                    contentDescription = null,
                    tint = palette.lost,
                    modifier = Modifier.size(36.dp),
                )
            }
            if (lost) {
                val others = (room.lostCount - 1).coerceAtLeast(0)
                Text(
                    if (others ==
                        0
                    ) {
                        stringResource(Res.string.lost_active_alone)
                    } else {
                        stringResource(Res.string.lost_active_others, others)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.lostText,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(Res.string.lost_active_body, room.session.lecturerName),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.inkMuted,
                    textAlign = TextAlign.Center,
                )
                if (since != null) AutoResetPill(LostMeter.remainingMillis(since, nowMillis))
            } else {
                Text(
                    stringResource(Res.string.im_lost),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.lostText,
                )
                Text(
                    stringResource(Res.string.im_lost_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun AutoResetPill(remainingMillis: Long) {
    Surface(shape = CircleShape, color = Backbench.colors.canvas) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                progress = { remainingMillis / LostMeter.AUTO_RESET_MILLIS.toFloat() },
                modifier = Modifier.size(16.dp),
                color = Backbench.colors.lost,
                strokeWidth = 2.dp,
                trackColor = Backbench.colors.border,
            )
            Spacer(Modifier.size(10.dp))
            Text(
                stringResource(Res.string.lost_auto_reset, TimeText.countdown(remainingMillis)),
                style = MaterialTheme.typography.labelLarge,
                color = Backbench.colors.lostText,
            )
        }
    }
}

@Composable
private fun PulseCard(selected: PulseAnswer?, onPulse: (PulseAnswer) -> Unit) {
    BackbenchCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = Backbench.colors.raised,
        contentPadding = PaddingValues(18.dp),
    ) {
        Eyebrow(stringResource(Res.string.pulse_title), color = Backbench.colors.brand)
        Text(
            stringResource(Res.string.pulse_question),
            style = MaterialTheme.typography.headlineSmall,
            color = Backbench.colors.ink,
        )
        Spacer(Modifier.size(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PulseAnswer.entries.forEach { answer ->
                val active = answer == selected
                OutlinedButton(
                    onClick = { onPulse(answer) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    border = BorderStroke(1.dp, if (active) Backbench.colors.brand else Backbench.colors.borderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (active) Backbench.colors.brandContainer else Color.Transparent,
                    ),
                ) {
                    Text(
                        pulseLabel(answer),
                        color = if (active) Backbench.colors.onBrandContainer else Backbench.colors.ink,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        if (selected != null) {
            Spacer(Modifier.size(8.dp))
            Text(
                stringResource(Res.string.pulse_thanks),
                style = MaterialTheme.typography.bodySmall,
                color = Backbench.colors.inkMuted,
            )
        }
    }
}

/** Label of a pulse answer. */
@Composable
fun pulseLabel(answer: PulseAnswer): String = when (answer) {
    PulseAnswer.GotIt -> stringResource(Res.string.pulse_got_it)
    PulseAnswer.KindOf -> stringResource(Res.string.pulse_kind_of)
    PulseAnswer.Lost -> stringResource(Res.string.pulse_lost)
}

@Composable
private fun EndedCard(room: RoomState, onOpenRecap: () -> Unit) {
    BackbenchCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        contentPadding = PaddingValues(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(
                if (room.recap !=
                    null
                ) {
                    Icons.Rounded.AutoAwesome
                } else {
                    Icons.Rounded.CheckCircle
                },
                if (room.recap !=
                    null
                ) {
                    Backbench.colors.ai
                } else {
                    Backbench.colors.positive
                },
            )
            Text(
                stringResource(if (room.recap != null) Res.string.recap_arrived else Res.string.session_ended_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Backbench.colors.ink,
            )
        }
        Spacer(Modifier.size(10.dp))
        if (room.recap == null) {
            Text(
                stringResource(Res.string.session_ended_body, room.session.lecturerName),
                style = MaterialTheme.typography.bodyLarge,
                color = Backbench.colors.inkMuted,
            )
        } else {
            PrimaryPillButton(stringResource(Res.string.open_recap), Icons.Rounded.AutoAwesome, onClick = onOpenRecap)
        }
    }
}

/** A soft, blurred-looking halo around a component, drawn with a radial gradient (works on every platform). */
private fun Modifier.softGlow(color: Color): Modifier = drawBehind {
    val spread = GLOW_SPREAD.dp.toPx()
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(color, Color.Transparent),
            center = center,
            radius = size.maxDimension / 2 + spread,
        ),
        topLeft = Offset(-spread, -spread),
        size = Size(size.width + 2 * spread, size.height + 2 * spread),
        cornerRadius = CornerRadius(spread * 2),
    )
}

private const val GLOW_MIN = 0.14f
private const val GLOW_MAX = 0.26f
private const val GLOW_PERIOD_MILLIS = 2_400
private const val GLOW_SPREAD = 24
