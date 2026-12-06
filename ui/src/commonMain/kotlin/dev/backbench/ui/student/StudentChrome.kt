package dev.backbench.ui.student

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.backbench.client.ClientState
import dev.backbench.client.ConnectionStatus
import dev.backbench.core.protocol.RejectReason
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.anonymous
import dev.backbench.ui.resources.app_name
import dev.backbench.ui.resources.connected_to
import dev.backbench.ui.resources.connecting
import dev.backbench.ui.resources.profile
import dev.backbench.ui.resources.reconnecting
import dev.backbench.ui.resources.reconnecting_pending
import dev.backbench.ui.resources.rejected_generic
import dev.backbench.ui.resources.rejected_protocol
import dev.backbench.ui.resources.rejected_unknown_room
import dev.backbench.ui.resources.tab_class
import dev.backbench.ui.resources.tab_questions
import dev.backbench.ui.resources.tab_recap
import dev.backbench.ui.theme.Backbench
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The three student tabs. */
enum class StudentTab(val label: StringResource, val icon: ImageVector, val selectedIcon: ImageVector) {
    Class(Res.string.tab_class, Icons.Outlined.School, Icons.Rounded.School),
    Questions(Res.string.tab_questions, Icons.Outlined.Forum, Icons.Rounded.Forum),
    Recap(Res.string.tab_recap, Icons.Rounded.AutoAwesome, Icons.Rounded.AutoAwesome),
}

/** App bar: the wordmark, the anonymity chip, the private-space button and the connection pill. */
@Composable
fun StudentTopBar(state: ClientState, onProfile: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = Backbench.colors.ink,
                modifier = Modifier.weight(1f),
            )
            StatusPill(stringResource(Res.string.anonymous), icon = Icons.Outlined.Lock)
            Spacer(Modifier.size(8.dp))
            FilledIconButton(
                onClick = onProfile,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Backbench.colors.brand,
                    contentColor = Backbench.colors.onBrand,
                ),
            ) {
                Icon(Icons.Outlined.Person, contentDescription = stringResource(Res.string.profile))
            }
        }
        ConnectionPill(state)
    }
}

/** "● Connected to Prof Osman's laptop", or the reconnecting/rejected state. Text always accompanies the colour. */
@Composable
fun ConnectionPill(state: ClientState) {
    val pending = state.outbox.count { it.roomCode == state.target?.roomCode }
    val (text, tone) = when (val connection = state.connection) {
        ConnectionStatus.Connected -> stringResource(
            Res.string.connected_to,
            state.room?.session?.lecturerName.orEmpty(),
        ) to
            PillTone.Positive

        ConnectionStatus.Connecting, ConnectionStatus.Idle -> stringResource(Res.string.connecting) to PillTone.Neutral

        is ConnectionStatus.Reconnecting ->
            (
                if (pending >
                    0
                ) {
                    stringResource(Res.string.reconnecting_pending, pending)
                } else {
                    stringResource(Res.string.reconnecting)
                }
                ) to
                PillTone.Lost

        is ConnectionStatus.Rejected -> rejectionText(connection.reason) to PillTone.Coral
    }
    StatusPill(text, tone = tone, dot = true)
}

@Composable
private fun rejectionText(reason: RejectReason): String = when (reason) {
    RejectReason.UnknownRoom, RejectReason.SessionEnded -> stringResource(Res.string.rejected_unknown_room)
    RejectReason.ProtocolMismatch -> stringResource(Res.string.rejected_protocol)
    RejectReason.QuestionsPaused, RejectReason.Invalid -> stringResource(Res.string.rejected_generic)
}

/** The bottom navigation bar with a subtle chalk-green indicator. */
@Composable
fun StudentNavigationBar(selected: StudentTab, onSelect: (StudentTab) -> Unit) {
    NavigationBar(containerColor = Backbench.colors.canvas, tonalElevation = 0.dp) {
        StudentTab.entries.forEach { tab ->
            val active = tab == selected
            val color by animateColorAsState(
                if (active) Backbench.colors.brand else Backbench.colors.inkMuted,
                label = "tab",
            )
            NavigationBarItem(
                selected = active,
                onClick = { onSelect(tab) },
                icon = { Icon(if (active) tab.selectedIcon else tab.icon, contentDescription = null, tint = color) },
                label = {
                    Text(stringResource(tab.label), maxLines = 1, overflow = TextOverflow.Ellipsis, color = color)
                },
                colors = NavigationBarItemDefaults.colors(indicatorColor = Backbench.colors.brandContainer),
            )
        }
    }
}

/** A small round icon container used in list rows. */
@Composable
fun IconBadge(icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp).background(tint.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}
