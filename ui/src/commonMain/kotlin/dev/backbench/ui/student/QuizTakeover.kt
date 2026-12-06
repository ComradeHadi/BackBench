package dev.backbench.ui.student

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.backbench.core.model.QuizPhase
import dev.backbench.core.model.QuizRun
import dev.backbench.core.state.RoomState
import dev.backbench.ui.components.BackbenchCard
import dev.backbench.ui.components.CountdownRing
import dev.backbench.ui.components.Eyebrow
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.answer_locked
import dev.backbench.ui.resources.concept_check
import dev.backbench.ui.resources.correct_answer
import dev.backbench.ui.resources.countdown_description
import dev.backbench.ui.resources.live_quiz
import dev.backbench.ui.resources.minimize_quiz
import dev.backbench.ui.resources.no_grades
import dev.backbench.ui.resources.not_quite
import dev.backbench.ui.resources.option_description
import dev.backbench.ui.resources.question_of
import dev.backbench.ui.resources.quiz_confidential
import dev.backbench.ui.resources.seconds_short
import dev.backbench.ui.resources.select_answer
import dev.backbench.ui.resources.submit_answer
import dev.backbench.ui.resources.time_up
import dev.backbench.ui.resources.ungraded_check
import dev.backbench.ui.resources.waiting_for_class
import dev.backbench.ui.resources.waiting_for_reveal
import dev.backbench.ui.resources.you_got_it
import dev.backbench.ui.resources.you_skipped
import dev.backbench.ui.resources.your_answer
import dev.backbench.ui.resources.zero_pressure
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.tabular
import org.jetbrains.compose.resources.stringResource

/** Letters of the four options. */
val OPTION_LETTERS = listOf("A", "B", "C", "D")

/** The full-screen quiz that takes over every phone while a question is live. */
@Composable
fun QuizTakeover(
    room: RoomState,
    run: QuizRun,
    myAnswer: Int?,
    nowMillis: Long,
    onSubmit: (Int) -> Unit,
    onMinimize: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by rememberSaveable(run.question.id.value) { mutableStateOf<Int?>(null) }
    val remaining = ((run.endsAtMillis - nowMillis) / MILLIS_PER_SECOND).toInt().coerceAtLeast(0)
    val answering = run.phase == QuizPhase.Answering && myAnswer == null
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Backbench.colors.canvas)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(
                stringResource(Res.string.live_quiz, room.session.course.substringBefore('·').trim()),
                tone = PillTone.Lost,
                dot = true,
            )
            StatusPill(stringResource(Res.string.zero_pressure), icon = Icons.Outlined.Lock)
            Spacer(Modifier.weight(1f))
            FilledIconButton(
                onClick = onMinimize,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Backbench.colors.raised,
                    contentColor = Backbench.colors.ink,
                ),
            ) {
                Icon(Icons.Rounded.CloseFullscreen, contentDescription = stringResource(Res.string.minimize_quiz))
            }
        }
        ProgressCard(run, remaining)
        BackbenchCard(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            contentPadding = PaddingValues(20.dp),
        ) {
            Eyebrow(stringResource(Res.string.concept_check), color = Backbench.colors.lostText)
            Spacer(Modifier.height(8.dp))
            Text(run.question.prompt, style = MaterialTheme.typography.headlineMedium, color = Backbench.colors.ink)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.select_answer),
                style = MaterialTheme.typography.bodyLarge,
                color = Backbench.colors.inkMuted,
            )
        }
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            run.question.options.forEachIndexed { index, option ->
                QuizOption(
                    letter = OPTION_LETTERS.getOrElse(index) { "?" },
                    text = option,
                    state = optionState(run, index, myAnswer ?: selected),
                    share = run.reveal?.counts?.let { counts -> counts.getOrElse(index) { 0 } to counts.sum() },
                    enabled = answering,
                    onClick = { selected = index },
                )
            }
        }
        QuizFooter(run, room, myAnswer, selected, answering, onSubmit)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.Lock,
                contentDescription = null,
                tint = Backbench.colors.inkMuted,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                stringResource(Res.string.no_grades),
                style = MaterialTheme.typography.labelMedium,
                color = Backbench.colors.inkMuted,
            )
        }
    }
}

@Composable
private fun ProgressCard(run: QuizRun, remaining: Int) {
    BackbenchCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        contentPadding = PaddingValues(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(Res.string.question_of, run.index + 1, run.total),
                    style = MaterialTheme.typography.titleMedium,
                    color = Backbench.colors.ink,
                )
                Text(
                    stringResource(Res.string.ungraded_check),
                    style = MaterialTheme.typography.labelLarge,
                    color = Backbench.colors.brand,
                )
                LinearProgressIndicator(
                    progress = { (run.index + 1f) / run.total.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = Backbench.colors.brand,
                    trackColor = Backbench.colors.border,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
                Text(
                    stringResource(Res.string.quiz_confidential),
                    style = MaterialTheme.typography.bodySmall,
                    color = Backbench.colors.inkMuted,
                )
            }
            Spacer(Modifier.size(16.dp))
            CountdownRing(
                remainingSeconds = if (run.phase == QuizPhase.Answering) remaining else 0,
                totalSeconds = run.durationSeconds,
                unit = stringResource(Res.string.seconds_short),
                description = stringResource(Res.string.countdown_description, remaining),
            )
        }
    }
}

/** Visual state of one option card. */
enum class OptionState {
    Idle,
    Selected,
    Correct,
    WrongPick,
    Faded,
}

private fun optionState(run: QuizRun, index: Int, mine: Int?): OptionState {
    val reveal = run.reveal
    return when {
        reveal != null && index == reveal.correctIndex -> OptionState.Correct
        reveal != null && index == mine -> OptionState.WrongPick
        reveal != null -> OptionState.Faded
        index == mine -> OptionState.Selected
        else -> OptionState.Idle
    }
}

/** An answer option: letter badge, text, a radio/check marker and, after the reveal, the class share. */
@Composable
fun QuizOption(
    letter: String,
    text: String,
    state: OptionState,
    share: Pair<Int, Int>?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = Backbench.colors
    val container by animateColorAsState(
        when (state) {
            OptionState.Selected -> palette.brandContainer
            OptionState.Correct -> palette.positiveContainer
            OptionState.WrongPick -> palette.coralContainer
            OptionState.Idle, OptionState.Faded -> palette.surface
        },
        label = "option",
    )
    val accent = when (state) {
        OptionState.Selected -> palette.brand
        OptionState.Correct -> palette.positive
        OptionState.WrongPick -> palette.coral
        OptionState.Idle, OptionState.Faded -> palette.inkMuted
    }
    val description = stringResource(Res.string.option_description, letter, text)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .semantics { contentDescription = description }
            .selectable(
                selected = state == OptionState.Selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        shape = MaterialTheme.shapes.extraLarge,
        color = container,
        border = BorderStroke(
            1.dp,
            if (state == OptionState.Idle ||
                state == OptionState.Faded
            ) {
                palette.border
            } else {
                accent
            },
        ),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).background(
                    if (state == OptionState.Idle ||
                        state == OptionState.Faded
                    ) {
                        palette.raised
                    } else {
                        accent
                    },
                    CircleShape,
                ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    letter,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (state == OptionState.Idle ||
                        state == OptionState.Faded
                    ) {
                        palette.ink
                    } else {
                        palette.canvas
                    },
                )
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (state ==
                        OptionState.Faded
                    ) {
                        palette.inkMuted
                    } else {
                        palette.ink
                    },
                )
                if (share != null && share.second > 0) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { share.first / share.second.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = accent,
                        trackColor = palette.border,
                    )
                }
            }
            Spacer(Modifier.size(12.dp))
            when (state) {
                OptionState.Correct -> Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(Res.string.correct_answer),
                    tint = palette.positive,
                )

                OptionState.WrongPick -> Icon(
                    Icons.Rounded.Cancel,
                    contentDescription = stringResource(Res.string.your_answer),
                    tint = palette.coral,
                )

                OptionState.Selected -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.brand)

                OptionState.Idle, OptionState.Faded -> if (share == null) {
                    Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = null, tint = palette.inkFaint)
                } else {
                    Text(
                        "${percentOf(share)}%",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = palette.inkMuted,
                    )
                }
            }
        }
    }
}

private fun percentOf(share: Pair<Int, Int>): Int = if (share.second == 0) 0 else share.first * PERCENT / share.second

@Composable
private fun QuizFooter(
    run: QuizRun,
    room: RoomState,
    myAnswer: Int?,
    selected: Int?,
    answering: Boolean,
    onSubmit: (Int) -> Unit,
) {
    val reveal = run.reveal
    when {
        answering -> PrimaryPillButton(
            stringResource(Res.string.submit_answer),
            Icons.AutoMirrored.Rounded.Send,
            onClick = { selected?.let(onSubmit) },
            enabled = selected != null,
        )

        reveal != null -> RevealCard(
            title = when (myAnswer) {
                null -> stringResource(Res.string.you_skipped)
                reveal.correctIndex -> stringResource(Res.string.you_got_it)
                else -> stringResource(Res.string.not_quite)
            },
            good = myAnswer == reveal.correctIndex,
            explanation = reveal.explanation,
        )

        else -> StatusCard(
            title = stringResource(
                if (run.phase ==
                    QuizPhase.Answering
                ) {
                    Res.string.answer_locked
                } else {
                    Res.string.time_up
                },
            ),
            body = if (run.phase == QuizPhase.Answering) {
                stringResource(Res.string.waiting_for_class, run.answers.size, room.connectedCount)
            } else {
                stringResource(Res.string.waiting_for_reveal)
            },
        )
    }
}

@Composable
private fun StatusCard(title: String, body: String) {
    BackbenchCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconBadge(Icons.Rounded.TaskAlt, Backbench.colors.brand)
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Backbench.colors.ink)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = Backbench.colors.inkMuted)
            }
        }
    }
}

@Composable
private fun RevealCard(title: String, good: Boolean, explanation: String) {
    val tint: Color = if (good) Backbench.colors.positive else Backbench.colors.lost
    BackbenchCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconBadge(if (good) Icons.Rounded.CheckCircle else Icons.Rounded.Lightbulb, tint)
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Backbench.colors.ink)
        }
        if (explanation.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(explanation, style = MaterialTheme.typography.bodyLarge, color = Backbench.colors.inkMuted)
        }
    }
}

private const val MILLIS_PER_SECOND = 1_000L
private const val PERCENT = 100
