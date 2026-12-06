package dev.backbench.ui.student

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.backbench.client.ClientState
import dev.backbench.client.QuestionSuggestions
import dev.backbench.core.model.Question
import dev.backbench.core.rules.QuestionRules
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.action_close
import dev.backbench.ui.resources.already_upvoted
import dev.backbench.ui.resources.ask_body
import dev.backbench.ui.resources.ask_placeholder
import dev.backbench.ui.resources.ask_title
import dev.backbench.ui.resources.char_count
import dev.backbench.ui.resources.looks_similar
import dev.backbench.ui.resources.post_anyway
import dev.backbench.ui.resources.posted_anonymously
import dev.backbench.ui.resources.send_question
import dev.backbench.ui.resources.upvote_instead
import dev.backbench.ui.resources.votes_count
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.SheetShape
import org.jetbrains.compose.resources.stringResource

/**
 * The ask sheet. While the student types, [QuestionSuggestions] compares the draft with the
 * questions already on this device (pure Kotlin TF-IDF, no network) and offers to upvote instead.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskSheet(state: ClientState, onDismiss: () -> Unit, onSend: (String) -> Boolean, onUpvote: (Question) -> Unit) {
    val room = state.room ?: return
    var draft by rememberSaveable { mutableStateOf("") }
    var postAnyway by rememberSaveable { mutableStateOf(false) }
    val suggestions = remember(room.questions) { QuestionSuggestions(room.questions) }
    val suggestion = remember(draft, suggestions) { suggestions.suggest(draft) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SheetShape,
        containerColor = Backbench.colors.raised,
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(
                horizontal = 20.dp,
            ).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.ask_title, room.session.lecturerName),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Backbench.colors.ink,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.action_close),
                        tint = Backbench.colors.inkMuted,
                    )
                }
            }
            Text(
                stringResource(Res.string.ask_body),
                style = MaterialTheme.typography.bodyMedium,
                color = Backbench.colors.inkMuted,
            )
            OutlinedTextField(
                value = draft,
                onValueChange = {
                    draft = it.take(QuestionRules.MAX_LENGTH)
                    postAnyway = false
                },
                placeholder = { Text(stringResource(Res.string.ask_placeholder)) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                shape = MaterialTheme.shapes.large,
                colors = studentFieldColors(),
                supportingText = {
                    Text(
                        stringResource(Res.string.char_count, draft.length, QuestionRules.MAX_LENGTH),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                    )
                },
            )
            AnimatedVisibility(visible = suggestion != null && !postAnyway) {
                suggestion?.let { similar ->
                    SuggestionCard(
                        question = similar,
                        alreadyVoted = state.hasVoted(similar) || state.isMine(similar),
                        onUpvote = {
                            onUpvote(similar)
                            onDismiss()
                        },
                        onPostAnyway = { postAnyway = true },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusPill(
                    stringResource(Res.string.posted_anonymously),
                    tone = PillTone.Positive,
                    icon = Icons.Outlined.Lock,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.weight(0.01f))
                Button(
                    onClick = { if (onSend(draft)) onDismiss() },
                    enabled = QuestionRules.isValid(draft),
                    modifier = Modifier.heightIn(min = 56.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Backbench.colors.brand,
                        contentColor = Backbench.colors.onBrand,
                    ),
                ) {
                    Text(
                        stringResource(Res.string.send_question),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.size(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun SuggestionCard(question: Question, alreadyVoted: Boolean, onUpvote: () -> Unit, onPostAnyway: () -> Unit) {
    val palette = Backbench.colors
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = palette.aiContainer,
        border = BorderStroke(1.dp, palette.aiBorder),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.ai,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    stringResource(Res.string.looks_similar).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.aiText,
                )
            }
            Surface(shape = MaterialTheme.shapes.large, color = palette.surface) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("“${question.text}”", style = MaterialTheme.typography.bodyLarge, color = palette.ink)
                    Text(
                        stringResource(Res.string.votes_count, question.votes),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.lostText,
                    )
                }
            }
            if (alreadyVoted) {
                Text(
                    stringResource(Res.string.already_upvoted),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
            } else {
                PrimaryPillButton(stringResource(Res.string.upvote_instead), Icons.Rounded.ThumbUp, onClick = onUpvote)
            }
            TextButton(onClick = onPostAnyway, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.post_anyway), color = palette.inkMuted)
            }
        }
    }
}
