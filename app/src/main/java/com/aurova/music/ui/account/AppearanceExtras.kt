package com.aurova.music.ui.account

import com.aurova.music.ui.components.GlassSwitch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aurova.music.data.ExtraPrefs
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

private val Amber = Color(0xFFFFB020)

/** A glass card with a small caption above it. */
@Composable
fun GlassGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    val c = AppTheme.colors
    Spacer(Modifier.height(18.dp))
    Text(title.uppercase(), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(start = Gutter + 14.dp, bottom = 6.dp))
    Column(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.07f), c.elevated)))
            .border(0.7.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(24.dp)),
    ) { content() }
}

@Composable
fun PrefToggle(key: String, title: String, sub: String, default: Boolean) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(ExtraPrefs.bool(ctx, key, default)) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppTheme.type.body, color = c.label)
            if (sub.isNotEmpty()) Text(sub, style = AppTheme.type.footnote, color = c.secondaryLabel)
        }
        GlassSwitch(on, { on = it; ExtraPrefs.set(ctx, key, it) }, colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF34C759), checkedThumbColor = Color.White))
    }
}

/** Chips that store a float per option. */
@Composable
fun PrefChoice(key: String, title: String, labels: List<String>, values: List<Float>, default: Float) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    var sel by remember { mutableIntStateOf(values.indexOfFirst { it == ExtraPrefs.float(ctx, key, default) }.coerceAtLeast(0)) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(title, style = AppTheme.type.body, color = c.label)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().clip(CircleShape).background(c.fill).padding(3.dp)) {
            labels.forEachIndexed { i, l ->
                Box(
                    Modifier.weight(1f).clip(CircleShape).background(if (i == sel) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                        .bounceClick(0.95f) { sel = i; ExtraPrefs.setFloat(ctx, key, values[i]) }.padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(l, style = AppTheme.type.footnote, color = c.label) }
            }
        }
    }
}

@Composable
fun PrefSlider(key: String, title: String, min: Float, max: Float, default: Float, label: (Float) -> String) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    var v by remember { mutableFloatStateOf(ExtraPrefs.float(ctx, key, default)) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row { Text(title, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f)); Text(label(v), style = AppTheme.type.body, color = c.secondaryLabel) }
        Slider(v, { v = it; ExtraPrefs.setFloat(ctx, key, it) }, valueRange = min..max,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Amber, inactiveTrackColor = c.fill))
    }
}

/** Settings › Tampilan: touch feel and Home. */
@Composable
fun LookExtras() {
    GlassGroup(tr("Motion and touch", "Gerak dan sentuhan")) {
        PrefToggle("iosMotion", tr("iOS-style motion", "Gerak ala iOS"), tr("Tombol membal saat ditekan.", "Sentuhan membal dan cair di semua tombol."), true)
        PrefChoice("motionSpeed", tr("Animation speed", "Kecepatan animasi"), listOf(tr("Relaxed", "Santai"), tr("Normal", "Normal"), tr("Fast", "Cepat")), listOf(0.7f, 1f, 1.5f), 1f)
        PrefToggle("haptics", tr("Soft haptics on touch", "Getar halus saat menyentuh"), tr("A light tick when you press things.", "Getaran tipis waktu menekan tombol."), false)
    }
    GlassGroup(tr("Animations", "Animasi")) {
        PrefToggle("animTransitions", tr("Screen transition animation", "Animasi transisi layar"), tr("Animasi saat pindah halaman.", "Animasi saat pindah antar halaman."), true)
        PrefToggle("islandAnim", tr("Dynamic Island animation", "Animasi Dynamic Island"), tr("Gerak kapsul dan kartu di Dynamic Island.", "Gerak kapsul dan kartu di Dynamic Island."), true)
        PrefToggle("fullPlayer", tr("Full-screen player", "Pemutar layar penuh"), tr("Pemutar memenuhi layar saat dibuka.", "Pemutar memenuhi layar saat dibuka."), false)
        PrefToggle("movingGradient", tr("Moving gradient background", "Latar gradien bergerak"), tr("Warna latar pemutar bergerak pelan.", "Warna latar pemutar bergerak pelan."), true)
    }
    GlassGroup(tr("Home and player", "Beranda dan pemutar")) {
        PrefToggle(ExtraPrefs.STREAK_HOME, tr("Streak on Home", "Streak di Beranda"), tr("The red flame card at the top of Home.", "Kartu api merah di atas Beranda."), true)
        PrefToggle("highRefresh", tr("High refresh rate", "Refresh rate tinggi"), tr("Scroll lebih halus di layar 90/120 Hz.", "Scroll dan animasi lebih halus di layar 90/120 Hz."), true)
        PrefToggle(ExtraPrefs.STREAK_ANIM, tr("Flame animation", "Animasi api"), "", true)
        PrefToggle(ExtraPrefs.KEEP_AWAKE, tr("Keep screen on in player", "Layar tetap nyala di pemutar"), tr("Only while a song is playing.", "Hanya saat lagu diputar."), false)
    }
}

/** Settings › Lirik: how the lyrics look in the player. */
@Composable
fun LyricsExtras() {
    GlassGroup(tr("Lyrics look", "Tampilan lirik")) {
        PrefSlider("lyricScale", tr("Text size", "Ukuran teks"), 0.7f, 1.3f, 1f) { "${(it * 100).toInt()}%" }
        PrefToggle("lyricCenter", tr("Center the lines", "Rata tengah"), tr("Lines sit in the middle instead of the left.", "Baris lirik di tengah, bukan di kiri."), false)
        PrefToggle("lyricBlur", tr("Blur other lines", "Buramkan baris lain"), tr("Only the current line stays sharp.", "Hanya baris yang dinyanyikan yang tajam."), false)
        PrefToggle("lyricKaraoke", tr("Word-by-word fill", "Isi kata per kata"), tr("The current line lights up as it is sung.", "Baris yang dinyanyikan menyala per kata."), true)
    }
}

/** Settings › Suara: quick comforts; the full equalizer lives in the player's Sound studio. */
@Composable
fun SoundExtras(connection: com.aurova.music.playback.PlayerConnection) {
    val ctx = LocalContext.current
    val preset by connection.settings.eqPreset.collectAsStateWithLifecycle()
    GlassGroup(tr("Tone curve", "Kurva nada")) {
        var cx by remember { mutableStateOf(com.aurova.music.playback.AudioFx.curveX) }
        var cy by remember { mutableStateOf(com.aurova.music.playback.AudioFx.curveY) }
        Text(
            tr("Drag the dot to shape your own sound.", "Geser titik untuk membentuk suara sendiri."),
            style = AppTheme.type.footnote, color = AppTheme.colors.secondaryLabel, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        com.aurova.music.ui.player.CurvePad(
            x = cx, y = cy,
            onChange = { x, y ->
                cx = x; cy = y
                com.aurova.music.playback.AudioFx.updateCurve(x, y, com.aurova.music.playback.AudioFx.bassDb)
                if (preset != "custom") connection.settings.setEqPreset("custom")
                com.aurova.music.playback.AudioFx.save(ctx)
                com.aurova.music.playback.AudioFx.onChanged?.invoke()
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(200.dp),
        )
    }
    GlassGroup(tr("Sound studio", "Studio suara")) {
        PrefToggle(ExtraPrefs.SKIP_SILENCE, tr("Skip silence", "Lewati bagian hening"), tr("Cuts quiet gaps inside songs.", "Memotong jeda sunyi di dalam lagu."), false)
        PrefToggle("surround3d", tr("3D surround", "Suara 3D surround"), tr("Efek ruang 3D, paling terasa di headphone.", "Efek ruang 3D, paling terasa di headphone."), false)
        Text(
            tr("Buka Studio suara untuk preset dan equalizer.", "Buka pemutar lalu ketuk Studio suara buat preset (Berrak, Hangat, Bass…) dan equalizer 5 band."),
            style = AppTheme.type.footnote, color = AppTheme.colors.secondaryLabel, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        Text(
            tr("Kualitas terbaik: 256 kbps (Premium Audio).", "Kualitas tertinggi yang tersedia: 256 kbps (Premium Audio). Lossless asli nggak disediakan sumber lagunya, jadi Aurova ambil stream terbaik yang bisa didapat."),
            style = AppTheme.type.footnote, color = AppTheme.colors.secondaryLabel, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
    }
}
