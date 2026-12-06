package dev.backbench.ui.lecturer.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.backbench.core.host.AiPreference
import dev.backbench.core.host.AiStatus
import dev.backbench.core.host.CloudProvider
import dev.backbench.core.host.HostNetwork
import dev.backbench.core.host.HostSettings
import dev.backbench.core.host.ThemePreference
import dev.backbench.ui.components.BackbenchCard
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.SegmentedControl
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.lecturer.components.AiPill
import dev.backbench.ui.lecturer.state.QuizDeckState
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.ai_auto
import dev.backbench.ui.resources.ai_basic
import dev.backbench.ui.resources.ai_check_again
import dev.backbench.ui.resources.ai_cloud
import dev.backbench.ui.resources.ai_fallback
import dev.backbench.ui.resources.ai_local
import dev.backbench.ui.resources.api_key
import dev.backbench.ui.resources.api_key_missing
import dev.backbench.ui.resources.api_key_remove
import dev.backbench.ui.resources.api_key_save
import dev.backbench.ui.resources.api_key_stored
import dev.backbench.ui.resources.cloud_model
import dev.backbench.ui.resources.cloud_provider
import dev.backbench.ui.resources.course_offering
import dev.backbench.ui.resources.default_quiz_timer
import dev.backbench.ui.resources.lecturer_name
import dev.backbench.ui.resources.ollama_model
import dev.backbench.ui.resources.ollama_url
import dev.backbench.ui.resources.provider_anthropic
import dev.backbench.ui.resources.provider_openai
import dev.backbench.ui.resources.refresh_interfaces
import dev.backbench.ui.resources.seconds_value
import dev.backbench.ui.resources.settings
import dev.backbench.ui.resources.settings_ai
import dev.backbench.ui.resources.settings_ai_body
import dev.backbench.ui.resources.settings_appearance
import dev.backbench.ui.resources.settings_defaults
import dev.backbench.ui.resources.settings_network
import dev.backbench.ui.resources.settings_network_body
import dev.backbench.ui.resources.settings_port
import dev.backbench.ui.resources.status_no_network
import dev.backbench.ui.resources.theme_dark
import dev.backbench.ui.resources.theme_light
import dev.backbench.ui.resources.theme_system
import dev.backbench.ui.theme.Backbench
import org.jetbrains.compose.resources.stringResource

/** Commands of the settings screen. */
class SettingsCommands(
    val onUpdate: ((HostSettings) -> HostSettings) -> Unit,
    val onSaveKey: (String?) -> Unit,
    val onRefreshAi: () -> Unit,
    val onRefreshNetwork: () -> Unit,
    val onSelectAddress: (String) -> Unit,
)

/** Desktop settings: AI mode, network, session defaults and appearance. */
@Composable
fun SettingsScreen(
    settings: HostSettings,
    hasCloudKey: Boolean,
    ai: AiStatus,
    network: HostNetwork,
    commands: SettingsCommands,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp).widthIn(max = 860.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            stringResource(Res.string.settings),
            style = MaterialTheme.typography.displaySmall,
            color = Backbench.colors.ink,
        )
        AiSection(settings, hasCloudKey, ai, commands)
        NetworkSection(settings, network, commands)
        Section(stringResource(Res.string.settings_defaults)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TextSetting(
                    stringResource(Res.string.lecturer_name),
                    settings.lecturerName,
                    Modifier.weight(1f),
                ) { value ->
                    commands.onUpdate { it.copy(lecturerName = value) }
                }
                TextSetting(
                    stringResource(Res.string.course_offering),
                    settings.defaultCourse,
                    Modifier.weight(1f),
                ) { value ->
                    commands.onUpdate { it.copy(defaultCourse = value) }
                }
            }
            Spacer(Modifier.size(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.default_quiz_timer),
                    style = MaterialTheme.typography.titleSmall,
                    color = Backbench.colors.ink,
                    modifier = Modifier.weight(1f),
                )
                SegmentedControl(
                    QuizDeckState.TIMER_OPTIONS,
                    settings.defaultQuizSeconds,
                    { stringResource(Res.string.seconds_value, it) },
                    { seconds -> commands.onUpdate { it.copy(defaultQuizSeconds = seconds) } },
                )
            }
        }
        Section(stringResource(Res.string.settings_appearance)) {
            SegmentedControl(
                ThemePreference.entries,
                settings.theme,
                {
                    when (it) {
                        ThemePreference.System -> stringResource(Res.string.theme_system)
                        ThemePreference.Light -> stringResource(Res.string.theme_light)
                        ThemePreference.Dark -> stringResource(Res.string.theme_dark)
                    }
                },
                { theme -> commands.onUpdate { it.copy(theme = theme) } },
            )
        }
    }
}

@Composable
private fun AiSection(settings: HostSettings, hasCloudKey: Boolean, ai: AiStatus, commands: SettingsCommands) {
    Section(stringResource(Res.string.settings_ai), body = stringResource(Res.string.settings_ai_body)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AiPill(ai)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = commands.onRefreshAi) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(Res.string.ai_check_again))
            }
        }
        ai.lastFallback?.let {
            StatusPill(stringResource(Res.string.ai_fallback, it.take(MAX_REASON)), tone = PillTone.Lost)
        }
        Spacer(Modifier.size(8.dp))
        Column(Modifier.selectableGroup()) {
            AiPreference.entries.forEach { preference ->
                Row(
                    Modifier.fillMaxWidth().selectable(
                        selected = settings.aiPreference == preference,
                        role = Role.RadioButton,
                    ) {
                        commands.onUpdate { it.copy(aiPreference = preference) }
                    }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = settings.aiPreference == preference, onClick = null)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        stringResource(
                            when (preference) {
                                AiPreference.Auto -> Res.string.ai_auto
                                AiPreference.Local -> Res.string.ai_local
                                AiPreference.Cloud -> Res.string.ai_cloud
                                AiPreference.Basic -> Res.string.ai_basic
                            },
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Backbench.colors.ink,
                    )
                }
            }
        }
        Spacer(Modifier.size(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TextSetting(stringResource(Res.string.ollama_url), settings.ollamaUrl, Modifier.weight(1f)) { value ->
                commands.onUpdate { it.copy(ollamaUrl = value) }
            }
            TextSetting(stringResource(Res.string.ollama_model), settings.ollamaModel, Modifier.weight(1f)) { value ->
                commands.onUpdate { it.copy(ollamaModel = value) }
            }
        }
        Spacer(Modifier.size(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                stringResource(Res.string.cloud_provider),
                style = MaterialTheme.typography.titleSmall,
                color = Backbench.colors.ink,
            )
            SegmentedControl(
                CloudProvider.entries,
                settings.cloudProvider,
                {
                    stringResource(
                        if (it ==
                            CloudProvider.OpenAi
                        ) {
                            Res.string.provider_openai
                        } else {
                            Res.string.provider_anthropic
                        },
                    )
                },
                { provider -> commands.onUpdate { it.copy(cloudProvider = provider) } },
            )
            TextSetting(stringResource(Res.string.cloud_model), settings.cloudModel, Modifier.weight(1f)) { value ->
                commands.onUpdate { it.copy(cloudModel = value) }
            }
        }
        Spacer(Modifier.size(12.dp))
        ApiKeyRow(hasCloudKey, commands.onSaveKey)
    }
}

@Composable
private fun ApiKeyRow(hasCloudKey: Boolean, onSaveKey: (String?) -> Unit) {
    var key by rememberSaveable { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            label = { Text(stringResource(Res.string.api_key)) },
            leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            supportingText = {
                Text(stringResource(if (hasCloudKey) Res.string.api_key_stored else Res.string.api_key_missing))
            },
            modifier = Modifier.weight(1f),
        )
        Button(
            onClick = {
                onSaveKey(key)
                key = ""
            },
            enabled = key.isNotBlank(),
            shape = MaterialTheme.shapes.medium,
        ) { Text(stringResource(Res.string.api_key_save)) }
        if (hasCloudKey) {
            OutlinedButton(onClick = {
                onSaveKey(null)
            }, shape = MaterialTheme.shapes.medium) { Text(stringResource(Res.string.api_key_remove)) }
        }
    }
}

@Composable
private fun NetworkSection(settings: HostSettings, network: HostNetwork, commands: SettingsCommands) {
    Section(stringResource(Res.string.settings_network), body = stringResource(Res.string.settings_network_body)) {
        if (network.addresses.isEmpty()) {
            StatusPill(stringResource(Res.string.status_no_network), tone = PillTone.Coral)
        }
        Column(Modifier.selectableGroup()) {
            network.addresses.forEach { address ->
                val selected = network.selected?.ip == address.ip
                Row(
                    Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton) {
                        commands.onSelectAddress(address.ip)
                        commands.onUpdate { it.copy(preferredInterface = address.ip) }
                    }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected, onClick = null)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (address.displayName == address.interfaceName) {
                            address.displayName
                        } else {
                            "${address.displayName} (${address.interfaceName})"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = Backbench.colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    Text(address.ip, style = MaterialTheme.typography.titleSmall, color = Backbench.colors.inkMuted)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TextSetting(
                stringResource(Res.string.settings_port),
                settings.port.toString(),
                Modifier.weight(1f),
                KeyboardType.Number,
            ) { value ->
                value.toIntOrNull()?.takeIf { it in PORTS }?.let { port -> commands.onUpdate { it.copy(port = port) } }
            }
            TextButton(onClick = commands.onRefreshNetwork) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(Res.string.refresh_interfaces))
            }
        }
    }
}

@Composable
private fun Section(title: String, body: String? = null, content: @Composable () -> Unit) {
    BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Backbench.colors.ink)
        if (body != null) Text(body, style = MaterialTheme.typography.bodyMedium, color = Backbench.colors.inkMuted)
        Spacer(Modifier.size(14.dp))
        content()
    }
}

@Composable
private fun TextSetting(
    label: String,
    value: String,
    modifier: Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    var text by rememberSaveable(value) { mutableStateOf(value) }
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            onChange(it)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier,
    )
}

private val PORTS = 1_024..65_535
private const val MAX_REASON = 80
