package dev.backbench.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The Backbench palette: paper and ink by day, deep slate by night. Semantic roles (lost, AI,
 * positive) carry both a strong colour for text and icons and a soft container for backgrounds.
 */
@Immutable
data class BackbenchColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val raised: Color,
    val sunken: Color,
    val border: Color,
    val borderStrong: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkFaint: Color,
    val brand: Color,
    val brandStrong: Color,
    val onBrand: Color,
    val brandContainer: Color,
    val onBrandContainer: Color,
    val lost: Color,
    val lostText: Color,
    val lostContainer: Color,
    val coral: Color,
    val coralText: Color,
    val coralContainer: Color,
    val positive: Color,
    val positiveText: Color,
    val positiveContainer: Color,
    val ai: Color,
    val aiText: Color,
    val aiContainer: Color,
    val aiBorder: Color,
    val aiStrong: Color,
    val onAiStrong: Color,
    val hud: Color,
    val onHud: Color,
    val hudMuted: Color,
)

/** Light palette, from the desktop design tokens. */
val LightBackbenchColors =
    BackbenchColors(
        isDark = false,
        canvas = Color(0xFFF7F5F0),
        surface = Color(0xFFFFFFFF),
        raised = Color(0xFFFFFFFF),
        sunken = Color(0xFFF2F3FD),
        border = Color(0xFFE8E5DD),
        borderStrong = Color(0xFFD6D2C7),
        ink = Color(0xFF1C1F26),
        inkMuted = Color(0xFF5B6170),
        inkFaint = Color(0xFF737987),
        brand = Color(0xFF1F6F5C),
        brandStrong = Color(0xFF175849),
        onBrand = Color(0xFFFFFFFF),
        brandContainer = Color(0xFFE8F2EF),
        onBrandContainer = Color(0xFF175849),
        lost = Color(0xFFF2A93B),
        lostText = Color(0xFF8A5300),
        lostContainer = Color(0xFFFDF3E5),
        coral = Color(0xFFE5604D),
        coralText = Color(0xFFB13A28),
        coralContainer = Color(0xFFFDEDEA),
        positive = Color(0xFF2E8B57),
        positiveText = Color(0xFF1F6B41),
        positiveContainer = Color(0xFFEBF7F0),
        ai = Color(0xFF6E5BD9),
        aiText = Color(0xFF5A46C4),
        aiContainer = Color(0xFFF0EEFC),
        aiBorder = Color(0xFFD4CEF7),
        aiStrong = Color(0xFF4933B3),
        onAiStrong = Color(0xFFFFFFFF),
        hud = Color(0xFF2B2F36),
        onHud = Color(0xFFECEAE4),
        hudMuted = Color(0xFF9AA0AB),
    )

/** Dark palette, from the student app design tokens. */
val DarkBackbenchColors =
    BackbenchColors(
        isDark = true,
        canvas = Color(0xFF14171C),
        surface = Color(0xFF1E2229),
        raised = Color(0xFF262B33),
        sunken = Color(0xFF101318),
        border = Color(0x0FECEAE4),
        borderStrong = Color(0x26ECEAE4),
        ink = Color(0xFFECEAE4),
        inkMuted = Color(0xFF9AA0AB),
        inkFaint = Color(0xFF8A909B),
        brand = Color(0xFF4FB39A),
        brandStrong = Color(0xFF76D8BE),
        onBrand = Color(0xFF0F1F1A),
        brandContainer = Color(0x264FB39A),
        onBrandContainer = Color(0xFF8FE3CC),
        lost = Color(0xFFF2A93B),
        lostText = Color(0xFFF2A93B),
        lostContainer = Color(0x2EF2A93B),
        coral = Color(0xFFE5786A),
        coralText = Color(0xFFF0958A),
        coralContainer = Color(0x29E5786A),
        positive = Color(0xFF4CC38A),
        positiveText = Color(0xFF6FD6A3),
        positiveContainer = Color(0x264CC38A),
        ai = Color(0xFF9C8CFF),
        aiText = Color(0xFFB4A8FF),
        aiContainer = Color(0x149C8CFF),
        aiBorder = Color(0x339C8CFF),
        aiStrong = Color(0xFF7C6CF0),
        onAiStrong = Color(0xFFFFFFFF),
        hud = Color(0xFF262B33),
        onHud = Color(0xFFECEAE4),
        hudMuted = Color(0xFF9AA0AB),
    )

/** The palette of the current [BackbenchTheme]. */
val LocalBackbenchColors = staticCompositionLocalOf { LightBackbenchColors }
