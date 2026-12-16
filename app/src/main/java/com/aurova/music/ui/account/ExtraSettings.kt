package com.aurova.music.ui.account

import com.aurova.music.ui.components.GlassSwitch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aurova.music.data.ExtraPrefs
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.aurova.music.ui.theme.trd

/** Settings › Lainnya: extra playback comforts and a cache cleaner. */
@Composable
fun ExtraSettings() {
    val c = AppTheme.colors
    val ctx = LocalContext.current

    @Composable fun Toggle(key: String, title: String, sub: String, initial: Boolean) {
        var on by remember { mutableStateOf(initial) }
        Row(
            Modifier.fillMaxWidth().clickable { on = !on; ExtraPrefs.set(ctx, key, on) }.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = AppTheme.type.body, color = c.label)
                Text(sub, style = AppTheme.type.footnote, color = c.secondaryLabel)
            }
            GlassSwitch(
                checked = on, onCheckedChange = { on = it; ExtraPrefs.set(ctx, key, it) },
                colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF34C759), checkedThumbColor = Color.White),
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Toggle(
            ExtraPrefs.SKIP_SILENCE, tr("Skip silence", "Lewati bagian hening"),
            tr("Cuts quiet gaps inside songs and podcasts.", "Memotong jeda sunyi di dalam lagu dan podcast."),
            ExtraPrefs.skipSilence(ctx),
        )
        Toggle(
            ExtraPrefs.KEEP_AWAKE, tr("Keep screen on in player", "Layar tetap nyala di pemutar"),
            tr("Layar nyala selama lagu diputar.", "Layar tidak mati selama pemutar terbuka dan lagu berjalan."),
            ExtraPrefs.keepScreenOn(ctx),
        )
        Toggle(
            ExtraPrefs.SHOW_TOTAL, tr("Show total time", "Tampilkan total durasi"),
            tr("Right side of the player shows song length instead of time left.", "Sisi kanan pemutar menampilkan panjang lagu, bukan sisa waktu."),
            ExtraPrefs.bool(ctx, ExtraPrefs.SHOW_TOTAL, false),
        )
        // Image cache cleaner
        var size by remember { mutableStateOf(runCatching { coil3.SingletonImageLoader.get(ctx).diskCache?.size ?: 0L }.getOrDefault(0L)) }
        Row(
            Modifier.fillMaxWidth().clickable {
                runCatching {
                    val l = coil3.SingletonImageLoader.get(ctx)
                    l.memoryCache?.clear(); l.diskCache?.clear()
                }
                size = 0L
                android.widget.Toast.makeText(ctx, tr("Image cache cleared", "Cache gambar dibersihkan"), android.widget.Toast.LENGTH_SHORT).show()
            }.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(tr("Clear image cache", "Bersihkan cache gambar"), style = AppTheme.type.body, color = c.label)
                Text(
                    trd("Covers and photos · ${"%.1f".format(size / 1048576f)} MB", "Cover dan foto · ${"%.1f".format(size / 1048576f)} MB"),
                    style = AppTheme.type.footnote, color = c.secondaryLabel,
                )
            }
        }
    }
}

/** Settings › Pemutaran: what happens when the app opens and when the queue runs out. */
@Composable
fun StartStopSettings(connection: com.aurova.music.playback.PlayerConnection) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val autoplay by connection.settings.autoplay.collectAsStateWithLifecycle()
    var startEmpty by remember { mutableStateOf(ExtraPrefs.bool(ctx, ExtraPrefs.START_EMPTY, false)) }

    @Composable fun Choice(title: String, a: String, b: String, selectedA: Boolean, onPick: (Boolean) -> Unit) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(title, style = AppTheme.type.body, color = c.label)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(true to a, false to b).forEach { (v, label) ->
                    val sel = selectedA == v
                    val textOn = if (c.accent.luminance() > 0.5f) Color.Black else Color.White
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(if (sel) c.accent else c.fill)
                            .clickable { onPick(v) }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, style = AppTheme.type.subhead, color = if (sel) textOn else c.label)
                    }
                }
            }
        }
    }

    Column {
        Choice(
            tr("When app opens", "Saat aplikasi dibuka"),
            tr("Continue queue", "Lanjutkan antrean"), tr("Start empty", "Mulai kosong"),
            !startEmpty,
        ) { keep ->
            startEmpty = !keep
            ExtraPrefs.set(ctx, ExtraPrefs.START_EMPTY, !keep)
        }
        Choice(
            tr("When queue ends", "Saat antrean habis"),
            tr("Similar songs", "Lagu sejenis"), tr("Stop", "Berhenti"),
            autoplay,
        ) { connection.settings.setAutoplay(it) }
    }
}
