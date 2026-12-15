package com.aurova.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Self-made aurora banner: gradient sky, soft glowing orbs and a glass strip. No outside artwork. */
@Composable
fun AuroraBanner(modifier: Modifier = Modifier, title: String = "Aurova") {
    Box(
        modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF062B3A), Color(0xFF2A1450), Color(0xFF5A1E5E)))),
    ) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val w = size.width
            val h = size.height
            drawCircle(Brush.radialGradient(listOf(Color(0xFF3CF2C8).copy(alpha = 0.85f), Color.Transparent), Offset(w * 0.2f, h * 0.35f), w * 0.45f), w * 0.45f, Offset(w * 0.2f, h * 0.35f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF8A7CFF).copy(alpha = 0.8f), Color.Transparent), Offset(w * 0.75f, h * 0.3f), w * 0.4f), w * 0.4f, Offset(w * 0.75f, h * 0.3f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFF6FB5).copy(alpha = 0.7f), Color.Transparent), Offset(w * 0.6f, h * 0.9f), w * 0.35f), w * 0.35f, Offset(w * 0.6f, h * 0.9f))
        }
        Box(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
                .padding(horizontal = 28.dp, vertical = 14.dp),
        ) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, textAlign = TextAlign.Center)
        }
    }
}
