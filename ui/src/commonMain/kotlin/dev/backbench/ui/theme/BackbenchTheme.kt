package dev.backbench.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

/**
 * The Backbench design system. Students default to [dark]; the lecturer console follows the system.
 */
@Composable
fun BackbenchTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) DarkBackbenchColors else LightBackbenchColors
    CompositionLocalProvider(LocalBackbenchColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(),
            typography = backbenchTypography(),
            shapes = BackbenchShapes,
            content = content,
        )
    }
}

/** Shortcut to the extended palette. */
object Backbench {
    /** The palette of the current theme. */
    val colors: BackbenchColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBackbenchColors.current
}

/** Corner radii: 8 dp chips, 12 dp controls, 16 dp desktop cards, 20 dp student cards, 28 dp sheets. */
val BackbenchShapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(20.dp),
    )

/** Shape of bottom sheets. */
val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

private fun BackbenchColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = brand,
        onPrimary = onBrand,
        primaryContainer = brandContainer,
        onPrimaryContainer = onBrandContainer,
        secondary = inkMuted,
        onSecondary = canvas,
        tertiary = ai,
        onTertiary = onAiStrong,
        tertiaryContainer = aiContainer,
        onTertiaryContainer = aiText,
        background = canvas,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = raised,
        onSurfaceVariant = inkMuted,
        surfaceContainerLowest = canvas,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = raised,
        surfaceContainerHighest = raised,
        inverseSurface = ink,
        inverseOnSurface = canvas,
        outline = borderStrong,
        outlineVariant = border,
        error = coral,
        onError = onAiStrong,
        errorContainer = coralContainer,
        onErrorContainer = coralText,
        scrim = canvas.copy(alpha = SCRIM_ALPHA),
    )
}

private const val SCRIM_ALPHA = 0.6f
