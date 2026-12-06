package dev.backbench.ui.lecturer.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.backbench.core.host.SessionRecord
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.summary.SessionSummary
import dev.backbench.ui.components.AiTag
import dev.backbench.ui.components.BackbenchCard
import dev.backbench.ui.components.ChartMarker
import dev.backbench.ui.components.Eyebrow
import dev.backbench.ui.components.LostTimelineChart
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.lecturer.components.ToolbarButton
import dev.backbench.ui.lecturer.state.RecapDraftState
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.add_takeaway
import dev.backbench.ui.resources.answered_live
import dev.backbench.ui.resources.back_to_sessions
import dev.backbench.ui.resources.delete_session
import dev.backbench.ui.resources.draft_recap
import dev.backbench.ui.resources.duration_minutes
import dev.backbench.ui.resources.export_failed
import dev.backbench.ui.resources.export_pdf
import dev.backbench.ui.resources.exported_to
import dev.backbench.ui.resources.merged_count
import dev.backbench.ui.resources.no_quiz_results
import dev.backbench.ui.resources.not_available
import dev.backbench.ui.resources.quiz_breakdown
import dev.backbench.ui.resources.quiz_correct_percent
import dev.backbench.ui.resources.recap_for_students
import dev.backbench.ui.resources.recap_headline
import dev.backbench.ui.resources.recap_sent
import dev.backbench.ui.resources.recap_takeaway
import dev.backbench.ui.resources.send_recap
import dev.backbench.ui.resources.send_recap_needs_live
import dev.backbench.ui.resources.session_summary
import dev.backbench.ui.resources.spike_label
import dev.backbench.ui.resources.still_open
import dev.backbench.ui.resources.suggested_by_ai
import dev.backbench.ui.resources.suggested_by_basic
import dev.backbench.ui.resources.summary_cohort
import dev.backbench.ui.resources.summary_date
import dev.backbench.ui.resources.summary_duration
import dev.backbench.ui.resources.summary_inquiries
import dev.backbench.ui.resources.summary_inquiries_value
import dev.backbench.ui.resources.summary_quiz
import dev.backbench.ui.resources.summary_quiz_value
import dev.backbench.ui.resources.summary_students
import dev.backbench.ui.resources.timeline_empty
import dev.backbench.ui.resources.timeline_subtitle
import dev.backbench.ui.resources.timeline_title
import dev.backbench.ui.resources.top_questions
import dev.backbench.ui.resources.votes_count
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.tabular
import dev.backbench.ui.util.TimeText
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** Commands of the summary screen. */
class SummaryCommands(
    val onBack: () -> Unit,
    val onRegenerate: () -> Unit,
    val onEdit: ((RecapDraftState) -> RecapDraftState) -> Unit,
    val onSend: () -> Unit,
    val onExport: () -> Unit,
    val onDelete: () -> Unit,
)

/** The session summary: where the class got lost, what it asked, how the quiz went, and the recap to send. */
@Composable
fun SessionSummaryScreen(
    record: SessionRecord,
    recap: RecapDraftState,
    canSend: Boolean,
    nowMillis: Long,
    shortcutPrefix: String,
    commands: SummaryCommands,
    modifier: Modifier = Modifier,
) {
    val summary = SessionSummary.of(record.state, record.endedAtMillis ?: nowMillis)
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ToolbarButton(
                stringResource(Res.string.back_to_sessions),
                Icons.AutoMirrored.Rounded.ArrowBack,
                null,
                commands.onBack,
            )
            Text(
                stringResource(Res.string.session_summary) + " · " + record.state.session.title,
                style = MaterialTheme.typography.titleMedium,
                color = Backbench.colors.ink,
                modifier = Modifier.weight(1f),
            )
            ToolbarButton(stringResource(Res.string.delete_session), Icons.Outlined.Delete, null, commands.onDelete)
            ToolbarButton(
                stringResource(Res.string.export_pdf),
                Icons.Outlined.PictureAsPdf,
                "${shortcutPrefix}E",
                commands.onExport,
            )
            ToolbarButton(
                stringResource(Res.string.send_recap),
                Icons.AutoMirrored.Rounded.Send,
                "$shortcutPrefix↵",
                commands.onSend,
                primary = true,
                enabled = canSend && recap.takeaways.any { it.isNotBlank() } && !recap.generating,
                tooltip = if (canSend) {
                    stringResource(
                        Res.string.send_recap,
                    )
                } else {
                    stringResource(Res.string.send_recap_needs_live)
                },
            )
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(
                rememberScrollState(),
            ).padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            recap.sentTo?.let {
                StatusPill(
                    stringResource(Res.string.recap_sent, it),
                    tone = PillTone.Positive,
                    icon = Icons.Rounded.CheckCircle,
                )
            }
            recap.exportMessage?.let { message ->
                if (message.startsWith("!")) {
                    StatusPill(stringResource(Res.string.export_failed, message.drop(1)), tone = PillTone.Coral)
                } else {
                    StatusPill(stringResource(Res.string.exported_to, message), tone = PillTone.Positive)
                }
            }
            StatsStrip(record, summary)
            TimelineCard(record, summary)
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                TopQuestionsCard(summary, Modifier.weight(1f))
                QuizCard(summary, Modifier.weight(1f))
                RecapCard(recap, commands, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatsStrip(record: SessionRecord, summary: SessionSummary) {
    BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatTile(
                Icons.Outlined.CalendarToday,
                stringResource(Res.string.summary_date),
                TimeText.dateTime(record.state.session.startedAtMillis),
                Modifier.weight(1f),
            )
            StatTile(
                Icons.Outlined.Schedule,
                stringResource(Res.string.summary_duration),
                stringResource(
                    Res.string.duration_minutes,
                    (
                        summary.durationMillis /
                            MILLIS_PER_MINUTE
                        ).toInt(),
                ),
                Modifier.weight(1f),
            )
            StatTile(
                Icons.Outlined.Groups,
                stringResource(Res.string.summary_cohort),
                stringResource(Res.string.summary_students, summary.peakConnected),
                Modifier.weight(1f),
            )
            StatTile(
                Icons.Outlined.Forum,
                stringResource(Res.string.summary_inquiries),
                stringResource(Res.string.summary_inquiries_value, summary.questionCount, summary.answeredCount),
                Modifier.weight(1f),
            )
            StatTile(
                Icons.Outlined.TaskAlt,
                stringResource(Res.string.summary_quiz),
                summary.averageAccuracyPercent?.let { stringResource(Res.string.summary_quiz_value, it) }
                    ?: stringResource(Res.string.not_available),
                Modifier.weight(1f),
                accent = Backbench.colors.positiveText,
            )
        }
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier,
    accent: Color = Backbench.colors.ink,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(40.dp).background(Backbench.colors.sunken, MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Backbench.colors.inkMuted, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.size(12.dp))
        Column {
            Eyebrow(label)
            Text(value, style = MaterialTheme.typography.titleMedium.tabular(), color = accent)
        }
    }
}

@Composable
private fun TimelineCard(record: SessionRecord, summary: SessionSummary) {
    BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
        Eyebrow(stringResource(Res.string.timeline_subtitle))
        Text(
            stringResource(Res.string.timeline_title),
            style = MaterialTheme.typography.headlineMedium,
            color = Backbench.colors.ink,
        )
        Spacer(Modifier.size(14.dp))
        val start = record.state.session.startedAtMillis
        val end = summary.timeline.lastOrNull()?.atMillis ?: start
        if (summary.timeline.size < 2) {
            Text(
                stringResource(Res.string.timeline_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = Backbench.colors.inkMuted,
            )
            return@BackbenchCard
        }
        LostTimelineChart(
            samples = summary.timeline,
            startMillis = start,
            endMillis = end,
            description = stringResource(Res.string.timeline_title),
            height = 200.dp,
            markers = summary.spikes.map { ChartMarker(it.sample.atMillis, Backbench.colors.coral) } +
                record.state.topicMarkers.map { ChartMarker(it.atMillis, Backbench.colors.border) },
            minScalePercent = 40,
        )
        Spacer(Modifier.size(10.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(TimeText.clock(start), style = MaterialTheme.typography.labelMedium, color = Backbench.colors.inkMuted)
            Text(
                TimeText.clock((start + end) / 2),
                style = MaterialTheme.typography.labelMedium,
                color = Backbench.colors.inkMuted,
            )
            Text(TimeText.clock(end), style = MaterialTheme.typography.labelMedium, color = Backbench.colors.inkMuted)
        }
        if (summary.spikes.isNotEmpty()) {
            Spacer(Modifier.size(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                summary.spikes.forEach { spike ->
                    StatusPill(
                        stringResource(
                            Res.string.spike_label,
                            TimeText.clock(spike.sample.atMillis),
                            spike.sample.percent,
                        ) +
                            " · " +
                            spike.topic,
                        tone = PillTone.Coral,
                        dot = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopQuestionsCard(summary: SessionSummary, modifier: Modifier) {
    BackbenchCard(modifier, contentPadding = PaddingValues(18.dp)) {
        Text(
            stringResource(Res.string.top_questions),
            style = MaterialTheme.typography.headlineSmall,
            color = Backbench.colors.ink,
        )
        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = Backbench.colors.border)
        summary.topQuestions.forEach { ranked ->
            Column(
                Modifier.fillMaxWidth().padding(
                    vertical = 6.dp,
                ).background(Backbench.colors.sunken, MaterialTheme.shapes.medium).padding(12.dp),
            ) {
                val answered = ranked.question.isAnswered
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (answered) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (answered) Backbench.colors.positive else Backbench.colors.inkFaint,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        stringResource(
                            if (ranked.question.isAnswered) Res.string.answered_live else Res.string.still_open,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (answered) Backbench.colors.positiveText else Backbench.colors.inkMuted,
                        modifier = Modifier.weight(1f),
                    )
                    if (ranked.mergedCount > 0) StatusPill(stringResource(Res.string.merged_count, ranked.mergedCount))
                    Spacer(Modifier.size(6.dp))
                    StatusPill(stringResource(Res.string.votes_count, ranked.question.votes))
                }
                Spacer(Modifier.size(6.dp))
                Text(
                    "“${ranked.question.text}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Backbench.colors.ink,
                )
            }
        }
    }
}

@Composable
private fun QuizCard(summary: SessionSummary, modifier: Modifier) {
    BackbenchCard(modifier, contentPadding = PaddingValues(18.dp)) {
        Text(
            stringResource(Res.string.quiz_breakdown),
            style = MaterialTheme.typography.headlineSmall,
            color = Backbench.colors.ink,
        )
        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = Backbench.colors.border)
        if (summary.quizResults.isEmpty()) {
            Text(
                stringResource(Res.string.no_quiz_results),
                style = MaterialTheme.typography.bodyMedium,
                color = Backbench.colors.inkMuted,
            )
        }
        summary.quizResults.forEachIndexed { index, result ->
            val percent = (result.accuracy * PERCENT).roundToInt()
            val color = when {
                percent >= GOOD_PERCENT -> Backbench.colors.positive
                percent >= FAIR_PERCENT -> Backbench.colors.lost
                else -> Backbench.colors.coral
            }
            Column(Modifier.padding(vertical = 8.dp)) {
                Row {
                    Text(
                        "Q${index + 1}: ${result.prompt}",
                        style = MaterialTheme.typography.titleSmall,
                        color = Backbench.colors.ink,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        stringResource(Res.string.quiz_correct_percent, percent),
                        style = MaterialTheme.typography.labelLarge,
                        color = color,
                    )
                }
                Spacer(Modifier.size(6.dp))
                LinearProgressIndicator(progress = {
                    result.accuracy.toFloat()
                }, modifier = Modifier.fillMaxWidth().height(6.dp), color = color, trackColor = Backbench.colors.border)
            }
        }
    }
}

@Composable
private fun RecapCard(recap: RecapDraftState, commands: SummaryCommands, modifier: Modifier) {
    BackbenchCard(
        modifier,
        contentPadding = PaddingValues(18.dp),
        color = if (recap.origin.isGenerated) Backbench.colors.aiContainer else Backbench.colors.surface,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (recap.origin.isGenerated) {
                    AiTag(
                        stringResource(
                            if (recap.origin ==
                                ContentOrigin.Ai
                            ) {
                                Res.string.suggested_by_ai
                            } else {
                                Res.string.suggested_by_basic
                            },
                        ),
                    )
                    Spacer(Modifier.size(6.dp))
                }
                Text(
                    stringResource(Res.string.recap_for_students),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Backbench.colors.ink,
                )
            }
            if (recap.generating) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Backbench.colors.ai)
            } else {
                IconButton(onClick = commands.onRegenerate) {
                    Icon(Icons.Rounded.Refresh, contentDescription = stringResource(Res.string.draft_recap))
                }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = Backbench.colors.border)
        OutlinedTextField(
            value = recap.headline,
            onValueChange = { value -> commands.onEdit { it.copy(headline = value) } },
            label = { Text(stringResource(Res.string.recap_headline)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        recap.takeaways.forEachIndexed { index, takeaway ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                OutlinedTextField(
                    value = takeaway,
                    onValueChange = { value ->
                        commands.onEdit { state ->
                            state.copy(
                                takeaways = state.takeaways.toMutableList().also {
                                    it[index] =
                                        value
                                },
                            )
                        }
                    },
                    label = { Text(stringResource(Res.string.recap_takeaway, index + 1)) },
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    commands.onEdit { state ->
                        state.copy(
                            takeaways = state.takeaways.filterIndexed { i, _ ->
                                i !=
                                    index
                            },
                        )
                    }
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = null)
                }
            }
        }
        TextButton(onClick = { commands.onEdit { it.copy(takeaways = it.takeaways + "") } }) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text(stringResource(Res.string.add_takeaway))
        }
    }
}

private const val MILLIS_PER_MINUTE = 60_000L
private const val PERCENT = 100
private const val GOOD_PERCENT = 75
private const val FAIR_PERCENT = 60
