package dev.backbench.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

actual val isQrScanSupported: Boolean = true

@Composable
actual fun QrScannerView(onCode: (String) -> Unit, onUnavailable: () -> Unit, modifier: Modifier) {
    AvQrScanner(onCode = onCode, onUnavailable = onUnavailable, modifier = modifier)
}

@Composable
actual fun rememberTextExporter(): (title: String, text: String) -> Unit = remember {
    { _, text ->
        val controller = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        UIApplication.sharedApplication.keyWindow?.rootViewController?.presentViewController(
            controller,
            animated = true,
            completion = null,
        )
    }
}
