package com.aurova.music.ui.player

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aurova.music.poster.stickers.StickerCut
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Cuts the background off [source] for a sticker: the colour cut-out (Auvalys' method, no model), with the tolerance
 * and edge smoothing set by the user. Shows the result and hands it on with [onUse].
 */
@Composable
fun StickerCutDialog(source: Bitmap, onUse: (Bitmap) -> Unit, onDismiss: () -> Unit) {
    val c = AppTheme.colors
    var tolerance by remember { mutableFloatStateOf(0.35f) }
    var smooth by remember { mutableFloatStateOf(0.3f) }
    var result by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(true) }
    LaunchedEffect(tolerance, smooth) {
        busy = true
        result = withContext(Dispatchers.Default) { cutOut(source, tolerance, smooth) }
        busy = false
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.elevated).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(tr("Cut out the sticker", "Potong stiker"), style = AppTheme.type.title3, color = c.label)
            Text(
                tr("The background is taken from the edges of the photo.", "Latar diambil dari tepi foto."),
                style = AppTheme.type.footnote, color = c.secondaryLabel,
            )
            Box(
                Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF2A2A32)),
                contentAlignment = Alignment.Center,
            ) {
                val r = result
                if (r != null) {
                    Image(bitmap = r.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize().padding(8.dp))
                } else {
                    Text(tr("Cutting…", "Memotong…"), style = AppTheme.type.footnote, color = c.secondaryLabel)
                }
            }
            SliderRow(tr("Tolerance", "Toleransi"), tolerance) { tolerance = it }
            SliderRow(tr("Smooth edge", "Haluskan tepi"), smooth) { smooth = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.fill)
                        .clickable(onClick = onDismiss).padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(tr("Cancel", "Batal"), style = AppTheme.type.body, color = c.label) }
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .background(if (result != null && !busy) c.accent else c.fill)
                        .clickable(enabled = result != null && !busy) { result?.let(onUse) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(tr("Use", "Pakai"), style = AppTheme.type.body, color = Color.White) }
            }
        }
    }
}

@Composable
private fun SliderRow(label: String, value: Float, onChange: (Float) -> Unit) {
    val c = AppTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.width(96.dp))
        Slider(
            value = value, onValueChange = onChange, valueRange = 0f..1f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent),
        )
    }
}

/** The colour cut-out of [src] at a size the phone handles quickly. */
private fun cutOut(src: Bitmap, tolerance: Float, smooth: Float): Bitmap? {
    val scale = min(1f, 640f / max(src.width, src.height))
    val small = if (scale < 1f) {
        Bitmap.createScaledBitmap(src, (src.width * scale).roundToInt(), (src.height * scale).roundToInt(), true)
    } else src
    val w = small.width
    val h = small.height
    val px = IntArray(w * h)
    small.getPixels(px, 0, w, 0, 0, w, h)
    val alpha = StickerCut.byColour(px, w, h, tolerance, smooth)
    StickerCut.dropSpecks(alpha, w, h, max(40, w * h / 400))
    StickerCut.soften(alpha, w, h, 1)
    return StickerCut.compose(px, alpha, w, h)
}
