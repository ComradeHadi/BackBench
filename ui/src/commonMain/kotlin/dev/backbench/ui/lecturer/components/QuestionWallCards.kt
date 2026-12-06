package dev.backbench.ui.lecturer.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionCluster
import dev.backbench.ui.components.AiTag
import dev.backbench.ui.components.Eyebrow
import dev.backbench.ui.components.KeyHint
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.anonymous
import dev.backbench.ui.resources.cluster_title
import dev.backbench.ui.resources.copy_text
import dev.backbench.ui.resources.hide_question
import dev.backbench.ui.resources.just_now
import dev.backbench.ui.resources.mark_answered
import dev.backbench.ui.resources.merge_cluster
import dev.backbench.ui.resources.minutes_ago
import dev.backbench.ui.resources.pin_to_projector
import dev.backbench.ui.resources.project
import dev.backbench.ui.resources.question_actions
import dev.backbench.ui.resources.reopen
import dev.backbench.ui.resources.right_click_hint
import dev.backbench.ui.resources.synthesized_from
import dev.backbench.ui.resources.unpin
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.tabular
import dev.backbench.ui.util.TimeText
import org.jetbrains.compose.resources.stringResource

/** Actions the lecturer can take on a question. */
class QuestionActions(
    val onAnswered: (Question, Boolean) -> Unit,
    val onPin: (Question, Boolean) -> Unit,
    val onHide: (Question) -> Unit,
    val onCopy: (Question) -> Unit,
    val onMergeCluster: (QuestionCluster) -> Unit,
)

/**
 * A question on the lecturer's wall. The identity of the asker is never available; the card only
 * shows when it was asked, the topic and the votes. Right-click (or the ⋯ button) opens more actions.
 */
@Composable
fun LecturerQuestionCard(
    question: Question,
    cluster: QuestionCluster?,
    clusterMembers: List<Question>,
    mergedCount: Int,
    nowMillis: Long,
    actions: QuestionActions,
    shortcutPrefix: String,
    modifier: Modifier = Modifier,
) {
    val palette = Backbench.colors
    var menuOpen by remember { mutableStateOf(false) }
    val highlighted = cluster != null || question.pinned
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .pointerInput(question.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) menuOpen = true
                    }
                }
            },
        shape = MaterialTheme.shapes.large,
        color = palette.surface,
        border = BorderStroke(1.dp, if (question.pinned) palette.brand else palette.border),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            if (highlighted) {
                Box(
                    Modifier.width(4.dp).fillMaxHeight().background(
                        if (cluster !=
                            null
                        ) {
                            palette.aiStrong
                        } else {
                            palette.brand
                        },
                    ),
                )
            }
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (cluster != null) {
                        val asking = clusterMembers.sumOf { 1 + it.votes }
                        // The tag may wrap; the timestamp keeps its width and stays on one line.
                        Box(Modifier.weight(1f)) {
                            AiTag(stringResource(Res.string.cluster_title, asking, cluster.summary))
                        }
                        Spacer(Modifier.size(12.dp))
                        Text(
                            relative(question.askedAtMillis, nowMillis),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    } else {
                        Text(
                            (
                                relative(question.askedAtMillis, nowMillis) +
                                    if (question.topic.isNotBlank()) " · ${question.topic}" else ""
                                ),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.inkMuted,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        question.text,
                        style = if (cluster !=
                            null
                        ) {
                            MaterialTheme.typography.headlineSmall
                        } else {
                            MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal)
                        },
                        color = palette.ink,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.size(12.dp))
                    VoteBadge(question.votes + mergedCount, strong = cluster != null)
                }
                if (cluster != null && clusterMembers.size > 1) {
                    Column(
                        Modifier.fillMaxWidth().background(palette.sunken, MaterialTheme.shapes.medium).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Eyebrow(stringResource(Res.string.synthesized_from, clusterMembers.size))
                        clusterMembers.filter { it.id != question.id }.forEach { member ->
                            Text(
                                "•  ${member.text}  (${stringResource(Res.string.anonymous).lowercase()})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.ink,
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WallActionButton(
                        text = stringResource(if (question.isAnswered) Res.string.reopen else Res.string.mark_answered),
                        icon = if (question.isAnswered) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.Check,
                        primary = cluster != null && !question.isAnswered,
                        onClick = { actions.onAnswered(question, !question.isAnswered) },
                    )
                    WallActionButton(
                        text = stringResource(if (question.pinned) Res.string.unpin else Res.string.project),
                        icon = Icons.AutoMirrored.Rounded.CallMade,
                        primary = false,
                        onClick = { actions.onPin(question, !question.pinned) },
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        stringResource(Res.string.right_click_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkFaint,
                    )
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(
                                Icons.Rounded.MoreHoriz,
                                contentDescription = stringResource(Res.string.question_actions),
                                tint = palette.inkMuted,
                            )
                        }
                        QuestionMenu(menuOpen, question, cluster, actions, shortcutPrefix) { menuOpen = false }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionMenu(
    expanded: Boolean,
    question: Question,
    cluster: QuestionCluster?,
    actions: QuestionActions,
    shortcutPrefix: String,
    onDismiss: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        Eyebrow(
            stringResource(Res.string.question_actions),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        MenuItem(
            stringResource(if (question.isAnswered) Res.string.reopen else Res.string.mark_answered),
            Icons.Rounded.Check,
            "$shortcutPrefix↵",
        ) {
            actions.onAnswered(question, !question.isAnswered)
            onDismiss()
        }
        MenuItem(
            stringResource(if (question.pinned) Res.string.unpin else Res.string.pin_to_projector),
            Icons.Outlined.PushPin,
            null,
        ) {
            actions.onPin(question, !question.pinned)
            onDismiss()
        }
        if (cluster != null) {
            MenuItem(stringResource(Res.string.merge_cluster), Icons.Rounded.AutoAwesome, null) {
                actions.onMergeCluster(cluster)
                onDismiss()
            }
        }
        MenuItem(stringResource(Res.string.hide_question), Icons.Outlined.VisibilityOff, null) {
            actions.onHide(question)
            onDismiss()
        }
        HorizontalDivider(color = Backbench.colors.border)
        MenuItem(stringResource(Res.string.copy_text), Icons.Outlined.ContentCopy, "${shortcutPrefix}C") {
            actions.onCopy(question)
            onDismiss()
        }
    }
}

@Composable
private fun MenuItem(text: String, icon: ImageVector, shortcut: String?, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        trailingIcon = shortcut?.let { { KeyHint(it) } },
        onClick = onClick,
    )
}

@Composable
private fun WallActionButton(text: String, icon: ImageVector, primary: Boolean, onClick: () -> Unit) {
    val palette = Backbench.colors
    TextButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 36.dp),
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.textButtonColors(
            containerColor = if (primary) palette.brandStrong else palette.sunken,
            contentColor = if (primary) palette.onBrand else palette.ink,
        ),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.size(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** The vote count box at the right of a question. */
@Composable
fun VoteBadge(votes: Int, strong: Boolean) {
    val palette = Backbench.colors
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (strong) palette.brandStrong else palette.sunken,
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                Icons.Rounded.ArrowDropUp,
                contentDescription = null,
                tint = if (strong) palette.onBrand else palette.inkMuted,
                modifier = Modifier.size(18.dp),
            )
            Text(
                "$votes",
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = if (strong) palette.onBrand else palette.ink,
            )
        }
    }
}

@Composable
private fun relative(atMillis: Long, nowMillis: Long): String {
    val minutes = TimeText.minutesBetween(atMillis, nowMillis)
    return if (minutes < 1) stringResource(Res.string.just_now) else stringResource(Res.string.minutes_ago, minutes)
}
