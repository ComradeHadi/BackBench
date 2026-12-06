package dev.backbench.desktop.windows

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.awt.Toolkit

/** A click handler without the ripple, for the small window-control dots. */
@Composable
fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = clickable(
    interactionSource = remember {
        MutableInteractionSource()
    },
    indication = null,
    role = Role.Button,
    onClick = onClick,
)

/** Screen geometry helpers for placing the presenter on the projector. */
object Screens {
    /** Bounds of a second display (the projector), or `null` when there is only one. */
    fun secondary(): Rectangle? {
        val environment = GraphicsEnvironment.getLocalGraphicsEnvironment()
        if (GraphicsEnvironment.isHeadless()) return null
        val primary = environment.defaultScreenDevice
        return environment.screenDevices.firstOrNull { it != primary }?.defaultConfiguration?.bounds
    }

    /** Usable area of the primary display, without the menu bar and dock or task bar. */
    fun primaryUsable(): Rectangle {
        val configuration = GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration
        val bounds = configuration.bounds
        val insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration)
        return Rectangle(
            bounds.x + insets.left,
            bounds.y + insets.top,
            bounds.width - insets.left - insets.right,
            bounds.height - insets.top - insets.bottom,
        )
    }
}
