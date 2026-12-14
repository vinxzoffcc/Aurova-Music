package com.aurova.music.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.aurova.music.data.ProfileStore
import com.aurova.music.data.Streak
import com.aurova.music.playback.LocalPlayerConnection
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.home.Flame
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.enes.innertube.models.AccountInfo

/** The You tab: who you are, today's listening, this week, and Replay, all open on the page. */
@Composable
fun KamuHome(account: AccountInfo?, onOpen: (String) -> Unit, onChat: () -> Unit, onSignIn: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val connection = LocalPlayerConnection.current
    val gEmail = ProfileStore.googleEmail(ctx)
    val name = ProfileStore.name(ctx, account)
    val user = ProfileStore.claimedUsername(ctx) ?: gEmail?.substringBefore('@')?.lowercase()
    val photo = ProfileStore.photo(ctx, account) ?: ProfileStore.googlePhoto(ctx)
    val shape = RoundedCornerShape(26.dp)

    // --- profile
    Row(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().bounceClick(0.98f) { if (gEmail == null) onSignIn() else onOpen("profile") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(76.dp).clip(CircleShape).background(Color(0xFFFFB020)), contentAlignment = Alignment.Center) {
            Text(name.firstOrNull()?.uppercase() ?: "A", style = AppTheme.type.title1, color = Color(0xFF1A1100))
            if (!photo.isNullOrBlank()) AsyncImage(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(76.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(if (gEmail == null) tr("Not signed in", "Belum masuk") else name, style = AppTheme.type.title2, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (gEmail == null) tr("Tap to sign in with Google", "Ketuk buat masuk dengan Google") else "@" + (user ?: ""),
                style = AppTheme.type.subhead, color = c.secondaryLabel, maxLines = 1,
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.tertiaryLabel)
    }

    // --- chips
    Spacer(Modifier.height(16.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Gutter), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Chip(Icons.Rounded.Forum, tr("Listen Together", "Dengar Bersama")) { onChat() }
        Chip(Icons.Rounded.Insights, "Replay") { onOpen("replay") }
    }

    // --- today + streak
    val now = Streak.current(ctx)
    val today = Streak.listenedToday(ctx)
    Spacer(Modifier.height(18.dp))
    Column(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFFFF453A).copy(alpha = 0.18f), c.elevated)))
            .border(0.8.dp, Color.White.copy(alpha = 0.08f), shape).padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("TODAY", "HARI INI"), style = AppTheme.type.footnote, color = c.secondaryLabel)
                Text(
                    if (today) tr("You listened today", "Hari ini udah dengerin") else tr("Nothing yet today", "Belum ada hari ini"),
                    style = AppTheme.type.title3, color = c.label,
                )
            }
            Flame(lit = today, size = 38.dp)
            Spacer(Modifier.width(8.dp))
            Text(com.aurova.music.ui.theme.trd("$now days", "$now hari"), style = AppTheme.type.headline, color = if (today) Color(0xFFFF9F0A) else c.secondaryLabel)
        }
        val recents = connection?.library?.recents?.collectAsState()?.value.orEmpty().take(8)
        if (recents.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(tr("LAST PLAYED", "TERAKHIR DIPUTAR"), style = AppTheme.type.footnote, color = c.secondaryLabel)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                recents.forEach { s ->
                    AsyncImage(
                        s.thumbnailUrl, null, contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(c.fill)
                            .bounceClick(0.92f) { connection?.playSong(s) },
                    )
                }
            }
        }
    }

    // --- this week
    Spacer(Modifier.height(14.dp))
    val week = Streak.week(ctx)
    Column(Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(shape).background(c.elevated).padding(18.dp)) {
        Text(tr("This week", "Pekan ini"), style = AppTheme.type.title3, color = c.label)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            week.forEach { (d, on) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(width = 34.dp, height = 56.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (on) Brush.verticalGradient(listOf(Color(0xFFFF9F0A), Color(0xFFFF453A))) else Brush.verticalGradient(listOf(c.fill, c.fill))),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(d, style = AppTheme.type.footnote, color = c.secondaryLabel)
                }
            }
        }
    }

    // --- replay, open on the page
    Spacer(Modifier.height(14.dp))
    Row(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF5E5CE6).copy(alpha = 0.55f), Color(0xFF0A84FF).copy(alpha = 0.35f))))
            .border(0.8.dp, Color.White.copy(alpha = 0.14f), shape)
            .bounceClick(0.97f) { onOpen("replay") }.padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(tr("LOOK BACK", "KILAS BALIK"), style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.75f))
            Text("Replay", style = AppTheme.type.title2, color = Color.White)
            Text(tr("Your month in music", "Bulanmu dalam musik"), style = AppTheme.type.subhead, color = Color.White.copy(alpha = 0.8f))
        }
        Icon(Icons.Rounded.Insights, null, tint = Color.White, modifier = Modifier.size(34.dp))
    }
}

@Composable
private fun Chip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier.clip(CircleShape).background(c.elevated).border(0.8.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .bounceClick(0.95f, onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.label, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = AppTheme.type.subhead, color = c.label)
    }
}
