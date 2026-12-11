package com.aurova.music.ui.chat

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.aurova.music.data.ChatMessage
import com.aurova.music.data.ChatRepo
import com.aurova.music.playback.LocalPlayerConnection
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.glass.glassChip
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.enes.innertube.models.SongItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** "Dengar Bersama": public chat and private rooms. Requires a Google sign-in. */
@Composable
fun ChatScreen(onBack: () -> Unit, onSignIn: () -> Unit) {
    val c = AppTheme.colors
    val connection = LocalPlayerConnection.current ?: return
    val ctx = LocalContext.current
    val loggedIn by connection.auth.isLoggedIn.collectAsStateWithLifecycle()
    val account by connection.auth.account.collectAsStateWithLifecycle()
    val uid = remember { ChatRepo.installId(ctx) }
    var tab by rememberSaveable { mutableIntStateOf(1) }          // 0 = rooms, 1 = public chat
    var room by rememberSaveable { mutableStateOf<String?>(null) }
    var online by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var rules by remember { mutableStateOf(false) }

    LaunchedEffect(loggedIn) {
        while (loggedIn) {
            ChatRepo.online(uid).onSuccess { online = it }
            delay(20_000)
        }
    }

    val bottomInset = com.aurova.music.ui.components.LocalBottomInset.current
    val imeOpen = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(bottom = if (imeOpen) 0.dp else bottomInset).imePadding()) {
        // Header: glass back button, title, glass "more" button.
        Box(Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 12.dp)) {
            GlassCircle(Modifier.align(Alignment.CenterStart), onClick = { if (room != null) room = null else onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Geri"), tint = c.label, modifier = Modifier.size(24.dp))
            }
            Text(
                when {
                    room == null -> tr("Listen Together", "Dengar Bersama")
                    room == "umum" -> tr("Public chat", "Obrolan umum")
                    else -> tr("Room ", "Ruang ") + room!!.removePrefix("r_")
                },
                style = AppTheme.type.headline, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).widthIn(max = 220.dp),
            )
            GlassCircle(Modifier.align(Alignment.CenterEnd), onClick = { menu = !menu }) {
                Icon(Icons.Rounded.MoreHoriz, null, tint = c.label, modifier = Modifier.size(24.dp))
            }
        }

        if (!loggedIn) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = Gutter + 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(tr("Sign in to chat", "Masuk untuk mengobrol"), style = AppTheme.type.title2, color = c.label)
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("Pick your Google account and tap Continue. Your name and photo show in the chat.",
                        "Pilih akun Google lu, lalu ketuk Lanjutkan. Nama dan foto akun tampil di obrolan."),
                    style = AppTheme.type.footnote, color = c.secondaryLabel,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                Box(
                    Modifier.fillMaxWidth().bounceClick(0.94f, onSignIn).clip(RoundedCornerShape(26.dp)).background(c.label).padding(vertical = 17.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(tr("Continue with Google", "Lanjutkan dengan Google"), style = AppTheme.type.body, color = c.background) }
            }
        } else {
            val myName = account?.name ?: tr("User", "Pengguna")
            val myPhoto = account?.photoUrl
            if (room == null) {
                Segmented(listOf(tr("Rooms", "Ruang"), tr("Public chat", "Obrolan umum")), tab) { i ->
                    tab = i; if (i == 1) room = "umum"
                }
                Text(
                    "$online " + tr("people online", "orang online"),
                    style = AppTheme.type.subhead, color = c.secondaryLabel,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                RoomPicker { room = it }
            } else {
                Text(
                    (if (room!!.startsWith("r_")) tr("Room code: ", "Kode ruang: ") + room!!.removePrefix("r_") + " · " else "") +
                        "$online " + tr("people online", "orang online"),
                    style = AppTheme.type.subhead, color = c.secondaryLabel,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                ChatRoom(room!!, uid, myName, myPhoto)
            }
        }
    }

    // "More" dropdown
    if (menu) {
        Box(Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { menu = false }) {
            Row(
                Modifier.statusBarsPadding().padding(top = 72.dp, end = Gutter, start = 90.dp).align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(24.dp)).background(c.elevated).border(0.5.dp, c.separator.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                    .clickable { menu = false; rules = true }.padding(horizontal = 22.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("Chat rules", "Aturan obrolan"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.Info, null, tint = c.secondaryLabel, modifier = Modifier.size(22.dp))
            }
        }
    }
    if (rules) Dialog(onDismissRequest = { rules = false }) {
        Column(Modifier.clip(RoundedCornerShape(28.dp)).background(c.elevated).padding(22.dp)) {
            Text(tr("Chat rules", "Aturan obrolan"), style = AppTheme.type.title3, color = c.label)
            Spacer(Modifier.height(10.dp))
            Text(
                tr("1. Be polite, no insults or harassment.\n2. No spam or ads.\n3. Don't share personal data.\n4. Don't post illegal or adult content.",
                    "1. Sopan, tanpa hinaan atau pelecehan.\n2. Dilarang spam dan iklan.\n3. Jangan bagikan data pribadi.\n4. Dilarang konten ilegal atau dewasa."),
                style = AppTheme.type.body, color = c.secondaryLabel,
            )
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier.fillMaxWidth().bounceClick(0.95f) { rules = false }.clip(RoundedCornerShape(20.dp)).background(c.fill).padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) { Text("OK", style = AppTheme.type.body, color = c.label) }
        }
    }
}

@Composable
private fun GlassCircle(modifier: Modifier, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier.size(48.dp).bounceClick(0.88f, onClick).glassChip(Color.White.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Segmented(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().glassChip(Color.White.copy(alpha = 0.10f)).padding(4.dp),
    ) {
        items.forEachIndexed { i, l ->
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(1000.dp))
                    .background(if (selected == i) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { onSelect(i) }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) { Text(l, style = AppTheme.type.body, color = c.label) }
        }
    }
}

@Composable
private fun RoomPicker(onEnter: (String) -> Unit) {
    val c = AppTheme.colors
    var code by remember { mutableStateOf("") }
    Column(Modifier.padding(horizontal = Gutter), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth().bounceClick(0.95f) {
                val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                onEnter("r_" + (1..5).map { chars.random() }.joinToString(""))
            }.clip(RoundedCornerShape(1000.dp)).background(c.label).padding(vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) { Text("+  " + tr("Open a room", "Buka ruang"), style = AppTheme.type.body, color = c.background) }
        Row(
            Modifier.fillMaxWidth().glassChip(Color.White.copy(alpha = 0.10f)).padding(start = 22.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = code, onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(8) },
                singleLine = true, cursorBrush = SolidColor(c.label),
                textStyle = AppTheme.type.body.copy(color = c.label), modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (code.isEmpty()) Text(tr("Join with code", "Gabung dengan kode"), style = AppTheme.type.body, color = c.secondaryLabel)
                    inner()
                },
            )
            Box(
                Modifier.bounceClick(0.9f) { if (code.length >= 3) onEnter("r_$code") }.glassChip(Color.White.copy(alpha = 0.18f))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) { Text(tr("Join", "Gabung"), style = AppTheme.type.subhead, color = c.label) }
        }
        Text(
            tr("Open a room, then share its code with friends. Everyone with the code sees the same chat.",
                "Buka ruang lalu bagikan kodenya ke teman. Semua yang punya kode melihat obrolan yang sama."),
            style = AppTheme.type.footnote, color = c.secondaryLabel,
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ChatRoom(room: String, uid: String, myName: String, myPhoto: String?) {
    val c = AppTheme.colors
    val connection = LocalPlayerConnection.current ?: return
    val scope = rememberCoroutineScope()
    val current by connection.current.collectAsStateWithLifecycle()
    val msgs = remember(room) { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val list = rememberLazyListState()

    fun refreshNow() = scope.launch {
        ChatRepo.fetch(room).onSuccess { new -> if (new.map { it.key } != msgs.map { it.key }) { msgs.clear(); msgs.addAll(new) } }
    }
    LaunchedEffect(room) {
        while (true) {
            ChatRepo.fetch(room).onSuccess { new ->
                error = false
                if (new.map { it.key } != msgs.map { it.key }) { msgs.clear(); msgs.addAll(new) }
            }.onFailure { error = true }
            delay(2000)
        }
    }
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) list.animateScrollToItem(msgs.size - 1) }
    if (error) Text(tr("No connection…", "Tidak ada koneksi…"), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(horizontal = Gutter))

    LazyColumn(Modifier.weight(1f).padding(horizontal = Gutter), state = list, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items(msgs, key = { it.key }) { m ->
            val mine = m.uid == uid
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom) {
                if (!mine) {
                    Avatar(m.name, m.photo)
                    Spacer(Modifier.size(8.dp))
                }
                Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start, modifier = Modifier.widthIn(max = 290.dp)) {
                    if (!mine) Text(m.name, style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(start = 6.dp, bottom = 3.dp))
                    if (m.songId != null) SongCard(m) {
                        connection.playSong(SongItem(id = m.songId, title = m.songTitle ?: "", artists = m.songArtist ?: "", thumbnailUrl = m.songCover))
                    } else Box(
                        Modifier.clip(RoundedCornerShape(22.dp)).background(if (mine) Color.White.copy(alpha = 0.16f) else c.elevated)
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                    ) { Text(m.text, style = AppTheme.type.body, color = c.label) }
                }
            }
        }
    }

    Row(
        Modifier.padding(horizontal = Gutter, vertical = 10.dp).fillMaxWidth()
            .glassChip(Color.White.copy(alpha = 0.10f)).padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Share the song that is playing right now.
        Box(
            Modifier.size(40.dp).bounceClick(0.85f) {
                current?.let { s -> scope.launch { ChatRepo.send(room, uid, myName, myPhoto, "", s); refreshNow() } }
            }.clip(CircleShape).background(if (current != null) Color.White.copy(alpha = 0.14f) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.MusicNote, tr("Share current song", "Bagikan lagu yang diputar"), tint = if (current != null) c.label else c.tertiaryLabel, modifier = Modifier.size(22.dp)) }
        BasicTextField(
            value = input, onValueChange = { input = it.take(500) }, cursorBrush = SolidColor(c.label),
            textStyle = AppTheme.type.body.copy(color = c.label), modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            decorationBox = { inner ->
                if (input.isEmpty()) Text(tr("Write a message", "Tulis pesan"), style = AppTheme.type.body, color = c.secondaryLabel)
                inner()
            },
        )
        Box(
            Modifier.size(42.dp).bounceClick(0.85f) {
                val t = input.trim()
                if (t.isNotEmpty()) { input = ""; scope.launch { ChatRepo.send(room, uid, myName, myPhoto, t); refreshNow() } }
            }.clip(CircleShape).background(Color.White.copy(alpha = if (input.isNotBlank()) 0.30f else 0.12f)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.ArrowUpward, null, tint = c.label, modifier = Modifier.size(22.dp)) }
    }
}

@Composable
private fun Avatar(name: String, photo: String?) {
    val c = AppTheme.colors
    Box(Modifier.size(38.dp).clip(CircleShape).background(c.fill), contentAlignment = Alignment.Center) {
        Text(name.firstOrNull()?.uppercase() ?: "?", style = AppTheme.type.subhead, color = c.label)
        if (photo != null) AsyncImage(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun SongCard(m: ChatMessage, onPlay: () -> Unit) {
    val c = AppTheme.colors
    Column(Modifier.clip(RoundedCornerShape(24.dp)).background(c.elevated).border(0.5.dp, c.separator.copy(alpha = 0.4f), RoundedCornerShape(24.dp))) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(70.dp).clip(RoundedCornerShape(14.dp)).background(c.fill)) {
                if (m.songCover != null) AsyncImage(m.songCover, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f, fill = false)) {
                Text(tr("Shared a song", "Membagikan lagu"), style = AppTheme.type.footnote, color = c.secondaryLabel)
                Text(m.songTitle ?: "", style = AppTheme.type.headline, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(m.songArtist ?: "", style = AppTheme.type.subhead, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.separator.copy(alpha = 0.5f)))
        Box(
            Modifier.fillMaxWidth().bounceClick(0.97f, onPlay).padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) { Text(tr("Play", "Putar"), style = AppTheme.type.headline, color = c.label) }
    }
}
