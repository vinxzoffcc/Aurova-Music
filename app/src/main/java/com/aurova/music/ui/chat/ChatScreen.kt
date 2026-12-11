package com.aurova.music.ui.chat

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurova.music.data.ChatMessage
import com.aurova.music.data.ChatRepo
import com.aurova.music.playback.LocalPlayerConnection
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.LargeTitle
import com.aurova.music.ui.library.BackRow
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** "Dengar Bersama": public chat plus private rooms joined with a code. */
@Composable
fun ChatScreen(onBack: () -> Unit) {
    val c = AppTheme.colors
    val connection = LocalPlayerConnection.current
    val account = connection?.auth?.account?.collectAsStateWithLifecycle()?.value
    val guest = tr("Guest", "Misafir") + " " + rememberSaveable { (100..999).random() }
    val myName = account?.name ?: guest
    var tab by rememberSaveable { mutableStateOf(0) }       // 0 = rooms, 1 = public chat
    var room by rememberSaveable { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackRow(tr("Back", "Geri"), onBack = { if (room != null) room = null else onBack() })
        LargeTitle(
            if (room == null) tr("Listen Together", "Dengar Bersama")
            else if (room == "umum") tr("Public chat", "Obrolan umum")
            else tr("Room ", "Ruang ") + room!!.removePrefix("r_"),
            withStatusBar = false,
        )
        if (room == null) {
            Row(
                Modifier.padding(horizontal = Gutter, vertical = 8.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)).background(c.elevated).padding(3.dp),
            ) {
                listOf(tr("Rooms", "Ruang"), tr("Public chat", "Obrolan umum")).forEachIndexed { i, l ->
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (tab == i) c.fill else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { tab = i }.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(l, style = AppTheme.type.subhead, color = c.label) }
                }
            }
            if (tab == 1) room = "umum".also { tab = 0 } else RoomPicker { room = it }
        } else {
            ChatRoom(room!!, myName)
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
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.label)
                .clickable {
                    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                    onEnter("r_" + (1..5).map { chars.random() }.joinToString(""))
                }.padding(vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) { Text(tr("Open a room", "Buka ruang"), style = AppTheme.type.body, color = c.background) }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.elevated).padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = code, onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(8) },
                singleLine = true, cursorBrush = SolidColor(c.label),
                textStyle = AppTheme.type.body.copy(color = c.label),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (code.isEmpty()) Text(tr("Join with code", "Gabung dengan kode"), style = AppTheme.type.body, color = c.secondaryLabel)
                    inner()
                },
            )
            Box(
                Modifier.clip(RoundedCornerShape(18.dp)).background(c.fill)
                    .clickable(enabled = code.length >= 3) { onEnter("r_$code") }.padding(horizontal = 16.dp, vertical = 12.dp),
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
private fun androidx.compose.foundation.layout.ColumnScope.ChatRoom(room: String, myName: String) {
    val c = AppTheme.colors
    val scope = rememberCoroutineScope()
    val msgs = remember(room) { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val list = rememberLazyListState()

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

    if (room.startsWith("r_")) {
        Text(
            tr("Room code: ", "Kode ruang: ") + room.removePrefix("r_"),
            style = AppTheme.type.footnote, color = c.secondaryLabel,
            modifier = Modifier.padding(horizontal = Gutter).padding(bottom = 4.dp),
        )
    }
    if (error) Text(tr("No connection…", "Tidak ada koneksi…"), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(horizontal = Gutter))

    LazyColumn(Modifier.weight(1f).padding(horizontal = Gutter), state = list, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(msgs, key = { it.key }) { m ->
            val mine = m.name == myName
            Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                if (!mine) Text(m.name, style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(start = 6.dp, bottom = 2.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(if (mine) c.fill else c.elevated)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) { Text(m.text, style = AppTheme.type.body, color = c.label) }
            }
        }
    }
    Row(
        Modifier.padding(horizontal = Gutter, vertical = 10.dp).fillMaxWidth()
            .clip(RoundedCornerShape(26.dp)).background(c.elevated).padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = input, onValueChange = { input = it.take(500) }, cursorBrush = SolidColor(c.label),
            textStyle = AppTheme.type.body.copy(color = c.label), modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (input.isEmpty()) Text(tr("Write a message", "Tulis pesan"), style = AppTheme.type.body, color = c.secondaryLabel)
                inner()
            },
        )
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(c.fill).clickable(enabled = input.isNotBlank()) {
                val t = input.trim(); input = ""
                scope.launch { ChatRepo.send(room, myName, t) }
            },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.ArrowUpward, null, tint = c.label, modifier = Modifier.size(22.dp)) }
    }
}
