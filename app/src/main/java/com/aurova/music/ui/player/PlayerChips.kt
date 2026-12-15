package com.aurova.music.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.glass.glassChip
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

private val Amber = Color(0xFFFFB020)
private val Speeds = floatArrayOf(1f, 1.25f, 1.5f, 2f, 0.75f)
private val SleepSteps = arrayOf<Int?>(null, 15, 30, 60, 0)

/** One tap each: playback speed, sleep timer and ambient mode. */
@Composable
internal fun QuickChips(connection: PlayerConnection, onCollapse: () -> Unit) {
    val speed by connection.speed.collectAsStateWithLifecycle()
    val sleepAt by connection.sleepAtMs.collectAsStateWithLifecycle()
    var sleepStep by remember { mutableIntStateOf(0) }
    val speedText = (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()) + "x"
    val sleepText = when {
        sleepAt == null -> tr("Timer", "Timer")
        sleepAt == -1L -> tr("End of song", "Akhir lagu")
        else -> "${((sleepAt!! - System.currentTimeMillis()) / 60_000L + 1).coerceAtLeast(1)} " + tr("min", "mnt")
    }
    var studio by remember { androidx.compose.runtime.mutableStateOf(false) }
    if (studio) SoundStudio(connection) { studio = false }
    var card by remember { androidx.compose.runtime.mutableStateOf(false) }
    val nowSong by connection.current.collectAsStateWithLifecycle()
    if (card) nowSong?.let { SongCardSheet(it) { card = false } }
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Chip(Icons.Rounded.Speed, speedText, speed != 1f, Modifier.weight(1f)) {
            val i = Speeds.indexOfFirst { it == speed }
            connection.setSpeed(Speeds[(i + 1).mod(Speeds.size)])
        }
        Chip(Icons.Rounded.Bedtime, sleepText, sleepAt != null, Modifier.weight(1f)) {
            sleepStep = if (sleepAt == null) 1 else (sleepStep + 1) % SleepSteps.size
            connection.setSleepTimer(SleepSteps[sleepStep])
        }
        Chip(Icons.Rounded.Fullscreen, tr("Ambient", "Ambient"), false, Modifier.weight(1f)) {
            onCollapse(); connection.ambientOpen.value = true
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Chip(Icons.Rounded.GraphicEq, tr("Sound studio", "Studio suara"), false, Modifier.weight(1f)) { studio = true }
        Chip(Icons.Rounded.AutoAwesome, tr("Make a poster", "Buat poster"), false, Modifier.weight(1f)) { card = true }
    }
    }
}

@Composable
private fun Chip(icon: ImageVector, label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.bounceClick(0.92f, onClick)
            .glassChip(tint = if (active) Amber.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.12f), rim = 0.3f)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (active) Amber else Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(6.dp))
        Text(label, style = AppTheme.type.footnote, color = if (active) Amber else Color.White.copy(alpha = 0.85f), maxLines = 1)
    }
}
