package com.aurova.music.ui.chat

import com.aurova.music.ui.components.GlassSwitch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.aurova.music.data.ActiveRoom
import com.aurova.music.data.RoomMember
import com.aurova.music.data.RoomRepo
import com.aurova.music.data.RoomRequest
import com.aurova.music.data.RoomSnapshot
import com.aurova.music.data.RoomState
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.glass.glassChip
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.enes.innertube.models.SongItem
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ------------------------------------------------------------------ sync loop

/** Remembers what we last asked the player to do, so we don't spam it while a song loads. */
private class SyncMem { var sid = ""; var t = 0L }

/**
 * Keeps a room alive while it is open: reads it every 2 s, pings "I'm here", and
 * - host: publishes what is playing; - listener: follows the host (song, play/pause, position).
 * Returns when the room is gone or this user was removed ([onGone] tells which).
 */
suspend fun runRoomLoop(
    code: String, uid: String, name: String, photo: String?, connection: PlayerConnection,
    onSnap: (RoomSnapshot) -> Unit, onGone: (kicked: Boolean) -> Unit,
) {
    var lastPing = 0L; var lastIdx = 0L; var misses = 0
    var prev: RoomState? = null
    val mem = SyncMem()
    try {
        while (true) {
            val r = RoomRepo.snapshot(code).getOrNull()
            if (r != null) {
                val meta = r.meta
                if (meta == null) { misses++; if (misses >= 2) { onGone(false); return } } else {
                    misses = 0
                    onSnap(r)
                    if (uid in r.kicked) { onGone(true); return }
                    val now = System.currentTimeMillis()
                    if (now - lastPing > 10_000) { lastPing = now; RoomRepo.ping(code, uid, name, photo) }
                    if (meta.host == uid) {
                        connection.current.value?.let { RoomRepo.putState(code, it, connection.positionMs.value, connection.isPlaying.value) }
                        if (meta.listed && now - lastIdx > 15_000) { lastIdx = now; RoomRepo.putIndex(meta, r.state, r.members.size) }
                    } else r.state?.let { st -> applyState(connection, st, prev, mem); prev = st }
                }
            }
            delay(2000)
        }
    } finally {
        withContext(NonCancellable) { RoomRepo.leave(code, uid) }
    }
}

private fun applyState(c: PlayerConnection, st: RoomState, prev: RoomState?, mem: SyncMem) {
    val cur = c.current.value
    val now = System.currentTimeMillis()
    if (cur?.id != st.sid) {
        if (mem.sid != st.sid || now - mem.t > 8_000) {
            mem.sid = st.sid; mem.t = now
            c.playSong(SongItem(id = st.sid, title = st.title, artists = st.artist, thumbnailUrl = st.cover))
        }
        return
    }
    val playingNow = c.isPlaying.value
    val target = st.posMs + if (st.playing) 1200 else 0
    if ((prev == null || prev.playing != st.playing) && st.playing != playingNow) c.togglePlayPause()
    if (st.playing && playingNow && kotlin.math.abs(c.positionMs.value - target) > 4000) c.seekTo(target)
    if (!st.playing && prev?.playing == true) c.seekTo(st.posMs)
}

// ------------------------------------------------------------------ create / list

@Composable
fun CreateRoomDialog(defaultName: String, onDismiss: () -> Unit, onCreate: (String, Boolean, Boolean, Boolean) -> Unit) {
    val c = AppTheme.colors
    var name by remember { mutableStateOf(defaultName) }
    var listed by remember { mutableStateOf(true) }
    var requests by remember { mutableStateOf(true) }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(32.dp)).background(c.elevated).padding(22.dp)) {
            Text(tr("New room", "Ruang baru"), style = AppTheme.type.title2, color = c.label)
            Spacer(Modifier.height(14.dp))
            Text(tr("Room name", "Nama ruang"), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.fill).padding(horizontal = 18.dp, vertical = 15.dp)) {
                BasicTextField(
                    value = name, onValueChange = { name = it.take(40) }, singleLine = true, cursorBrush = SolidColor(c.label),
                    textStyle = AppTheme.type.body.copy(color = c.label), modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(8.dp))
            ToggleRow(tr("Show in Active rooms", "Tampilkan di Ruang aktif"), listed) { listed = it }
            ToggleRow(tr("Members can request songs", "Anggota boleh minta lagu"), requests) { requests = it }
            Spacer(Modifier.height(12.dp))
            DialogButton(tr("Create", "Buat"), Modifier.fillMaxWidth(), c.label, c.background) {
                onCreate(name.trim().ifBlank { defaultName }, listed, false, requests)
            }
        }
    }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = AppTheme.type.body, color = AppTheme.colors.label, modifier = Modifier.weight(1f).padding(end = 10.dp))
        GlassSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun ActiveRoomsList(rooms: List<ActiveRoom>, loading: Boolean = false, onJoin: (String) -> Unit) {
    val c = AppTheme.colors
    Column(Modifier.padding(horizontal = Gutter)) {
        Row(Modifier.padding(bottom = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (rooms.isNotEmpty()) androidx.compose.ui.graphics.Color(0xFF30D158) else c.tertiaryLabel))
            Spacer(Modifier.size(8.dp))
            Text(tr("Active rooms", "Ruang aktif") + if (rooms.isNotEmpty()) " · ${rooms.size}" else "", style = AppTheme.type.subhead, color = c.secondaryLabel)
        }
        if (loading) Box(Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) { LoaderTile(72.dp) }
        else if (rooms.isEmpty()) Text(tr("No active rooms right now. Open one!", "Belum ada ruang aktif. Buka satu yuk!"), style = AppTheme.type.footnote, color = c.tertiaryLabel)
        rooms.forEach { r ->
            Row(Modifier.fillMaxWidth().bounceClick(0.97f) { onJoin(r.code) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(62.dp).clip(RoundedCornerShape(16.dp)).background(c.fill)) {
                    if (r.cover != null) AsyncImage(r.cover, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.size(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = AppTheme.type.headline, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("@${r.hostName} · ${r.listeners} " + tr("listening", "pendengar"), style = AppTheme.type.subhead, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (r.title.isNotBlank()) Text("♪ ${r.title}", style = AppTheme.type.footnote, color = c.tertiaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ inside a room

private fun mmss(ms: Long): String { val s = (ms / 1000).coerceAtLeast(0); return "%d:%02d".format(s / 60, s % 60) }

@Composable
fun RoomPanel(
    snap: RoomSnapshot?, isHost: Boolean, connection: PlayerConnection, myUid: String,
    onProfile: (String, String) -> Unit, onAdd: () -> Unit, onRequests: () -> Unit, onInvite: () -> Unit,
) {
    val c = AppTheme.colors
    val song by connection.current.collectAsStateWithLifecycle()
    val pos by connection.positionMs.collectAsStateWithLifecycle()
    val dur by connection.durationMs.collectAsStateWithLifecycle()
    Column(Modifier.padding(horizontal = Gutter)) {
        if ((snap?.members?.size ?: 0) <= 1) {
            val me = snap?.members?.firstOrNull()
            Column(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    Modifier.size(width = 220.dp, height = 112.dp).clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = 0.07f)),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    AvatarImage(me?.photo, me?.name ?: "A", 62.dp)
                    Box(Modifier.width(18.dp).height(2.dp).background(Color.White.copy(alpha = 0.35f)))
                    Box(Modifier.size(9.dp).clip(CircleShape).background(Color.White))
                    Box(Modifier.width(18.dp).height(2.dp).background(Color.White.copy(alpha = 0.35f)))
                    Box(
                        Modifier.size(62.dp).clip(CircleShape).border(2.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Add, null, tint = Color.White.copy(alpha = 0.5f)) }
                }
                Spacer(Modifier.height(12.dp))
                Text(tr("Waiting for friends to join", "Menunggu teman bergabung"), style = AppTheme.type.headline, color = c.label)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.bounceClick(0.95f, onInvite).clip(RoundedCornerShape(1000.dp)).background(c.label).padding(horizontal = 26.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, null, tint = c.background, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(tr("Invite friends", "Undang teman"), style = AppTheme.type.body, color = c.background)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(78.dp).clip(RoundedCornerShape(16.dp)).background(c.fill)) {
                song?.thumbnailUrl?.let { AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(song?.title ?: tr("Nothing playing", "Belum ada lagu"), style = AppTheme.type.title3, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song?.artists.orEmpty(), style = AppTheme.type.body, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                val frac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
                Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))) {
                    Box(Modifier.fillMaxWidth(frac).height(4.dp).background(Color.White.copy(alpha = 0.9f)))
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text(mmss(pos), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.weight(1f))
                    Text(mmss(dur), style = AppTheme.type.footnote, color = c.secondaryLabel)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val hostName = snap?.meta?.hostName.orEmpty()
        Text(
            if (isHost) tr("You control the music", "Kamu yang mengatur musik") else "@$hostName " + tr("controls the music", "yang mengatur musik"),
            style = AppTheme.type.body, color = c.secondaryLabel,
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            snap?.members.orEmpty().forEach { m ->
                Column(Modifier.bounceClick(0.92f) { onProfile(m.uid, m.name) }.width(64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box {
                        AvatarImage(m.photo, m.name, 54.dp)
                        if (m.uid == snap?.meta?.host) Text("👑", modifier = Modifier.align(Alignment.TopEnd))
                    }
                    Text(if (m.uid == myUid) tr("You", "Kamu") else m.name, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val canAdd = isHost || snap?.meta?.allowRequests == true
            RoomAction(Icons.Rounded.SkipNext, tr("Next", "Berikutnya"), enabled = isHost) { connection.skipNext() }
            RoomAction(Icons.Rounded.Add, tr("Add song", "Tambah lagu"), enabled = canAdd, onClick = onAdd)
            RoomAction(Icons.Rounded.Inbox, tr("Requests", "Permintaan"), badge = snap?.requests?.size ?: 0, enabled = true, onClick = onRequests)
            RoomAction(Icons.Rounded.Share, tr("Invite", "Undang"), enabled = true, onClick = onInvite)
        }
    }
}

@Composable
private fun RoomAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, badge: Int = 0, enabled: Boolean, onClick: () -> Unit) {
    val c = AppTheme.colors
    Column(Modifier.width(80.dp).alpha(if (enabled) 1f else 0.4f).bounceClick(0.9f) { if (enabled) onClick() }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(58.dp).glassChip(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.label, modifier = Modifier.size(26.dp))
            if (badge > 0) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp).clip(CircleShape).background(Color(0xFFFF453A)), contentAlignment = Alignment.Center) {
                Text("$badge", style = AppTheme.type.footnote, color = Color.White)
            }
        }
        Text(label, style = AppTheme.type.footnote, color = c.label, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
    }
}

// ------------------------------------------------------------------ add song / requests / kick

@Composable
fun AddSongDialog(isHost: Boolean, connection: PlayerConnection, onPick: (SongItem) -> Unit, onDismiss: () -> Unit) {
    val c = AppTheme.colors
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    val results = remember { mutableStateListOf<SongItem>() }
    var busy by remember { mutableStateOf(false) }
    fun search() { if (q.isBlank()) return; busy = true; scope.launch { val r = connection.searchSongList(q.trim()); results.clear(); results.addAll(r.take(12)); busy = false } }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(30.dp)).background(c.elevated).padding(20.dp).heightIn(max = 520.dp)) {
            Text(if (isHost) tr("Add song", "Tambah lagu") else tr("Request a song", "Minta lagu"), style = AppTheme.type.title3, color = c.label)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.fill).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = q, onValueChange = { q = it }, singleLine = true, cursorBrush = SolidColor(c.label), textStyle = AppTheme.type.body.copy(color = c.label),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner -> if (q.isEmpty()) Text(tr("Search song", "Cari lagu"), style = AppTheme.type.body, color = c.secondaryLabel); inner() },
                )
                DialogButton(if (busy) "…" else tr("Search", "Cari"), Modifier.width(84.dp), c.label, c.background) { search() }
            }
            Spacer(Modifier.height(10.dp))
            Column(Modifier.verticalScroll(rememberScrollState())) {
                results.forEach { s ->
                    Row(Modifier.fillMaxWidth().bounceClick(0.97f) { onPick(s) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).background(c.fill)) {
                            if (s.thumbnailUrl != null) AsyncImage(s.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.size(12.dp))
                        Column {
                            Text(s.title, style = AppTheme.type.body, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(s.artists, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RequestsDialog(requests: List<RoomRequest>, isHost: Boolean, onPlay: (RoomRequest) -> Unit, onRemove: (RoomRequest) -> Unit, onDismiss: () -> Unit) {
    val c = AppTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(30.dp)).background(c.elevated).padding(20.dp).heightIn(max = 520.dp)) {
            Text(tr("Requests", "Permintaan"), style = AppTheme.type.title3, color = c.label)
            Spacer(Modifier.height(10.dp))
            if (requests.isEmpty()) Text(tr("No requests yet.", "Belum ada permintaan."), style = AppTheme.type.body, color = c.secondaryLabel)
            Column(Modifier.verticalScroll(rememberScrollState())) {
                requests.forEach { r ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).background(c.fill)) {
                            if (r.song.thumbnailUrl != null) AsyncImage(r.song.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.song.title, style = AppTheme.type.body, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(tr("from ", "dari ") + r.by, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1)
                        }
                        if (isHost) {
                            Box(Modifier.bounceClick(0.88f) { onPlay(r) }.clip(CircleShape).background(c.label).padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text(tr("Play", "Putar"), style = AppTheme.type.footnote, color = c.background)
                            }
                            Spacer(Modifier.size(6.dp))
                            Box(Modifier.bounceClick(0.88f) { onRemove(r) }.clip(CircleShape).background(c.fill).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("✕", style = AppTheme.type.footnote, color = c.label)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KickDialog(members: List<RoomMember>, myUid: String, onKick: (RoomMember) -> Unit, onDismiss: () -> Unit) {
    val c = AppTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(30.dp)).background(c.elevated).padding(20.dp).heightIn(max = 480.dp)) {
            Text(tr("Remove member", "Keluarkan anggota"), style = AppTheme.type.title3, color = c.label)
            Spacer(Modifier.height(10.dp))
            val others = members.filter { it.uid != myUid }
            if (others.isEmpty()) Text(tr("Nobody else is here.", "Belum ada anggota lain."), style = AppTheme.type.body, color = c.secondaryLabel)
            Column(Modifier.verticalScroll(rememberScrollState())) {
                others.forEach { m ->
                    Row(Modifier.fillMaxWidth().bounceClick(0.97f) { onKick(m) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AvatarImage(m.photo, m.name, 42.dp)
                        Spacer(Modifier.size(12.dp))
                        Text(m.name, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tr("Remove", "Keluarkan"), style = AppTheme.type.footnote, color = Color(0xFFFF453A))
                    }
                }
            }
        }
    }
}
