package dev.backbench.ui.lecturer.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.backbench.core.host.HostNetwork
import dev.backbench.core.host.HostSettings
import dev.backbench.core.host.SessionRecord
import dev.backbench.core.rules.LostMeter
import dev.backbench.core.rules.RoomCode
import dev.backbench.ui.components.BackbenchCard
import dev.backbench.ui.components.ChartMarker
import dev.backbench.ui.components.EmptyState
import dev.backbench.ui.components.LostTimelineChart
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.lecturer.state.NotesState
import dev.backbench.ui.lecturer.state.SetupForm
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.attach_notes
import dev.backbench.ui.resources.calm_label
import dev.backbench.ui.resources.class_artifacts
import dev.backbench.ui.resources.configure_session
import dev.backbench.ui.resources.configure_subtitle
import dev.backbench.ui.resources.course_offering
import dev.backbench.ui.resources.course_placeholder
import dev.backbench.ui.resources.first_topic
import dev.backbench.ui.resources.first_topic_placeholder
import dev.backbench.ui.resources.greeting
import dev.backbench.ui.resources.greeting_afternoon
import dev.backbench.ui.resources.greeting_default_name
import dev.backbench.ui.resources.greeting_evening
import dev.backbench.ui.resources.greeting_morning
import dev.backbench.ui.resources.interaction_protocol
import dev.backbench.ui.resources.join_as_student
import dev.backbench.ui.resources.lecturer_name
import dev.backbench.ui.resources.lecturer_placeholder
import dev.backbench.ui.resources.lesson_presets
import dev.backbench.ui.resources.local_wifi_active
import dev.backbench.ui.resources.network_active
import dev.backbench.ui.resources.network_address
import dev.backbench.ui.resources.network_inactive
import dev.backbench.ui.resources.network_interface
import dev.backbench.ui.resources.network_internet
import dev.backbench.ui.resources.network_not_needed
import dev.backbench.ui.resources.network_port
import dev.backbench.ui.resources.network_readiness
import dev.backbench.ui.resources.no_sessions_body
import dev.backbench.ui.resources.no_sessions_title
import dev.backbench.ui.resources.notes_attached
import dev.backbench.ui.resources.notes_error
import dev.backbench.ui.resources.notes_pages
import dev.backbench.ui.resources.notes_used_for_quiz
import dev.backbench.ui.resources.peak_label
import dev.backbench.ui.resources.port_label
import dev.backbench.ui.resources.preset_socratic
import dev.backbench.ui.resources.preset_socratic_body
import dev.backbench.ui.resources.preset_standard
import dev.backbench.ui.resources.preset_standard_body
import dev.backbench.ui.resources.preset_walkthrough
import dev.backbench.ui.resources.preset_walkthrough_body
import dev.backbench.ui.resources.projector_hint
import dev.backbench.ui.resources.randomize_code
import dev.backbench.ui.resources.recent_sessions
import dev.backbench.ui.resources.remove_notes
import dev.backbench.ui.resources.return_to_live
import dev.backbench.ui.resources.room_code_label
import dev.backbench.ui.resources.session_card_meta
import dev.backbench.ui.resources.session_running
import dev.backbench.ui.resources.session_title
import dev.backbench.ui.resources.session_title_placeholder
import dev.backbench.ui.resources.start_session
import dev.backbench.ui.resources.start_subtitle
import dev.backbench.ui.resources.status_no_network
import dev.backbench.ui.resources.toggle_anonymous
import dev.backbench.ui.resources.toggle_anonymous_body
import dev.backbench.ui.resources.toggle_grouping
import dev.backbench.ui.resources.toggle_grouping_body
import dev.backbench.ui.resources.toggle_lost
import dev.backbench.ui.resources.toggle_lost_body
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.util.TimeText
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Commands of the start screen. */
class StartCommands(
    val onForm: ((SetupForm) -> SetupForm) -> Unit,
    val onRandomizeCode: () -> Unit,
    val onAttachNotes: () -> Unit,
    val onClearNotes: () -> Unit,
    val onSettings: ((HostSettings) -> HostSettings) -> Unit,
    val onStart: () -> Unit,
    val onReturnToLive: () -> Unit,
    val onOpenSession: (SessionRecord) -> Unit,
    val onJoinAsStudent: () -> Unit,
)

/** The start screen: configure today's session, check the network, and browse past sessions. */
@Composable
fun StartSessionScreen(
    form: SetupForm,
    notes: NotesState,
    settings: HostSettings,
    network: HostNetwork,
    sessions: List<SessionRecord>,
    liveTitle: String?,
    nowMillis: Long,
    commands: StartCommands,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Header(form, network, nowMillis)
            if (liveTitle != null) {
                Surface(shape = MaterialTheme.shapes.large, color = Backbench.colors.brandContainer) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.session_running, liveTitle),
                            style = MaterialTheme.typography.titleSmall,
                            color = Backbench.colors.onBrandContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = commands.onReturnToLive, shape = MaterialTheme.shapes.medium) {
                            Text(stringResource(Res.string.return_to_live))
                        }
                    }
                }
            }
            ConfigureCard(form, notes, settings, network, liveTitle == null, commands)
            RecentSessions(sessions, commands.onOpenSession)
        }
        Column(
            Modifier.width(
                380.dp,
            ).fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 32.dp).padding(end = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            NetworkCard(network)
            PresetsCard(commands.onSettings)
            TextButton(onClick = commands.onJoinAsStudent) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(Res.string.join_as_student))
            }
        }
    }
}

@Composable
private fun Header(form: SetupForm, network: HostNetwork, nowMillis: Long) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val address = network.selected
        if (address != null) {
            StatusPill(
                stringResource(Res.string.local_wifi_active, address.displayName),
                tone = PillTone.Positive,
                dot = true,
            )
        } else {
            StatusPill(stringResource(Res.string.status_no_network), tone = PillTone.Coral, dot = true)
        }
        val part = when (TimeText.hour(nowMillis)) {
            in MORNING -> stringResource(Res.string.greeting_morning)
            in AFTERNOON -> stringResource(Res.string.greeting_afternoon)
            else -> stringResource(Res.string.greeting_evening)
        }
        Text(
            stringResource(
                Res.string.greeting,
                part,
                form.lecturerName.ifBlank {
                    stringResource(Res.string.greeting_default_name)
                },
            ),
            style = MaterialTheme.typography.displaySmall,
            color = Backbench.colors.ink,
        )
        Text(
            stringResource(Res.string.start_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = Backbench.colors.inkMuted,
        )
    }
}

@Composable
private fun ConfigureCard(
    form: SetupForm,
    notes: NotesState,
    settings: HostSettings,
    network: HostNetwork,
    canStart: Boolean,
    commands: StartCommands,
) {
    BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.configure_session),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Backbench.colors.ink,
                )
                Text(
                    stringResource(Res.string.configure_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Backbench.colors.inkMuted,
                )
            }
            network.port?.let { StatusPill(stringResource(Res.string.port_label, it)) }
        }
        HorizontalDivider(Modifier.padding(vertical = 18.dp), color = Backbench.colors.border)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Field(
                stringResource(Res.string.course_offering),
                form.course,
                stringResource(Res.string.course_placeholder),
                Modifier.weight(1f),
            ) { value ->
                commands.onForm { it.copy(course = value) }
            }
            Field(
                stringResource(Res.string.lecturer_name),
                form.lecturerName,
                stringResource(Res.string.lecturer_placeholder),
                Modifier.weight(1f),
            ) { value ->
                commands.onForm { it.copy(lecturerName = value) }
            }
        }
        Spacer(Modifier.size(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
            Field(
                stringResource(Res.string.session_title),
                form.title,
                stringResource(Res.string.session_title_placeholder),
                Modifier.weight(1f),
            ) { value ->
                commands.onForm { it.copy(title = value) }
            }
            RoomCodeBox(form.roomCode, commands.onRandomizeCode)
        }
        Spacer(Modifier.size(14.dp))
        Field(
            stringResource(Res.string.first_topic),
            form.topic,
            stringResource(Res.string.first_topic_placeholder),
            Modifier.fillMaxWidth(),
        ) { value ->
            commands.onForm { it.copy(topic = value) }
        }
        Spacer(Modifier.size(18.dp))
        NotesRow(notes, commands)
        Spacer(Modifier.size(18.dp))
        Text(
            stringResource(Res.string.interaction_protocol),
            style = MaterialTheme.typography.titleSmall,
            color = Backbench.colors.ink,
        )
        Spacer(Modifier.size(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToggleTile(
                stringResource(Res.string.toggle_anonymous),
                stringResource(Res.string.toggle_anonymous_body),
                settings.anonymousQuestions,
                Modifier.weight(1f),
                enabled = false,
            ) {
            }
            ToggleTile(
                stringResource(Res.string.toggle_lost),
                stringResource(Res.string.toggle_lost_body),
                settings.lostMeter,
                Modifier.weight(1f),
            ) { value ->
                commands.onSettings { it.copy(lostMeter = value) }
            }
            ToggleTile(
                stringResource(Res.string.toggle_grouping),
                stringResource(Res.string.toggle_grouping_body),
                settings.aiGrouping,
                Modifier.weight(1f),
            ) { value ->
                commands.onSettings { it.copy(aiGrouping = value) }
            }
        }
        Spacer(Modifier.size(20.dp))
        Button(
            onClick = commands.onStart,
            enabled = canStart && form.course.isNotBlank() && form.title.isNotBlank() && network.isRunning,
            modifier = Modifier.heightIn(min = 52.dp),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = Backbench.colors.brand,
                contentColor = Backbench.colors.onBrand,
            ),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text(stringResource(Res.string.start_session), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun Field(label: String, value: String, placeholder: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
    )
}

@Composable
private fun RoomCodeBox(code: String, onRandomize: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = Backbench.colors.sunken,
        border = BorderStroke(1.dp, Backbench.colors.border),
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = Backbench.colors.inkMuted)
            Spacer(Modifier.size(10.dp))
            Column {
                Text(
                    stringResource(Res.string.room_code_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = Backbench.colors.inkMuted,
                )
                Text(
                    RoomCode.format(code),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                    ),
                    color = Backbench.colors.brand,
                )
            }
            IconButton(onClick = onRandomize) {
                Icon(Icons.Rounded.Refresh, contentDescription = stringResource(Res.string.randomize_code))
            }
        }
    }
}

@Composable
private fun NotesRow(notes: NotesState, commands: StartCommands) {
    Text(
        stringResource(Res.string.class_artifacts),
        style = MaterialTheme.typography.titleSmall,
        color = Backbench.colors.ink,
    )
    Spacer(Modifier.size(8.dp))
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = Backbench.colors.sunken,
        border = BorderStroke(1.dp, Backbench.colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Description, contentDescription = null, tint = Backbench.colors.inkMuted)
            Spacer(Modifier.size(12.dp))
            when (notes) {
                is NotesState.Loaded -> {
                    Column(Modifier.weight(1f)) {
                        Text(
                            notes.notes.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = Backbench.colors.ink,
                        )
                        Text(
                            stringResource(
                                Res.string.notes_attached,
                                sizeLabel(notes.notes.sizeBytes),
                                pluralStringResource(Res.plurals.notes_pages, notes.notes.pages, notes.notes.pages),
                                stringResource(Res.string.notes_used_for_quiz),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Backbench.colors.inkMuted,
                        )
                    }
                    IconButton(onClick = commands.onClearNotes) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.remove_notes))
                    }
                }

                NotesState.Loading -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)

                is NotesState.Failed -> Text(
                    stringResource(Res.string.notes_error, notes.reason),
                    color = Backbench.colors.coralText,
                    modifier = Modifier.weight(1f),
                )

                NotesState.None -> Spacer(Modifier.weight(1f))
            }
            if (notes !is NotesState.Loaded) {
                OutlinedButton(onClick = commands.onAttachNotes, shape = MaterialTheme.shapes.medium) {
                    Text(stringResource(Res.string.attach_notes))
                }
            }
        }
    }
}

private fun sizeLabel(bytes: Long): String = when {
    bytes >= MEGABYTE -> "${(bytes * TENTHS / MEGABYTE) / TENTHS.toDouble()} MB"
    else -> "${(bytes / KILOBYTE).coerceAtLeast(1)} KB"
}

@Composable
private fun ToggleTile(
    title: String,
    body: String,
    checked: Boolean,
    modifier: Modifier,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = Backbench.colors.sunken,
        border = BorderStroke(1.dp, Backbench.colors.border),
    ) {
        Row(Modifier.padding(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Backbench.colors.ink)
                Text(body, style = MaterialTheme.typography.bodySmall, color = Backbench.colors.inkMuted)
            }
            Checkbox(checked = checked, onCheckedChange = onChange, enabled = enabled)
        }
    }
}

@Composable
private fun RecentSessions(sessions: List<SessionRecord>, onOpen: (SessionRecord) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.History, contentDescription = null, tint = Backbench.colors.ink)
            Spacer(Modifier.size(8.dp))
            Text(
                stringResource(Res.string.recent_sessions),
                style = MaterialTheme.typography.headlineSmall,
                color = Backbench.colors.ink,
            )
        }
        if (sessions.isEmpty()) {
            EmptyState(stringResource(Res.string.no_sessions_title), stringResource(Res.string.no_sessions_body))
        }
        sessions.chunked(SESSION_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { record -> SessionCard(record, Modifier.weight(1f)) { onOpen(record) } }
                repeat(SESSION_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SessionCard(record: SessionRecord, modifier: Modifier, onClick: () -> Unit) {
    val state = record.state
    val peak = state.lostSamples.maxOfOrNull { it.percent } ?: 0
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = Backbench.colors.surface,
        border = BorderStroke(1.dp, Backbench.colors.border),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    TimeText.dateTime(state.session.startedAtMillis),
                    style = MaterialTheme.typography.labelMedium,
                    color = Backbench.colors.inkMuted,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(state.session.course.substringBefore('·').trim())
            }
            Text(
                state.session.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MaterialTheme.typography.headlineSmall.fontFamily,
                ),
                color = Backbench.colors.ink,
            )
            Text(
                stringResource(Res.string.session_card_meta, state.members.size, state.questions.count { !it.hidden }),
                style = MaterialTheme.typography.bodySmall,
                color = Backbench.colors.inkMuted,
            )
            Surface(shape = MaterialTheme.shapes.medium, color = Backbench.colors.sunken) {
                Column(Modifier.padding(10.dp)) {
                    Row {
                        Text(
                            stringResource(
                                if (peak >=
                                    LostMeter.FRICTION_PERCENT
                                ) {
                                    Res.string.peak_label
                                } else {
                                    Res.string.calm_label
                                },
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = Backbench.colors.inkMuted,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "$peak%",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (peak >=
                                LostMeter.HIGH_FRICTION_PERCENT
                            ) {
                                Backbench.colors.coralText
                            } else {
                                Backbench.colors.lostText
                            },
                        )
                    }
                    if (state.lostSamples.size >= 2) {
                        LostTimelineChart(
                            samples = state.lostSamples,
                            startMillis = state.session.startedAtMillis,
                            endMillis = state.lostSamples.last().atMillis,
                            description = state.session.title,
                            height = 40.dp,
                            markers = emptyList<ChartMarker>(),
                            lineColor = Backbench.colors.inkMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkCard(network: HostNetwork) {
    BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Wifi, contentDescription = null, tint = Backbench.colors.ink)
            Spacer(Modifier.size(10.dp))
            Text(
                stringResource(Res.string.network_readiness),
                style = MaterialTheme.typography.titleMedium,
                color = Backbench.colors.ink,
                modifier = Modifier.weight(1f),
            )
            if (network.isRunning) {
                StatusPill(stringResource(Res.string.network_active), tone = PillTone.Positive)
            } else {
                StatusPill(stringResource(Res.string.network_inactive), tone = PillTone.Coral)
            }
        }
        Spacer(Modifier.size(14.dp))
        Surface(shape = MaterialTheme.shapes.medium, color = Backbench.colors.sunken) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow(stringResource(Res.string.network_interface), network.selected?.displayName ?: "—")
                InfoRow(stringResource(Res.string.network_address), network.selected?.ip ?: "—")
                InfoRow(stringResource(Res.string.network_port), network.port?.toString() ?: "—")
                InfoRow(
                    stringResource(Res.string.network_internet),
                    stringResource(Res.string.network_not_needed),
                    highlight = true,
                )
            }
        }
        Spacer(Modifier.size(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = Backbench.colors.inkMuted)
            Spacer(Modifier.size(10.dp))
            Text(
                stringResource(Res.string.projector_hint),
                style = MaterialTheme.typography.bodySmall,
                color = Backbench.colors.inkMuted,
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, highlight: Boolean = false) {
    Row {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = Backbench.colors.inkMuted,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            color = if (highlight) Backbench.colors.positiveText else Backbench.colors.ink,
        )
    }
}

@Composable
private fun PresetsCard(onSettings: ((HostSettings) -> HostSettings) -> Unit) {
    BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AutoStories, contentDescription = null, tint = Backbench.colors.brand)
            Spacer(Modifier.size(10.dp))
            Text(
                stringResource(Res.string.lesson_presets),
                style = MaterialTheme.typography.headlineSmall,
                color = Backbench.colors.ink,
            )
        }
        Spacer(Modifier.size(12.dp))
        Preset(stringResource(Res.string.preset_standard), stringResource(Res.string.preset_standard_body)) {
            onSettings { it.copy(lostMeter = true, aiGrouping = true) }
        }
        Preset(stringResource(Res.string.preset_socratic), stringResource(Res.string.preset_socratic_body)) {
            onSettings { it.copy(lostMeter = false, aiGrouping = true) }
        }
        Preset(stringResource(Res.string.preset_walkthrough), stringResource(Res.string.preset_walkthrough_body)) {
            onSettings { it.copy(lostMeter = true, aiGrouping = false) }
        }
    }
}

@Composable
private fun Preset(title: String, body: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = Backbench.colors.sunken,
        border = BorderStroke(1.dp, Backbench.colors.border),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Backbench.colors.ink)
                Text(body, style = MaterialTheme.typography.bodySmall, color = Backbench.colors.inkMuted)
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Backbench.colors.inkMuted,
            )
        }
    }
}

private val MORNING = 5..11
private val AFTERNOON = 12..17
private const val SESSION_COLUMNS = 3
private const val MEGABYTE = 1_048_576L
private const val KILOBYTE = 1_024L
private const val TENTHS = 10L
