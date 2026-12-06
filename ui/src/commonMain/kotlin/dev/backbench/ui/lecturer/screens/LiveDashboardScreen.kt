package dev.backbench.ui.lecturer.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.PulseAnswer
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.rules.FrictionLevel
import dev.backbench.core.rules.LostMeter
import dev.backbench.core.state.RoomState
import dev.backbench.ui.components.AiTag
import dev.backbench.ui.components.BackbenchCard
import dev.backbench.ui.components.ChartMarker
import dev.backbench.ui.components.EmptyState
import dev.backbench.ui.components.Eyebrow
import dev.backbench.ui.components.KeyHint
import dev.backbench.ui.components.LostMeterGauge
import dev.backbench.ui.components.LostTimelineChart
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.SegmentedControl
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.lecturer.components.LecturerQuestionCard
import dev.backbench.ui.lecturer.components.QuestionActions
import dev.backbench.ui.lecturer.components.ThreePanes
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.active_of
import dev.backbench.ui.resources.answered_archived
import dev.backbench.ui.resources.answered_of
import dev.backbench.ui.resources.class_pulse
import dev.backbench.ui.resources.close_display
import dev.backbench.ui.resources.close_pulse
import dev.backbench.ui.resources.connected_label
import dev.backbench.ui.resources.current_topic
import dev.backbench.ui.resources.friction_calm
import dev.backbench.ui.resources.friction_high
import dev.backbench.ui.resources.friction_some
import dev.backbench.ui.resources.friction_trend
import dev.backbench.ui.resources.hall_interactivity
import dev.backbench.ui.resources.launch_quiz
import dev.backbench.ui.resources.launch_with_timer
import dev.backbench.ui.resources.live_badge
import dev.backbench.ui.resources.live_count
import dev.backbench.ui.resources.lost_index
import dev.backbench.ui.resources.mark_topic
import dev.backbench.ui.resources.mini_monitor
import dev.backbench.ui.resources.mirror_display
import dev.backbench.ui.resources.new_topic
import dev.backbench.ui.resources.new_topic_hint
import dev.backbench.ui.resources.next_concept_check
import dev.backbench.ui.resources.no_inquiries_body
import dev.backbench.ui.resources.no_inquiries_title
import dev.backbench.ui.resources.no_quiz_ready
import dev.backbench.ui.resources.one_click
import dev.backbench.ui.resources.open_quiz_builder
import dev.backbench.ui.resources.participation
import dev.backbench.ui.resources.pause_inquiries
import dev.backbench.ui.resources.pulse_check
import dev.backbench.ui.resources.pulse_results
import dev.backbench.ui.resources.questions_label
import dev.backbench.ui.resources.ready
import dev.backbench.ui.resources.realtime_inquiries
import dev.backbench.ui.resources.resume_inquiries
import dev.backbench.ui.resources.sort_grouped
import dev.backbench.ui.resources.sort_recent
import dev.backbench.ui.resources.sort_top
import dev.backbench.ui.resources.students_signalled
import dev.backbench.ui.resources.suggested_by_ai
import dev.backbench.ui.resources.suggested_by_basic
import dev.backbench.ui.resources.trend_empty
import dev.backbench.ui.student.OPTION_LETTERS
import dev.backbench.ui.student.pulseLabel
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.tabular
import org.jetbrains.compose.resources.stringResource

/** Sort orders of the question wall. */
enum class WallSort {
    Top,
    Recent,
    Grouped,
}

/** Commands of the live dashboard. */
class LiveCommands(
    val questionActions: QuestionActions,
    val onChangeTopic: (String) -> Unit,
    val onLaunchQuiz: () -> Unit,
    val onLaunchSingle: (QuizQuestion) -> Unit,
    val onOpenBuilder: () -> Unit,
    val onPulse: () -> Unit,
    val onClosePulse: () -> Unit,
    val onTogglePresenter: () -> Unit,
    val onToggleMiniMonitor: () -> Unit,
    val onTogglePause: () -> Unit,
)

/** The live dashboard: class pulse on the left, the anonymous question wall in the middle, 1-click actions on the right. */
@Composable
fun LiveDashboardScreen(
    room: RoomState,
    nowMillis: Long,
    nextQuestion: QuizQuestion?,
    timerSeconds: Int,
    presenterOpen: Boolean,
    shortcutPrefix: String,
    commands: LiveCommands,
    modifier: Modifier = Modifier,
) {
    ThreePanes(
        modifier = modifier,
        left = { PulseColumn(room, nowMillis, commands) },
        center = { QuestionWall(room, nowMillis, shortcutPrefix, commands) },
        right = { ActionsColumn(room, nextQuestion, timerSeconds, presenterOpen, shortcutPrefix, commands) },
    )
}

@Composable
private fun PulseColumn(room: RoomState, nowMillis: Long, commands: LiveCommands) {
    val percent = LostMeter.percent(room)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.class_pulse),
                style = MaterialTheme.typography.headlineMedium,
                color = Backbench.colors.ink,
                modifier = Modifier.weight(1f),
            )
            StatusPill(stringResource(Res.string.live_badge), tone = PillTone.Positive, dot = true)
        }
        BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            LostMeterGauge(
                percent,
                stringResource(Res.string.lost_index),
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            Spacer(Modifier.size(12.dp))
            val (label, tone) = when (LostMeter.level(percent)) {
                FrictionLevel.Calm -> stringResource(Res.string.friction_calm) to PillTone.Positive
                FrictionLevel.Some -> stringResource(Res.string.friction_some) to PillTone.Lost
                FrictionLevel.High -> stringResource(Res.string.friction_high) to PillTone.Coral
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                StatusPill(label, tone = tone, dot = true)
            }
            Spacer(Modifier.size(8.dp))
            Text(
                stringResource(Res.string.students_signalled, room.lostCount, room.connectedCount),
                style = MaterialTheme.typography.bodyMedium,
                color = Backbench.colors.inkMuted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        BackbenchCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Insights,
                    contentDescription = null,
                    tint = Backbench.colors.inkMuted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    stringResource(Res.string.friction_trend),
                    style = MaterialTheme.typography.titleSmall,
                    color = Backbench.colors.ink,
                )
            }
            Spacer(Modifier.size(10.dp))
            val window = LostMeter.window(room.lostSamples, nowMillis)
            if (window.size < 2) {
                Text(
                    stringResource(Res.string.trend_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = Backbench.colors.inkMuted,
                )
            } else {
                LostTimelineChart(
                    samples = window,
                    startMillis = nowMillis - LostMeter.SPARKLINE_WINDOW_MILLIS,
                    endMillis = nowMillis,
                    description = stringResource(Res.string.friction_trend),
                    markers = room.topicMarkers.map { ChartMarker(it.atMillis, Backbench.colors.inkFaint) },
                    lineColor = Backbench.colors.lost,
                )
            }
        }
        TopicCard(room, commands.onChangeTopic)
        room.pulse?.let { pulse ->
            BackbenchCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.pulse_results, pulse.responses.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = Backbench.colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    if (pulse.open) {
                        OutlinedButton(onClick = commands.onClosePulse) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(Res.string.close_pulse))
                        }
                    }
                }
                Spacer(Modifier.size(8.dp))
                PulseBars(pulse.responses.values.toList())
            }
        }
    }
}

/** Horizontal bars of the three pulse answers. */
@Composable
fun PulseBars(answers: List<PulseAnswer>) {
    val total = answers.size.coerceAtLeast(1)
    PulseAnswer.entries.forEach { answer ->
        val count = answers.count { it == answer }
        val color = when (answer) {
            PulseAnswer.GotIt -> Backbench.colors.positive
            PulseAnswer.KindOf -> Backbench.colors.lost
            PulseAnswer.Lost -> Backbench.colors.coral
        }
        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                pulseLabel(answer),
                style = MaterialTheme.typography.labelLarge,
                color = Backbench.colors.ink,
                modifier = Modifier.size(width = 72.dp, height = 20.dp),
            )
            LinearProgressIndicator(
                progress = { count / total.toFloat() },
                modifier = Modifier.weight(1f).heightIn(min = 8.dp),
                color = color,
                trackColor = Backbench.colors.border,
            )
            Spacer(Modifier.size(8.dp))
            Text("$count", style = MaterialTheme.typography.labelLarge.tabular(), color = Backbench.colors.inkMuted)
        }
    }
}

@Composable
private fun TopicCard(room: RoomState, onChangeTopic: (String) -> Unit) {
    var draft by rememberSaveable(room.topic) { mutableStateOf("") }
    BackbenchCard(Modifier.fillMaxWidth()) {
        Eyebrow(stringResource(Res.string.current_topic))
        Text(room.topic.ifBlank { "—" }, style = MaterialTheme.typography.headlineSmall, color = Backbench.colors.ink)
        Spacer(Modifier.size(10.dp))
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            label = { Text(stringResource(Res.string.new_topic)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.size(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.new_topic_hint),
                style = MaterialTheme.typography.bodySmall,
                color = Backbench.colors.inkMuted,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.size(8.dp))
            Button(
                onClick = {
                    onChangeTopic(draft)
                    draft = ""
                },
                enabled = draft.isNotBlank(),
                shape = MaterialTheme.shapes.medium,
            ) { Text(stringResource(Res.string.mark_topic)) }
        }
    }
}

@Composable
private fun QuestionWall(room: RoomState, nowMillis: Long, shortcutPrefix: String, commands: LiveCommands) {
    var sort by rememberSaveable { mutableStateOf(WallSort.Top) }
    var showAnswered by rememberSaveable { mutableStateOf(false) }
    val open = remember(room.questions, room.clusters, sort) { orderedOpenQuestions(room, sort) }
    val answered = room.visibleQuestions.filter { it.isAnswered }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            // Wraps the controls onto their own line when the column is too narrow for one row.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.realtime_inquiries),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Backbench.colors.ink,
                    )
                    Spacer(Modifier.size(10.dp))
                    StatusPill(stringResource(Res.string.live_count, open.size), tone = PillTone.Brand)
                    Spacer(Modifier.size(12.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = commands.onTogglePause, shape = MaterialTheme.shapes.medium) {
                        Text(
                            stringResource(
                                if (room.questionsPaused) Res.string.resume_inquiries else Res.string.pause_inquiries,
                            ),
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    SegmentedControl(
                        options = WallSort.entries,
                        selected = sort,
                        label = {
                            when (it) {
                                WallSort.Top -> stringResource(Res.string.sort_top)
                                WallSort.Recent -> stringResource(Res.string.sort_recent)
                                WallSort.Grouped -> stringResource(Res.string.sort_grouped)
                            }
                        },
                        onSelect = { sort = it },
                    )
                }
            }
        }
        if (open.isEmpty()) {
            item {
                EmptyState(
                    title = stringResource(Res.string.no_inquiries_title),
                    body = stringResource(Res.string.no_inquiries_body),
                    icon = {
                        Icon(
                            Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = Backbench.colors.inkFaint,
                            modifier = Modifier.size(40.dp),
                        )
                    },
                )
            }
        }
        items(open, key = { it.id.value }) { question ->
            val cluster = if (sort == WallSort.Grouped ||
                sort == WallSort.Top
            ) {
                room.clusters.firstOrNull { it.questionIds.firstOrNull() == question.id }
            } else {
                null
            }
            LecturerQuestionCard(
                question = question,
                cluster = cluster,
                clusterMembers = cluster?.questionIds?.mapNotNull(room::question).orEmpty(),
                mergedCount = room.mergedInto(question.id).size,
                nowMillis = nowMillis,
                actions = commands.questionActions,
                shortcutPrefix = shortcutPrefix,
            )
        }
        if (answered.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { showAnswered = !showAnswered },
                    shape = MaterialTheme.shapes.large,
                    color = Backbench.colors.sunken,
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = Backbench.colors.positive)
                        Spacer(Modifier.size(10.dp))
                        Text(
                            stringResource(Res.string.answered_archived, answered.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = Backbench.colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            if (showAnswered) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = Backbench.colors.inkMuted,
                        )
                    }
                }
            }
            if (showAnswered) {
                items(answered, key = { "answered-" + it.id.value }) { question ->
                    LecturerQuestionCard(
                        question,
                        null,
                        emptyList(),
                        room.mergedInto(question.id).size,
                        nowMillis,
                        commands.questionActions,
                        shortcutPrefix,
                    )
                }
            }
        }
    }
}

/** Open questions in wall order. In grouped mode, cluster members other than the lead question are folded into it. */
fun orderedOpenQuestions(room: RoomState, sort: WallSort): List<Question> {
    val open = room.visibleQuestions.filterNot { it.isAnswered }
    val folded = if (sort == WallSort.Recent) emptySet() else room.clusters.flatMap { it.questionIds.drop(1) }.toSet()
    val shown = open.filterNot { it.id in folded }
    return when (sort) {
        WallSort.Recent -> shown.sortedByDescending { it.askedAtMillis }

        WallSort.Top -> shown.sortedWith(
            compareByDescending<Question> {
                weight(room, it)
            }.thenByDescending { it.askedAtMillis },
        )

        WallSort.Grouped -> shown.sortedWith(
            compareByDescending<Question> { question ->
                room.clusters.any { it.questionIds.firstOrNull() == question.id }
            }
                .thenByDescending { weight(room, it) },
        )
    }
}

private fun weight(room: RoomState, question: Question): Int {
    val cluster = room.clusters.firstOrNull { it.questionIds.firstOrNull() == question.id }
    return cluster?.questionIds?.sumOf { (room.question(it)?.votes ?: 0) + 1 }
        ?: (question.votes + room.mergedInto(question.id).size)
}

@Composable
private fun ActionsColumn(
    room: RoomState,
    nextQuestion: QuizQuestion?,
    timerSeconds: Int,
    presenterOpen: Boolean,
    shortcutPrefix: String,
    commands: LiveCommands,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.hall_interactivity),
                style = MaterialTheme.typography.headlineMedium,
                color = Backbench.colors.ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(Res.string.one_click),
                style = MaterialTheme.typography.labelLarge,
                color = Backbench.colors.brand,
            )
        }
        BigAction(
            stringResource(Res.string.launch_quiz),
            Icons.Rounded.Bolt,
            "${shortcutPrefix}L",
            primary = true,
            onClick = commands.onLaunchQuiz,
        )
        BigAction(
            stringResource(
                if (room.pulse?.open ==
                    true
                ) {
                    Res.string.close_pulse
                } else {
                    Res.string.pulse_check
                },
            ),
            Icons.Rounded.TouchApp,
            "${shortcutPrefix}K",
            onClick = if (room.pulse?.open ==
                true
            ) {
                commands.onClosePulse
            } else {
                commands.onPulse
            },
        )
        BigAction(
            stringResource(if (presenterOpen) Res.string.close_display else Res.string.mirror_display),
            Icons.AutoMirrored.Rounded.OpenInNew,
            "${shortcutPrefix}P",
            onClick = commands.onTogglePresenter,
        )
        BigAction(
            stringResource(Res.string.mini_monitor),
            Icons.Rounded.PictureInPicture,
            "${shortcutPrefix}M",
            onClick = commands.onToggleMiniMonitor,
        )
        NextConceptCheck(nextQuestion, timerSeconds, commands)
        StatsCard(room)
    }
}

@Composable
private fun BigAction(
    text: String,
    icon: ImageVector,
    shortcut: String,
    onClick: () -> Unit,
    primary: Boolean = false,
) {
    val palette = Backbench.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (primary) palette.brandStrong else palette.surface,
        border = if (primary) null else BorderStroke(1.dp, palette.border),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = if (primary) palette.onBrand else palette.ink)
            Spacer(Modifier.size(12.dp))
            Text(
                text,
                style = MaterialTheme.typography.titleSmall,
                color = if (primary) palette.onBrand else palette.ink,
                modifier = Modifier.weight(1f),
            )
            KeyHint(shortcut, dark = primary)
        }
    }
}

@Composable
private fun NextConceptCheck(question: QuizQuestion?, timerSeconds: Int, commands: LiveCommands) {
    BackbenchCard(Modifier.fillMaxWidth(), color = Backbench.colors.surface) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AiTag(stringResource(Res.string.next_concept_check))
            Spacer(Modifier.weight(1f))
            if (question !=
                null
            ) {
                Text(
                    stringResource(Res.string.ready),
                    style = MaterialTheme.typography.labelMedium,
                    color = Backbench.colors.inkMuted,
                )
            }
        }
        Spacer(Modifier.size(10.dp))
        if (question == null) {
            Text(
                stringResource(Res.string.no_quiz_ready),
                style = MaterialTheme.typography.bodyMedium,
                color = Backbench.colors.inkMuted,
            )
            Spacer(Modifier.size(8.dp))
            OutlinedButton(onClick = commands.onOpenBuilder, shape = MaterialTheme.shapes.medium) {
                Text(stringResource(Res.string.open_quiz_builder))
            }
            return@BackbenchCard
        }
        // Generated prompts may already quote a sentence; only add quotation marks when they have none.
        val prompt = question.prompt
        Text(
            if ('“' in prompt || '"' in prompt) prompt else "“$prompt”",
            style = MaterialTheme.typography.titleSmall,
            color = Backbench.colors.ink,
        )
        if (question.origin.isGenerated) {
            Text(
                stringResource(
                    if (question.origin ==
                        ContentOrigin.Ai
                    ) {
                        Res.string.suggested_by_ai
                    } else {
                        Res.string.suggested_by_basic
                    },
                ),
                style = MaterialTheme.typography.labelMedium,
                color = Backbench.colors.aiText,
            )
        }
        Spacer(Modifier.size(8.dp))
        question.options.forEachIndexed { index, option ->
            val correct = index == question.correctIndex
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (correct) Backbench.colors.aiContainer else Backbench.colors.sunken,
                border = if (correct) BorderStroke(1.dp, Backbench.colors.aiBorder) else null,
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            ) {
                Text(
                    "${OPTION_LETTERS[index]})  $option",
                    modifier = Modifier.padding(10.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Backbench.colors.ink,
                )
            }
        }
        Spacer(Modifier.size(10.dp))
        Button(
            onClick = { commands.onLaunchSingle(question) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = Backbench.colors.aiStrong,
                contentColor = Backbench.colors.onAiStrong,
            ),
        ) { Text(stringResource(Res.string.launch_with_timer, timerSeconds)) }
    }
}

@Composable
private fun StatsCard(room: RoomState) {
    val active = room.members.values.count { it.connected }
    val total = room.members.size.coerceAtLeast(1)
    BackbenchCard(Modifier.fillMaxWidth()) {
        Row {
            Stat(
                stringResource(Res.string.connected_label),
                "${room.connectedCount}",
                stringResource(Res.string.active_of, active, room.members.size),
                Modifier.weight(1f),
            )
            Stat(
                stringResource(Res.string.participation),
                "${active * PERCENT / total}%",
                stringResource(Res.string.active_of, active, total),
                Modifier.weight(1f),
            )
        }
        Spacer(Modifier.size(12.dp))
        Stat(
            stringResource(Res.string.questions_label),
            "${room.visibleQuestions.size}",
            stringResource(
                Res.string.answered_of,
                room.visibleQuestions.count {
                    it.isAnswered
                },
            ),
        )
    }
}

@Composable
private fun Stat(label: String, value: String, caption: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Eyebrow(label)
        Text(value, style = MaterialTheme.typography.headlineMedium.tabular(), color = Backbench.colors.ink)
        Text(caption, style = MaterialTheme.typography.labelMedium, color = Backbench.colors.inkMuted)
    }
}

private const val PERCENT = 100
