package dev.backbench.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.fraunces_medium
import dev.backbench.ui.resources.fraunces_regular
import dev.backbench.ui.resources.fraunces_semibold
import dev.backbench.ui.resources.inter_bold
import dev.backbench.ui.resources.inter_medium
import dev.backbench.ui.resources.inter_regular
import dev.backbench.ui.resources.inter_semibold
import org.jetbrains.compose.resources.Font

/** Fraunces, the editorial serif used for headings. Bundled, so it works offline. */
@Composable
fun frauncesFamily(): FontFamily = FontFamily(
    Font(Res.font.fraunces_regular, FontWeight.Normal),
    Font(Res.font.fraunces_medium, FontWeight.Medium),
    Font(Res.font.fraunces_semibold, FontWeight.SemiBold),
)

/** Inter, the UI and body typeface. */
@Composable
fun interFamily(): FontFamily = FontFamily(
    Font(Res.font.inter_regular, FontWeight.Normal),
    Font(Res.font.inter_medium, FontWeight.Medium),
    Font(Res.font.inter_semibold, FontWeight.SemiBold),
    Font(Res.font.inter_bold, FontWeight.Bold),
)

/** Material typography mapped from the design tokens (display/headline in Fraunces, the rest in Inter). */
@Composable
fun backbenchTypography(): Typography {
    val serif = frauncesFamily()
    val sans = interFamily()
    return Typography(
        displayLarge = TextStyle(fontFamily = serif, fontSize = 56.sp, lineHeight = 64.sp, letterSpacing = (-0.02).em),
        displayMedium = TextStyle(fontFamily = serif, fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = (-0.02).em),
        displaySmall = TextStyle(fontFamily = serif, fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = (-0.015).em),
        headlineLarge =
        TextStyle(
            fontFamily = serif,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.015).em,
        ),
        headlineMedium =
        TextStyle(
            fontFamily = serif,
            fontWeight = FontWeight.Medium,
            fontSize = 24.sp,
            lineHeight = 32.sp,
        ),
        headlineSmall =
        TextStyle(
            fontFamily = serif,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            lineHeight = 28.sp,
        ),
        titleLarge =
        TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 28.sp,
        ),
        titleMedium =
        TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
        titleSmall =
        TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodyLarge = TextStyle(fontFamily = sans, fontSize = 17.sp, lineHeight = 26.sp),
        bodyMedium = TextStyle(fontFamily = sans, fontSize = 15.sp, lineHeight = 24.sp),
        bodySmall = TextStyle(fontFamily = sans, fontSize = 13.sp, lineHeight = 20.sp),
        labelLarge =
        TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.01.em,
        ),
        labelMedium =
        TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.03.em,
        ),
        labelSmall =
        TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.05.em,
        ),
    )
}

/** Tabular figures, so live counters do not jitter while they change. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
