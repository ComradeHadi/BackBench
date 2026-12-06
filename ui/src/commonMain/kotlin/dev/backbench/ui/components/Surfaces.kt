package dev.backbench.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.backbench.ui.theme.Backbench

/** The standard card: a flat surface with a hairline border, no shadow (paper on a desk). */
@Composable
fun BackbenchCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    color: Color = Backbench.colors.surface,
    borderColor: Color = Backbench.colors.border,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = color,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/** A soft tinted panel used inside cards, for example for synthesised questions. */
@Composable
fun TintedPanel(
    modifier: Modifier = Modifier,
    color: Color = Backbench.colors.sunken,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .background(color, MaterialTheme.shapes.medium)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/** Centres content in a column of at most [maxWidth], as the student app does on wide browser windows. */
@Composable
fun CenteredColumn(modifier: Modifier = Modifier, maxWidth: Dp = 480.dp, content: @Composable () -> Unit) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(modifier = Modifier.widthIn(max = maxWidth).fillMaxWidth()) { content() }
    }
}

/** Upper-case micro label, as used for section eyebrows ("NOW COVERING"). */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = Backbench.colors.inkMuted) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        color = color,
    )
}

/** An empty state: an icon slot, a title and a short explanation, centred. */
@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = {},
    action: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        icon()
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = Backbench.colors.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = Backbench.colors.inkMuted,
            textAlign = TextAlign.Center,
        )
        action()
    }
}

/** A thin left accent bar, used on highlighted cards. */
fun Modifier.accentBorder(color: Color, shape: Shape = RoundedCornerShape(16.dp)): Modifier =
    border(BorderStroke(1.dp, color), shape)
