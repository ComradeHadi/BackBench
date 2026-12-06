package dev.backbench.ui.lecturer.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.backbench.core.ai.AiMode
import dev.backbench.core.host.AiStatus
import dev.backbench.core.host.HostNetwork
import dev.backbench.ui.components.KeyHint
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.lecturer.state.LecturerDestination
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.ai_mode_basic
import dev.backbench.ui.resources.ai_mode_cloud
import dev.backbench.ui.resources.ai_mode_local
import dev.backbench.ui.resources.ai_mode_local_named
import dev.backbench.ui.resources.ai_working
import dev.backbench.ui.resources.hosting_offline
import dev.backbench.ui.resources.nav_live
import dev.backbench.ui.resources.nav_quizzes
import dev.backbench.ui.resources.nav_sessions
import dev.backbench.ui.resources.nav_settings
import dev.backbench.ui.resources.server_not_running
import dev.backbench.ui.resources.status_no_network
import dev.backbench.ui.resources.status_wifi
import dev.backbench.ui.resources.students_connected
import dev.backbench.ui.theme.Backbench
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private data class RailEntry(
    val destination: LecturerDestination,
    val label: StringResource,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val railEntries = listOf(
    RailEntry(LecturerDestination.Live, Res.string.nav_live, Icons.Rounded.Sensors, Icons.Rounded.Sensors),
    RailEntry(LecturerDestination.Quizzes, Res.string.nav_quizzes, Icons.Outlined.Quiz, Icons.Rounded.Quiz),
    RailEntry(LecturerDestination.Sessions, Res.string.nav_sessions, Icons.Outlined.Folder, Icons.Rounded.Folder),
    RailEntry(LecturerDestination.Settings, Res.string.nav_settings, Icons.Outlined.Settings, Icons.Rounded.Settings),
)

/** The 72 dp navigation rail of the console. */
@Composable
fun LecturerRail(
    current: LecturerDestination,
    onNavigate: (LecturerDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationRail(modifier = modifier.fillMaxHeight(), containerColor = Backbench.colors.canvas) {
        Spacer(Modifier.height(8.dp))
        railEntries.forEach { entry ->
            val selected =
                current == entry.destination ||
                    (entry.destination == LecturerDestination.Sessions && current is LecturerDestination.Summary)
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(entry.destination) },
                icon = { Icon(if (selected) entry.selectedIcon else entry.icon, contentDescription = null) },
                label = { Text(stringResource(entry.label)) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = Backbench.colors.onBrand,
                    selectedTextColor = Backbench.colors.brand,
                    indicatorColor = Backbench.colors.brand,
                    unselectedIconColor = Backbench.colors.inkMuted,
                    unselectedTextColor = Backbench.colors.inkMuted,
                ),
            )
        }
    }
}

/** Status pills of the title bar: hosting, AI mode and connected students. */
@Composable
fun TitleBarPills(network: HostNetwork, ai: AiStatus, connected: Int?) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (network.isRunning) {
            StatusPill(stringResource(Res.string.hosting_offline), tone = PillTone.Positive, dot = true)
        } else {
            StatusPill(stringResource(Res.string.server_not_running), tone = PillTone.Coral, dot = true)
        }
        AiPill(ai)
        if (connected !=
            null
        ) {
            StatusPill(stringResource(Res.string.students_connected, connected), icon = Icons.Rounded.Group)
        }
    }
}

/** The violet pill that says which AI mode is active. */
@Composable
fun AiPill(ai: AiStatus) {
    val text = when {
        ai.busy -> stringResource(Res.string.ai_working)

        ai.mode == AiMode.Local && ai.model != null -> stringResource(
            Res.string.ai_mode_local_named,
            ai.model.orEmpty(),
        )

        ai.mode == AiMode.Local -> stringResource(Res.string.ai_mode_local)

        ai.mode == AiMode.Cloud -> stringResource(Res.string.ai_mode_cloud)

        else -> stringResource(Res.string.ai_mode_basic)
    }
    StatusPill(
        text,
        tone = if (ai.mode ==
            AiMode.Basic
        ) {
            PillTone.Neutral
        } else {
            PillTone.Ai
        },
        icon = Icons.Rounded.AutoAwesome,
    )
}

/** A toolbar button with an icon, a tooltip and its keyboard shortcut. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolbarButton(
    text: String,
    icon: ImageVector,
    shortcut: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    tooltip: String = text,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(if (shortcut != null) "$tooltip  ($shortcut)" else tooltip) } },
        state = rememberTooltipState(),
    ) {
        val content: @Composable RowScope.() -> Unit = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (shortcut != null) {
                Spacer(Modifier.size(8.dp))
                KeyHint(shortcut, dark = primary)
            }
        }
        if (primary) {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier.heightIn(min = 40.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Backbench.colors.brand,
                    contentColor = Backbench.colors.onBrand,
                ),
                content = content,
            )
        } else {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier.heightIn(min = 40.dp),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, Backbench.colors.border),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Backbench.colors.surface,
                    contentColor = Backbench.colors.ink,
                ),
                content = content,
            )
        }
    }
}

/** The bottom status bar: network, participation and autosave. */
@Composable
fun LecturerStatusBar(network: HostNetwork, center: String, trailing: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(color = Backbench.colors.border)
        Row(
            Modifier.fillMaxWidth().background(Backbench.colors.canvas).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val address = network.selected
            val running = address != null && network.port != null
            Icon(
                if (running) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = if (running) Backbench.colors.positive else Backbench.colors.coral,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                if (address != null && network.port != null) {
                    stringResource(Res.string.status_wifi, address.displayName, "${address.ip}:${network.port}")
                } else {
                    stringResource(Res.string.status_no_network)
                },
                style = MaterialTheme.typography.labelMedium,
                color = Backbench.colors.inkMuted,
                maxLines = 1,
            )
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    center,
                    style = MaterialTheme.typography.labelMedium,
                    color = Backbench.colors.inkMuted,
                    maxLines = 1,
                )
            }
            Text(
                trailing,
                style = MaterialTheme.typography.labelMedium,
                color = Backbench.colors.positiveText,
                maxLines = 1,
            )
        }
    }
}

/** A vertical hairline. */
@Composable
fun VerticalHairline(modifier: Modifier = Modifier, color: Color = Backbench.colors.border) {
    Box(modifier.width(1.dp).fillMaxHeight().background(color))
}

/** A small coloured dot. */
@Composable
fun Dot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).background(color, CircleShape))
}
