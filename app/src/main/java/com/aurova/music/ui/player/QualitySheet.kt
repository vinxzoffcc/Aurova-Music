package com.aurova.music.ui.player

import com.aurova.music.ui.components.sheetDragGesture

import com.aurova.music.ui.components.tapOutside

import com.aurova.music.ui.components.consumeTaps

import com.aurova.music.ui.components.sheetDragOffset

import com.aurova.music.ui.components.rememberSheetDrag

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Auvalys-style "Kualitas lagu ini" card, opened by tapping the quality badge. */
@Composable
fun QualitySheet(label: String, premium: Boolean, videoId: String, onClose: () -> Unit, onStudio: () -> Unit) {
    val codec = label.substringBefore(" • ").ifBlank { label }
    val bitrate = if (label.contains(" • ")) label.substringAfter(" • ") else "—"
    val playingKbps = bitrate.filter { it.isDigit() }.toIntOrNull() ?: -1
    // Every audio stream YouTube offers for this song, loaded once when the sheet opens.
    val allFormats by androidx.compose.runtime.produceState<List<com.enes.innertube.models.AudioFormatInfo>?>(null, videoId) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.enes.innertube.InnerTube.audioFormats(videoId) }
    }
    val lossy = codec.equals("Opus", true) || codec.equals("AAC", true)
    val drag = rememberSheetDrag(onClose)
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().sheetDragOffset(drag).tapOutside(onClose).padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Text(tr("Quality of this song", "Kualitas lagu ini"), style = AppTheme.type.title2, color = Color.White, modifier = Modifier.sheetDragGesture(drag).padding(start = 8.dp, bottom = 12.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .consumeTaps()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF111113).copy(alpha = 0.97f))
                    .padding(vertical = 6.dp),
            ) {
                QualityRow(tr("File format", "Format berkas"), null, codec)
                QualityRow(tr("Data per second", "Data per detik"), tr("Average from file size", "Rata-rata dari ukuran file"), bitrate)
                QualityRow(tr("Compression", "Kompresi"), null, if (lossy) tr("Lossy", "Lossy") else "—")
                QualityRow(tr("Source", "Sumber"), null, if (premium) "YouTube Premium" else "YouTube")
                Text(
                    tr("All qualities for this song", "Semua kualitas untuk lagu ini"),
                    style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.padding(start = 18.dp, top = 12.dp, bottom = 2.dp),
                )
                val list = allFormats
                when {
                    list == null -> QualityRow(tr("Loading", "Memuat"), null, "…")
                    list.isEmpty() -> QualityRow(tr("Not available", "Tidak tersedia"), null, "—")
                    else -> list.forEach { f ->
                        val playing = f.codec.equals(codec, true) && kotlin.math.abs(f.kbps - playingKbps) <= 4
                        QualityRow(
                            f.codec, null,
                            "${f.kbps} kbps" + if (playing) " · " + tr("playing", "diputar") else "",
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = onStudio).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tr("Open sound studio", "Buka studio suara"), style = AppTheme.type.body, color = Color.White, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.GraphicEq, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                }
            }
            Text(
                tr("Quality of the last stream played for this song.", "Kualitas dari stream terakhir yang diputar untuk lagu ini."),
                style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun QualityRow(title: String, sub: String?, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppTheme.type.body, color = Color.White)
            if (sub != null) Text(sub, style = AppTheme.type.footnote, color = Color.White.copy(alpha = 0.5f))
        }
        Text(value, style = AppTheme.type.body, color = Color.White.copy(alpha = 0.6f))
    }
}
