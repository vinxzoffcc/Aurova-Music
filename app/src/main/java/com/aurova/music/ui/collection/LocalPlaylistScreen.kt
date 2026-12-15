package com.aurova.music.ui.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurova.music.data.LocalPlaylists
import com.aurova.music.playback.LocalPlayerConnection
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.library.BackRow
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.aurova.music.ui.theme.trd
import com.enes.innertube.models.SongItem

/** A playlist kept on this phone: play it, add songs, remove songs. */
@Composable
fun LocalPlaylistScreen(id: String, onBack: () -> Unit) {
    val c = AppTheme.colors
    val all by LocalPlaylists.all.collectAsStateWithLifecycle()
    val conn = LocalPlayerConnection.current
    val pl = all.firstOrNull { it.id == id }
    var adding by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(c.background)) {
        BackRow(label = pl?.name ?: "", onBack = onBack)
        if (pl == null) {
            Text(tr("This playlist is gone.", "Playlist ini sudah hilang."), style = AppTheme.type.body, color = c.secondaryLabel, modifier = Modifier.padding(20.dp))
            return@Column
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(132.dp).clip(RoundedCornerShape(22.dp)).background(c.elevated), contentAlignment = Alignment.Center) {
                    val art = pl.songs.firstOrNull()?.thumbnailUrl
                    if (art != null) AsyncImage(art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = c.secondaryLabel, modifier = Modifier.size(44.dp))
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(pl.name, style = AppTheme.type.title2, color = c.label, maxLines = 2)
                    Spacer(Modifier.height(6.dp))
                    Text(trd("${pl.songs.size} songs", "${pl.songs.size} lagu"), style = AppTheme.type.footnote, color = c.secondaryLabel)
                    Text(tr("Saved on this phone", "Disimpan di perangkat ini"), style = AppTheme.type.footnote, color = c.tertiaryLabel)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).bounceClick(0.95f) { conn?.play(pl.songs) }.clip(RoundedCornerShape(1000.dp)).background(c.label).padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = c.background, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Play", "Putar"), style = AppTheme.type.subhead, color = c.background)
                }
                Row(
                    Modifier.weight(1f).bounceClick(0.95f) { conn?.play(pl.songs, shuffle = true) }.clip(RoundedCornerShape(1000.dp)).background(c.fill).padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Shuffle, null, tint = c.label, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Shuffle", "Acak"), style = AppTheme.type.subhead, color = c.label)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().bounceClick(0.97f) { adding = true }.clip(RoundedCornerShape(1000.dp)).background(c.fill).padding(vertical = 13.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Add, null, tint = c.label, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Add songs", "Tambah lagu"), style = AppTheme.type.subhead, color = c.label)
            }
            Spacer(Modifier.height(18.dp))
            if (pl.songs.isEmpty()) {
                Text(tr("No songs yet. Add some from your recent or favourite songs.", "Belum ada lagu. Tambah dari lagu terbaru atau favorit kamu."), style = AppTheme.type.body, color = c.secondaryLabel)
            }
            pl.songs.forEachIndexed { i, s ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clickable { conn?.play(pl.songs, startIndex = i) }, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(c.elevated)) {
                            s.thumbnailUrl?.let { AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.title, style = AppTheme.type.headline, color = c.label, maxLines = 1)
                            Text(s.artists, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1)
                        }
                    }
                    IconButton(onClick = { LocalPlaylists.remove(pl.id, s.id) }) {
                        Icon(Icons.Rounded.Close, null, tint = c.secondaryLabel)
                    }
                }
            }
            Spacer(Modifier.height(120.dp))
        }
    }

    if (adding && pl != null && conn != null) {
        val recents by conn.library.recents.collectAsStateWithLifecycle()
        val favorites by conn.library.favorites.collectAsStateWithLifecycle()
        val inList = pl.songs.map { it.id }.toSet()
        val candidates: List<SongItem> = (favorites + recents).distinctBy { it.id }.filterNot { it.id in inList }
        Dialog(onDismissRequest = { adding = false }) {
            Column(Modifier.clip(RoundedCornerShape(28.dp)).background(c.elevated).padding(20.dp)) {
                Text(tr("Add songs", "Tambah lagu"), style = AppTheme.type.title3, color = c.label)
                Spacer(Modifier.height(10.dp))
                if (candidates.isEmpty()) {
                    Text(tr("Play a few songs first, they show up here.", "Putar beberapa lagu dulu, nanti muncul di sini."), style = AppTheme.type.body, color = c.secondaryLabel)
                }
                Column(Modifier.height(360.dp).verticalScroll(rememberScrollState())) {
                    candidates.take(60).forEach { s ->
                        Row(Modifier.fillMaxWidth().bounceClick(0.97f) { LocalPlaylists.add(pl.id, listOf(s)) }.padding(vertical = 9.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(s.title, style = AppTheme.type.headline, color = c.label, maxLines = 1)
                                Text(s.artists, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().bounceClick(0.95f) { adding = false }.clip(RoundedCornerShape(1000.dp)).background(c.label).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text(tr("Done", "Selesai"), style = AppTheme.type.subhead, color = c.background)
                }
            }
        }
    }
}
