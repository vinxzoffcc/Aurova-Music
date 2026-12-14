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

/** Settings landing: profile, search, and neutral list rows that follow the app theme. */
@Composable
fun SettingsHome(account: AccountInfo?, onSection: (String) -> Unit, onIsland: () -> Unit, onOpen: (String) -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val name = ProfileStore.name(ctx, account)
    val user = ProfileStore.claimedUsername(ctx) ?: ProfileStore.googleEmail(ctx)?.substringBefore('@')?.lowercase()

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
            cursorBrush = androidx.compose.ui.graphics.SolidColor(c.label),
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
        Entry(tr("Profile and chat", "Profil dan obrolan"), "profil chat username foto", "@profile", Icons.Rounded.Edit),
        Entry(tr("Automatic", "Otomatis"), "resume notifikasi rilis", "auto", Icons.Rounded.AutoMode),
        Entry(tr("Backup", "Cadangan"), "backup restore cloud cadangan", "backup", Icons.Rounded.CloudUpload),
        Entry(tr("More", "Lainnya"), "skip silence cache layar", "extra", Icons.Rounded.Tune),
        Entry(tr("Report a problem", "Laporkan masalah"), "bug report masalah", "help", Icons.Rounded.BugReport),
        Entry(tr("About Aurova", "Tentang Aurova"), "versi about", "about", Icons.Rounded.Info),
        Entry(tr("Streak", "Streak"), "streak api flame", "streak", Icons.Rounded.LocalFireDepartment),
    )
    if (query.isNotBlank()) {
        val q = query.lowercase()
        val hits = entries.filter { it.title.lowercase().contains(q) || it.keys.contains(q) }
        Group(tr("Results", "Hasil")) {
            if (hits.isEmpty()) {
                Text(tr("No matches", "Tidak ada hasil"), style = AppTheme.type.body, color = c.secondaryLabel, modifier = Modifier.padding(16.dp))
            }
            hits.forEachIndexed { i, h ->
                SettingRow(h.icon, h.title, "", last = i == hits.lastIndex) {
                    when (h.target) { "@island" -> onIsland(); "@profile" -> onOpen("profile"); else -> onSection(h.target) }
                }
            }
        }
        return
    }

    // --- profile card (theme-neutral)
    Row(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(c.elevated)
            .border(0.8.dp, c.separator.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .bounceClick(0.97f) { onOpen("profile") }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(54.dp).clip(CircleShape).background(c.fill), contentAlignment = Alignment.Center) {
            val photo = account?.photoUrl
            if (!photo.isNullOrBlank()) AsyncImage(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.size(54.dp).clip(CircleShape))
            else Text(name.firstOrNull()?.uppercase() ?: "A", style = AppTheme.type.title2, color = c.label)
        }
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = AppTheme.type.title3, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (user != null) "@$user" else tr("Set up your profile", "Atur profil"),
                style = AppTheme.type.subhead, color = c.secondaryLabel, maxLines = 1,
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.secondaryLabel)
    }

    // --- main sections as list rows (same style as Features)
    Spacer(Modifier.height(18.dp))
    Group(tr("Settings", "Pengaturan")) {
        SettingRow(Icons.Rounded.Palette, tr("Appearance", "Tampilan"), tr("Color, glass, language", "Warna, kaca, bahasa")) { onSection("look") }
        SettingRow(Icons.Rounded.PlayCircle, tr("Playback", "Pemutaran"), tr("Offline, cache, crossfade", "Offline, cache, crossfade")) { onSection("play") }
        SettingRow(Icons.Rounded.GraphicEq, tr("Sound", "Suara"), tr("Equalizer and quality", "Equalizer dan kualitas")) { onSection("sound") }
        SettingRow(Icons.Rounded.Lyrics, tr("Lyrics", "Lirik"), tr("Lock screen, translation", "Layar kunci, terjemahan"), last = true) { onSection("lyrics") }
    }

    Spacer(Modifier.height(16.dp))
    Group(tr("Features", "Fitur")) {
        SettingRow(Icons.Rounded.PhoneAndroid, "Dynamic Island", tr("Capsule on top of every app", "Kapsul di atas semua aplikasi"), onClick = onIsland)
        SettingRow(Icons.Rounded.Edit, tr("Profile and chat", "Profil dan obrolan"), tr("Name, username, photo, stats", "Nama, username, foto, statistik")) { onOpen("profile") }
        SettingRow(Icons.Rounded.AutoMode, tr("Automatic", "Otomatis"), tr("Auto resume, new release alerts", "Lanjut otomatis, notifikasi rilis baru")) { onSection("auto") }
        SettingRow(Icons.Rounded.CloudUpload, tr("Backup", "Cadangan"), tr("Save or restore your data", "Simpan atau pulihkan data kamu")) { onSection("backup") }
        SettingRow(Icons.Rounded.Tune, tr("More", "Lainnya"), tr("Skip silence, keep screen on, clear cache", "Lewati hening, layar nyala, bersihkan cache"), last = true) { onSection("extra") }
    }
    Spacer(Modifier.height(16.dp))
    Group(tr("Support", "Dukungan")) {
        SettingRow(Icons.Rounded.BugReport, tr("Report a problem", "Laporkan masalah"), tr("Text and screenshots", "Teks dan tangkapan layar")) { onSection("help") }
        SettingRow(Icons.Rounded.Info, tr("About Aurova", "Tentang Aurova"), tr("Version, updates, support", "Versi, pembaruan, dukungan"), last = true) { onSection("about") }
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String, last: Boolean = false, onClick: () -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .bounceClick(0.98f, onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(c.fill),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = c.label, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = AppTheme.type.body, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.tertiaryLabel, modifier = Modifier.size(20.dp))
    }
    if (!last) Box(Modifier.fillMaxWidth().padding(start = 62.dp).height(0.5.dp).background(c.separator.copy(alpha = 0.45f)))
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    val c = AppTheme.colors
    Text(
        title.uppercase(),
        style = AppTheme.type.footnote,
        color = c.secondaryLabel,
        modifier = Modifier.padding(horizontal = Gutter + 4.dp, vertical = 6.dp),
    )
    Column(
        Modifier
            .padding(horizontal = Gutter)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.elevated),
    ) { content() }
}
