package com.aurova.music.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.aurova.music.playback.LocalPlayerConnection
import com.aurova.music.playback.LockScreenLyrics
import com.aurova.music.ui.theme.tr
import kotlinx.coroutines.delay

/**
 * Ambient mode: a calm full-screen "now playing" for a phone on a desk or charger.
 * Blurred, slowly drifting cover, a breathing cover, the line being sung and a big clock.
 * Tap anywhere (or Back) to leave. The screen stays on while it is open.
 */
@Composable
fun AmbientScreen(onClose: () -> Unit) {
    val connection = LocalPlayerConnection.current ?: return
    val song by connection.current.collectAsStateWithLifecycle()
    val playing by connection.isPlaying.collectAsStateWithLifecycle()
    val pos by connection.positionMs.collectAsStateWithLifecycle()
    val dur by connection.durationMs.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    BackHandler(onBack = onClose)

    DisposableEffect(Unit) {
        val w = (ctx as? android.app.Activity)?.window
        w?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { w?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    var clock by remember { mutableStateOf("") }
    var lyric by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val f = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        while (true) {
            clock = f.format(java.util.Date())
            lyric = LockScreenLyrics.latest?.removePrefix("♪")?.trim()
            delay(400)
        }
    }

    val t = rememberInfiniteTransition(label = "ambient")
    val drift by t.animateFloat(0f, 1f, infiniteRepeatable(tween(22_000, easing = LinearEasing), RepeatMode.Reverse), label = "drift")
    val breathe by t.animateFloat(0.97f, 1.03f, infiniteRepeatable(tween(3600), RepeatMode.Reverse), label = "breathe")
    val cover = song?.thumbnailUrl

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onClose),
    ) {
        if (cover != null) AsyncImage(
            cover, null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().scale(1.5f + 0.25f * drift)
                .graphicsLayer { translationX = (drift - 0.5f) * 220f; translationY = (0.5f - drift) * 160f }
                .blur(70.dp),
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))

        // Phone turned sideways: the tilted layout. Upright: the calm portrait one below.
        val landscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        if (landscape) {
            val frac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
            AmbientTilted(clock, song?.title.orEmpty(), song?.artists.orEmpty(), cover, playing, frac, connection)
        }
        if (!landscape) Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(36.dp))
            Text(clock, color = Color.White.copy(alpha = 0.92f), fontSize = 64.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(260.dp).scale(if (playing) breathe else 1f).clip(RoundedCornerShape(28.dp)).background(Color.White.copy(alpha = 0.08f))) {
                if (cover != null) AsyncImage(cover, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.height(28.dp))
            Text(song?.title.orEmpty(), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(song?.artists.orEmpty(), color = Color.White.copy(alpha = 0.7f), fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(18.dp))
            Text(
                lyric ?: "", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.height(56.dp),
            )
            Spacer(Modifier.weight(1f))
            val frac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.2f))) {
                Box(Modifier.fillMaxWidth(frac).height(3.dp).background(Color.White.copy(alpha = 0.85f)))
            }
            Spacer(Modifier.height(14.dp))
            Text(tr("Tap to close", "Ketuk untuk menutup"), color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp)
            Spacer(Modifier.height(36.dp))
        }
    }
}

/** Sideways ambient: a big clock on the left, one glass card with the song and its controls on the right. */
@Composable
private fun AmbientTilted(
    clock: String,
    title: String,
    artist: String,
    cover: String?,
    playing: Boolean,
    frac: Float,
    connection: com.aurova.music.playback.PlayerConnection,
) {
    Row(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 40.dp, vertical = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(clock, color = Color.White.copy(alpha = 0.92f), fontSize = 96.sp, fontWeight = FontWeight.Light, modifier = Modifier.weight(1f))
        Column(
            Modifier
                .weight(1.4f)
                .clip(RoundedCornerShape(36.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .padding(22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(150.dp).clip(RoundedCornerShape(24.dp)).background(Color.White)) {
                    if (cover != null) AsyncImage(cover, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artist, color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(20.dp))
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.2f))) {
                Box(Modifier.fillMaxWidth(frac).height(4.dp).background(Color.White.copy(alpha = 0.9f)))
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.SkipPrevious, tr("Previous", "Sebelumnya"), tint = Color.White,
                    modifier = Modifier.size(40.dp).clickable { connection.skipPrevious() },
                )
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, tr("Play or pause", "Putar atau jeda"), tint = Color.White,
                    modifier = Modifier.size(56.dp).clickable { connection.togglePlayPause() },
                )
                Icon(
                    Icons.Rounded.SkipNext, tr("Next", "Berikutnya"), tint = Color.White,
                    modifier = Modifier.size(40.dp).clickable { connection.skipNext() },
                )
            }
        }
    }
}
