package dev.backbench.ui.student

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.backbench.client.store.StoredRecap
import dev.backbench.core.rules.QuizScoring
import dev.backbench.ui.components.BackbenchCard
import dev.backbench.ui.components.EmptyState
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.addressed_at
import dev.backbench.ui.resources.answered_in_class
import dev.backbench.ui.resources.archived
import dev.backbench.ui.resources.class_average
import dev.backbench.ui.resources.class_engagement
import dev.backbench.ui.resources.cleared_count
import dev.backbench.ui.resources.earlier_recaps
import dev.backbench.ui.resources.gentle_follow_up
import dev.backbench.ui.resources.key_takeaways
import dev.backbench.ui.resources.lecture_recap
import dev.backbench.ui.resources.lost_during
import dev.backbench.ui.resources.no_recaps_body
import dev.backbench.ui.resources.no_recaps_title
import dev.backbench.ui.resources.question_of
import dev.backbench.ui.resources.recap_meta
import dev.backbench.ui.resources.resolved
import dev.backbench.ui.resources.score_of
import dev.backbench.ui.resources.score_percent
import dev.backbench.ui.resources.shared_by
import dev.backbench.ui.resources.stayed_connected
import dev.backbench.ui.resources.upvotes_count
import dev.backbench.ui.resources.you_asked
import dev.backbench.ui.resources.your_quiz_performance
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.tabular
import dev.backbench.ui.util.TimeText
import org.jetbrains.compose.resources.stringResource

/** The Recap tab: lecture recaps stored on this phone, readable long after class and offline. */
@Composable
fun RecapTab(recaps: List<StoredRecap>, modifier: Modifier = Modifier) {
    if (recaps.isEmpty()) {
        EmptyState(
            title = stringResource(Res.string.no_recaps_title),
            body = stringResource(Res.string.no_recaps_body),
            modifier = modifier.padding(top = 48.dp),
            icon = { IconBadge(Icons.Rounded.AutoAwesome, Backbench.colors.ai) },
        )
        return
    }
    var selectedIndex by rememberSaveable { mutableStateOf(0) }
    val recap = recaps[selectedIndex.coerceIn(recaps.indices)]
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        RecapHeader(recap)
        TakeawaysCard(recap)
        AnsweredSection(recap)
        QuizSection(recap)
        recap.lostTopics.firstOrNull()?.let { FollowUpCard(it) }
        if (recaps.size > 1) {
            Text(
                stringResource(Res.string.earlier_recaps),
                style = MaterialTheme.typography.headlineSmall,
                color = Backbench.colors.ink,
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                recaps.forEachIndexed { index, item ->
                    AssistChip(
                        onClick = { selectedIndex = index },
                        label = { Text("${item.course} · ${TimeText.date(item.startedAtMillis)}") },
                        enabled = index != selectedIndex,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecapHeader(recap: StoredRecap) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.lecture_recap),
                style = MaterialTheme.typography.headlineLarge,
                color = Backbench.colors.ink,
                modifier = Modifier.weight(1f),
            )
            StatusPill(stringResource(Res.string.archived), tone = PillTone.Positive, dot = true)
        }
        Text(
            "${recap.course} · ${stringResource(Res.string.shared_by, recap.lecturerName)}",
            style = MaterialTheme.typography.bodyMedium,
            color = Backbench.colors.inkMuted,
        )
        BackbenchCard(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    recap.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Backbench.colors.ink,
                    modifier = Modifier.weight(1f),
                )
                IconBadge(Icons.AutoMirrored.Rounded.MenuBook, Backbench.colors.inkMuted)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(
                    Res.string.recap_meta,
                    TimeText.date(recap.startedAtMillis),
                    recap.durationMinutes,
                    recap.classSize,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Backbench.colors.inkMuted,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth().background(Backbench.colors.sunken, MaterialTheme.shapes.medium).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Waves,
                    contentDescription = null,
                    tint = Backbench.colors.lost,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    stringResource(Res.string.class_engagement),
                    style = MaterialTheme.typography.labelLarge,
                    color = Backbench.colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(Res.string.stayed_connected, recap.engagementPercent),
                    style = MaterialTheme.typography.labelLarge,
                    color = Backbench.colors.positiveText,
                )
            }
        }
    }
}

@Composable
private fun TakeawaysCard(recap: StoredRecap) {
    val palette = Backbench.colors
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = if (recap.origin.isGenerated) palette.aiContainer else palette.surface,
        border = BorderStroke(1.dp, if (recap.origin.isGenerated) palette.aiBorder else palette.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (recap.origin.isGenerated) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.ai,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                }
                Text(
                    stringResource(Res.string.key_takeaways).uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (recap.origin.isGenerated) palette.aiText else palette.ink,
                )
            }
            recap.takeaways.forEachIndexed { index, takeaway ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier.size(24.dp).background(palette.raised, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${index + 1}", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
                    }
                    Text(
                        takeaway,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.ink,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AnsweredSection(recap: StoredRecap) {
    if (recap.questions.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.answered_in_class),
                style = MaterialTheme.typography.headlineSmall,
                color = Backbench.colors.ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(Res.string.cleared_count, recap.questions.size),
                style = MaterialTheme.typography.labelLarge,
                color = Backbench.colors.inkMuted,
            )
        }
        recap.questions.forEach { question ->
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = Backbench.colors.surface,
                border = BorderStroke(1.dp, Backbench.colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    if (question.askedByMe) Box(Modifier.width(4.dp).fillMaxHeight().background(Backbench.colors.brand))
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                question.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Backbench.colors.ink,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.size(8.dp))
                            StatusPill(
                                stringResource(Res.string.resolved),
                                tone = PillTone.Positive,
                                icon = Icons.Rounded.CheckCircle,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (question.askedByMe) {
                                StatusPill(
                                    stringResource(Res.string.you_asked),
                                    tone = PillTone.Brand,
                                )
                            }
                            Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = Backbench.colors.positive,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                stringResource(Res.string.upvotes_count, question.votes),
                                style = MaterialTheme.typography.labelMedium,
                                color = Backbench.colors.inkMuted,
                                maxLines = 1,
                            )
                        }
                        question.answeredAtMillis?.let {
                            Text(
                                stringResource(Res.string.addressed_at, TimeText.clock(it)),
                                style = MaterialTheme.typography.labelMedium,
                                color = Backbench.colors.inkMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizSection(recap: StoredRecap) {
    if (recap.quizResults.isEmpty()) return
    val score = QuizScoring.personalScore(recap.quizResults, recap.myQuizAnswers)
    val average = QuizScoring.averageAccuracyPercent(recap.quizResults) ?: 0
    var expanded by rememberSaveable { mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.your_quiz_performance),
                style = MaterialTheme.typography.headlineSmall,
                color = Backbench.colors.ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(Res.string.class_average, average),
                style = MaterialTheme.typography.labelLarge,
                color = Backbench.colors.inkMuted,
            )
        }
        BackbenchCard(
            Modifier.fillMaxWidth().animateContentSize(),
            shape = MaterialTheme.shapes.extraLarge,
            contentPadding = PaddingValues(18.dp),
        ) {
            Row {
                Text(
                    stringResource(Res.string.score_of, score.correct, score.total),
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    color = Backbench.colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(Res.string.score_percent, score.percent),
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    color = Backbench.colors.positiveText,
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { score.percent / FULL_PERCENT },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = Backbench.colors.brand,
                trackColor = Backbench.colors.border,
            )
            Spacer(Modifier.height(12.dp))
            recap.quizResults.forEachIndexed { index, result ->
                val mine = recap.myQuizAnswers[result.questionId]
                val correct = mine == result.correctIndex
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { expanded = if (expanded == index) null else index }
                        .padding(vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (correct) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                            contentDescription = null,
                            tint = if (correct) Backbench.colors.positive else Backbench.colors.coral,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            stringResource(Res.string.question_of, index + 1, recap.quizResults.size) + ": " +
                                result.prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Backbench.colors.ink,
                            maxLines = if (expanded == index) Int.MAX_VALUE else 1,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            if (expanded ==
                                index
                            ) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = null,
                            tint = Backbench.colors.inkMuted,
                        )
                    }
                    if (expanded == index) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "✓ " + result.options.getOrElse(result.correctIndex) {
                                ""
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Backbench.colors.positiveText,
                        )
                        if (result.explanation.isNotBlank()) {
                            Text(
                                result.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = Backbench.colors.inkMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowUpCard(topic: String) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = Backbench.colors.surface,
        border = BorderStroke(1.dp, Backbench.colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(Backbench.colors.lost))
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.SentimentSatisfied,
                        contentDescription = null,
                        tint = Backbench.colors.lost,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        stringResource(Res.string.gentle_follow_up),
                        style = MaterialTheme.typography.titleSmall,
                        color = Backbench.colors.lostText,
                    )
                }
                Text(
                    stringResource(Res.string.lost_during, topic),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Backbench.colors.ink,
                )
            }
        }
    }
}

private const val FULL_PERCENT = 100f
