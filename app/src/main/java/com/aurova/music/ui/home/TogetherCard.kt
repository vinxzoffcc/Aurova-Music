package com.aurova.music.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.navigation.PendingNav
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

/** Home entry to "Dengar Bersama" (public chat and rooms), so it is visible without digging through You. */
@Composable
fun TogetherCard() {
    val c = AppTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.padding(horizontal = Gutter, vertical = 6.dp).fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0x3322D3EE), Color(0x33A78BFA), Color(0x22FFFFFF))))
            .border(0.8.dp, Color.White.copy(alpha = 0.16f), shape)
            .bounceClick(0.97f) { PendingNav.openChat.value = true }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Forum, null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("Listen Together", "Dengar Bersama"), style = AppTheme.type.headline, color = c.label)
            Text(tr("Public chat and rooms, listen in sync", "Obrolan umum dan ruang, dengar barengan"), style = AppTheme.type.footnote, color = c.secondaryLabel)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.secondaryLabel)
    }
}
