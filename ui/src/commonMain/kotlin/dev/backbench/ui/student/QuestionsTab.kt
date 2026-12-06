package dev.backbench.ui.student

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.backbench.client.ClientState
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionCluster
import dev.backbench.core.protocol.ClientMessage
import dev.backbench.core.state.RoomState
import dev.backbench.ui.components.EmptyState
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.anonymous
import dev.backbench.ui.resources.answered_by
import dev.backbench.ui.resources.ask_question
import dev.backbench.ui.resources.class_questions
import dev.backbench.ui.resources.filter_answered
import dev.backbench.ui.resources.filter_mine
import dev.backbench.ui.resources.filter_newest
import dev.backbench.ui.resources.filter_top
import dev.backbench.ui.resources.just_now
import dev.backbench.ui.resources.live_count
import dev.backbench.ui.resources.live_sync_active
import dev.backbench.ui.resources.minutes_ago
import dev.backbench.ui.resources.no_answered_title
import dev.backbench.ui.resources.no_mine_title
import dev.backbench.ui.resources.no_questions_body
import dev.backbench.ui.resources.no_questions_title
import dev.backbench.ui.resources.pending_send
import dev.backbench.ui.resources.questions_paused
import dev.backbench.ui.resources.remove_upvote
import dev.backbench.ui.resources.similar_classmates
import dev.backbench.ui.resources.upvote
import dev.backbench.ui.resources.you_asked
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.tabular
import dev.backbench.ui.util.TimeText
import org.jetbrains.compose.resources.stringResource

/** Filters of the question feed. */
enum class QuestionFilter {
    Top,
    Newest,
    Answered,
    Mine,
}

/** The class question wall as students see it: anonymous, sortable, with one-tap upvotes. */
@Composable
fun QuestionsTab(
    state: ClientState,
    nowMillis: Long,
    onVote: (Question) -> Unit,
    onAsk: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val room = state.room ?: return
    var filter by rememberSaveable { mutableStateOf(QuestionFilter.Top) }
    val questions = remember(room.questions, filter, state.ownQuestionIds) { filtered(room, state, filter) }
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { QuestionsHeader(room, filter) { filter = it } }
            if (room.questionsPaused) {
                item { StatusPill(stringResource(Res.string.questions_paused), tone = PillTone.Lost) }
            }
            items(state.pendingQuestions, key = { it.requestId }) { PendingQuestionCard(it) }
            if (questions.isEmpty() && state.pendingQuestions.isEmpty()) {
                item { EmptyQuestions(filter) }
            }
            items(questions, key = { it.id.value }) { question ->
                StudentQuestionCard(
                    question = question,
                    cluster = room.clusters.firstOrNull { it.questionIds.firstOrNull() == question.id },
                    room = room,
                    mine = state.isMine(question),
                    voted = state.hasVoted(question),
                    nowMillis = nowMillis,
                    onVote = { onVote(question) },
                )
            }
            item { LiveSyncFooter() }
        }
        if (room.isLive) {
            ExtendedFloatingActionButton(
                onClick = onAsk,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                shape = CircleShape,
                containerColor = Backbench.colors.brand,
                contentColor = Backbench.colors.onBrand,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.ask_question), style = MaterialTheme.typography.titleMedium) },
            )
        }
    }
}

private fun filtered(room: RoomState, state: ClientState, filter: QuestionFilter): List<Question> {
    val visible = room.visibleQuestions
    return when (filter) {
        QuestionFilter.Top -> visible.filterNot {
            it.isAnswered
        }.sortedWith(compareByDescending<Question> { it.votes }.thenByDescending { it.askedAtMillis })

        QuestionFilter.Newest -> visible.sortedByDescending { it.askedAtMillis }

        QuestionFilter.Answered -> visible.filter { it.isAnswered }.sortedByDescending { it.answeredAtMillis }

        QuestionFilter.Mine -> visible.filter { state.isMine(it) }.sortedByDescending { it.askedAtMillis }
    }
}

@Composable
private fun QuestionsHeader(room: RoomState, filter: QuestionFilter, onFilter: (QuestionFilter) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StatusPill(room.session.course, tone = PillTone.Brand)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.class_questions),
                style = MaterialTheme.typography.headlineLarge,
                color = Backbench.colors.ink,
                modifier = Modifier.weight(1f),
            )
            StatusPill(
                stringResource(
                    Res.string.live_count,
                    room.visibleQuestions.count {
                        !it.isAnswered
                    },
                ),
                icon = Icons.Rounded.Forum,
            )
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuestionFilter.entries.forEach { option ->
                val label = when (option) {
                    QuestionFilter.Top -> stringResource(Res.string.filter_top)

                    QuestionFilter.Newest -> stringResource(Res.string.filter_newest)

                    QuestionFilter.Answered -> stringResource(Res.string.filter_answered) + "  " +
                        room.visibleQuestions.count { it.isAnswered }

                    QuestionFilter.Mine -> stringResource(Res.string.filter_mine)
                }
                FilterChip(
                    selected = option == filter,
                    onClick = { onFilter(option) },
                    label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 40.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Backbench.colors.surface,
                        labelColor = Backbench.colors.inkMuted,
                        selectedContainerColor = Backbench.colors.brand,
                        selectedLabelColor = Backbench.colors.onBrand,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = option == filter,
                        borderColor = Backbench.colors.border,
                    ),
                )
            }
        }
    }
}

/** A question card with its anonymous metadata and the upvote pill. */
@Composable
fun StudentQuestionCard(
    question: Question,
    cluster: QuestionCluster?,
    room: RoomState,
    mine: Boolean,
    voted: Boolean,
    nowMillis: Long,
    onVote: () -> Unit,
) {
    val palette = Backbench.colors
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = MaterialTheme.shapes.extraLarge,
        color = palette.surface,
        border = BorderStroke(1.dp, if (mine) palette.brand.copy(alpha = 0.5f) else palette.border),
    ) {
        Column {
            if (cluster != null) {
                val asking = cluster.questionIds.sumOf { id -> 1 + (room.question(id)?.votes ?: 0) }
                Row(
                    Modifier.fillMaxWidth().background(
                        palette.aiContainer,
                    ).padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.ai,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        stringResource(Res.string.similar_classmates, asking),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.aiText,
                    )
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (question.isAnswered) {
                    StatusPill(
                        stringResource(Res.string.answered_by, room.session.lecturerName),
                        tone = PillTone.Positive,
                        icon = Icons.Rounded.CheckCircle,
                    )
                }
                Text(question.text, style = MaterialTheme.typography.bodyLarge, color = palette.ink)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                relativeTime(question.askedAtMillis, nowMillis),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkMuted,
                            )
                            Text("  ·  ", color = palette.inkMuted)
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(
                                stringResource(Res.string.anonymous),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkMuted,
                            )
                        }
                        if (mine) StatusPill(stringResource(Res.string.you_asked), tone = PillTone.Brand)
                    }
                    UpvotePill(votes = question.votes, voted = voted, enabled = !mine && room.isLive, onVote = onVote)
                }
            }
        }
    }
}

@Composable
private fun UpvotePill(votes: Int, voted: Boolean, enabled: Boolean, onVote: () -> Unit) {
    val palette = Backbench.colors
    val description = stringResource(if (voted) Res.string.remove_upvote else Res.string.upvote)
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = "$description, $votes" }
            .toggleable(value = voted, enabled = enabled, role = Role.Checkbox) { onVote() },
        shape = CircleShape,
        color = if (voted) palette.brand else palette.raised,
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.ArrowDropUp,
                contentDescription = null,
                tint = if (voted) palette.onBrand else palette.inkMuted,
            )
            Text(
                "$votes",
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = if (voted) palette.onBrand else palette.ink,
            )
        }
    }
}

@Composable
private fun PendingQuestionCard(ask: ClientMessage.Ask) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = Backbench.colors.surface,
        border = BorderStroke(1.dp, Backbench.colors.lost.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StatusPill(stringResource(Res.string.pending_send), tone = PillTone.Lost, icon = Icons.Outlined.Schedule)
            Text(ask.text, style = MaterialTheme.typography.bodyLarge, color = Backbench.colors.ink)
        }
    }
}

@Composable
private fun EmptyQuestions(filter: QuestionFilter) {
    val title = when (filter) {
        QuestionFilter.Answered -> stringResource(Res.string.no_answered_title)
        QuestionFilter.Mine -> stringResource(Res.string.no_mine_title)
        else -> stringResource(Res.string.no_questions_title)
    }
    EmptyState(title = title, body = stringResource(Res.string.no_questions_body), icon = {
        IconBadge(Icons.Rounded.Forum, Backbench.colors.brand)
    })
}

@Composable
private fun LiveSyncFooter() {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(48.dp).background(Backbench.colors.raised, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Sensors, contentDescription = null, tint = Backbench.colors.inkMuted)
        }
        Spacer(Modifier.size(8.dp))
        Text(
            stringResource(Res.string.live_sync_active),
            style = MaterialTheme.typography.bodyMedium,
            color = Backbench.colors.inkMuted,
            textAlign = TextAlign.Center,
        )
    }
}

/** "4 min ago" / "just now". */
@Composable
fun relativeTime(atMillis: Long, nowMillis: Long): String {
    val minutes = TimeText.minutesBetween(atMillis, nowMillis)
    return if (minutes < 1) stringResource(Res.string.just_now) else stringResource(Res.string.minutes_ago, minutes)
}
