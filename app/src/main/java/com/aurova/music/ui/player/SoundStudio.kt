package com.aurova.music.ui.player

import com.aurova.music.ui.components.SheetGrabber

import com.aurova.music.ui.components.sheetDragGesture

import com.aurova.music.ui.components.sheetDragOffset

import com.aurova.music.ui.components.rememberSheetDrag

import com.aurova.music.ui.components.GlassSlider

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurova.music.data.ExtraPrefs
import com.aurova.music.playback.AudioFx
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.components.GlassSwitch
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

private val Amber = Color(0xFFFFB020)

/** The nine sound styles in the 3-by-3 grid. "Asli" (the original) is the wide card above it. */
private val GridPresets = listOf("bass", "clear", "late", "acoustic", "electronic", "warm", "vocal", "treble", "loud")

/** Studio suara: sound styles, your own curve, bass, room, speed and the playback toggles. */
@Composable
fun SoundStudio(connection: PlayerConnection, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val preset by connection.settings.eqPreset.collectAsStateWithLifecycle()
    val soundCheck by connection.settings.soundCheck.collectAsStateWithLifecycle()
    val autoplay by connection.settings.autoplay.collectAsStateWithLifecycle()
    val speed by connection.speed.collectAsStateWithLifecycle()
    var skip by remember { mutableStateOf(ExtraPrefs.skipSilence(ctx)) }
    var quality by remember { mutableStateOf(ExtraPrefs.bool(ctx, ExtraPrefs.SHOW_QUALITY, true)) }
    var curveX by remember { mutableStateOf(AudioFx.curveX) }
    var curveY by remember { mutableStateOf(AudioFx.curveY) }
    var bass by remember { mutableStateOf(AudioFx.bassDb) }
    var reverb by remember { mutableStateOf(AudioFx.reverbLevel) }
    val reverbNames = listOf(
        tr("Off", "Tanpa ruang"), tr("Small room", "Ruang kecil"), tr("Room", "Ruang"),
        tr("Large room", "Ruang besar"), tr("Hall", "Aula"), tr("Large hall", "Aula besar"),
    )

    // Any change to the curve, bass or room switches to the custom sound and is saved.
    fun shaped() {
        if (preset != "custom") connection.settings.setEqPreset("custom")
        AudioFx.save(ctx)
        AudioFx.onChanged?.invoke()
    }

    val drag = rememberSheetDrag(onClose)
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier
                .sheetDragOffset(drag)
                .clip(RoundedCornerShape(32.dp))
                .background(Color(0xFF111113).copy(alpha = 0.97f))
                .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(32.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            SheetGrabber(Color.White.copy(alpha = 0.3f))
            Text(tr("Sound studio", "Studio suara"), style = AppTheme.type.title2.copy(fontWeight = FontWeight.Bold), color = Color.White, modifier = Modifier.sheetDragGesture(drag))
            if (!AudioFx.active) {
                Text(
                    tr("This phone doesn't support sound effects, so the styles won't change the sound.", "HP ini tidak mendukung efek suara, jadi gaya suara tidak akan mengubah bunyi."),
                    style = AppTheme.type.footnote, color = Amber, modifier = Modifier.padding(top = 6.dp),
                )
            }
            Spacer(Modifier.height(16.dp))

            Label(tr("Pick a sound", "Pilih suara"))
            Choice(
                title = tr("Original", "Asli"),
                sub = tr("The song as it is", "Lagu apa adanya"),
                selected = preset == "off",
                modifier = Modifier.fillMaxWidth().height(64.dp),
            ) { connection.settings.setEqPreset("off") }
            Spacer(Modifier.height(8.dp))
            GridPresets.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { id ->
                        Choice(
                            title = presetName(id), sub = null, selected = preset == id,
                            modifier = Modifier.weight(1f).height(60.dp),
                        ) { connection.settings.setEqPreset(id) }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Label(tr("Make your own", "Bentuk sendiri"))
            CurvePad(
                x = curveX, y = curveY,
                onChange = { x, y -> curveX = x; curveY = y; AudioFx.updateCurve(x, y, bass); shaped() },
                modifier = Modifier.fillMaxWidth().height(230.dp),
            )
            Text(
                tr("Drag the dot. Left is warm, right is bright. Top is close, bottom is spacious.", "Geser titiknya. Kiri hangat, kanan terang. Atas dekat, bawah lapang."),
                style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.6f), modifier = Modifier.padding(top = 6.dp),
            )

            Spacer(Modifier.height(14.dp))
            SliderRow(tr("Bass", "Bass"), "%+.1f dB".format(bass), bass, -6f..6f) { v ->
                bass = v; AudioFx.updateCurve(curveX, curveY, v); shaped()
            }
            SliderRow(tr("Space", "Ruang"), reverbNames[reverb], reverb.toFloat(), 0f..5f, steps = 4) { v ->
                reverb = Math.round(v); AudioFx.reverbLevel = reverb; shaped()
            }
            SliderRow(tr("Speed", "Laju"), "%.2fx".format(speed), speed, 0.5f..1.5f) { v -> connection.setSpeed(v) }

            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.08f))
                    .bounceClick(0.96f) {
                        connection.settings.setEqPreset("off")
                        curveX = 0f; curveY = 0f; bass = 0f; reverb = 0
                        AudioFx.updateCurve(0f, 0f, 0f); AudioFx.reverbLevel = 0
                        AudioFx.save(ctx); AudioFx.onChanged?.invoke()
                    }.padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(tr("Reset to original", "Semua asli"), style = AppTheme.type.footnote, color = Color.White) }

            Spacer(Modifier.height(10.dp))
            Opt(tr("Even volume", "Volume rata"), tr("Every song plays at the same loudness.", "Semua lagu diputar di kekerasan yang sama."), soundCheck) { connection.settings.setSoundCheck(it) }
            Opt(tr("Keep playing", "Lanjut otomatis"), tr("Carries on when the queue runs out.", "Lanjut sendiri saat antrean habis."), autoplay) { connection.settings.setAutoplay(it) }
            Opt(tr("Audio quality", "Kualitas audio"), tr("Show the bitrate in the player.", "Tampilkan bitrate di pemutar."), quality) { quality = it; ExtraPrefs.set(ctx, ExtraPrefs.SHOW_QUALITY, it) }
            Opt(tr("Skip silence", "Lewati hening"), tr("Cuts quiet gaps in songs.", "Memotong jeda sunyi di lagu."), skip) { skip = it; ExtraPrefs.set(ctx, ExtraPrefs.SKIP_SILENCE, it) }

            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.12f)).bounceClick(0.96f, onClose).padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(tr("Done", "Selesai"), style = AppTheme.type.body, color = Color.White) }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = AppTheme.type.subhead, color = Color.White.copy(alpha = 0.6f), modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun Choice(title: String, sub: String?, selected: Boolean, modifier: Modifier = Modifier, onTap: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) Amber.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.07f))
            .border(0.8.dp, if (selected) Amber else Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
            .bounceClick(0.95f, onTap)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = AppTheme.type.subhead.copy(fontWeight = FontWeight.SemiBold), color = if (selected) Amber else Color.White, maxLines = 1)
        if (sub != null) Text(sub, style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.6f), maxLines = 1)
    }
}

@Composable
private fun SliderRow(
    title: String,
    value: String,
    current: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(title, style = AppTheme.type.body, color = Color.White, modifier = Modifier.weight(1f))
            Text(value, style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.6f))
        }
        GlassSlider(
            value = current, onValueChange = onChange, valueRange = range, steps = steps,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Amber, inactiveTrackColor = Color.White.copy(alpha = 0.18f)),
        )
    }
}

@Composable
private fun Opt(title: String, sub: String, on: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppTheme.type.body, color = Color.White)
            Text(sub, style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.6f))
        }
        GlassSwitch(on, set, colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF34C759), checkedThumbColor = Color.White))
    }
}

/** Aurova's own names for the sound styles. */
private fun presetName(id: String): String = when (id) {
    "bass" -> tr("Deep bass", "Bass tebal")
    "clear" -> tr("Crisp", "Jernih")
    "late" -> tr("Whisper", "Lirih")
    "acoustic" -> tr("Live hall", "Konser")
    "electronic" -> tr("Surround", "Keliling")
    "warm" -> tr("Lo-fi", "Lo-fi")
    "vocal" -> tr("Forward vocal", "Vokal maju")
    "treble" -> tr("Fast", "Cepat")
    "loud" -> tr("Blast", "Melesat")
    else -> tr("Custom", "Kustom")
}
