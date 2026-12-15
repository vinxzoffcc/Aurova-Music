package com.aurova.music.ui.player

import com.aurova.music.ui.components.GlassSwitch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurova.music.data.ExtraPrefs
import com.aurova.music.playback.AudioFx
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

private val Amber = Color(0xFFFFB020)

/** "Studio suara": sound presets, a 5-band equalizer, loudness matching and silence skipping. */
@Composable
fun SoundStudio(connection: PlayerConnection, onClose: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val preset by connection.settings.eqPreset.collectAsStateWithLifecycle()
    val soundCheck by connection.settings.soundCheck.collectAsStateWithLifecycle()
    var skip by remember { mutableStateOf(ExtraPrefs.skipSilence(ctx)) }
    val gains = remember { mutableStateListOf(*AudioFx.custom.gains.toTypedArray()) }
    val bands = listOf(tr("Bass", "Bass"), tr("Low mid", "Mid rendah"), tr("Mid", "Mid"), tr("Presence", "Vokal"), tr("Air", "Udara"))

    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.clip(RoundedCornerShape(32.dp)).background(Color(0xFF1C1C1E).copy(alpha = 0.96f))
                .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(32.dp)).padding(20.dp),
        ) {
            Text(tr("Sound studio", "Studio suara"), style = AppTheme.type.title3, color = Color.White)
            Text(tr("Pick a sound, or shape your own.", "Pilih karakter suara, atau atur sendiri."), style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.6f))
            Spacer(Modifier.height(14.dp))
            // Sound styles as a grid of glass cards, each with its own colour dot.
            AudioFx.PRESETS.chunked(3).forEach { rowItems ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { p ->
                        val on = p.id == preset
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (on) Amber.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                                .border(0.8.dp, if (on) Amber else Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                                .bounceClick(0.94f) { connection.settings.setEqPreset(p.id) }
                                .padding(12.dp),
                        ) {
                            Box(Modifier.size(22.dp).clip(CircleShape).background(Brush.linearGradient(styleColors(p.id))))
                            Spacer(Modifier.height(10.dp))
                            Text(presetName(p.id), style = AppTheme.type.footnote.copy(fontWeight = FontWeight.SemiBold), color = if (on) Amber else Color.White, maxLines = 1)
                        }
                    }
                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            // Reset everything back to the original sound.
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.08f))
                    .bounceClick(0.96f) {
                        connection.settings.setEqPreset("off")
                        for (k in gains.indices) { gains[k] = 0f; AudioFx.custom.gains[k] = 0f }
                        AudioFx.onChanged?.invoke()
                    }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text(tr("Reset to original", "Semua asli"), style = AppTheme.type.footnote, color = Color.White) }
            Spacer(Modifier.height(14.dp))
            Text(tr("Equalizer", "Equalizer") + if (preset == "custom") "" else "  ·  " + tr("move a slider to customize", "geser untuk atur sendiri"), style = AppTheme.type.subhead, color = Color.White.copy(alpha = 0.7f))
            bands.forEachIndexed { i, name ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.width(72.dp))
                    Slider(
                        value = (if (preset == "custom") gains[i] else AudioFx.PRESETS.first { it.id == preset }.gains[i]).coerceIn(-10f, 10f),
                        onValueChange = { v ->
                            if (preset != "custom") {
                                // start from the current preset so nothing jumps
                                val cur = AudioFx.PRESETS.first { it.id == preset }.gains
                                cur.indices.forEach { k -> gains[k] = cur[k]; AudioFx.custom.gains[k] = cur[k] }
                                connection.settings.setEqPreset("custom")
                            }
                            gains[i] = v; AudioFx.custom.gains[i] = v
                            ExtraPrefs.prefs(ctx).edit().putFloat("eq$i", v).apply()
                            AudioFx.onChanged?.invoke()
                        },
                        valueRange = -10f..10f, modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Amber, inactiveTrackColor = Color.White.copy(alpha = 0.18f)),
                    )
                    Text("%+.0f".format(gains[i].let { if (preset == "custom") it else AudioFx.PRESETS.first { p -> p.id == preset }.gains[i] }), style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.6f), modifier = Modifier.width(30.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            @Composable fun Opt(title: String, sub: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = AppTheme.type.body, color = Color.White)
                    Text(sub, style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.6f))
                }
                GlassSwitch(on, set, colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF34C759), checkedThumbColor = Color.White))
            }
            Opt(tr("Even volume", "Volume rata"), tr("Every song plays at the same loudness.", "Semua lagu diputar di kekerasan yang sama."), soundCheck) { connection.settings.setSoundCheck(it) }
            val autoplay by connection.settings.autoplay.collectAsStateWithLifecycle()
            var quality by remember { mutableStateOf(ExtraPrefs.bool(ctx, ExtraPrefs.SHOW_QUALITY, true)) }
            Opt(tr("Keep playing", "Lanjut otomatis"), tr("Carries on when the queue runs out.", "Lanjut sendiri saat antrean habis."), autoplay) { connection.settings.setAutoplay(it) }
            Opt(tr("Audio quality", "Kualitas audio"), tr("Show the bitrate in the player.", "Tampilkan bitrate di pemutar."), quality) { quality = it; ExtraPrefs.set(ctx, ExtraPrefs.SHOW_QUALITY, it) }
            Opt(tr("Skip silence", "Lewati hening"), tr("Cuts quiet gaps in songs.", "Memotong jeda sunyi di lagu."), skip) { skip = it; ExtraPrefs.set(ctx, ExtraPrefs.SKIP_SILENCE, it) }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.12f)).bounceClick(0.96f, onClose).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text(tr("Done", "Selesai"), style = AppTheme.type.body, color = Color.White)
            }
        }
    }
}

/** Aurova's own names for the sound styles. */
private fun presetName(id: String): String = when (id) {
    "off" -> tr("Original", "Asli")
    "bass" -> tr("Deep bass", "Bass tebal")
    "vocal" -> tr("Clear vocals", "Vokal jelas")
    "treble" -> tr("Crisp", "Jernih")
    "acoustic" -> tr("Acoustic", "Akustik")
    "electronic" -> tr("Electronic", "Elektronik")
    "late" -> tr("Late night", "Malam")
    "loud" -> tr("Loud", "Keras")
    "clear" -> tr("Soft", "Lirih")
    "warm" -> tr("Warm", "Hangat")
    else -> tr("Custom", "Kustom")
}

/** Colour dot for each style, so the grid reads at a glance. */
private fun styleColors(id: String): List<Color> = when (id) {
    "bass" -> listOf(Color(0xFFFFFFFF), Color(0xFF8A8A8A))
    "vocal" -> listOf(Color(0xFFEDEDED), Color(0xFF6E6E6E))
    "treble" -> listOf(Color(0xFFFFFFFF), Color(0xFFB0B0B0))
    "acoustic" -> listOf(Color(0xFFD6D6D6), Color(0xFF7A7A7A))
    "electronic" -> listOf(Color(0xFFBDBDBD), Color(0xFF4A4A4A))
    "late" -> listOf(Color(0xFF6B6B6B), Color(0xFF1E1E1E))
    "loud" -> listOf(Color(0xFFF5F5F5), Color(0xFF555555))
    "clear" -> listOf(Color(0xFFFAFAFA), Color(0xFFA6A6A6))
    "warm" -> listOf(Color(0xFFCFCFCF), Color(0xFF5E5E5E))
    else -> listOf(Color(0xFF8E8E8E), Color(0xFF3C3C3C))
}
