package com.aurova.music.ui.account

import com.aurova.music.ui.components.GlassSwitch

import androidx.compose.foundation.layout.Arrangement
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
            tr("Screen stays on in the player.", "Layar tetap nyala di pemutar."),
            ExtraPrefs.keepScreenOn(ctx),
        )
        Toggle(
            ExtraPrefs.SHOW_TOTAL, tr("Show total time", "Tampilkan total durasi"),
            tr("Shows song length, not time left.", "Panjang lagu, bukan sisa waktu."),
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
    val ctx = LocalContext.current
    val autoplay by connection.settings.autoplay.collectAsStateWithLifecycle()
    var startEmpty by remember { mutableStateOf(ExtraPrefs.bool(ctx, ExtraPrefs.START_EMPTY, false)) }

    Column {
        com.aurova.music.ui.components.ChoiceRow(
            title = tr("When app opens", "Saat aplikasi dibuka"),
            options = listOf(true, false),
            selected = !startEmpty,
            label = { keep -> if (keep) tr("Continue queue", "Lanjutkan antrean") else tr("Start empty", "Mulai kosong") },
            onSelect = { keep -> startEmpty = !keep; ExtraPrefs.set(ctx, ExtraPrefs.START_EMPTY, !keep) },
        )
        com.aurova.music.ui.components.ChoiceRow(
            title = tr("When queue ends", "Saat antrean habis"),
            options = listOf(true, false),
            selected = autoplay,
            label = { on -> if (on) tr("Similar songs", "Lagu sejenis") else tr("Stop", "Berhenti") },
            onSelect = { connection.settings.setAutoplay(it) },
        )
    }
}

/** Settings › Pemutaran: how songs end, start and play. Every row changes the player straight away. */
@Composable
fun PlaybackExtras(connection: com.aurova.music.playback.PlayerConnection) {
    val c = AppTheme.colors
    val settings = connection.settings
    val nextDelay by settings.nextDelay.collectAsStateWithLifecycle()
    val smartOn by settings.smartShuffleOn.collectAsStateWithLifecycle()
    val startSpeed by settings.startSpeedIndex.collectAsStateWithLifecycle()
    val volumeCap by settings.volumeCap.collectAsStateWithLifecycle()
    val noisy by settings.noisyPause.collectAsStateWithLifecycle()
    val ignoreFocus by settings.ignoreAudioFocus.collectAsStateWithLifecycle()
    val screenOff by settings.screenOffSaving.collectAsStateWithLifecycle()
    val notif by settings.notifDetail.collectAsStateWithLifecycle()
    val repeatNow by connection.repeatMode.collectAsStateWithLifecycle()

    GlassGroup(tr("Playing", "Memutar")) {
        com.aurova.music.ui.components.ChoiceRow(
            title = tr("Next song", "Lanjut otomatis"),
            options = listOf(0, 1, 2),
            selected = nextDelay,
            label = { v -> when (v) { 1 -> tr("After 3 s", "Tunggu 3 detik"); 2 -> tr("Off", "Mati"); else -> tr("Right away", "Langsung") } },
            onSelect = { settings.setNextDelay(it) },
            modifier = Modifier.fillMaxWidth(),
            hint = tr("Pause before the next song starts.", "Lanjut lagu berikutnya setelah jeda."),
        )
        com.aurova.music.ui.components.ChoiceRow(
            title = tr("Repeat", "Ulangi"),
            options = listOf(
                androidx.media3.common.Player.REPEAT_MODE_OFF,
                androidx.media3.common.Player.REPEAT_MODE_ONE,
                androidx.media3.common.Player.REPEAT_MODE_ALL,
            ),
            selected = repeatNow,
            label = { v ->
                when (v) {
                    androidx.media3.common.Player.REPEAT_MODE_ONE -> tr("One song", "Satu lagu")
                    androidx.media3.common.Player.REPEAT_MODE_ALL -> tr("All", "Semua")
                    else -> tr("Off", "Mati")
                }
            },
            onSelect = { connection.setRepeatMode(it) },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(tr("Smart shuffle", "Acak pintar"), style = AppTheme.type.body, color = c.label)
                Text(
                    tr("No same artist twice in a row.", "Artis yang sama tidak diputar berurutan."),
                    style = AppTheme.type.footnote, color = c.secondaryLabel,
                )
            }
            GlassSwitch(
                checked = smartOn,
                onCheckedChange = settings::setSmartShuffleOn,
                colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF34C759), checkedThumbColor = Color.White),
            )
        }
        com.aurova.music.ui.components.ChoiceRow(
            title = tr("Start speed", "Kecepatan awal"),
            options = listOf(0, 1, 2),
            selected = if (startSpeed < 0) 1 else startSpeed,
            label = { i -> listOf("0.75×", "1×", "1.25×")[i] },
            onSelect = { settings.setStartSpeedIndex(it) },
            modifier = Modifier.fillMaxWidth(),
        )
        com.aurova.music.ui.components.ChoiceRow(
            title = tr("Max volume", "Volume maksimal"),
            options = listOf(50, 75, 100),
            selected = volumeCap,
            label = { "$it%" },
            onSelect = { settings.setVolumeCap(it) },
            modifier = Modifier.fillMaxWidth(),
        )
        com.aurova.music.ui.components.ChoiceRow(
            title = tr("Pause when unplugged", "Jeda saat lepas headphone"),
            options = listOf(0, 1, 2),
            selected = noisy,
            label = { v -> when (v) { 1 -> tr("After 5 s", "5 detik"); 2 -> tr("Off", "Mati"); else -> tr("Right away", "Langsung") } },
            onSelect = { settings.setNoisyPause(it) },
            modifier = Modifier.fillMaxWidth(),
            hint = tr("Pauses music when headphones come off.", "Musik jeda saat headphone dicabut."),
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(tr("Play while gaming", "Putar sambil main game"), style = AppTheme.type.body, color = c.label)
                Text(
                    tr("Keep music on when ML or other apps take audio focus.", "Musik tetap jalan saat main ML / app lain ambil audio."),
                    style = AppTheme.type.footnote, color = c.secondaryLabel,
                )
            }
            GlassSwitch(
                checked = ignoreFocus,
                onCheckedChange = settings::setIgnoreAudioFocus,
                colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF34C759), checkedThumbColor = Color.White),
            )
        }
        com.aurova.music.ui.components.ChoiceRow(
            title = tr("Battery saver, screen off", "Hemat baterai layar mati"),
            options = listOf(0, 1, 2),
            selected = screenOff,
            label = { v -> when (v) { 1 -> tr("Light", "Ringan"); 2 -> tr("Strong", "Kuat"); else -> tr("Off", "Mati") } },
            onSelect = { settings.setScreenOffSaving(it) },
            modifier = Modifier.fillMaxWidth(),
            hint = tr("Saves battery while the screen is off.", "Hemat baterai saat layar mati."),
        )
        com.aurova.music.ui.components.ChoiceRow(
            title = tr("Song notification", "Notifikasi lagu"),
            options = listOf(0, 1),
            selected = notif,
            label = { v -> if (v == 1) tr("Simple", "Sederhana") else tr("Full", "Lengkap") },
            onSelect = { settings.setNotifDetail(it) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
