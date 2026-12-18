package com.aurova.music.ui.lock

import android.app.KeyguardManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.components.glassCard
import com.aurova.music.ui.theme.AccentPalette
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.AurovaTheme
import com.aurova.music.ui.theme.AppleRed
import com.aurova.music.ui.theme.tr
import com.aurova.music.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.delay

/**
 * The lock screen page: big clock and date, the lyric being sung, and a glass card with the
 * song, progress and controls. Swipe up to unlock; the phone's own lock (if any) is asked
 * to dismiss first, then Aurova opens.
 */
@AndroidEntryPoint
class LockScreenActivity : ComponentActivity() {
    @Inject lateinit var connection: PlayerConnection

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        enableEdgeToEdge()
        setContent {
            val accentIndex by connection.settings.accent.collectAsState()
            val refraction by connection.settings.glassRefraction.collectAsState()
            AurovaTheme(
                accent = AccentPalette.getOrNull(accentIndex)?.second ?: AppleRed,
                glassRefraction = refraction,
            ) {
                LockPage(connection = connection, onUnlock = ::unlock)
            }
        }
    }

    private fun unlock() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        val open = {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
        if (keyguard == null || !keyguard.isKeyguardLocked) {
            open()
            return
        }
        keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() = open()
        })
    }
}

@Composable
private fun LockPage(connection: PlayerConnection, onUnlock: () -> Unit) {
    val c = AppTheme.colors
    val song by connection.current.collectAsState()
    val playing by connection.isPlaying.collectAsState()
    val position by connection.positionMs.collectAsState()
    val duration by connection.durationMs.collectAsState()
    val lines by connection.lyricLines.collectAsState()

    val now by produceState(LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(1_000L)
        }
    }
    val clock = now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
    val date = java.time.LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(c.background, c.background.copy(alpha = 0.92f), Color.Black.copy(alpha = 0.9f)),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(36.dp))
            Text(
                clock,
                color = c.label,
                fontSize = 96.sp,
                fontWeight = FontWeight.Light,
                lineHeight = 96.sp,
            )
            Text(
                date,
                color = c.secondaryLabel,
                style = AppTheme.type.headline,
            )

            Spacer(Modifier.weight(1f))

            // Lyrics: the line being sung, bold; the lines around it, dimmer.
            val (prev, line, next) = lines
            if (line.isNotBlank()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    if (prev.isNotBlank()) Text(prev, color = c.tertiaryLabel, style = AppTheme.type.body, textAlign = TextAlign.Center)
                    Text(
                        line,
                        color = c.label,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                    if (next.isNotBlank()) Text(next, color = c.tertiaryLabel, style = AppTheme.type.body, textAlign = TextAlign.Center)
                }
            }

            Spacer(Modifier.weight(1f))

            // The glass card: song, progress, controls.
            val s = song
            Column(
                Modifier
                    .fillMaxWidth()
                    .glassCard(corner = 28.dp)
                    .padding(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.fill),
                    ) {
                        if (s?.thumbnailUrl != null) AsyncImage(
                            model = s.thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            s?.title ?: tr("Nothing playing", "Belum ada yang diputar"),
                            color = c.label,
                            style = AppTheme.type.headline,
                            maxLines = 1,
                        )
                        Text(
                            s?.artists.orEmpty(),
                            color = c.secondaryLabel,
                            style = AppTheme.type.footnote,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = c.label,
                    trackColor = c.fill,
                )

                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LockButton(Icons.Rounded.SkipPrevious, tr("Previous", "Sebelumnya")) { connection.skipPrevious() }
                    LockButton(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        tr("Play or pause", "Putar atau jeda"),
                        big = true,
                    ) { connection.togglePlayPause() }
                    LockButton(Icons.Rounded.SkipNext, tr("Next", "Berikutnya")) { connection.skipNext() }
                }
            }

            Spacer(Modifier.height(24.dp))
            SwipeUpHint(onUnlock)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LockButton(icon: ImageVector, label: String, big: Boolean = false, onClick: () -> Unit) {
    val c = AppTheme.colors
    val size = if (big) 64.dp else 48.dp
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(50))
            .background(if (big) c.label.copy(alpha = 0.14f) else Color.Transparent)
            .bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = c.label, modifier = Modifier.size(if (big) 36.dp else 28.dp))
    }
}

@Composable
private fun SwipeUpHint(onUnlock: () -> Unit) {
    val c = AppTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onVerticalDrag = { _, dy -> total += dy },
                    onDragEnd = { if (total < -120f) onUnlock() },
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            tr("Swipe up to unlock", "Usap ke atas untuk buka kunci"),
            color = c.secondaryLabel,
            style = AppTheme.type.footnote,
        )
    }
}
