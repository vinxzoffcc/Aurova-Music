package com.aurova.music.ui.player

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aurova.music.ui.glass.glassChip
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurova.music.playback.AudioFx
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

/** Sound sheet for the player: style, speed, room, and a link to the full curve studio. */
@Composable
fun SuaraSheet(connection: PlayerConnection, onClose: () -> Unit, onStudio: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val preset by connection.settings.eqPreset.collectAsStateWithLifecycle()
    val speed by connection.speed.collectAsStateWithLifecycle()
    var reverb by remember { mutableStateOf(AudioFx.reverbLevel) }
    var styleOpen by remember { mutableStateOf(false) }

    val speeds = listOf(0.5f, 0.63f, 0.8f, 1f, 1.25f, 1.6f, 2f)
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
    val roomNames = listOf(
        tr("None", "Tanpa ruang"), tr("Small", "Kecil"), tr("Room", "Ruang"),
        tr("Large room", "Ruang besar"), tr("Hall", "Aula"), tr("Large hall", "Aula besar"),
    )
    val currentStyle = styles.firstOrNull { it.first == preset }?.second ?: tr("Custom", "Kustom")

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .glassChip(tint = com.aurova.music.ui.components.glassCardTint(c.isDark), corner = 32.dp, rim = if (c.isDark) 0.3f else 0.8f)
                    .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 28.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Sound", "Suara"), style = AppTheme.type.title2, color = c.label, modifier = Modifier.weight(1f))
                    Text(
                        tr("Reset", "Atur ulang"), style = AppTheme.type.subhead, color = c.accent,
                        modifier = Modifier.clickable {
                            connection.settings.setEqPreset("off")
                            connection.setSpeed(1f)
                            reverb = 0
                            AudioFx.reverbLevel = 0
                            AudioFx.save(ctx)
                            AudioFx.onChanged?.invoke()
                        },
                    )
                }
                Spacer(Modifier.height(16.dp))

                // Style: tap to open the list, tap an item to use it.
                Row(
                    Modifier.fillMaxWidth().clickable { styleOpen = !styleOpen }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tr("Style", "Gaya suara"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                    Text(currentStyle, style = AppTheme.type.body, color = c.secondaryLabel)
                }
                if (styleOpen) {
                    styles.forEach { (id, name) ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                connection.settings.setEqPreset(id)
                                styleOpen = false
                            }.padding(horizontal = 4.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(name, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                            if (preset == id) Icon(Icons.Rounded.Check, null, tint = c.accent, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Speed", "Kecepatan"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                    Text("%.2fx".format(speed), style = AppTheme.type.footnote, color = c.secondaryLabel)
                }
                Slider(
                    value = speedIndex.toFloat(),
                    onValueChange = { connection.setSpeed(speeds[Math.round(it).coerceIn(0, speeds.lastIndex)]) },
                    valueRange = 0f..speeds.lastIndex.toFloat(),
                    steps = speeds.size - 2,
                    colors = SliderDefaults.colors(thumbColor = c.label, activeTrackColor = c.accent, inactiveTrackColor = c.fill),
                )

                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Room", "Ruang"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                    Text(roomNames[reverb.coerceIn(0, roomNames.lastIndex)], style = AppTheme.type.footnote, color = c.secondaryLabel)
                }
                Slider(
                    value = reverb.toFloat(),
                    onValueChange = {
                        reverb = Math.round(it)
                        AudioFx.reverbLevel = reverb
                        AudioFx.save(ctx)
                        AudioFx.onChanged?.invoke()
                    },
                    valueRange = 0f..5f,
                    steps = 4,
                    colors = SliderDefaults.colors(thumbColor = c.label, activeTrackColor = c.accent, inactiveTrackColor = c.fill),
                )

                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.fill).clickable(onClick = onStudio).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tr("Curve & bass", "Kurva & bass"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                    Text(tr("Open", "Buka"), style = AppTheme.type.footnote, color = c.secondaryLabel)
                }
            }
        }
    }
}
