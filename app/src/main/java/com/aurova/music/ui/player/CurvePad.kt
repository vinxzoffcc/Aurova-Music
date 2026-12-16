package com.aurova.music.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

private val PadAccent = Color(0xFFFFB020)

/**
 * A square pad for shaping the sound: drag the dot. Left is warm, right is bright,
 * top is close, bottom is spacious. Reports x and y in -1..1.
 */
@Composable
fun CurvePad(x: Float, y: Float, onChange: (Float, Float) -> Unit, modifier: Modifier = Modifier) {
    var box by remember { mutableStateOf(IntSize.Zero) }
    val latest by rememberUpdatedState(onChange)
    fun handle(o: Offset) {
        val w = box.width.coerceAtLeast(1).toFloat()
        val h = box.height.coerceAtLeast(1).toFloat()
        latest((o.x / w * 2f - 1f).coerceIn(-1f, 1f), (1f - o.y / h * 2f).coerceIn(-1f, 1f))
    }
    val faint = Color.White.copy(alpha = 0.5f)
    Box(
        modifier
            .onSizeChanged { box = it }
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { handle(it) },
                    onDrag = { change, _ -> change.consume(); handle(change.position) },
                )
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val mid = Offset(size.width / 2f, size.height / 2f)
            val grid = Color.White.copy(alpha = 0.14f)
            drawLine(grid, Offset(0f, mid.y), Offset(size.width, mid.y), strokeWidth = 1.dp.toPx())
            drawLine(grid, Offset(mid.x, 0f), Offset(mid.x, size.height), strokeWidth = 1.dp.toPx())
            val p = Offset((x + 1f) / 2f * size.width, (1f - y) / 2f * size.height)
            drawLine(PadAccent.copy(alpha = 0.9f), mid, p, strokeWidth = 3.dp.toPx())
            drawCircle(Color.White, radius = 2.dp.toPx(), center = mid)
            drawCircle(Color.White, radius = 11.dp.toPx(), center = p)
            drawCircle(PadAccent, radius = 11.dp.toPx(), center = p, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
        }
        Text(tr("Close", "Dekat"), style = AppTheme.type.footnote, color = faint, modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
        Text(tr("Spacious", "Lapang"), style = AppTheme.type.footnote, color = faint, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
        Text(tr("Warm", "Hangat"), style = AppTheme.type.footnote, color = faint, modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp))
        Text(tr("Bright", "Terang"), style = AppTheme.type.footnote, color = faint, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp))
    }
}
