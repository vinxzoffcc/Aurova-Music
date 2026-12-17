package com.aurova.music.ui.player

import com.aurova.music.ui.components.SheetGrabber

import com.aurova.music.ui.components.sheetDragGesture

import com.aurova.music.ui.components.tapOutside

import com.aurova.music.ui.components.consumeTaps

import com.aurova.music.ui.components.sheetDragOffset

import com.aurova.music.ui.components.rememberSheetDrag

import com.aurova.music.ui.components.GlassSlider

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aurova.music.ui.components.glassCardTint
import com.aurova.music.ui.glass.glassChip
import com.aurova.music.playback.AudioFx
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt

/** Suara sheet: sound style, speed, pitch (nada + oktaf), room and a link to the studio. */
@Composable
fun SuaraSheet(connection: PlayerConnection, onClose: () -> Unit, onStudio: () -> Unit) {
    val c = AppTheme.colors
    val drag = rememberSheetDrag(onClose)
    val ctx = LocalContext.current
    val preset by connection.settings.eqPreset.collectAsStateWithLifecycle()
    val speed by connection.speed.collectAsStateWithLifecycle()
    var reverb by remember { mutableStateOf(AudioFx.reverbLevel) }
    var styleOpen by remember { mutableStateOf(false) }
    var semi by remember { mutableStateOf(0) }
    var octave by remember { mutableStateOf(1) }

    val speeds = listOf(0.5f, 0.63f, 0.8f, 1f, 1.25f, 1.6f, 2f)
    val speedLabels = listOf("0,5×", "0,63×", "0,8×", "1×", "1,25×", "1,6×", "2×")
    val speedIndex = speeds.indices.minByOrNull { kotlin.math.abs(speeds[it] - speed) } ?: 3
    val styles = listOf(
        "off" to tr("Original", "Asli"),
        "bass" to tr("Thick bass", "Bass tebal"),
        "clear" to tr("Clear", "Jernih"),
        "late" to tr("Soft", "Lirih"),
        "acoustic" to tr("Concert", "Konser"),
        "electronic" to tr("Surround", "Keliling"),
        "warm" to tr("Lo-fi", "Lo-fi"),
        "vocal" to tr("Slow + echo", "Pelan + gema"),
        "treble" to tr("Fast", "Cepat"),
        "loud" to tr("Blast", "Melesat"),
    )
    val currentStyle = styles.firstOrNull { it.first == preset }?.second ?: tr("Custom", "Kustom")
    val roomNames = listOf(
        tr("None", "Tanpa ruang"), tr("Small", "Kecil"), tr("Room", "Ruang"),
        tr("Large room", "Ruang besar"), tr("Hall", "Aula"), tr("Large hall", "Aula besar"),
    )
    val octaves = listOf(
        Triple(0, tr("Lower", "Lebih rendah"), 0.5f),
        Triple(1, tr("Original", "Asli"), 1f),
        Triple(2, tr("Higher", "Lebih tinggi"), 2f),
    )

    fun applyPitch() {
        val oct = octaves.first { it.first == octave }.third
        val semiFactor = Math.pow(2.0, semi / 12.0).toFloat()
        connection.setPitch(oct * semiFactor)
    }


    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().tapOutside(onClose), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .sheetDragOffset(drag)
                    .consumeTaps()
                    .glassChip(tint = glassCardTint(c.isDark), corner = 32.dp, rim = if (c.isDark) 0.3f else 0.8f)
                    .padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 26.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                SheetGrabber(c.tertiaryLabel)
                Row(Modifier.fillMaxWidth().sheetDragGesture(drag), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Sound", "Suara"), style = AppTheme.type.title2, color = c.label, modifier = Modifier.weight(1f))
                    Text(
                        tr("Reset", "Atur ulang"), style = AppTheme.type.subhead, color = c.accent,
                        modifier = Modifier.clickable {
                            connection.settings.setEqPreset("off")
                            connection.setSpeed(1f)
                            semi = 0; octave = 1; applyPitch()
                            reverb = 0
                            AudioFx.reverbLevel = 0
                            AudioFx.save(ctx)
                            AudioFx.onChanged?.invoke()
                        },
                    )
                }
                Spacer(Modifier.height(14.dp))

                // Gaya suara: pill that opens the style list
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Sound style", "Gaya suara"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(c.fill)
                            .clickable { styleOpen = !styleOpen }.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(currentStyle, style = AppTheme.type.subhead, color = c.label)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.UnfoldMore, null, tint = c.secondaryLabel, modifier = Modifier.size(16.dp))
                    }
                }
                if (styleOpen) {
                    Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(c.fill)) {
                        styles.forEach { (id, label) ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    connection.settings.setEqPreset(id)
                                    styleOpen = false
                                }.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                                if (id == preset) Icon(Icons.Rounded.Check, null, tint = c.accent)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))

                // Kecepatan
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Speed", "Kecepatan"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                    Text("${speedLabels[speedIndex]}", style = AppTheme.type.subhead, color = c.secondaryLabel)
                }
                GlassSlider(
                    value = speedIndex.toFloat(),
                    onValueChange = { v -> connection.setSpeed(speeds[v.roundToInt().coerceIn(0, speeds.size - 1)]) },
                    valueRange = 0f..(speeds.size - 1).toFloat(),
                    steps = speeds.size - 2,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = c.fill),
                )
                Row(Modifier.fillMaxWidth()) {
                    speedLabels.forEach { Text(it, style = AppTheme.type.caption2, color = c.secondaryLabel, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(14.dp))

                // Nada (semitone)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Pitch", "Nada"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                    Text(if (semi == 0) tr("Original", "Asli") else (if (semi > 0) "+$semi" else "$semi"), style = AppTheme.type.subhead, color = c.secondaryLabel)
                }
                GlassSlider(
                    value = semi.toFloat(),
                    onValueChange = { v -> semi = v.roundToInt(); applyPitch() },
                    valueRange = -6f..6f,
                    steps = 11,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = c.fill),
                )
                Row(Modifier.fillMaxWidth()) {
                    listOf("-6", "-3", "0", "+3", "+6").forEach { Text(it, style = AppTheme.type.caption2, color = c.secondaryLabel, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(14.dp))

                // Oktaf
                Text(tr("Octave", "Oktaf"), style = AppTheme.type.body, color = c.label)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(c.fill).padding(4.dp)) {
                    octaves.forEach { (id, label, _) ->
                        val on = octave == id
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(50))
                                .background(if (on) c.elevated else Color.Transparent)
                                .clickable { octave = id; applyPitch() }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, style = AppTheme.type.subhead, color = if (on) c.label else c.secondaryLabel)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))

                // Ruang
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Room", "Ruang"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                    Text(roomNames[reverb], style = AppTheme.type.subhead, color = c.secondaryLabel)
                }
                GlassSlider(
                    value = reverb.toFloat(),
                    onValueChange = { v ->
                        reverb = v.roundToInt()
                        AudioFx.reverbLevel = reverb
                        AudioFx.save(ctx)
                        AudioFx.onChanged?.invoke()
                    },
                    valueRange = 0f..5f,
                    steps = 4,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = c.fill),
                )
                Spacer(Modifier.height(12.dp))

                // Bentuk suara: opens the full studio (no chevron)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.fill)
                        .clickable(onClick = onStudio).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tr("Sound shape", "Bentuk suara"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                    Text(tr("Open", "Buka"), style = AppTheme.type.subhead, color = c.accent)
                }
            }
        }
    }
}
