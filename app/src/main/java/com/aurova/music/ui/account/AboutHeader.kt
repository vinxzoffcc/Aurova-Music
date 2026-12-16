package com.aurova.music.ui.account

import androidx.compose.foundation.layout.fillMaxSize
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aurova.music.data.AppUpdater
import com.aurova.music.data.Contact
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

/** Top of "Tentang Aurova": app card, developer card with channels, and the support button. */
@Composable
fun AboutHeader(onSupport: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    fun open(url: String) {
        if (url.isBlank()) { android.widget.Toast.makeText(ctx, tr("Coming soon", "Segera hadir"), android.widget.Toast.LENGTH_SHORT).show(); return }
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    // App card
    Row(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFFFB020).copy(alpha = 0.22f), Color(0xFF7850FF).copy(alpha = 0.20f), c.elevated)))
            .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(30.dp)).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(66.dp).clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(0xFFFFB020), Color(0xFFFF5A7A)))),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.GraphicEq, null, tint = Color(0xFF1A1100), modifier = Modifier.size(38.dp)) }
        Spacer(Modifier.size(16.dp))
        Column {
            Text("Aurova Music", style = AppTheme.type.title2, color = c.label)
            Text(AppUpdater.currentVersionName(ctx), style = AppTheme.type.subhead, color = c.secondaryLabel)
        }
    }

    Spacer(Modifier.height(16.dp))

    // Developer card
    Column(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(c.elevated)
            .border(0.8.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(30.dp)),
    ) {
        Box(
            Modifier.fillMaxWidth().height(130.dp),
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.aurova.music.R.drawable.about_banner),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.Bottom) {
            Box(
                Modifier.padding(top = 0.dp).size(78.dp).clip(CircleShape).background(c.elevated).padding(3.dp).clip(CircleShape),
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.aurova.music.R.drawable.about_profile),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            Text("Jaky", style = AppTheme.type.title2, color = c.label)
            Text(tr("Creator of Aurova", "Pembuat Aurova"), style = AppTheme.type.subhead, color = c.secondaryLabel)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 18.dp, top = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Channel(Icons.AutoMirrored.Rounded.Send, "Telegram") { open(Contact.TELEGRAM) }
            Channel(Icons.Rounded.Campaign, tr("WA Channel", "Saluran WA")) { open(Contact.WA_CHANNEL) }
            Channel(Icons.Rounded.Favorite, tr("Support", "Dukung"), onSupport)
        }
    }
}

@Composable
private fun Channel(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = AppTheme.colors
    Column(Modifier.bounceClick(0.92f, onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(60.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Color(0xFF1C1C1E), modifier = Modifier.size(28.dp)) }
        Spacer(Modifier.height(6.dp))
        Text(label, style = AppTheme.type.footnote, color = c.label)
    }
}
