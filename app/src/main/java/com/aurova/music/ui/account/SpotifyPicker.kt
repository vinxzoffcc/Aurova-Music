package com.aurova.music.ui.account

import com.aurova.music.ui.components.glassCard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aurova.music.data.SpotifyAuth
import com.aurova.music.playback.LocalPlayerConnection
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.aurova.music.ui.theme.trd
import kotlinx.coroutines.launch

/** Your Spotify playlists (after the official sign-in): tap one to match it into a new playlist. */
@Composable
fun SpotifyPicker(onDismiss: () -> Unit, onCreated: (String) -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val conn = LocalPlayerConnection.current ?: return
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var items by remember { mutableStateOf<List<SpotifyAuth.Pl>?>(null) }
    var failed by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        SpotifyAuth.playlists(ctx).onSuccess { items = it }.onFailure { failed = it.message ?: "error" }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.glassCard(28.dp, solid = true).padding(20.dp)) {
            Text(tr("Your Spotify playlists", "Playlist Spotify kamu"), style = AppTheme.type.title3, color = c.label)
            Spacer(Modifier.height(12.dp))
            when {
                failed != null -> Text(tr("Couldn’t load your playlists. ", "Playlist tidak bisa dimuat. ") + failed, style = AppTheme.type.body, color = c.secondaryLabel)
                items == null -> Text(tr("Loading…", "Memuat…"), style = AppTheme.type.body, color = c.secondaryLabel)
                items!!.isEmpty() -> Text(tr("No playlists found", "Tidak ada playlist"), style = AppTheme.type.body, color = c.secondaryLabel)
                else -> Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    items!!.forEach { p ->
                        Row(
                            Modifier.fillMaxWidth().bounceClick(0.97f) {
                                onDismiss()
                                scope.launch {
                                    SpotifyAuth.tracks(ctx, p).onSuccess { d -> conn.importSpotify("", preloaded = d, onCreated = onCreated) }
                                        .onFailure { android.widget.Toast.makeText(ctx, tr("Couldn’t read that playlist", "Playlist tidak bisa dibaca"), android.widget.Toast.LENGTH_SHORT).show() }
                                }
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(if (p.id == "liked") tr("Liked Songs", "Lagu yang disukai") else p.name, style = AppTheme.type.headline, color = c.label, maxLines = 1)
                                Text(trd("${p.count} songs", "${p.count} lagu"), style = AppTheme.type.footnote, color = c.secondaryLabel)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).bounceClick(0.95f) { SpotifyAuth.disconnect(ctx); onDismiss() }.clip(RoundedCornerShape(1000.dp)).background(c.fill).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text(tr("Disconnect", "Putuskan"), style = AppTheme.type.subhead, color = c.label)
                }
                Box(Modifier.weight(1f).bounceClick(0.95f, onDismiss).clip(RoundedCornerShape(1000.dp)).background(c.label).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text(tr("Close", "Tutup"), style = AppTheme.type.subhead, color = c.background)
                }
            }
        }
    }
}
