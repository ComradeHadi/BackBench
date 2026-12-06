package dev.backbench.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.alexzhirkevich.qrose.options.QrBrush
import io.github.alexzhirkevich.qrose.options.QrColors
import io.github.alexzhirkevich.qrose.options.solid
import io.github.alexzhirkevich.qrose.rememberQrCodePainter

/** A QR code for [content], rendered natively in Compose (no image files, works offline). */
@Composable
fun QrCode(content: String, description: String, modifier: Modifier = Modifier, color: Color = Color.Black) {
    val painter = rememberQrCodePainter(
        data = content,
        colors = QrColors(
            dark = QrBrush.solid(color),
            light = QrBrush.solid(Color.White),
            ball = QrBrush.solid(color),
            frame = QrBrush.solid(color),
        ),
    )
    Image(painter = painter, contentDescription = description, modifier = modifier.aspectRatio(1f))
}
