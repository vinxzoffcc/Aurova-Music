package com.aurova.music.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.aurova.music.data.ProfileStore
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.enes.innertube.models.AccountInfo

/** The Settings landing page: a profile card, four big tiles and colourful grouped rows. */
@Composable
fun SettingsHome(account: AccountInfo?, onSection: (String) -> Unit, onIsland: () -> Unit, onOpen: (String) -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val name = ProfileStore.name(ctx, account)
    val user = ProfileStore.claimedUsername(ctx)

    // --- search
    var query by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    Row(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.elevated).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = c.secondaryLabel, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(10.dp))
        androidx.compose.foundation.text.BasicTextField(
            value = query, onValueChange = { v: String -> query = v }, singleLine = true, modifier = Modifier.weight(1f),
            textStyle = AppTheme.type.body.copy(color = c.label),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(Color(0xFFFFB020)),
            decorationBox = { inner: @Composable () -> Unit -> Box { if (query.isEmpty()) Text(tr("Search settings", "Cari pengaturan"), style = AppTheme.type.body, color = c.tertiaryLabel); inner() } },
        )
        if (query.isNotEmpty()) Icon(Icons.Rounded.Close, null, tint = c.secondaryLabel, modifier = Modifier.size(20.dp).clickable { query = "" })
    }
    Spacer(Modifier.height(14.dp))
    class Entry(val title: String, val keys: String, val target: String, val icon: ImageVector)
    val entries = listOf(
        Entry(tr("Appearance", "Tampilan"), "color glass language theme warna bahasa kaca", "look", Icons.Rounded.Palette),
        Entry(tr("Playback", "Pemutaran"), "offline cache crossfade download unduh", "play", Icons.Rounded.PlayCircle),
        Entry(tr("Sound", "Suara"), "equalizer quality kualitas sound check", "sound", Icons.Rounded.GraphicEq),
        Entry(tr("Lyrics", "Lirik"), "lock screen terjemahan translate layar kunci", "lyrics", Icons.Rounded.Lyrics),
        Entry("Dynamic Island", "kapsul capsule accessibility aksesibilitas", "@island", Icons.Rounded.PhoneAndroid),
        Entry(tr("Profile and chat", "Profil dan obrolan"), "username nama foto name photo", "@profile", Icons.Rounded.Edit),
        Entry(tr("Automatic", "Otomatis"), "auto resume bluetooth", "auto", Icons.Rounded.AutoMode),
        Entry(tr("Backup", "Cadangan"), "restore pulihkan", "backup", Icons.Rounded.CloudUpload),
        Entry(tr("More", "Lainnya"), "skip silence hening layar screen cache", "extra", Icons.Rounded.Tune),
        Entry(tr("Report a problem", "Laporkan masalah"), "bug lapor", "help", Icons.Rounded.BugReport),
        Entry(tr("About Aurova", "Tentang Aurova"), "version update versi", "about", Icons.Rounded.Info),
    )
    if (query.isNotBlank()) {
        val q = query.trim().lowercase()
        val hits = entries.filter { (it.title + " " + it.keys).lowercase().contains(q) }
        Group(tr("Results", "Hasil")) {
            if (hits.isEmpty()) Text(tr("Nothing found", "Tidak ditemukan"), style = AppTheme.type.body, color = c.secondaryLabel, modifier = Modifier.padding(16.dp))
            hits.forEachIndexed { i, h ->
                Row2(h.icon, Color(0xFF0A84FF), h.title, "", last = i == hits.lastIndex) {
                    when (h.target) { "@island" -> onIsland(); "@profile" -> onOpen("profile"); else -> onSection(h.target) }
                }
            }
        }
        return
    }

    // --- profile card
    Row(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFFFB020).copy(alpha = 0.26f), Color(0xFF7850FF).copy(alpha = 0.22f), Color(0xFF1C1C1E))))
            .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(28.dp))
            .bounceClick(0.97f) { onOpen("profile") }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFFFB020), Color(0xFFFF5A7A)))), contentAlignment = Alignment.Center) {
            val photo = account?.photoUrl
            if (!photo.isNullOrBlank()) AsyncImage(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.size(58.dp))
            else Text(name.firstOrNull()?.uppercase() ?: "A", style = AppTheme.type.title2, color = Color(0xFF1A1100))
        }
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = AppTheme.type.title3, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (user != null) "@$user" else tr("Set up your profile", "Atur profil lu"),
                style = AppTheme.type.subhead, color = c.secondaryLabel, maxLines = 1,
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.secondaryLabel)
    }

    // --- listening streak
    Spacer(Modifier.height(12.dp))
    StreakCard()

    // --- four big tiles
    Spacer(Modifier.height(14.dp))
    Column(Modifier.padding(horizontal = Gutter), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Icons.Rounded.Palette, tr("Appearance", "Tampilan"), tr("Color, glass, language", "Warna, kaca, bahasa"), Color(0xFF7850FF), Modifier.weight(1f)) { onSection("look") }
            Tile(Icons.Rounded.PlayCircle, tr("Playback", "Pemutaran"), tr("Offline, cache, crossfade", "Offline, cache, crossfade"), Color(0xFF1FB5A8), Modifier.weight(1f)) { onSection("play") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Icons.Rounded.GraphicEq, tr("Sound", "Suara"), tr("Equalizer and quality", "Equalizer dan kualitas"), Color(0xFFFF5A7A), Modifier.weight(1f)) { onSection("sound") }
            Tile(Icons.Rounded.Lyrics, tr("Lyrics", "Lirik"), tr("Lock screen, translation", "Layar kunci, terjemahan"), Color(0xFFFFA11A), Modifier.weight(1f)) { onSection("lyrics") }
        }
    }

    // --- grouped rows
    Spacer(Modifier.height(20.dp))
    Group(tr("Features", "Fitur")) {
        Row2(Icons.Rounded.PhoneAndroid, Color(0xFF0A84FF), "Dynamic Island", tr("Capsule on top of every app", "Kapsul di atas semua aplikasi"), onClick = onIsland)
        Row2(Icons.Rounded.Edit, Color(0xFF30B0C7), tr("Profile and chat", "Profil dan obrolan"), tr("Name, username, photo, stats", "Nama, username, foto, statistik")) { onOpen("profile") }
        Row2(Icons.Rounded.AutoMode, Color(0xFF8E8E93), tr("Automatic", "Otomatis"), tr("Auto resume, new release alerts", "Lanjut otomatis, notifikasi rilis baru")) { onSection("auto") }
        Row2(Icons.Rounded.CloudUpload, Color(0xFF34C759), tr("Backup", "Cadangan"), tr("Save or restore your data", "Simpan atau pulihkan data lu")) { onSection("backup") }
        Row2(Icons.Rounded.Tune, Color(0xFFAF52DE), tr("More", "Lainnya"), tr("Skip silence, keep screen on, clear cache", "Lewati hening, layar nyala, bersihkan cache"), last = true) { onSection("extra") }
    }
    Spacer(Modifier.height(16.dp))
    Group(tr("Support", "Dukungan")) {
        Row2(Icons.Rounded.BugReport, Color(0xFFFF9F0A), tr("Report a problem", "Laporkan masalah"), tr("Text and screenshots", "Teks dan tangkapan layar")) { onSection("help") }
        Row2(Icons.Rounded.Info, Color(0xFF5E5CE6), tr("About Aurova", "Tentang Aurova"), tr("Version, updates, support", "Versi, pembaruan, dukungan"), last = true) { onSection("about") }
    }
}

@Composable
private fun Tile(icon: ImageVector, title: String, subtitle: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(color.copy(alpha = 0.95f), color.copy(alpha = 0.55f))))
            .bounceClick(0.94f, onClick).padding(16.dp),
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.24f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(title, style = AppTheme.type.headline, color = Color.White, maxLines = 1)
        Text(subtitle, style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    val c = AppTheme.colors
    Text(title.uppercase(), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(start = Gutter + 14.dp, bottom = 6.dp))
    Column(Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.elevated)) { content() }
}

@Composable
private fun Row2(icon: ImageVector, color: Color, title: String, subtitle: String, last: Boolean = false, onClick: () -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().bounceClick(0.98f, onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.7f)))),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(21.dp)) }
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = AppTheme.type.body, color = c.label)
            Text(subtitle, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.secondaryLabel)
    }
    if (!last) Box(Modifier.padding(start = 66.dp).fillMaxWidth().height(0.5.dp).background(c.separator.copy(alpha = 0.4f)))
}

@Composable
private fun StreakCard() {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val now = androidx.compose.runtime.remember { com.aurova.music.data.Streak.current(ctx) }
    val best = androidx.compose.runtime.remember { com.aurova.music.data.Streak.best(ctx) }
    val week = androidx.compose.runtime.remember { com.aurova.music.data.Streak.week(ctx) }
    val today = androidx.compose.runtime.remember { com.aurova.music.data.Streak.listenedToday(ctx) }
    val flame = if (now > 0) Color(0xFFFF9F0A) else c.tertiaryLabel
    Column(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(flame.copy(alpha = 0.22f), c.elevated)))
            .border(0.8.dp, flame.copy(alpha = 0.25f), RoundedCornerShape(24.dp)).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(flame.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.LocalFireDepartment, null, tint = flame, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (now > 0) com.aurova.music.ui.theme.trd("$now-day streak", "Streak $now hari") else tr("No streak yet", "Belum ada streak"),
                    style = AppTheme.type.title3, color = c.label,
                )
                Text(
                    if (now == 0) tr("Play a song to start one", "Putar lagu buat mulai")
                    else if (today) com.aurova.music.ui.theme.trd("Best: $best days", "Rekor: $best hari")
                    else tr("Play a song today to keep it alive", "Putar lagu hari ini biar nggak putus"),
                    style = AppTheme.type.footnote, color = c.secondaryLabel,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            week.forEach { (d, on) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(if (on) Color(0xFFFF9F0A) else c.fill), contentAlignment = Alignment.Center) {
                        if (on) Icon(Icons.Rounded.LocalFireDepartment, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Text(d, style = AppTheme.type.footnote, color = c.secondaryLabel)
                }
            }
        }
    }
}
