package dev.backbench.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.backbench.ui.theme.Backbench

/** A segmented control: an enclosed group of flush options with the active one raised. */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = Backbench.colors
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = palette.sunken,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Row(Modifier.padding(3.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            options.forEach { option ->
                val active = option == selected
                Surface(
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .selectable(selected = active, role = Role.Tab, onClick = { onSelect(option) }),
                    shape = MaterialTheme.shapes.small,
                    color = if (active) palette.surface else palette.sunken,
                    border = if (active) BorderStroke(1.dp, palette.border) else null,
                ) {
                    Text(
                        text = label(option),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) palette.ink else palette.inkMuted,
                    )
                }
            }
        }
    }
}
