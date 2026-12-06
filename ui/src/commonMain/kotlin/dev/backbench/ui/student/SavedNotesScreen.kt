package dev.backbench.ui.student

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.backbench.client.store.LostMoment
import dev.backbench.client.store.SavedNote
import dev.backbench.ui.components.BackbenchCard
import dev.backbench.ui.components.EmptyState
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.platform.rememberTextExporter
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.action_back
import dev.backbench.ui.resources.action_cancel
import dev.backbench.ui.resources.action_delete
import dev.backbench.ui.resources.action_save
import dev.backbench.ui.resources.add_note
import dev.backbench.ui.resources.add_note_on
import dev.backbench.ui.resources.export_markdown
import dev.backbench.ui.resources.no_notes_body
import dev.backbench.ui.resources.no_notes_title
import dev.backbench.ui.resources.note_placeholder
import dev.backbench.ui.resources.notes_all
import dev.backbench.ui.resources.notes_lost_moments
import dev.backbench.ui.resources.notes_private
import dev.backbench.ui.resources.private_note
import dev.backbench.ui.resources.private_to_nickname
import dev.backbench.ui.resources.private_to_you
import dev.backbench.ui.resources.saved_notes
import dev.backbench.ui.resources.signal_lost_auto
import dev.backbench.ui.resources.stored_locally
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.util.TimeText
import org.jetbrains.compose.resources.stringResource

private enum class NotesFilter { All, Lost, Notes }

/** A saved item: either an automatic lost moment or a private note. */
private sealed interface SavedItem {
    val atMillis: Long

    data class Lost(val moment: LostMoment) : SavedItem {
        override val atMillis get() = moment.atMillis
    }

    data class Note(val note: SavedNote) : SavedItem {
        override val atMillis get() = note.atMillis
    }
}

/** The student's private space: lost moments saved automatically and personal notes. Never sent anywhere. */
@Composable
fun SavedNotesScreen(
    nickname: String,
    currentTopic: String?,
    lostMoments: List<LostMoment>,
    notes: List<SavedNote>,
    onAddNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by rememberSaveable { mutableStateOf(NotesFilter.All) }
    var composing by rememberSaveable { mutableStateOf(false) }
    val export = rememberTextExporter()
    val title = stringResource(Res.string.saved_notes)
    val items = buildList {
        if (filter != NotesFilter.Notes) addAll(lostMoments.map { SavedItem.Lost(it) })
        if (filter != NotesFilter.Lost) addAll(notes.map { SavedItem.Note(it) })
    }.sortedByDescending { it.atMillis }
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(Res.string.action_back),
                            tint = Backbench.colors.ink,
                        )
                    }
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Backbench.colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { export(title, markdown(title, lostMoments, notes)) }) {
                        Icon(
                            Icons.Rounded.Description,
                            contentDescription = stringResource(Res.string.export_markdown),
                            tint = Backbench.colors.brand,
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = Backbench.colors.positive,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            if (nickname.isBlank()) {
                                stringResource(
                                    Res.string.private_to_you,
                                )
                            } else {
                                stringResource(Res.string.private_to_nickname, nickname)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = Backbench.colors.ink,
                        )
                    }
                    BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.VisibilityOff,
                                contentDescription = null,
                                tint = Backbench.colors.inkMuted,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(
                                stringResource(Res.string.stored_locally),
                                style = MaterialTheme.typography.bodySmall,
                                color = Backbench.colors.inkMuted,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NotesFilter.entries.forEach { option ->
                            val label = when (option) {
                                NotesFilter.All -> stringResource(Res.string.notes_all)

                                NotesFilter.Lost -> stringResource(Res.string.notes_lost_moments) + " " +
                                    lostMoments.size

                                NotesFilter.Notes -> stringResource(Res.string.notes_private) + " " + notes.size
                            }
                            FilterChip(selected = option == filter, onClick = {
                                filter = option
                            }, label = { Text(label) }, shape = CircleShape)
                        }
                    }
                }
            }
            if (items.isEmpty()) {
                item { EmptyState(stringResource(Res.string.no_notes_title), stringResource(Res.string.no_notes_body)) }
            }
            items(items, key = { it.hashCode() }) { item ->
                when (item) {
                    is SavedItem.Lost -> LostMomentCard(item.moment)
                    is SavedItem.Note -> NoteCard(item.note) { onDeleteNote(item.note.id) }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { composing = true },
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            shape = CircleShape,
            containerColor = Backbench.colors.brand,
            contentColor = Backbench.colors.onBrand,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = {
                Text(
                    currentTopic?.takeIf { it.isNotBlank() }?.let { stringResource(Res.string.add_note_on, it) }
                        ?: stringResource(Res.string.add_note),
                    maxLines = 1,
                )
            },
        )
    }
    if (composing) {
        NoteDialog(onSave = {
            onAddNote(it)
            composing = false
        }, onDismiss = { composing = false })
    }
}

@Composable
private fun LostMomentCard(moment: LostMoment) {
    BackbenchCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusPill(stringResource(Res.string.signal_lost_auto), tone = PillTone.Lost, icon = Icons.Rounded.Waves)
            Spacer(Modifier.weight(1f))
            Text(
                TimeText.dateTime(moment.atMillis),
                style = MaterialTheme.typography.labelMedium,
                color = Backbench.colors.inkMuted,
            )
        }
        Spacer(Modifier.size(10.dp))
        Text(
            moment.topic.ifBlank {
                moment.roomCode
            },
            style = MaterialTheme.typography.headlineSmall,
            color = Backbench.colors.ink,
        )
    }
}

@Composable
private fun NoteCard(note: SavedNote, onDelete: () -> Unit) {
    BackbenchCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusPill(stringResource(Res.string.private_note), tone = PillTone.Lost, icon = Icons.Rounded.EditNote)
            Spacer(Modifier.weight(1f))
            Text(
                TimeText.dateTime(note.atMillis),
                style = MaterialTheme.typography.labelMedium,
                color = Backbench.colors.inkMuted,
            )
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = stringResource(Res.string.action_delete),
                    tint = Backbench.colors.inkMuted,
                )
            }
        }
        if (note.topic.isNotBlank()) {
            Text(
                note.topic,
                style = MaterialTheme.typography.headlineSmall,
                color = Backbench.colors.ink,
            )
        }
        Text(note.text, style = MaterialTheme.typography.bodyLarge, color = Backbench.colors.ink)
    }
}

@Composable
private fun NoteDialog(onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.add_note)) },
        text = {
            OutlinedTextField(value = text, onValueChange = {
                text = it
            }, placeholder = { Text(stringResource(Res.string.note_placeholder)) }, minLines = 3)
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(text)
            }, enabled = text.isNotBlank()) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

private fun markdown(title: String, lostMoments: List<LostMoment>, notes: List<SavedNote>): String = buildString {
    appendLine("# $title")
    appendLine()
    lostMoments.forEach { appendLine("- **${TimeText.dateTime(it.atMillis)}** · lost during “${it.topic}”") }
    if (lostMoments.isNotEmpty()) appendLine()
    notes.forEach { note ->
        appendLine("## ${note.topic.ifBlank { note.course }} (${TimeText.dateTime(note.atMillis)})")
        appendLine(note.text)
        appendLine()
    }
}
