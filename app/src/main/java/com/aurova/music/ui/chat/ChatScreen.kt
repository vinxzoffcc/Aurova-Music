package com.aurova.music.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.EmojiEmotions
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

/** "Dengar Bersama": public chat and private rooms. Requires a Google sign-in first — the account is the identity, no username is typed. */
@Composable
fun ChatScreen(onBack: () -> Unit, onSignIn: () -> Unit, onOpenProfile: () -> Unit = {}) {
    val c = AppTheme.colors
    val connection = LocalPlayerConnection.current ?: return
    val ctx = LocalContext.current
    val account by connection.auth.account.collectAsStateWithLifecycle()
    // Public chat and rooms open only after a Google sign-in — the account is the identity, no username is typed.
    var googled by remember { mutableStateOf(!com.aurova.music.data.GoogleLogin.available() || com.aurova.music.data.ProfileStore.googleEmail(ctx) != null) }
    val loggedIn = googled
    val uid = remember(googled) { ChatRepo.userId(ctx, null) }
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
    var mine by remember { mutableStateOf<List<com.aurova.music.data.MyRoom>>(emptyList()) }
    // Opening a chat or room shows a short connecting animation instead of jumping straight in.
    var connecting by remember { mutableStateOf(false) }
    var activeLoaded by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var showReq by remember { mutableStateOf(false) }
    var showKick by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var confirmEnd by remember { mutableStateOf(false) }
    val isRoom = room?.startsWith("r_") == true
    val isHost = snap?.meta?.host == uid

    LaunchedEffect(room) {
        if (room != null) { connecting = true; delay(900); connecting = false } else connecting = false
    }
    // Room loop: sync playback, ping, read members and requests.
    LaunchedEffect(room, loggedIn) {
        snap = null
        val rc = room?.takeIf { it.startsWith("r_") }?.removePrefix("r_")
        if (rc == null || !loggedIn) return@LaunchedEffect
        runRoomLoop(
            rc, uid, com.aurova.music.data.ProfileStore.name(ctx, account),
            if (com.aurova.music.data.ProfileStore.hasCustomPhoto(ctx)) null else (com.aurova.music.data.ProfileStore.googlePhoto(ctx) ?: account?.photoUrl), connection,
            onSnap = { snap = it },
            onGone = { kicked ->
                scope.launch { com.aurova.music.data.RoomRepo.forget(ctx, uid, rc) }
                android.widget.Toast.makeText(ctx, if (kicked) tr("You were removed from the room", "Lu dikeluarkan dari ruang") else tr("Room not found or closed", "Ruang tidak ditemukan atau sudah ditutup"), android.widget.Toast.LENGTH_LONG).show()
                room = null
            },
        )
    }
    // Active rooms list.
    LaunchedEffect(room, loggedIn) {
        while (loggedIn && room == null) {
            com.aurova.music.data.RoomRepo.active().onSuccess { active = it }; activeLoaded = true
            com.aurova.music.data.RoomRepo.myRooms(ctx, uid).onSuccess { mine = it }
            delay(8_000)
        }
    }
    // Every room I open is remembered (and stays in "Ruang saya" until I delete or leave it).
    LaunchedEffect(snap?.meta?.code, snap?.meta?.name) {
        val m = snap?.meta ?: return@LaunchedEffect
        com.aurova.music.data.RoomRepo.remember(ctx, uid, m.code, m.name, m.host == uid)
    }
    fun createRoom(name: String, listed: Boolean, control: Boolean, req: Boolean) {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val code = (1..6).map { chars.random() }.joinToString("")
        scope.launch {
            com.aurova.music.data.RoomRepo.create(
                com.aurova.music.data.RoomMeta(code, name, uid, com.aurova.music.data.ProfileStore.name(ctx, account), listed, control, req),
            ).onSuccess {
                com.aurova.music.data.RoomRepo.remember(ctx, uid, code, name, true)
                tab = 0; room = "r_$code"
            }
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
    val imeOpen = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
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
            GoogleGate { googled = true }
        } else {
            val myName = com.aurova.music.data.ProfileStore.name(ctx, account)
            val myPhoto = if (com.aurova.music.data.ProfileStore.hasCustomPhoto(ctx)) null else (com.aurova.music.data.ProfileStore.googlePhoto(ctx) ?: account?.photoUrl)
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
                    MyRoomsList(mine, onOpen = { room = "r_$it" }, onForget = { r ->
                        mine = mine.filter { it.code != r.code }
                        scope.launch { com.aurova.music.data.RoomRepo.forget(ctx, uid, r.code) }
                    })
                    ActiveRoomsList(active.filter { a -> mine.none { it.code == a.code } }, loading = !activeLoaded) { code -> room = "r_$code" }
                    Spacer(Modifier.height(30.dp))
                }
            } else if (connecting || (isRoom && snap == null)) {
                ConnectLoader(room = isRoom, modifier = Modifier.weight(1f))
            } else if (isRoom) {
                if (!imeOpen) Column(Modifier.heightIn(max = 330.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) { RoomPanel(
                    snap, isHost, connection, uid, onProfile = { id, n -> viewName = n; viewUid = id },
                    onAdd = { showAdd = true }, onRequests = { showReq = true }, onInvite = { showQr = true },
                ) }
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
                    if (isHost) Item(tr("Delete room", "Hapus ruang"), Icons.Rounded.Close) { confirmEnd = true }
                    else Item(tr("Leave for good", "Keluar dari ruang"), Icons.Rounded.Close) {
                        scope.launch { com.aurova.music.data.RoomRepo.forget(ctx, uid, rc) }; room = null
                    }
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
                ChatRepo.send("umum", uid, com.aurova.music.data.ProfileStore.name(ctx, account), if (com.aurova.music.data.ProfileStore.hasCustomPhoto(ctx)) null else (com.aurova.music.data.ProfileStore.googlePhoto(ctx) ?: account?.photoUrl), "", roomCode = rc, roomName = rname.ifBlank { rc })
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
                Text(tr("Delete this room?", "Hapus ruang ini?"), style = AppTheme.type.title3, color = c.label)
                Spacer(Modifier.height(8.dp))
                Text(tr("The room is deleted for everyone. Leaving the room without deleting keeps it.", "Ruang dihapus untuk semua orang. Kalau cuma keluar, ruangnya tetap ada."), style = AppTheme.type.body, color = c.secondaryLabel)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DialogButton(tr("Cancel", "Batal"), Modifier.weight(1f), c.fill, c.label) { confirmEnd = false }
                    DialogButton(tr("Delete", "Hapus"), Modifier.weight(1f), Color(0xFFFF453A), Color.White) {
                        confirmEnd = false; scope.launch { com.aurova.music.data.RoomRepo.end(rc); com.aurova.music.data.RoomRepo.forget(ctx, uid, rc) }; room = null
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
        ) { Text("+  " + tr("Create a Meetup", "Buat Titik Temu"), style = AppTheme.type.body, color = c.background) }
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
    // iOS-style press: the bubble shrinks a little while held, long press lifts it into the menu.
    var pressKey by remember { mutableStateOf<String?>(null) }
    var liftMsg by remember { mutableStateOf<ChatMessage?>(null) }
    val toastCtx = androidx.compose.ui.platform.LocalContext.current
    var cooldownEnd by remember { mutableStateOf(0L) }
    var emojiOpen by remember { mutableStateOf(false) }
    var stickerTab by remember { mutableStateOf(false) }
    var clock by remember { mutableStateOf(0L) }
    LaunchedEffect(cooldownEnd) {
        while (System.currentTimeMillis() < cooldownEnd) { clock = System.currentTimeMillis(); delay(60) }
        clock = System.currentTimeMillis()
    }
    val cooling = clock < cooldownEnd
    var error by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    var flash by remember(room) { mutableStateOf<String?>(null) }
    val amber = Color(0xFFFFB020)
    fun jumpTo(k: String) {
        val i = msgs.indexOfFirst { it.key == k }
        if (i >= 0) scope.launch { list.animateScrollToItem(i); flash = k; delay(1300); flash = null }
    }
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

    Box(Modifier.weight(1f).fillMaxWidth()) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = Gutter), state = list, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items(msgs, key = { it.key }) { m ->
            val mine = m.uid == uid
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
                    else {
                        val base = if (mine) Color.White.copy(alpha = 0.16f) else c.elevated
                        val bg by androidx.compose.animation.animateColorAsState(if (flash == m.key) amber.copy(alpha = 0.38f) else base, androidx.compose.animation.core.tween(350), label = "flash")
                        val isSticker = m.text.startsWith(Stickers.EMO) || m.text.startsWith(Stickers.IMG)
                        val press by androidx.compose.animation.core.animateFloatAsState(
                            if (pressKey == m.key) 0.95f else 1f, androidx.compose.animation.core.spring(0.6f, 500f), label = "press",
                        )
                        Column(
                            Modifier.graphicsLayer { scaleX = press; scaleY = press }
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (isSticker) Color.Transparent else bg)
                                .padding(horizontal = if (isSticker) 0.dp else 12.dp, vertical = if (isSticker) 0.dp else 10.dp)
                                .pointerInput(m.key) {
                                    detectTapGestures(
                                        onPress = { pressKey = m.key; tryAwaitRelease(); pressKey = null },
                                        onLongPress = { pressKey = null; liftMsg = m },
                                    )
                                },
                        ) {
                        if (m.replyName != null) Row(
                            Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f))
                                .then(if (m.replyKey != null) Modifier.clickable { jumpTo(m.replyKey) } else Modifier).padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.width(3.dp).height(38.dp).background(c.label.copy(alpha = 0.7f)))
                            Column(Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp)) {
                                Text(m.replyName, style = AppTheme.type.footnote, color = c.label, maxLines = 1)
                                Text(previewText(m.replyText.orEmpty()), style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        ChatBody(m.text, c.label)
                        }
                    }
                }
            }
            }
        }
    }
    val atEnd = !list.canScrollForward
    androidx.compose.animation.AnimatedVisibility(
        visible = !atEnd && msgs.isNotEmpty(),
        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 10.dp),
        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(),
        exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut(),
    ) {
        Box(
            Modifier.size(40.dp).bounceClick(0.85f) { scope.launch { list.animateScrollToItem((msgs.size - 1).coerceAtLeast(0)) } }
                .clip(CircleShape).background(c.elevated).border(0.5.dp, c.separator.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.KeyboardArrowDown, null, tint = c.label, modifier = Modifier.size(24.dp)) }
    }
    }

    val lifted = liftMsg
    if (lifted != null) ChatContextMenu(lifted, mine = lifted.uid == uid, onReply = { replyTo = lifted; liftMsg = null }, onDismiss = { liftMsg = null })
    val shown = remember { mutableStateOf<ChatMessage?>(null) }
    if (replyTo != null) shown.value = replyTo
    androidx.compose.animation.AnimatedVisibility(
        visible = replyTo != null,
        enter = androidx.compose.animation.slideInVertically(androidx.compose.animation.core.spring(0.7f, 420f)) { it } + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut(),
    ) {
        val r = shown.value
        if (r != null) Row(
            Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.08f)).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(3.dp).height(34.dp).background(amber))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(tr("Replying to ", "Membalas ") + r.name, style = AppTheme.type.footnote, color = amber, maxLines = 1)
                Text(previewText(r.text.ifBlank { r.songTitle.orEmpty() }), style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(30.dp).bounceClick(0.85f) { replyTo = null }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, null, tint = c.secondaryLabel, modifier = Modifier.size(18.dp))
            }
        }
    }
    if (emojiOpen) Column(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().height(260.dp).clip(RoundedCornerShape(22.dp)).background(c.elevated).padding(8.dp),
    ) {
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
            MiniTab(tr("Emoji", "Emoji"), !stickerTab) { stickerTab = false }
            MiniTab(tr("Stickers", "Stiker"), stickerTab) { stickerTab = true }
        }
        Spacer(Modifier.height(6.dp))
        if (stickerTab) StickerGrid(Modifier.weight(1f)) { d ->
            emojiOpen = false
            if (cooling) android.widget.Toast.makeText(toastCtx, tr("Wait 5 seconds before sending again", "Tunggu 5 detik sebelum kirim lagi"), android.widget.Toast.LENGTH_SHORT).show()
            else {
                val now = System.currentTimeMillis(); clock = now; cooldownEnd = now + 5000L
                scope.launch { ChatRepo.send(room, uid, myName, myPhoto, d); refreshNow() }
            }
        } else EmojiGrid(Modifier.weight(1f)) { e -> input = (input + e).take(500) }
    }
    Row(
        Modifier.padding(horizontal = Gutter, vertical = 10.dp).fillMaxWidth()
            .glassChip(Color.White.copy(alpha = 0.10f)).padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Share the song that is playing right now.
        Box(
            Modifier.size(40.dp).bounceClick(0.85f) { emojiOpen = !emojiOpen }.clip(CircleShape).background(if (current != null) Color.White.copy(alpha = 0.14f) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.EmojiEmotions, null, tint = c.label, modifier = Modifier.size(22.dp)) }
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
                if (t.isNotEmpty() && cooling) android.widget.Toast.makeText(toastCtx, tr("Wait 5 seconds before sending again", "Tunggu 5 detik sebelum kirim lagi"), android.widget.Toast.LENGTH_SHORT).show()
                else if (t.isNotEmpty() && com.aurova.music.data.ChatGuard.blocked(t)) android.widget.Toast.makeText(toastCtx, tr("Links and ads are not allowed in chat", "Link dan iklan tidak boleh di chat"), android.widget.Toast.LENGTH_SHORT).show()
                else if (t.isNotEmpty()) { val now = System.currentTimeMillis(); clock = now; cooldownEnd = now + 5000L; input = ""; val rp = replyTo; replyTo = null; scope.launch { ChatRepo.send(room, uid, myName, myPhoto, t, replyName = rp?.name, replyText = rp?.text?.ifBlank { rp.songTitle.orEmpty() }, replyKey = rp?.key); refreshNow() } }
            }.clip(CircleShape).background(Color.White.copy(alpha = if (input.isNotBlank()) 0.30f else 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            if (cooling) Text(((cooldownEnd - clock + 999L) / 1000L).toString(), style = AppTheme.type.headline, color = c.label)
            else Icon(Icons.Rounded.ArrowUpward, null, tint = c.label, modifier = Modifier.size(22.dp))
            if (cooling) androidx.compose.foundation.Canvas(Modifier.matchParentSize().padding(2.dp)) {
                val left = ((cooldownEnd - clock).toFloat() / 5000f).coerceIn(0f, 1f)
                drawArc(color = Color.White.copy(alpha = 0.8f), startAngle = -90f, sweepAngle = 360f * (1f - left), useCenter = false, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
            }
        }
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
