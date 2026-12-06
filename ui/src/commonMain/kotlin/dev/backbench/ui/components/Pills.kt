package dev.backbench.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.tabular

/** Colour roles of status pills. Every pill also carries text, so colour is never the only signal. */
enum class PillTone {
    Neutral,
    Brand,
    Lost,
    Coral,
    Positive,
    Ai,
}

/** Container and content colours of [tone]. */
@Composable
fun PillTone.colors(): Pair<Color, Color> {
    val palette = Backbench.colors
    return when (this) {
        PillTone.Neutral -> palette.sunken to palette.inkMuted
        PillTone.Brand -> palette.brandContainer to palette.onBrandContainer
        PillTone.Lost -> palette.lostContainer to palette.lostText
        PillTone.Coral -> palette.coralContainer to palette.coralText
        PillTone.Positive -> palette.positiveContainer to palette.positiveText
        PillTone.Ai -> palette.aiContainer to palette.aiText
    }
}

/** A rounded status pill with an optional leading dot or icon. */
@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.Neutral,
    dot: Boolean = false,
    icon: ImageVector? = null,
) {
    val (container, content) = tone.colors()
    Surface(
        modifier = modifier.heightIn(min = 24.dp),
        shape = CircleShape,
        color = container,
        border = if (tone == PillTone.Ai) BorderStroke(1.dp, Backbench.colors.aiBorder) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (dot) Box(Modifier.size(7.dp).background(content, CircleShape))
            if (icon != null) Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The violet "AI" tag; [text] says what the AI did. Uses an icon instead of the ✦ glyph so it renders everywhere. */
@Composable
fun AiTag(text: String, modifier: Modifier = Modifier) {
    StatusPill(text = text, modifier = modifier, tone = PillTone.Ai, icon = Icons.Rounded.AutoAwesome)
}

/** A keyboard shortcut hint such as "⌘K". */
@Composable
fun KeyHint(text: String, modifier: Modifier = Modifier, dark: Boolean = false, onBrand: Boolean = false) {
    val palette = Backbench.colors
    Box(
        modifier = modifier
            .background(
                when {
                    onBrand -> palette.onBrand.copy(alpha = 0.14f)
                    dark -> palette.onHud.copy(alpha = 0.12f)
                    else -> palette.sunken
                },
                MaterialTheme.shapes.extraSmall,
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = when {
                onBrand -> palette.onBrand.copy(alpha = 0.8f)
                dark -> palette.hudMuted
                else -> palette.inkMuted
            },
        )
    }
}
