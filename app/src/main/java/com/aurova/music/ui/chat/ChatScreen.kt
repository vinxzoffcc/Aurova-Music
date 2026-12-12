package com.aurova.music.ui.chat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.abs
import kotlin.math.roundToInt


/** "Dengar Bersama": public chat and private rooms. Requires a Google sign-in. */
@Composable
fun ChatScreen(onBack: () -> Unit, onSignIn: () -> Unit, onOpenProfile: () -> Unit = {}) {
    val c = AppTheme.colors
    val connection = LocalPlayerConnection.current ?: return
    val ctx = LocalContext.current
    val loggedIn by connection.auth.isLoggedIn.collectAsStateWithLifecycle()
    val account by connection.auth.account.collectAsStateWithLifecycle()
    val uid = remember(account) { ChatRepo.userId(ctx, account?.handle) }
    var tab by rememberSaveable { mutableIntStateOf(1) }          // 0 = rooms, 1 = public chat
    var room by rememberSaveable { mutableStateOf<String?>(null) }
    var online by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var rules by remember { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }
    var viewUid by remember { mutableStateOf<String?>(null) }
    var viewName by remember { mutableStateOf("") }
    var viewProfile by remember { mutableStateOf<com.aurova.music.data.UserProfile?>(null) }
    var viewLoading by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var snap by remember { mutableStateOf<com.aurova.music.data.RoomSnapshot?>(null) }
    var active by remember { mutableStateOf<List<com.aurova.music.data.ActiveRoom>>(emptyList()) }
    var showAdd by remember { mutableStateOf(false) }
    var showReq by remember { mutableStateOf(false) }
    var showKick by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var confirmEnd by remember { mutableStateOf(false) }
    val isRoom = room?.startsWith("r_") == true
    val isHost = snap?.meta?.host == uid

    // Room loop: sync playback, ping, read members and requests.
    LaunchedEffect(room, loggedIn) {
        snap = null
        val rc = room?.takeIf { it.startsWith("r_") }?.removePrefix("r_")
        if (rc == null || !loggedIn) return@LaunchedEffect
        runRoomLoop(
            rc, uid, com.aurova.music.data.ProfileStore.name(ctx, account),
            if (com.aurova.music.data.ProfileStore.hasCustomPhoto(ctx)) null else account?.photoUrl, connection,
            onSnap = { snap = it },
            onGone = { kicked ->
                android.widget.Toast.makeText(ctx, if (kicked) tr("You were removed from the room", "Lu dikeluarkan dari ruang") else tr("Room not found or closed", "Ruang tidak ditemukan atau sudah ditutup"), android.widget.Toast.LENGTH_LONG).show()
                room = null
            },
        )
    }
    // Active rooms list.
    LaunchedEffect(room, loggedIn) {
        while (loggedIn && room == null) {
            com.aurova.music.data.RoomRepo.active().onSuccess { active = it }
            delay(8_000)
        }
    }
    fun createRoom(name: String, listed: Boolean, control: Boolean, req: Boolean) {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val code = (1..6).map { chars.random() }.joinToString("")
        scope.launch {
            com.aurova.music.data.RoomRepo.create(
                com.aurova.music.data.RoomMeta(code, name, uid, com.aurova.music.data.ProfileStore.name(ctx, account), listed, control, req),
            ).onSuccess { tab = 0; room = "r_$code" }
                .onFailure { android.widget.Toast.makeText(ctx, tr("Couldn't create the room. Check your connection.", "Gagal bikin ruang. Cek koneksi."), android.widget.Toast.LENGTH_LONG).show() }
        }
    }

    // My profile goes online (name, photo, stats) so others can open it from the chat.
    LaunchedEffect(loggedIn, account) {
        if (loggedIn) pushMyProfile(ctx, connection.library, account, uid)
    }
    // A room invite link or QR was opened: join that room.
    LaunchedEffect(loggedIn) {
        com.aurova.music.ui.navigation.PendingNav.room.collect { code ->
            if (code != null && loggedIn) { room = "r_$code"; tab = 0; com.aurova.music.ui.navigation.PendingNav.room.value = null }
        }
    }
    LaunchedEffect(viewUid) {
        val u = viewUid ?: return@LaunchedEffect
        viewLoading = true; viewProfile = null
        viewProfile = ChatRepo.loadProfile(u).getOrNull()
        viewLoading = false
    }

    LaunchedEffect(loggedIn) {
        while (loggedIn) {
            ChatRepo.online(uid).onSuccess { online = it }
            delay(20_000)
        }
    }

    val bottomInset = com.aurova.music.ui.components.LocalCompactInset.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        com.aurova.music.ui.components.ChromeControl.compactRequested = true
        onDispose { com.aurova.music.ui.components.ChromeControl.compactRequested = false }
    }
    // Don't stack chrome padding + IME padding — that lifts the input too high above the keyboard.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val imeOpen = imeBottomPx > 0
    val chromePx = with(density) { bottomInset.toPx() }
    // When keyboard is up, only lift by the part of chrome not already covered by the IME.
    val extraBottom = with(density) { (chromePx - imeBottomPx).coerceAtLeast(0f).toDp() }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(bottom = extraBottom)
            .imePadding(),
    ) {
        // Header: glass back button, title, glass "more" button.
        Box(Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 12.dp)) {
            GlassCircle(Modifier.align(Alignment.CenterStart), onClick = { if (room != null) room = null else onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Geri"), tint = c.label, modifier = Modifier.size(24.dp))
            }
            Text(
                when {
                    room == null -> tr("Listen Together", "Dengar Bersama")
                    room == "umum" -> tr("Public chat", "Obrolan umum")
                    else -> snap?.meta?.name?.takeIf { it.isNotBlank() } ?: (tr("Room ", "Ruang ") + room!!.removePrefix("r_"))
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
            val myName = com.aurova.music.data.ProfileStore.name(ctx, account)
            val myPhoto = if (com.aurova.music.data.ProfileStore.hasCustomPhoto(ctx)) null else account?.photoUrl
            if (room == null) {
                Segmented(listOf(tr("Rooms", "Ruang"), tr("Public chat", "Obrolan umum")), tab) { i ->
                    tab = i; if (i == 1) room = "umum"
                }
                Text(
                    "$online " + tr("people online", "orang online"),
                    style = AppTheme.type.subhead, color = c.secondaryLabel,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Column(Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    RoomPicker(
                        defaultName = tr("Room of ", "Ruang ") + myName,
                        onCreate = ::createRoom, onEnter = { room = it },
                    )
                    Spacer(Modifier.height(16.dp))
                    ActiveRoomsList(active) { code -> room = "r_$code" }
                    Spacer(Modifier.height(30.dp))
                }
            } else if (isRoom) {
                if (!imeOpen) RoomPanel(
                    snap, isHost, connection, uid, onProfile = { id, n -> viewName = n; viewUid = id },
                    onAdd = { showAdd = true }, onRequests = { showReq = true }, onInvite = { showQr = true },
                )
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.separator.copy(alpha = 0.5f)))
                Text(tr("Room chat", "Obrolan ruang"), style = AppTheme.type.title3, color = c.label, modifier = Modifier.padding(horizontal = Gutter, vertical = 10.dp))
                ChatRoom(room!!, uid, myName, myPhoto, onJoin = { room = "r_$it" }) { id, n -> viewName = n; viewUid = id }
            } else {
                Text(
                    "$online " + tr("people online", "orang online"),
                    style = AppTheme.type.subhead, color = c.secondaryLabel,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                ChatRoom(room!!, uid, myName, myPhoto, onJoin = { room = "r_$it"; tab = 0 }) { id, n -> viewName = n; viewUid = id }
            }
        }
    }

    // "More" dropdown
    if (menu) {
        Box(Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { menu = false }) {
            Column(
                Modifier.statusBarsPadding().padding(top = 72.dp, end = Gutter, start = 90.dp).align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(24.dp)).background(c.elevated).border(0.5.dp, c.separator.copy(alpha = 0.4f), RoundedCornerShape(24.dp)),
            ) {
                @Composable fun Item(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) = Row(
                    Modifier.fillMaxWidth().clickable { menu = false; onClick() }.padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                    Icon(icon, null, tint = c.secondaryLabel, modifier = Modifier.size(22.dp))
                }
                val rc = room?.takeIf { it.startsWith("r_") }?.removePrefix("r_")
                if (rc != null) {
                    val meta = snap?.meta
                    if (isHost && meta != null) {
                        Item(tr("Room name", "Nama ruang"), Icons.Rounded.Edit) { showRename = true }
                        @Composable fun Check(label: String, on: Boolean, key: String) = Row(
                            Modifier.fillMaxWidth().clickable {
                                menu = false
                                scope.launch {
                                    com.aurova.music.data.RoomRepo.patchMeta(rc, org.json.JSONObject().put(key, !on))
                                    if (key == "listed" && on) com.aurova.music.data.RoomRepo.unlist(rc)
                                }
                            }.padding(horizontal = 22.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) { if (on) Icon(Icons.Rounded.Check, null, tint = c.label, modifier = Modifier.size(20.dp)) }
                            Spacer(Modifier.size(10.dp))
                            Text(label, style = AppTheme.type.body, color = c.label)
                        }
                        Check(tr("Show in Active rooms", "Tampilkan di Ruang aktif"), meta.listed, "listed")
                        Check(tr("Members can request songs", "Anggota boleh minta lagu"), meta.allowRequests, "req")
                        Item(tr("Remove member", "Keluarkan anggota"), Icons.Rounded.Person) { showKick = true }
                    }
                    Item(tr("Share room link", "Bagikan tautan ruang"), Icons.Rounded.Share) { shareRoomLink(ctx, rc) }
                    Item(tr("Invite / QR code", "Undang / kode QR"), Icons.Rounded.QrCode2) { showQr = true }
                    if (isHost) Item(tr("End room", "Akhiri ruang"), Icons.Rounded.Close) { confirmEnd = true }
                    else Item(tr("Leave", "Keluar"), Icons.Rounded.Close) { room = null }
                }
                if (loggedIn) Item(tr("My profile", "Profil saya"), Icons.Rounded.Person) { onOpenProfile() }
                Item(tr("Chat rules", "Aturan obrolan"), Icons.Rounded.Info) { rules = true }
            }
        }
    }
    room?.takeIf { showQr && it.startsWith("r_") }?.let { r ->
        val rc = r.removePrefix("r_")
        val rname = snap?.meta?.name.orEmpty()
        RoomQrDialog(rc, onSendPublic = {
            scope.launch {
                ChatRepo.send("umum", uid, com.aurova.music.data.ProfileStore.name(ctx, account), if (com.aurova.music.data.ProfileStore.hasCustomPhoto(ctx)) null else account?.photoUrl, "", roomCode = rc, roomName = rname.ifBlank { rc })
                android.widget.Toast.makeText(ctx, tr("Sent to Public chat", "Terkirim ke Obrolan umum"), android.widget.Toast.LENGTH_SHORT).show()
            }
            showQr = false
        }) { showQr = false }
    }
    room?.takeIf { it.startsWith("r_") }?.removePrefix("r_")?.let { rc ->
        if (showAdd) AddSongDialog(isHost || snap?.meta?.allControl == true, connection, onPick = { song ->
            showAdd = false
            if (isHost) connection.playSong(song)
            else scope.launch { com.aurova.music.data.RoomRepo.request(rc, song, com.aurova.music.data.ProfileStore.name(ctx, account)) }
        }, onDismiss = { showAdd = false })
        if (showReq) RequestsDialog(snap?.requests.orEmpty(), isHost, onPlay = { r ->
            connection.playSong(r.song); scope.launch { com.aurova.music.data.RoomRepo.removeRequest(rc, r.key) }
        }, onRemove = { r -> scope.launch { com.aurova.music.data.RoomRepo.removeRequest(rc, r.key) } }, onDismiss = { showReq = false })
        if (showKick) KickDialog(snap?.members.orEmpty(), uid, onKick = { m ->
            showKick = false; scope.launch { com.aurova.music.data.RoomRepo.kick(rc, m.uid) }
        }, onDismiss = { showKick = false })
        if (showRename) TextPromptDialog(tr("Room name", "Nama ruang"), snap?.meta?.name.orEmpty(), 40, { showRename = false }) { v ->
            showRename = false; if (v.isNotBlank()) scope.launch { com.aurova.music.data.RoomRepo.patchMeta(rc, org.json.JSONObject().put("name", v)) }
        }
        if (confirmEnd) Dialog(onDismissRequest = { confirmEnd = false }) {
            Column(Modifier.clip(RoundedCornerShape(28.dp)).background(c.elevated).padding(22.dp)) {
                Text(tr("End this room?", "Akhiri ruang ini?"), style = AppTheme.type.title3, color = c.label)
                Spacer(Modifier.height(8.dp))
                Text(tr("Everyone is removed and the room closes.", "Semua anggota keluar dan ruang ditutup."), style = AppTheme.type.body, color = c.secondaryLabel)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DialogButton(tr("Cancel", "Batal"), Modifier.weight(1f), c.fill, c.label) { confirmEnd = false }
                    DialogButton(tr("End", "Akhiri"), Modifier.weight(1f), Color(0xFFFF453A), Color.White) {
                        confirmEnd = false; scope.launch { com.aurova.music.data.RoomRepo.end(rc) }; room = null
                    }
                }
            }
        }
    }
    if (viewUid != null) ProfileSheet(viewProfile, viewName, viewLoading) { viewUid = null; viewProfile = null }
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
private fun RoomPicker(defaultName: String, onCreate: (String, Boolean, Boolean, Boolean) -> Unit, onEnter: (String) -> Unit) {
    val c = AppTheme.colors
    var join by remember { mutableStateOf(false) }
    var create by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = Gutter), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth().bounceClick(0.95f) { create = true }.clip(RoundedCornerShape(1000.dp)).background(c.label).padding(vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) { Text("+  " + tr("Open a room", "Buka ruang"), style = AppTheme.type.body, color = c.background) }
        Row(
            Modifier.fillMaxWidth().bounceClick(0.95f) { join = true }.glassChip(Color.White.copy(alpha = 0.10f)).padding(vertical = 19.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.QrCodeScanner, null, tint = c.label, modifier = Modifier.size(24.dp))
            Spacer(Modifier.size(10.dp))
            Text(tr("Join with code", "Gabung dengan kode"), style = AppTheme.type.body, color = c.label)
        }
    }
    if (create) CreateRoomDialog(defaultName, onDismiss = { create = false }) { n, l, ctl, rq -> create = false; onCreate(n, l, ctl, rq) }
    if (join) JoinDialog(onDismiss = { join = false }) { code -> join = false; onEnter("r_$code") }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ChatRoom(room: String, uid: String, myName: String, myPhoto: String?, onJoin: (String) -> Unit, onProfile: (String, String) -> Unit) {
    val c = AppTheme.colors
    val connection = LocalPlayerConnection.current ?: return
    val scope = rememberCoroutineScope()
    val current by connection.current.collectAsStateWithLifecycle()
    val msgs = remember(room) { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }
    var replyTo by remember(room) { mutableStateOf<ChatMessage?>(null) }
    var error by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    // Profile pictures people set in the app (looked up once per person).
    val photos = remember { androidx.compose.runtime.mutableStateMapOf<String, String>() }
    LaunchedEffect(msgs.size) {
        msgs.map { it.uid }.distinct().filter { it !in photos }.forEach { u ->
            photos[u] = ChatRepo.loadProfile(u).getOrNull()?.photo.orEmpty()
        }
    }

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

    // Messages that have been replied to (matched by name + text snippet).
    val repliedFingerprints = remember(msgs.size) {
        msgs.mapNotNull { msg ->
            val rn = msg.replyName ?: return@mapNotNull null
            val rt = msg.replyText.orEmpty()
            rn to rt
        }.toSet()
    }

    LazyColumn(Modifier.weight(1f).padding(horizontal = Gutter), state = list, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items(msgs, key = { it.key }) { m ->
            val mine = m.uid == uid
            val isReplied = (m.name to m.text.take(120)) in repliedFingerprints ||
                (m.name to (m.songTitle.orEmpty()).take(120)) in repliedFingerprints
            SwipeToReply(onReply = { replyTo = m }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom) {
                    if (!mine) {
                        Box(Modifier.bounceClick(0.9f) { onProfile(m.uid, m.name) }) { AvatarImage(photos[m.uid]?.ifBlank { null } ?: m.photo, m.name, 38.dp) }
                        Spacer(Modifier.size(8.dp))
                    }
                    Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start, modifier = Modifier.widthIn(max = 290.dp)) {
                        if (!mine) Text(m.name, style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(start = 6.dp, bottom = 3.dp).clickable { onProfile(m.uid, m.name) })
                        if (m.songId != null) SongCard(m) {
                            connection.playSong(SongItem(id = m.songId, title = m.songTitle ?: "", artists = m.songArtist ?: "", thumbnailUrl = m.songCover))
                        } else if (m.roomCode != null) RoomCard(m) { onJoin(m.roomCode) }
                        else Column(
                            Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (mine) Color.White.copy(alpha = 0.16f) else c.elevated)
                                .then(if (isReplied) Modifier.border(1.dp, c.label.copy(alpha = 0.35f), RoundedCornerShape(22.dp)) else Modifier)
                                .clickable { replyTo = m }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            if (m.replyName != null) Row(
                                Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f)).padding(end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.width(3.dp).height(38.dp).background(c.label.copy(alpha = 0.7f)))
                                Column(Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp)) {
                                    Text(m.replyName, style = AppTheme.type.footnote, color = c.label, maxLines = 1)
                                    Text(m.replyText.orEmpty(), style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Text(m.text, style = AppTheme.type.body, color = c.label, modifier = Modifier.padding(horizontal = 4.dp))
                            if (isReplied) {
                                Row(
                                    Modifier.padding(top = 6.dp, start = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Reply, null, tint = c.secondaryLabel, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(tr("Replied", "Sudah dibalas"), style = AppTheme.type.footnote, color = c.secondaryLabel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    replyTo?.let { r ->
        Row(
            Modifier
                .padding(horizontal = Gutter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Rounded.Reply, null, tint = c.label, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Box(Modifier.width(3.dp).height(34.dp).background(c.label.copy(alpha = 0.7f)))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(tr("Replying to ", "Membalas ") + r.name, style = AppTheme.type.footnote, color = c.label, maxLines = 1)
                Text(r.text.ifBlank { r.songTitle.orEmpty() }, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(30.dp).bounceClick(0.85f) { replyTo = null }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, null, tint = c.secondaryLabel, modifier = Modifier.size(18.dp))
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
                if (t.isNotEmpty()) { input = ""; val rp = replyTo; replyTo = null; scope.launch { ChatRepo.send(room, uid, myName, myPhoto, t, replyName = rp?.name, replyText = rp?.text?.ifBlank { rp.songTitle.orEmpty() }); refreshNow() } }
            }.clip(CircleShape).background(Color.White.copy(alpha = if (input.isNotBlank()) 0.30f else 0.12f)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.ArrowUpward, null, tint = c.label, modifier = Modifier.size(22.dp)) }
    }
}

@Composable
private fun RoomCard(m: ChatMessage, onJoin: () -> Unit) {
    val c = AppTheme.colors
    val amber = Color(0xFFFFB020)
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier.clip(shape)
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(amber.copy(alpha = 0.22f), Color(0xFF7850FF).copy(alpha = 0.16f), c.elevated)))
            .border(0.7.dp, Color.White.copy(alpha = 0.18f), shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(amber.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Podcasts, null, tint = amber, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Listen Together", "Dengar Bersama").uppercase(), style = AppTheme.type.footnote, color = amber)
                Text(m.roomName.orEmpty().ifBlank { tr("Room ", "Ruang ") + m.roomCode }, style = AppTheme.type.headline, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tr("Invited by @", "Diundang @") + m.name, style = AppTheme.type.subhead, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(amber).bounceClick(0.95f, onJoin).padding(vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) { Text(tr("Join room", "Gabung ke ruang"), style = AppTheme.type.headline, color = Color(0xFF1A1100)) }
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


/** Swipe right (or left) to reply — shows a reply icon that grows as you drag. */
@Composable
private fun SwipeToReply(onReply: () -> Unit, content: @Composable () -> Unit) {
    val c = AppTheme.colors
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val density = LocalDensity.current
    val thresholdPx = with(density) { 56.dp.toPx() }
    val maxPx = with(density) { 88.dp.toPx() }
    // Drive recomposition while dragging so the reply icon scales live.
    var dragPx by remember { mutableFloatStateOf(0f) }

    Box(Modifier.fillMaxWidth()) {
        val ox = if (dragPx != 0f) dragPx else offsetX.value
        val progress = (abs(ox) / thresholdPx).coerceIn(0f, 1.2f)
        if (progress > 0.05f) {
            Box(
                Modifier
                    .align(if (ox >= 0f) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 6.dp)
                    .size((22 + 10 * progress.coerceAtMost(1f)).dp)
                    .graphicsLayer {
                        alpha = progress.coerceAtMost(1f)
                        scaleX = 0.6f + 0.4f * progress.coerceAtMost(1f)
                        scaleY = scaleX
                    }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f + 0.20f * progress.coerceAtMost(1f))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = tr("Reply", "Balas"),
                    tint = c.label,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Box(
            Modifier
                .offset { IntOffset((if (dragPx != 0f) dragPx else offsetX.value).roundToInt(), 0) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { },
                        onDragEnd = {
                            val triggered = abs(dragPx) >= thresholdPx
                            val start = dragPx
                            dragPx = 0f
                            scope.launch {
                                offsetX.snapTo(start)
                                offsetX.animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                )
                            }
                            if (triggered) onReply()
                        },
                        onDragCancel = {
                            val start = dragPx
                            dragPx = 0f
                            scope.launch {
                                offsetX.snapTo(start)
                                offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragPx = (dragPx + dragAmount).coerceIn(-maxPx, maxPx)
                        },
                    )
                },
        ) {
            content()
        }
    }
}
