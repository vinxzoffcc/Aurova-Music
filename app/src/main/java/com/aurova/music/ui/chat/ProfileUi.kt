package com.aurova.music.ui.chat

import com.aurova.music.ui.components.sheetDragGesture

import com.aurova.music.ui.components.sheetDragOffset

import com.aurova.music.ui.components.rememberSheetDrag

import kotlin.math.roundToInt

import androidx.compose.ui.graphics.Brush

import androidx.compose.ui.unit.IntOffset

import androidx.compose.foundation.layout.offset

import com.aurova.music.ui.components.glassCard

import com.aurova.music.ui.components.GlassSwitch

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.aurova.music.data.ChatRepo
import com.aurova.music.data.ProfileStore
import com.aurova.music.data.RoomLink
import com.aurova.music.data.UserProfile
import com.aurova.music.playback.LocalPlayerConnection
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.glass.glassChip
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.launch

private val Danger = Color(0xFFFF453A)

/** Round photo: a web address, a small data: picture, or the first letter of the name. */
@Composable
fun AvatarImage(photo: String?, name: String, size: Dp, modifier: Modifier = Modifier) {
    val c = AppTheme.colors
    Box(modifier.size(size).clip(CircleShape).background(c.fill), contentAlignment = Alignment.Center) {
        Text(name.firstOrNull()?.uppercase() ?: "?", style = AppTheme.type.headline, color = c.label)
        if (!photo.isNullOrBlank()) {
            if (photo.startsWith("data:")) {
                val bmp = remember(photo) {
                    runCatching {
                        val bytes = Base64.decode(photo.substringAfter("base64,"), Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    }.getOrNull()
                }
                if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else AsyncImage(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

private fun monthYear(ts: Long): String =
    if (ts <= 0) "" else java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(ts))

/** Pushes this phone's profile (and fresh numbers) online so others can open it. */
suspend fun pushMyProfile(ctx: Context, library: com.aurova.music.data.LibraryStore, account: com.enes.innertube.models.AccountInfo?, uid: String) {
    ChatRepo.saveProfile(ProfileStore.mine(ctx, uid, account, library))
}

// ------------------------------------------------------------------ somebody's profile (bottom sheet)

/** A profile card, like the one on the Auvalys chat. [profile] null = still loading or not found. */
@Composable
fun ProfileSheet(profile: UserProfile?, fallbackName: String, loading: Boolean, onDismiss: () -> Unit) {
    val c = AppTheme.colors
    val drag = rememberSheetDrag(onDismiss)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val slide = remember { androidx.compose.animation.core.Animatable(1f) }
            LaunchedEffect(Unit) {
                slide.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.82f, stiffness = 380f))
            }
            Column(
                Modifier
                    .offset { IntOffset(0, (slide.value * 800.dp.toPx()).roundToInt()) }
                    .fillMaxWidth().fillMaxHeight(0.8f)
                    .sheetDragOffset(drag)
                    .clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (c.isDark) 0.12f else 0.75f), c.elevated.copy(alpha = 0.94f))))
                    .clickable(enabled = false) {}.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.sheetDragGesture(drag).padding(vertical = 6.dp)
                        .width(44.dp).height(5.dp).clip(CircleShape).background(c.separator.copy(alpha = 0.6f)),
                )
                Spacer(Modifier.height(24.dp))
                val name = profile?.name ?: fallbackName
                AvatarImage(profile?.photo, name, 112.dp)
                Spacer(Modifier.height(14.dp))
                Text(name, style = AppTheme.type.title1, color = c.label, textAlign = TextAlign.Center)
                if (!profile?.username.isNullOrBlank()) Text("@" + profile!!.username, style = AppTheme.type.body, color = c.secondaryLabel)
                if (profile != null && profile.joined > 0)
                    Text(tr("Joined ", "Bergabung ") + monthYear(profile.joined), style = AppTheme.type.footnote, color = c.tertiaryLabel, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(20.dp))
                when {
                    loading -> Text(tr("Loading…", "Memuat…"), style = AppTheme.type.subhead, color = c.secondaryLabel)
                    profile == null -> Text(tr("This person hasn't set up a profile yet.", "Orang ini belum punya profil."), style = AppTheme.type.subhead, color = c.secondaryLabel)
                    !profile.showStats -> Text(tr("Stats are hidden.", "Statistik disembunyikan."), style = AppTheme.type.subhead, color = c.secondaryLabel)
                    else -> {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.fill.copy(alpha = 0.5f)).padding(horizontal = 18.dp, vertical = 6.dp)) {
                            StatRow(tr("Streak", "Streak"), "${profile.streak}", tr("days", "hari"), flame = true)
                            Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.separator.copy(alpha = 0.4f)))
                            StatRow(tr("This month", "Bulan ini"), "${profile.minutes}", tr("min", "menit"))
                            Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.separator.copy(alpha = 0.4f)))
                            StatRow(tr("Played", "Diputar"), "${profile.plays}", tr("times", "kali"))
                        }
                        if (profile.top.isNotEmpty()) {
                            Spacer(Modifier.height(22.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("Top songs", "Lagu andalan"), style = AppTheme.type.title3, color = c.label, modifier = Modifier.weight(1f))
                                Text(tr("This month", "Bulan ini"), style = AppTheme.type.subhead, color = c.secondaryLabel)
                            }
                            Spacer(Modifier.height(10.dp))
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.fill.copy(alpha = 0.5f)).padding(vertical = 4.dp)) {
                                profile.top.forEachIndexed { i, s ->
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${i + 1}", style = AppTheme.type.headline, color = c.secondaryLabel, modifier = Modifier.width(28.dp))
                                        Box(Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)).background(c.fill)) {
                                            if (s.cover != null) AsyncImage(s.cover, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        }
                                        Spacer(Modifier.size(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(s.title, style = AppTheme.type.headline, color = c.label, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(s.artist, style = AppTheme.type.subhead, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}


@Composable
private fun StatRow(label: String, value: String, unit: String, flame: Boolean = false) {
    val c = AppTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
        if (flame) Icon(Icons.Rounded.LocalFireDepartment, null, tint = Color(0xFFFF9F0A), modifier = Modifier.size(22.dp))
        Spacer(Modifier.size(6.dp))
        Text(value, style = AppTheme.type.title3, color = c.label)
        Spacer(Modifier.size(5.dp))
        Text(unit, style = AppTheme.type.body, color = c.secondaryLabel)
    }
}

// ------------------------------------------------------------------ my profile editor

@Composable
fun ProfileScreen(onBack: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val connection = LocalPlayerConnection.current ?: return
    val account by connection.auth.account.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val uid = remember(account) { ChatRepo.userId(ctx, account?.handle) }
    var tick by remember { mutableIntStateOf(0) }          // re-read the saved values after an edit
    val name = remember(tick, account) { ProfileStore.name(ctx, account) }
    val username = remember(tick, account) { ProfileStore.username(ctx, account, uid) }
    val photo = remember(tick, account) { ProfileStore.photo(ctx, account) }
    var stats by remember { mutableStateOf(ProfileStore.showStats(ctx)) }
    var editName by remember { mutableStateOf(false) }
    var editUser by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun sync() { scope.launch { pushMyProfile(ctx, connection.library, account, uid) } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val data = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { ProfileStore.avatarFromUri(ctx, uri) }
            if (data != null) { ProfileStore.setPhoto(ctx, data); tick++; sync() }
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 12.dp)) {
            Box(
                Modifier.align(Alignment.CenterStart).size(48.dp).bounceClick(0.88f, onBack).glassChip(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Geri"), tint = c.label, modifier = Modifier.size(24.dp)) }
            Text(tr("Profile", "Profil"), style = AppTheme.type.headline, color = c.label, modifier = Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AvatarImage(photo, name, 112.dp)
            Spacer(Modifier.height(14.dp))
            Text(name, style = AppTheme.type.title1, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = Gutter))
            Text("@$username", style = AppTheme.type.body, color = c.secondaryLabel)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.bounceClick(0.94f) { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }.glassChip(Color.White.copy(alpha = 0.14f)).padding(horizontal = 22.dp, vertical = 12.dp)) {
                    Text(tr("Change photo", "Ubah foto"), style = AppTheme.type.subhead, color = c.label)
                }
                if (ProfileStore.hasCustomPhoto(ctx)) Box(Modifier.bounceClick(0.94f) { ProfileStore.setPhoto(ctx, null); tick++; sync() }.glassChip(Color.White.copy(alpha = 0.08f)).padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Text(tr("Use Google photo", "Pakai foto Google"), style = AppTheme.type.subhead, color = c.secondaryLabel)
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        ProfileGroup {
            ProfileRow(Icons.Rounded.Edit, tr("Change name", "Ubah nama"), onClick = { editName = true })
            ProfileRow(Icons.Rounded.AlternateEmail, tr("Change username", "Ubah username"), onClick = { editUser = true })
        }
        Spacer(Modifier.height(16.dp))
        ProfileGroup {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                RowIcon(Icons.Rounded.BarChart)
                Text(tr("Show stats on profile", "Tampilkan statistik di profil"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f).padding(horizontal = 14.dp))
                GlassSwitch(checked = stats, onCheckedChange = { stats = it; ProfileStore.setShowStats(ctx, it); sync() })
            }
            ProfileRow(Icons.Rounded.Podcasts, tr("View public profile", "Lihat profil publik"), onClick = { sync(); viewing = true })
        }
        Spacer(Modifier.height(16.dp))
        ProfileGroup {
            ProfileRow(Icons.AutoMirrored.Rounded.Logout, tr("Sign out", "Keluar"), danger = true, chevron = false, onClick = { connection.auth.logout(); com.aurova.music.data.ProfileStore.setGoogle(ctx, "", "", null); onBack() })
            ProfileRow(Icons.Rounded.DeleteOutline, tr("Delete account", "Hapus akun"), danger = true, chevron = false, onClick = { confirmDelete = true })
        }
        Spacer(Modifier.height(140.dp))
    }

    if (editName) TextPromptDialog(tr("Change name", "Ubah nama"), name, 32, { editName = false }) { v ->
        editName = false; if (v.isNotBlank()) { ProfileStore.setName(ctx, v); tick++; sync() }
    }
    if (editUser) TextPromptDialog(tr("Change username", "Ubah username"), username, 24, { editUser = false }, prefix = "@") { v ->
        editUser = false; if (v.isNotBlank()) { ProfileStore.setUsername(ctx, v); tick++; sync() }
    }
    if (viewing) {
        val mine = remember(tick, stats) { ProfileStore.mine(ctx, uid, account, connection.library) }
        ProfileSheet(mine, name, false) { viewing = false }
    }
    if (confirmDelete) Dialog(onDismissRequest = { confirmDelete = false }) {
        Column(Modifier.glassCard(28.dp).padding(22.dp)) {
            Text(tr("Delete account?", "Hapus akun?"), style = AppTheme.type.title3, color = c.label)
            Spacer(Modifier.height(8.dp))
            Text(
                tr("Your online profile is deleted and you are signed out. Playlists and songs on this phone stay.",
                    "Profil online lu dihapus dan lu keluar dari akun. Playlist dan lagu di HP ini tetap ada."),
                style = AppTheme.type.body, color = c.secondaryLabel,
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton(tr("Cancel", "Batal"), Modifier.weight(1f), c.fill, c.label) { confirmDelete = false }
                DialogButton(tr("Delete", "Hapus"), Modifier.weight(1f), Danger, Color.White) {
                    confirmDelete = false
                    scope.launch { ChatRepo.deleteProfile(uid) }
                    ProfileStore.clear(ctx)
                    connection.auth.logout(); onBack()
                }
            }
        }
    }
}

@Composable
private fun ProfileGroup(content: @Composable () -> Unit) {
    val c = AppTheme.colors
    Column(Modifier.padding(horizontal = Gutter).fillMaxWidth().glassCard(24.dp)) { content() }
}

@Composable
private fun RowIcon(icon: ImageVector, tint: Color = AppTheme.colors.label) {
    Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(AppTheme.colors.fill), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ProfileRow(icon: ImageVector, title: String, danger: Boolean = false, chevron: Boolean = true, onClick: () -> Unit) {
    val c = AppTheme.colors
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        RowIcon(icon, if (danger) Danger else c.label)
        Text(title, style = AppTheme.type.body, color = if (danger) Danger else c.label, modifier = Modifier.weight(1f).padding(horizontal = 14.dp))
    }
}

@Composable
fun DialogButton(text: String, modifier: Modifier, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(modifier.bounceClick(0.95f, onClick).clip(RoundedCornerShape(20.dp)).background(bg).padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
        Text(text, style = AppTheme.type.body, color = fg)
    }
}

/** A small dialog with one text field and Cancel / Save. */
@Composable
fun TextPromptDialog(title: String, initial: String, maxLen: Int, onDismiss: () -> Unit, prefix: String = "", onDone: (String) -> Unit) {
    val c = AppTheme.colors
    var text by remember { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.glassCard(28.dp).padding(22.dp)) {
            Text(title, style = AppTheme.type.title3, color = c.label)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.fill).padding(horizontal = 16.dp, vertical = 14.dp)) {
                if (prefix.isNotEmpty()) Text(prefix, style = AppTheme.type.body, color = c.secondaryLabel)
                BasicTextField(
                    value = text, onValueChange = { text = it.take(maxLen) }, singleLine = true, cursorBrush = SolidColor(c.label),
                    textStyle = AppTheme.type.body.copy(color = c.label), modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton(tr("Cancel", "Batal"), Modifier.weight(1f), c.fill, c.label, onDismiss)
                DialogButton(tr("Save", "Simpan"), Modifier.weight(1f), c.label, c.background) { onDone(text.trim()) }
            }
        }
    }
}

// ------------------------------------------------------------------ room QR / share

fun qrBitmap(text: String, size: Int): Bitmap {
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, mapOf<EncodeHintType, Any>(EncodeHintType.MARGIN to 1))
    val px = IntArray(size * size) { i -> if (m.get(i % size, i / size)) android.graphics.Color.BLACK else android.graphics.Color.WHITE }
    return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
}

fun shareRoomLink(ctx: Context, code: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, tr("Join my room on Aurova: ", "Gabung ke ruang gua di Aurova: ") + RoomLink.link(code))
    }
    ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@Composable
fun RoomQrDialog(code: String, onSendPublic: (() -> Unit)? = null, onDismiss: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val link = RoomLink.link(code)
    val bmp = remember(code) { qrBitmap(link, 720).asImageBitmap() }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.glassCard(30.dp).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(tr("Invite to room", "Undang ke ruang"), style = AppTheme.type.title3, color = c.label)
            Spacer(Modifier.height(8.dp))
            Text(code.chunked(3).joinToString(" "), style = AppTheme.type.title1, color = c.label)
            Spacer(Modifier.height(14.dp))
            Image(bmp, null, modifier = Modifier.size(230.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).padding(10.dp))
            Spacer(Modifier.height(16.dp))
            DialogButton(tr("Share link", "Bagikan tautan"), Modifier.fillMaxWidth(), c.label, c.background) { shareRoomLink(ctx, code) }
            Spacer(Modifier.height(8.dp))
            DialogButton(tr("Copy code", "Salin kode"), Modifier.fillMaxWidth(), c.fill, c.label) {
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("room", code))
            }
            if (onSendPublic != null) {
                Spacer(Modifier.height(8.dp))
                DialogButton(tr("Send to Public chat", "Kirim ke Obrolan umum"), Modifier.fillMaxWidth(), c.fill, c.label, onSendPublic)
            }
        }
    }
}

/** "Join with code": a code, a link, or a scanned QR. */
@Composable
fun JoinDialog(onDismiss: () -> Unit, onJoin: (String) -> Unit) {
    val c = AppTheme.colors
    var text by remember { mutableStateOf("") }
    val scan = rememberLauncherForActivityResult(com.journeyapps.barcodescanner.ScanContract()) { r ->
        r.contents?.let { s -> RoomLink.parse(s)?.let(onJoin) }
    }
    val code = RoomLink.parse(text)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(RoundedCornerShape(32.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFFFB020).copy(alpha = 0.18f), c.elevated, c.elevated)))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFFFFB020).copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.QrCodeScanner, null, tint = Color(0xFFFFB020), modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(tr("Join a room", "Gabung ke ruang"), style = AppTheme.type.title3, color = c.label)
            Text(tr("Paste the code or link, or scan the QR", "Tempel kode atau tautan, atau pindai QR"), style = AppTheme.type.footnote, color = c.secondaryLabel)
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.fill).padding(horizontal = 18.dp, vertical = 15.dp)) {
                BasicTextField(
                    value = text, onValueChange = { text = it.take(120) }, singleLine = true, cursorBrush = SolidColor(c.label),
                    textStyle = AppTheme.type.body.copy(color = c.label), modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (text.isEmpty()) Text(tr("Code or link", "Kode atau tautan"), style = AppTheme.type.body, color = c.secondaryLabel)
                        inner()
                    },
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.bounceClick(0.94f) {
                    scan.launch(
                        com.journeyapps.barcodescanner.ScanOptions().setDesiredBarcodeFormats(com.journeyapps.barcodescanner.ScanOptions.QR_CODE)
                            .setPrompt(tr("Point at the room's QR code", "Arahkan ke QR code ruang")).setBeepEnabled(false).setOrientationLocked(false),
                    )
                }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.QrCodeScanner, null, tint = c.label, modifier = Modifier.size(24.dp))
                Spacer(Modifier.size(8.dp))
                Text(tr("Scan QR", "Pindai QR"), style = AppTheme.type.body, color = c.label)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton(tr("Cancel", "Batal"), Modifier.weight(1f), c.fill, c.label, onDismiss)
                DialogButton(tr("Join", "Gabung"), Modifier.weight(1f), if (code != null) c.label else c.fill, if (code != null) c.background else c.tertiaryLabel) {
                    code?.let(onJoin)
                }
            }
        }
    }
}
