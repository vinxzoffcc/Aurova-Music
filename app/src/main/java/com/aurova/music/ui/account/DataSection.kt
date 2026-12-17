package com.aurova.music.ui.account

import com.aurova.music.ui.components.GlassSlider
import com.aurova.music.ui.components.glassCard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

private fun mb(b: Long): String = if (b >= 1_000_000_000L) "%.1f GB".format(b / 1e9) else "%.1f MB".format(b / 1e6).replace('.', ',')

/** Settings › Data: what Aurova stores, limits, clearing, and backup, all in one place. */
@Composable
fun DataSection(connection: PlayerConnection) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val songBytes by connection.playCache.bytesUsed.collectAsStateWithLifecycle()
    val cacheMb by connection.settings.cacheSizeMb.collectAsStateWithLifecycle()
    val dl by connection.downloads.downloads.collectAsStateWithLifecycle()
    var imgTick by remember { mutableStateOf(0) }
    val imgBytes = remember(imgTick) { runCatching { coil3.SingletonImageLoader.get(ctx).diskCache?.size ?: 0L }.getOrDefault(0L) }
    val total = songBytes + imgBytes
    val shape = RoundedCornerShape(26.dp)

    // --- storage summary
    Column(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF0A84FF).copy(alpha = 0.18f), c.elevated)))
            .border(0.8.dp, Color.White.copy(alpha = 0.08f), shape).padding(18.dp),
    ) {
        Text(tr("Storage", "Penyimpanan"), style = AppTheme.type.footnote, color = c.secondaryLabel)
        Text(mb(total) + tr(" used by Aurova", " dipakai Aurova"), style = AppTheme.type.title2, color = c.label)
        Spacer(Modifier.height(12.dp))
        val sf = if (total > 0) songBytes.toFloat() / total else 0f
        Row(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(c.fill)) {
            if (sf > 0f) Box(Modifier.weight(sf.coerceAtLeast(0.02f)).height(10.dp).background(Color(0xFF0A84FF)))
            if (sf < 1f && total > 0) Box(Modifier.weight((1f - sf).coerceAtLeast(0.02f)).height(10.dp).background(Color(0xFF8E8E93)))
        }
        Spacer(Modifier.height(12.dp))
        LegendRow(Color(0xFF0A84FF), tr("Saved songs", "Simpanan lagu"), mb(songBytes))
        LegendRow(Color(0xFF8E8E93), tr("Images", "Gambar"), mb(imgBytes))
        LegendRow(Color(0xFF30D158), tr("Downloads", "Unduhan"), dl.size.toString() + tr(" songs", " lagu"))
    }

    // --- limit
    Spacer(Modifier.height(14.dp))
    Column(Modifier.padding(horizontal = Gutter).fillMaxWidth().glassCard(26.dp, solid = true).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Saved-song limit", "Batas simpanan lagu"), style = AppTheme.type.headline, color = c.label, modifier = Modifier.weight(1f))
            Text(if (cacheMb >= 1024) "%.1f GB".format(cacheMb / 1024f) else "$cacheMb MB", style = AppTheme.type.subhead, color = c.secondaryLabel)
        }
        GlassSlider(
            value = cacheMb.toFloat().coerceIn(256f, 8192f),
            onValueChange = { connection.settings.setCacheSizeMb(((it / 256f).toInt() * 256).coerceAtLeast(256)) },
            onValueChangeFinished = { connection.playCache.trim() },
            valueRange = 256f..8192f,
        )
        Text(
            tr("Lagu yang diputar disimpan di sini.", "Lagu yang lu putar disimpan di sini biar langsung main lagi dan bisa tanpa internet."),
            style = AppTheme.type.footnote, color = c.secondaryLabel,
        )
    }

    // --- clear
    Spacer(Modifier.height(14.dp))
    Column(Modifier.padding(horizontal = Gutter).fillMaxWidth().glassCard(26.dp, solid = true).padding(vertical = 6.dp)) {
        DataAction(Icons.Rounded.OfflinePin, tr("Delete downloaded songs", "Hapus lagu unduhan")) { dl.keys.toList().forEach { connection.downloads.remove(it) } }
        DataAction(Icons.Rounded.MusicNote, tr("Clear saved songs", "Kosongkan simpanan lagu")) { connection.playCache.clear() }
        DataAction(Icons.Rounded.Image, tr("Clear images", "Kosongkan gambar")) {
            runCatching { val l = coil3.SingletonImageLoader.get(ctx); l.memoryCache?.clear(); l.diskCache?.clear() }
            imgTick++
        }
    }

    // --- backup
    Spacer(Modifier.height(18.dp))
    CloudBackupSection(connection)
    Spacer(Modifier.height(14.dp))
}

@Composable
private fun LegendRow(dot: Color, label: String, value: String) {
    val c = AppTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(10.dp))
        Text(label, style = AppTheme.type.subhead, color = c.label, modifier = Modifier.weight(1f))
        Text(value, style = AppTheme.type.subhead, color = c.secondaryLabel)
    }
}

@Composable
private fun DataAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().bounceClick(0.98f, onClick).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color(0xFFFF453A), modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, style = AppTheme.type.body, color = Color(0xFFFF453A))
    }
}
