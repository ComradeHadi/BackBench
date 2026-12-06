package dev.backbench.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Whether this platform can scan QR codes in-app (Android and iOS). Browsers use the phone camera app instead. */
expect val isQrScanSupported: Boolean

/**
 * A live camera preview that reports the first QR code it sees through [onCode]. Calls
 * [onUnavailable] when there is no camera or the user denies access.
 */
@Composable
expect fun QrScannerView(onCode: (String) -> Unit, onUnavailable: () -> Unit, modifier: Modifier = Modifier)

/** Returns a function that hands text to the platform: share sheet on phones, clipboard elsewhere. */
@Composable
expect fun rememberTextExporter(): (title: String, text: String) -> Unit
