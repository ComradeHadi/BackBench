package dev.backbench.ui.lecturer.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.QuizQuestion
import dev.backbench.core.rules.QuizScoring
import dev.backbench.ui.components.AiTag
import dev.backbench.ui.components.BackbenchCard
import dev.backbench.ui.components.EmptyState
import dev.backbench.ui.components.Eyebrow
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.SegmentedControl
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.lecturer.components.ToolbarButton
import dev.backbench.ui.lecturer.components.TwoPanes
import dev.backbench.ui.lecturer.state.NotesState
import dev.backbench.ui.lecturer.state.QuizDeckState
import dev.backbench.ui.lecturer.state.QuizMessage
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.action_delete
import dev.backbench.ui.resources.action_done
import dev.backbench.ui.resources.action_edit
import dev.backbench.ui.resources.browse_files
import dev.backbench.ui.resources.correct_answer
import dev.backbench.ui.resources.drop_files
import dev.backbench.ui.resources.drop_formats
import dev.backbench.ui.resources.drop_release
import dev.backbench.ui.resources.explanation_label
import dev.backbench.ui.resources.generate_more
import dev.backbench.ui.resources.generate_questions
import dev.backbench.ui.resources.generated_questions
import dev.backbench.ui.resources.generating
import dev.backbench.ui.resources.generation_empty
import dev.backbench.ui.resources.incorrect
import dev.backbench.ui.resources.launch_quiz_count
import dev.backbench.ui.resources.move_down
import dev.backbench.ui.resources.move_up
import dev.backbench.ui.resources.no_notes_attached
import dev.backbench.ui.resources.no_quiz_body
import dev.backbench.ui.resources.no_quiz_title
import dev.backbench.ui.resources.notes_error
import dev.backbench.ui.resources.notes_excerpt
import dev.backbench.ui.resources.notes_panel
import dev.backbench.ui.resources.notes_words
import dev.backbench.ui.resources.option_label
import dev.backbench.ui.resources.prompt_label
import dev.backbench.ui.resources.question_of
import dev.backbench.ui.resources.quiz_invalid
import dev.backbench.ui.resources.quiz_needs_session
import dev.backbench.ui.resources.ready_count
import dev.backbench.ui.resources.regenerate
import dev.backbench.ui.resources.seconds_value
import dev.backbench.ui.resources.suggested_by_ai
import dev.backbench.ui.resources.suggested_by_basic
import dev.backbench.ui.resources.timer_label
import dev.backbench.ui.resources.write_own
import dev.backbench.ui.resources.written_by_you
import dev.backbench.ui.student.OPTION_LETTERS
import dev.backbench.ui.theme.Backbench
import org.jetbrains.compose.resources.stringResource

/** Commands of the quiz builder. */
class QuizBuilderCommands(
    val onGenerate: () -> Unit,
    val onRegenerate: (QuizQuestion) -> Unit,
    val onUpdate: (QuizQuestion) -> Unit,
    val onDelete: (QuizQuestion) -> Unit,
    val onMove: (QuizQuestion, Int) -> Unit,
    val onAddOwn: () -> Unit,
    val onTimer: (Int) -> Unit,
    val onLaunch: () -> Unit,
    val onBrowse: () -> Unit,
    val onFiles: (List<String>) -> Unit,
)

/**
 * The AI quiz builder: the lecture notes on the left (drop files here), editable generated
 * questions on the right. Every question can be regenerated, edited, reordered or deleted.
 */
@Composable
fun QuizBuilderScreen(
    deck: QuizDeckState,
    notes: NotesState,
    shortcutPrefix: String,
    dropTarget: @Composable Modifier.(onHover: (Boolean) -> Unit, onFiles: (List<String>) -> Unit) -> Modifier,
    commands: QuizBuilderCommands,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        BuilderToolbar(deck, shortcutPrefix, commands)
        TwoPanes(
            left = { NotesPanel(notes, dropTarget, commands) },
            right = { QuestionsPanel(deck, commands) },
            initialLeft = 460.dp,
        )
    }
}

@Composable
private fun BuilderToolbar(deck: QuizDeckState, shortcutPrefix: String, commands: QuizBuilderCommands) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ToolbarButton(
            text = stringResource(
                if (deck.generatingBatch) {
                    Res.string.generating
                } else if (deck.questions.isEmpty()) {
                    Res.string.generate_questions
                } else {
                    Res.string.generate_more
                },
            ),
            icon = Icons.Rounded.AutoAwesome,
            shortcut = "${shortcutPrefix}G",
            onClick = commands.onGenerate,
            enabled = !deck.generatingBatch,
        )
        ToolbarButton(stringResource(Res.string.write_own), Icons.Outlined.Edit, null, commands.onAddOwn)
        Spacer(Modifier.size(8.dp))
        Text(
            stringResource(Res.string.timer_label).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = Backbench.colors.inkMuted,
        )
        SegmentedControl(
            options = QuizDeckState.TIMER_OPTIONS,
            selected = deck.timerSeconds,
            label = { stringResource(Res.string.seconds_value, it) },
            onSelect = commands.onTimer,
        )
        Spacer(Modifier.weight(1f))
        deck.message?.let { message ->
            StatusPill(
                stringResource(
                    when (message) {
                        QuizMessage.NothingGenerated -> Res.string.generation_empty
                        QuizMessage.Invalid -> Res.string.quiz_invalid
                        QuizMessage.NeedsSession -> Res.string.quiz_needs_session
                    },
                ),
                tone = PillTone.Coral,
            )
        }
        ToolbarButton(
            text = stringResource(Res.string.launch_quiz_count, deck.questions.size),
            icon = Icons.Rounded.CheckCircle,
            shortcut = "$shortcutPrefix↵",
            onClick = commands.onLaunch,
            primary = true,
            enabled = deck.questions.isNotEmpty(),
        )
    }
}

@Composable
private fun NotesPanel(
    notes: NotesState,
    dropTarget: @Composable Modifier.(onHover: (Boolean) -> Unit, onFiles: (List<String>) -> Unit) -> Modifier,
    commands: QuizBuilderCommands,
) {
    var hovering by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = Backbench.colors.ink)
            Spacer(Modifier.size(10.dp))
            Text(
                (notes as? NotesState.Loaded)?.notes?.name ?: stringResource(Res.string.notes_panel),
                style = MaterialTheme.typography.titleMedium,
                color = Backbench.colors.ink,
            )
        }
        when (notes) {
            NotesState.None -> Text(
                stringResource(Res.string.no_notes_attached),
                style = MaterialTheme.typography.bodyMedium,
                color = Backbench.colors.inkMuted,
            )

            NotesState.Loading -> CircularProgressIndicator(Modifier.size(24.dp), color = Backbench.colors.brand)

            is NotesState.Failed -> Text(
                stringResource(Res.string.notes_error, notes.reason),
                style = MaterialTheme.typography.bodyMedium,
                color = Backbench.colors.coralText,
            )

            is NotesState.Loaded -> BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                Row {
                    Eyebrow(stringResource(Res.string.notes_excerpt), modifier = Modifier.weight(1f))
                    Text(
                        stringResource(Res.string.notes_words, notes.notes.text.split(WHITESPACE).size),
                        style = MaterialTheme.typography.labelMedium,
                        color = Backbench.colors.inkMuted,
                    )
                }
                Spacer(Modifier.size(10.dp))
                Text(
                    notes.notes.text.take(EXCERPT_CHARS),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Backbench.colors.ink,
                )
            }
        }
        val palette = Backbench.colors
        Column(
            Modifier
                .fillMaxWidth()
                .dropTarget({ hovering = it }, commands.onFiles)
                .background(if (hovering) palette.brandContainer else palette.surface, RoundedCornerShape(16.dp))
                .drawBehind {
                    drawRoundRect(
                        color = palette.brand,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                        ),
                        cornerRadius = CornerRadius(16.dp.toPx()),
                    )
                }
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = palette.brand)
                Spacer(Modifier.size(10.dp))
                Text(
                    stringResource(Res.string.drop_files),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    modifier = Modifier.weight(1f),
                )
                if (hovering) StatusPill(stringResource(Res.string.drop_release), tone = PillTone.Brand)
            }
            Text(
                stringResource(Res.string.drop_formats),
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
            )
            TextButton(onClick = commands.onBrowse) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(Res.string.browse_files))
            }
        }
    }
}

@Composable
private fun QuestionsPanel(deck: QuizDeckState, commands: QuizBuilderCommands) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.generated_questions),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Backbench.colors.ink,
                )
                Spacer(Modifier.size(10.dp))
                val ready = deck.questions.count { QuizScoring.validate(it).isEmpty() }
                StatusPill(stringResource(Res.string.ready_count, ready), tone = PillTone.Positive)
                if (deck.generatingBatch) {
                    Spacer(Modifier.size(10.dp))
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Backbench.colors.ai)
                }
            }
        }
        if (deck.questions.isEmpty() && !deck.generatingBatch) {
            item { EmptyState(stringResource(Res.string.no_quiz_title), stringResource(Res.string.no_quiz_body)) }
        }
        itemsIndexed(deck.questions, key = { _, question -> question.id.value }) { index, question ->
            QuestionEditorCard(
                question = question,
                index = index,
                total = deck.questions.size,
                regenerating = question.id.value in deck.generating,
                commands = commands,
            )
        }
    }
}

@Composable
private fun QuestionEditorCard(
    question: QuizQuestion,
    index: Int,
    total: Int,
    regenerating: Boolean,
    commands: QuizBuilderCommands,
) {
    val invalid = QuizScoring.validate(question).isNotEmpty()
    var editing by rememberSaveable(question.id.value) {
        mutableStateOf(invalid && question.origin == ContentOrigin.Human)
    }
    val palette = Backbench.colors
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = MaterialTheme.shapes.large,
        color = palette.surface,
        border = BorderStroke(1.dp, if (invalid) palette.coral else palette.border),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            if (index == 0) Box(Modifier.width(4.dp).fillMaxHeight().background(palette.brandStrong))
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OriginTag(question.origin)
                    Spacer(Modifier.size(10.dp))
                    Text(
                        stringResource(Res.string.question_of, index + 1, total),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.inkMuted,
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { commands.onMove(question, -1) }, enabled = index > 0) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = stringResource(Res.string.move_up))
                    }
                    IconButton(onClick = { commands.onMove(question, 1) }, enabled = index < total - 1) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = stringResource(Res.string.move_down))
                    }
                }
                if (editing) QuestionEditor(question, commands.onUpdate) else QuestionPreview(question)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = { commands.onRegenerate(question) }, enabled = !regenerating) {
                        if (regenerating) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(Res.string.regenerate))
                    }
                    TextButton(onClick = { editing = !editing }) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(if (editing) Res.string.action_done else Res.string.action_edit))
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { commands.onDelete(question) }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = palette.coralText,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(Res.string.action_delete), color = palette.coralText)
                    }
                }
            }
        }
    }
}

@Composable
private fun OriginTag(origin: ContentOrigin) {
    when (origin) {
        ContentOrigin.Ai -> AiTag(stringResource(Res.string.suggested_by_ai))
        ContentOrigin.Heuristic -> AiTag(stringResource(Res.string.suggested_by_basic))
        ContentOrigin.Human -> StatusPill(stringResource(Res.string.written_by_you), tone = PillTone.Brand)
    }
}

@Composable
private fun QuestionPreview(question: QuizQuestion) {
    val palette = Backbench.colors
    Eyebrow(stringResource(Res.string.prompt_label))
    Text(question.prompt, style = MaterialTheme.typography.headlineSmall, color = palette.ink)
    question.options.forEachIndexed { index, option ->
        val correct = index == question.correctIndex
        Row(
            Modifier
                .fillMaxWidth()
                .background(if (correct) palette.positiveContainer else palette.sunken, MaterialTheme.shapes.medium)
                .then(if (correct) Modifier.border(1.dp, palette.positive, MaterialTheme.shapes.medium) else Modifier)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(24.dp).background(if (correct) palette.brandStrong else palette.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    OPTION_LETTERS[index],
                    style = MaterialTheme.typography.labelMedium,
                    color = if (correct) palette.onBrand else palette.ink,
                )
            }
            Spacer(Modifier.size(12.dp))
            Text(
                option,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.ink,
                modifier = Modifier.weight(1f),
            )
            if (correct) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = palette.positive,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.size(4.dp))
                Text(
                    stringResource(Res.string.correct_answer),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.positiveText,
                )
            } else {
                Text(
                    stringResource(Res.string.incorrect),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkFaint,
                )
            }
        }
    }
    if (question.explanation.isNotBlank()) {
        Column(Modifier.fillMaxWidth().background(palette.sunken, MaterialTheme.shapes.medium).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.size(6.dp))
                Eyebrow(stringResource(Res.string.explanation_label))
            }
            Spacer(Modifier.size(6.dp))
            Text(question.explanation, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
        }
    }
}

@Composable
private fun QuestionEditor(question: QuizQuestion, onUpdate: (QuizQuestion) -> Unit) {
    OutlinedTextField(
        value = question.prompt,
        onValueChange = { onUpdate(question.copy(prompt = it)) },
        label = { Text(stringResource(Res.string.prompt_label)) },
        modifier = Modifier.fillMaxWidth(),
    )
    question.options.forEachIndexed { index, option ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = index == question.correctIndex, onClick = {
                onUpdate(question.copy(correctIndex = index))
            })
            OutlinedTextField(
                value = option,
                onValueChange = { value ->
                    onUpdate(
                        question.copy(
                            options = question.options.toMutableList().also {
                                it[index] =
                                    value
                            },
                        ),
                    )
                },
                label = { Text(stringResource(Res.string.option_label, OPTION_LETTERS[index])) },
                singleLine = true,
                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
            )
        }
    }
    OutlinedTextField(
        value = question.explanation,
        onValueChange = { onUpdate(question.copy(explanation = it)) },
        label = { Text(stringResource(Res.string.explanation_label)) },
        modifier = Modifier.fillMaxWidth(),
    )
}

private val WHITESPACE = Regex("\\s+")
private const val EXCERPT_CHARS = 1_600
