package com.aurova.music.ui.chat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.aurova.music.data.ChatRepo
import com.aurova.music.data.MyRoom
import com.aurova.music.data.ProfileStore
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Amber = Color(0xFFFFB020)

/** First-time chat sign-up: pick a username (no Google, no guest). The name is claimed online so nobody else can use it. */
@Composable
fun UsernameGate(suggestion: String?, onDone: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(ProfileStore.canon(suggestion.orEmpty()).take(16)) }
    // 0 empty, 1 checking, 2 free, 3 taken, 4 invalid, 5 offline
    var state by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(name) {
        if (name.isEmpty()) { state = 0; return@LaunchedEffect }
        if (!ChatRepo.validUsername(name)) { state = 4; return@LaunchedEffect }
        state = 1
        delay(450)
        ChatRepo.usernameAvailable(ctx, name).onSuccess { state = if (it) 2 else 3 }.onFailure { state = 5 }
    }
    val ok = state == 2 && !busy
    Column(
        Modifier.fillMaxSize().padding(horizontal = Gutter + 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(84.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Amber, Color(0xFFFF5A7A)))),
            contentAlignment = Alignment.Center,
        ) {
            Text(name.firstOrNull()?.uppercase() ?: "@", style = AppTheme.type.title1, color = Color(0xFF1A1100))
        }
        Spacer(Modifier.height(18.dp))
        Text(tr("Create your username", "Buat username lu"), style = AppTheme.type.title2, color = c.label)
        Spacer(Modifier.height(6.dp))
        Text(
            tr("It shows in the public chat and rooms. No Google account needed.", "Dipakai di obrolan umum dan ruang. Nggak perlu akun Google."),
            style = AppTheme.type.footnote, color = c.secondaryLabel, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.fill)
                .border(1.dp, when (state) { 2 -> Color(0xFF30D158); 3, 4 -> Color(0xFFFF453A); else -> Color.Transparent }.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("@", style = AppTheme.type.body, color = c.secondaryLabel)
            Spacer(Modifier.size(4.dp))
            BasicTextField(
                value = name,
                onValueChange = { v -> name = v.lowercase().filter { ch -> ch in 'a'..'z' || ch in '0'..'9' || ch == '.' || ch == '_' }.take(16) },
                singleLine = true, cursorBrush = SolidColor(c.label), textStyle = AppTheme.type.body.copy(color = c.label),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (name.isEmpty()) Text("username", style = AppTheme.type.body, color = c.tertiaryLabel)
                    inner()
                },
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            when (state) {
                1 -> tr("Checking…", "Mengecek…")
                2 -> tr("Available", "Tersedia")
                3 -> tr("Already taken", "Username sudah dipakai")
                4 -> tr("3 to 16 characters: a-z, 0-9, dot, underscore", "3 sampai 16 karakter: a-z, 0-9, titik, garis bawah")
                5 -> tr("No connection", "Tidak ada koneksi")
                else -> " "
            },
            style = AppTheme.type.footnote,
            color = when (state) { 2 -> Color(0xFF30D158); 3, 4, 5 -> Color(0xFFFF453A); else -> c.secondaryLabel },
        )
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                .background(if (ok) Amber else c.fill)
                .then(if (ok) Modifier.bounceClick(0.95f) {
                    busy = true
                    scope.launch {
                        val r = ChatRepo.claimUsername(ctx, name)
                        busy = false
                        if (r.getOrNull() == true) { ProfileStore.setClaim(ctx, name); onDone() }
                        else state = if (r.isSuccess) 3 else 5
                    }
                } else Modifier)
                .padding(vertical = 17.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (busy) tr("Creating…", "Membuat…") else tr("Start chatting", "Mulai ngobrol"),
                style = AppTheme.type.body, color = if (ok) Color(0xFF1A1100) else c.tertiaryLabel,
            )
        }
    }
}

/** Rooms I made or joined. They stay here until I delete (host) or leave (member) them. */
@Composable
fun MyRoomsList(rooms: List<MyRoom>, onOpen: (String) -> Unit, onForget: (MyRoom) -> Unit) {
    val c = AppTheme.colors
    if (rooms.isEmpty()) return
    Column(Modifier.padding(horizontal = Gutter), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("My rooms", "Ruang saya"), style = AppTheme.type.subhead, color = c.secondaryLabel, modifier = Modifier.padding(top = 6.dp))
        rooms.forEach { r ->
            val live = (r.live ?: 0) > 0
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Amber.copy(alpha = if (live) 0.16f else 0.06f), Color.White.copy(alpha = 0.05f))))
                    .border(0.7.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                    .bounceClick(0.97f) { onOpen(r.code) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                    if (r.cover != null) AsyncImage(r.cover, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else Icon(Icons.Rounded.Podcasts, null, tint = Amber, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name.ifBlank { tr("Room ", "Ruang ") + r.code }, style = AppTheme.type.headline, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(if (live) Color(0xFF30D158) else c.tertiaryLabel))
                        Spacer(Modifier.size(6.dp))
                        Text(
                            (if (r.host) "Host · " else "") + (if (live) tr("Active", "Aktif") + " · ${r.live} " + tr("listening", "pendengar") else tr("Quiet", "Sepi")),
                            style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (r.title.isNotBlank()) Text("♪ ${r.title}", style = AppTheme.type.footnote, color = c.tertiaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!r.host) Box(Modifier.size(34.dp).bounceClick(0.85f) { onForget(r) }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, tr("Remove", "Hapus dari daftar"), tint = c.secondaryLabel, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

/** iOS-style swipe to reply: the bubble follows the finger with rubber-band resistance, a reply icon pops in, a haptic tick fires past the threshold, then it springs back. */
@Composable
fun SwipeToReply(onReply: () -> Unit, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val trigger = with(density) { 56.dp.toPx() }
    val maxPull = with(density) { 84.dp.toPx() }
    val off = remember { Animatable(0f) }
    var passed by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        val p = (off.value / trigger).coerceIn(0f, 1f)
        Box(
            Modifier.align(Alignment.CenterStart).padding(start = 4.dp).size(34.dp)
                .graphicsLayer { alpha = p; scaleX = 0.5f + 0.6f * p; scaleY = 0.5f + 0.6f * p }
                .clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Rounded.Reply, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        Box(
            Modifier.offset { IntOffset(off.value.roundToInt(), 0) }.pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (passed) onReply()
                        passed = false
                        scope.launch { off.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 380f)) }
                    },
                    onDragCancel = {
                        passed = false
                        scope.launch { off.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 380f)) }
                    },
                    onHorizontalDrag = { change, dx ->
                        change.consume()
                        val cur = off.value
                        val resist = (1f - cur / (maxPull * 1.3f)).coerceIn(0.15f, 1f)
                        val next = (cur + dx * resist).coerceIn(0f, maxPull)
                        scope.launch { off.snapTo(next) }
                        if (!passed && next >= trigger) { passed = true; haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        else if (passed && next < trigger * 0.8f) passed = false
                    },
                )
            },
        ) { content() }
    }
}

/** Shown while a chat/room is being opened: just a thin progress bar. */
@androidx.compose.runtime.Composable
fun ConnectLoader(room: Boolean, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    val c = com.aurova.music.ui.theme.AppTheme.colors
    androidx.compose.foundation.layout.Column(
        modifier.fillMaxSize(),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        androidx.compose.material3.LinearProgressIndicator(
            modifier = androidx.compose.ui.Modifier.width(160.dp).height(4.dp).clip(androidx.compose.foundation.shape.CircleShape),
            color = androidx.compose.ui.graphics.Color(0xFFFFB020), trackColor = c.fill,
        )
        androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.size(12.dp))
        androidx.compose.material3.Text(
            if (room) com.aurova.music.ui.theme.tr("Entering room…", "Masuk ke ruang…") else com.aurova.music.ui.theme.tr("Entering chat…", "Masuk ke obrolan…"),
            style = com.aurova.music.ui.theme.AppTheme.type.footnote, color = c.secondaryLabel,
        )
    }
}

/** First step of chat sign-up when Google sign-in is configured: Google's own account chooser. */
@androidx.compose.runtime.Composable
fun GoogleGate(onDone: () -> Unit) {
    val c = AppTheme.colors
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var credErr by remember { mutableStateOf("") }
    val legacy = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        busy = false
        try {
            val acc = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(r.data)
                .getResult(com.google.android.gms.common.api.ApiException::class.java)
            val mail = acc.email ?: ""
            if (mail.isNotBlank()) {
                ProfileStore.setGoogle(ctx, mail, acc.displayName ?: mail.substringBefore('@'), acc.photoUrl?.toString())
                onDone()
            }
        } catch (e: com.google.android.gms.common.api.ApiException) {
            if (e.statusCode != 12501) err = credErr + "\n\nKode " + e.statusCode + " " + com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes.getStatusCodeString(e.statusCode) +
                "\n\nPackage: " + ctx.packageName + "\nSHA-1: " + signingSha1(ctx)
        }
    }
    fun activity(): android.app.Activity? {
        var x: android.content.Context? = ctx
        while (x is android.content.ContextWrapper) { if (x is android.app.Activity) return x; x = x.baseContext }
        return null
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
        Text(tr("Sign in to Aurova", "Masuk ke Aurova"), style = AppTheme.type.title2, color = c.label)
        Spacer(Modifier.size(8.dp))
        Text(tr("Pick your Google account, then choose a username.", "Pilih akun Google lu, lalu tentukan username."), style = AppTheme.type.subhead, color = c.secondaryLabel, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.size(22.dp))
        Box(
            Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.CircleShape).background(Color.White).bounceClick(0.96f) {
                val a = activity() ?: return@bounceClick
                if (!busy) { busy = true; scope.launch {
                    com.aurova.music.data.GoogleLogin.signIn(a)
                        .onSuccess { ProfileStore.setGoogle(ctx, it.email, it.name, it.photo); onDone() }
                        .onFailure { e ->
                            android.util.Log.w("Aurova", "Google sign-in failed", e)
                            if (e.javaClass.simpleName.contains("Cancellation")) return@onFailure
                            credErr = e.javaClass.simpleName + ": " + (e.message ?: "").take(160)
                            val gso = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN)
                                .requestEmail().requestIdToken(com.aurova.music.data.GoogleConfig.WEB_CLIENT_ID).build()
                            val cl = com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(a, gso)
                            cl.signOut().addOnCompleteListener { busy = true; legacy.launch(cl.signInIntent) }
                        }
                    busy = false
                } }
            }.padding(vertical = 15.dp),
            contentAlignment = Alignment.Center,
        ) { Text(if (busy) tr("Opening…", "Membuka…") else tr("Sign in with Google", "Masuk dengan Google"), style = AppTheme.type.headline, color = Color(0xFF1C1C1E)) }
        Spacer(Modifier.size(14.dp))
        Text(tr("Skip", "Lewati"), style = AppTheme.type.subhead, color = c.secondaryLabel, modifier = Modifier.bounceClick(0.95f) { onDone() }.padding(8.dp))
    }
    err?.let { m ->
        androidx.compose.ui.window.Dialog(onDismissRequest = { err = null }) {
            Column(Modifier.clip(RoundedCornerShape(24.dp)).background(Color(0xFF1C1C1E)).padding(20.dp)) {
                Text(tr("Sign-in failed", "Login gagal"), style = AppTheme.type.headline, color = Color.White)
                Spacer(Modifier.size(10.dp))
                Text(m, style = AppTheme.type.footnote, color = Color(0xFFD0D0D5))
                Spacer(Modifier.size(14.dp))
                Box(Modifier.fillMaxWidth().clip(CircleShape).background(Color.White).bounceClick(0.96f) { err = null }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text("OK", style = AppTheme.type.headline, color = Color(0xFF1C1C1E))
                }
            }
        }
    }
}

/** SHA-1 of the certificate this APK was signed with, the value Google compares with the Android client. */
private fun signingSha1(c: android.content.Context): String = runCatching {
    val info = c.packageManager.getPackageInfo(c.packageName, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
    val sig = info.signingInfo?.apkContentsSigners?.firstOrNull() ?: return@runCatching "?"
    java.security.MessageDigest.getInstance("SHA-1").digest(sig.toByteArray()).joinToString(":") { "%02X".format(it) }
}.getOrDefault("?")
