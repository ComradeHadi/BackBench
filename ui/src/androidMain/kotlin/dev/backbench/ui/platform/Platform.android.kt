package dev.backbench.ui.platform

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

actual val isQrScanSupported: Boolean = true

@Composable
actual fun QrScannerView(onCode: (String) -> Unit, onUnavailable: () -> Unit, modifier: Modifier) {
    CameraQrScanner(onCode = onCode, onUnavailable = onUnavailable, modifier = modifier)
}

@Composable
actual fun rememberTextExporter(): (title: String, text: String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { title, text ->
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/markdown"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
