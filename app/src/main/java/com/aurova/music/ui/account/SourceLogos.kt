package com.aurova.music.ui.account

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

/** Round logo of the music source: red disc with a play triangle. */
@Composable
fun MusicSourceLogo(size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        drawCircle(Color(0xFFFF0033))
        drawCircle(Color.White, radius = w * 0.36f, style = Stroke(width = w * 0.045f))
        val p = Path().apply {
            moveTo(w * 0.43f, w * 0.34f); lineTo(w * 0.68f, w * 0.5f); lineTo(w * 0.43f, w * 0.66f); close()
        }
        drawPath(p, Color.White)
    }
}

/** Round logo of Spotify: green disc with three black sound waves. */
@Composable
fun SpotifyLogo(size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        drawCircle(Color(0xFF1DB954))
        fun wave(y: Float, half: Float, bow: Float, sw: Float) {
            val p = Path().apply {
                moveTo(w * 0.5f - half, w * y)
                quadraticTo(w * 0.5f, w * (y - bow), w * 0.5f + half, w * (y + 0.04f))
            }
            drawPath(p, Color(0xFF0B0B0B), style = Stroke(width = w * sw, cap = StrokeCap.Round))
        }
        wave(0.36f, w * 0.30f, 0.09f, 0.085f)
        wave(0.50f, w * 0.25f, 0.07f, 0.07f)
        wave(0.63f, w * 0.20f, 0.05f, 0.06f)
    }
}
