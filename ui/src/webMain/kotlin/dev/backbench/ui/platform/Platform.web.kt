package dev.backbench.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import kotlinx.browser.window
import kotlin.js.ExperimentalWasmJsInterop

actual val isQrScanSupported: Boolean = false

@Composable
actual fun QrScannerView(onCode: (String) -> Unit, onUnavailable: () -> Unit, modifier: Modifier) {
    LaunchedEffect(Unit) { onUnavailable() }
}

@OptIn(ExperimentalWasmJsInterop::class)
@Composable
actual fun rememberTextExporter(): (title: String, text: String) -> Unit = remember {
    { _, text -> window.navigator.clipboard.writeText(text) }
}
