package com.aurova.music.ui.chat

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Loading mark: a glass tile with a headphone arc and three bars that bounce, so waiting feels like music. */
@Composable
fun LoaderTile(size: Dp = 76.dp) {
    val t = rememberInfiniteTransition(label = "loader")
    val a by t.animateFloat(0.35f, 1f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(1f, 0.4f, infiniteRepeatable(tween(640, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val c by t.animateFloat(0.5f, 0.95f, infiniteRepeatable(tween(460, easing = LinearEasing), RepeatMode.Reverse), label = "c")
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(Color.White.copy(alpha = 0.08f))
            .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size * 0.56f)) {
            val w = this.size.width
            drawArc(
                Color.White, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                topLeft = Offset(w * 0.04f, w * 0.04f), size = Size(w * 0.92f, w * 0.92f),
                style = Stroke(width = w * 0.09f, cap = StrokeCap.Round),
            )
            val bw = w * 0.11f
            listOf(0.30f to a, 0.5f to b, 0.70f to c).forEach { (x, k) ->
                val h = w * 0.5f * k
                drawRoundRect(
                    Color.White, topLeft = Offset(w * x - bw / 2, w * 0.92f - h), size = Size(bw, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(bw / 2, bw / 2),
                )
            }
        }
    }
}
