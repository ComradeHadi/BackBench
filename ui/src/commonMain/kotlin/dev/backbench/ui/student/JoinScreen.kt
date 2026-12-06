package dev.backbench.ui.student

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.backbench.core.rules.RoomCode
import dev.backbench.ui.components.BackbenchCard
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.platform.QrScannerView
import dev.backbench.ui.platform.isQrScanSupported
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.action_close
import dev.backbench.ui.resources.app_name
import dev.backbench.ui.resources.app_tagline
import dev.backbench.ui.resources.camera_unavailable
import dev.backbench.ui.resources.connected_count
import dev.backbench.ui.resources.feature_anonymous_body
import dev.backbench.ui.resources.feature_anonymous_title
import dev.backbench.ui.resources.feature_offline_body
import dev.backbench.ui.resources.feature_offline_title
import dev.backbench.ui.resources.hall_node_active
import dev.backbench.ui.resources.join_class
import dev.backbench.ui.resources.laptop_address
import dev.backbench.ui.resources.laptop_address_hint
import dev.backbench.ui.resources.live_room_detected
import dev.backbench.ui.resources.looking_for_room
import dev.backbench.ui.resources.nickname_help
import dev.backbench.ui.resources.nickname_label
import dev.backbench.ui.resources.nickname_only_you
import dev.backbench.ui.resources.nickname_private
import dev.backbench.ui.resources.no_account
import dev.backbench.ui.resources.or_enter_code
import dev.backbench.ui.resources.room_code_digit
import dev.backbench.ui.resources.room_not_found
import dev.backbench.ui.resources.scan_qr
import dev.backbench.ui.resources.scan_qr_hint
import dev.backbench.ui.resources.session_label
import dev.backbench.ui.resources.your_recaps
import dev.backbench.ui.theme.Backbench
import org.jetbrains.compose.resources.stringResource

/** The first screen: scan the projector QR code or type the room code, preview the room, join. */
@Composable
fun JoinScreen(
    form: JoinForm,
    nickname: String,
    recapCount: Int,
    onCodeChange: (String) -> Unit,
    onHostChange: (String) -> Unit,
    onScanned: (String) -> Boolean,
    onNicknameChange: (String) -> Unit,
    onJoin: () -> Unit,
    onOpenRecaps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var scanning by rememberSaveable { mutableStateOf(false) }
    var scanUnavailable by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        StatusPill(stringResource(Res.string.hall_node_active), tone = PillTone.Brand, icon = Icons.Rounded.Sensors)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(Res.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = Backbench.colors.ink,
            )
            Text(
                stringResource(Res.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = Backbench.colors.inkMuted,
            )
        }
        if (isQrScanSupported && !form.hostLocked) {
            if (scanning) {
                ScannerPanel(
                    onCode = { code -> if (onScanned(code)) scanning = false },
                    onUnavailable = {
                        scanning = false
                        scanUnavailable = true
                    },
                    onClose = { scanning = false },
                )
            } else {
                PrimaryPillButton(stringResource(Res.string.scan_qr), Icons.Rounded.QrCodeScanner, onClick = {
                    scanning =
                        true
                }, large = true)
            }
            if (scanUnavailable) {
                Text(
                    stringResource(Res.string.camera_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = Backbench.colors.coralText,
                )
            }
            DividerLabel(stringResource(Res.string.or_enter_code))
        } else {
            DividerLabel(stringResource(Res.string.or_enter_code))
        }
        RoomCodeField(code = form.code, onCodeChange = onCodeChange)
        if (!form.hostLocked) {
            OutlinedTextField(
                value = form.host,
                onValueChange = onHostChange,
                label = { Text(stringResource(Res.string.laptop_address)) },
                placeholder = { Text(stringResource(Res.string.laptop_address_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = studentFieldColors(),
            )
        }
        RoomPreviewCard(form.preview, onJoin)
        NicknameField(nickname, onNicknameChange)
        PrivacyCard()
        if (recapCount > 0) {
            TextButton(onClick = onOpenRecaps) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(Res.string.your_recaps, recapCount))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).background(Backbench.colors.positive, CircleShape))
            Text(
                stringResource(Res.string.no_account),
                style = MaterialTheme.typography.labelLarge,
                color = Backbench.colors.inkMuted,
            )
        }
    }
}

@Composable
private fun ScannerPanel(onCode: (String) -> Unit, onUnavailable: () -> Unit, onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Backbench.colors.sunken),
    ) {
        QrScannerView(onCode = onCode, onUnavailable = onUnavailable, modifier = Modifier.fillMaxSize())
        Text(
            stringResource(Res.string.scan_qr_hint),
            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                .background(Backbench.colors.canvas.copy(alpha = 0.7f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = Backbench.colors.ink,
        )
        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(Res.string.action_close),
                tint = Backbench.colors.ink,
            )
        }
    }
}

@Composable
private fun DividerLabel(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider(Modifier.weight(1f), color = Backbench.colors.borderStrong)
        Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, color = Backbench.colors.inkMuted)
        HorizontalDivider(Modifier.weight(1f), color = Backbench.colors.borderStrong)
    }
}

/** Six large character boxes backed by one invisible text field, so paste and the keyboard work naturally. */
@Composable
private fun RoomCodeField(code: String, onCodeChange: (String) -> Unit) {
    val description = stringResource(Res.string.room_code_digit, code.length)
    BasicTextField(
        value = code,
        onValueChange = onCodeChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            keyboardType = KeyboardType.Ascii,
        ),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
        decorationBox = { _ ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(RoomCode.LENGTH) { index ->
                    if (index == RoomCode.LENGTH / 2) {
                        Text("–", color = Backbench.colors.inkFaint, style = MaterialTheme.typography.headlineMedium)
                    }
                    val char = code.getOrNull(index)?.toString().orEmpty()
                    val focused = index == code.length
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .background(Backbench.colors.surface, MaterialTheme.shapes.large)
                            .border(
                                width = if (focused) 1.5.dp else 1.dp,
                                color = if (focused) Backbench.colors.brand else Backbench.colors.border,
                                shape = MaterialTheme.shapes.large,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(char, style = MaterialTheme.typography.headlineLarge, color = Backbench.colors.ink)
                    }
                }
            }
        },
    )
}

@Composable
private fun RoomPreviewCard(preview: PreviewState, onJoin: () -> Unit) {
    when (preview) {
        PreviewState.Idle -> Unit

        PreviewState.Loading -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Backbench.colors.brand)
            Text(stringResource(Res.string.looking_for_room), color = Backbench.colors.inkMuted)
        }

        PreviewState.Unreachable -> Text(
            stringResource(Res.string.room_not_found),
            style = MaterialTheme.typography.bodyMedium,
            color = Backbench.colors.coralText,
            textAlign = TextAlign.Center,
        )

        is PreviewState.Found -> BackbenchCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            contentPadding = PaddingValues(20.dp),
        ) {
            StatusPill(stringResource(Res.string.live_room_detected), tone = PillTone.Positive, dot = true)
            Spacer(Modifier.height(10.dp))
            Text(preview.preview.course, style = MaterialTheme.typography.headlineMedium, color = Backbench.colors.ink)
            Text(
                stringResource(Res.string.session_label, preview.preview.title),
                style = MaterialTheme.typography.bodyLarge,
                color = Backbench.colors.inkMuted,
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription = null,
                    tint = Backbench.colors.inkMuted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    preview.preview.lecturerName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Backbench.colors.ink,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(
                    stringResource(Res.string.connected_count, preview.preview.connected),
                    tone = PillTone.Lost,
                    icon = Icons.Rounded.Groups,
                )
            }
            Spacer(Modifier.height(16.dp))
            PrimaryPillButton(
                stringResource(Res.string.join_class),
                Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = onJoin,
                trailingIcon = true,
            )
        }
    }
}

@Composable
private fun NicknameField(nickname: String, onNicknameChange: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.nickname_label),
                style = MaterialTheme.typography.titleMedium,
                color = Backbench.colors.ink,
            )
            Spacer(Modifier.size(6.dp))
            Text(
                stringResource(Res.string.nickname_only_you),
                style = MaterialTheme.typography.bodyMedium,
                color = Backbench.colors.inkMuted,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(Res.string.nickname_private),
                style = MaterialTheme.typography.labelLarge,
                color = Backbench.colors.inkMuted,
            )
        }
        OutlinedTextField(
            value = nickname,
            onValueChange = onNicknameChange,
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = studentFieldColors(),
        )
        Text(
            stringResource(Res.string.nickname_help),
            style = MaterialTheme.typography.bodySmall,
            color = Backbench.colors.inkMuted,
        )
    }
}

@Composable
private fun PrivacyCard() {
    BackbenchCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        FeatureRow(
            Icons.Outlined.Lock,
            stringResource(Res.string.feature_anonymous_title),
            stringResource(Res.string.feature_anonymous_body),
            Backbench.colors.positive,
        )
        HorizontalDivider(Modifier.padding(vertical = 14.dp), color = Backbench.colors.border)
        FeatureRow(
            Icons.Rounded.Bolt,
            stringResource(Res.string.feature_offline_title),
            stringResource(Res.string.feature_offline_body),
            Backbench.colors.lost,
        )
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, body: String, tint: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            Modifier.size(40.dp).background(tint.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Backbench.colors.ink)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = Backbench.colors.inkMuted)
        }
    }
}

/** The student primary action: a full-width chalk-green pill. */
@Composable
fun PrimaryPillButton(
    text: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    trailingIcon: Boolean = false,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = if (large) 72.dp else 56.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Backbench.colors.brand,
            contentColor = Backbench.colors.onBrand,
        ),
    ) {
        if (icon != null && !trailingIcon) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.size(12.dp))
        }
        Text(
            text,
            style = if (large) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (icon != null && trailingIcon) {
            Spacer(Modifier.size(10.dp))
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

/** Text field colours for the student app. */
@Composable
fun studentFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Backbench.colors.surface,
    unfocusedContainerColor = Backbench.colors.surface,
    focusedBorderColor = Backbench.colors.brand,
    unfocusedBorderColor = Backbench.colors.border,
    focusedTextColor = Backbench.colors.ink,
    unfocusedTextColor = Backbench.colors.ink,
    cursorColor = Backbench.colors.brand,
)
