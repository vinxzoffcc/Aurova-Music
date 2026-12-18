package com.aurova.music.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurova.music.chord.Chord
import com.aurova.music.chord.ChordAnalysis
import com.aurova.music.chord.EasyChords
import com.aurova.music.chord.GuitarShape
import com.aurova.music.chord.GuitarShapes
import com.aurova.music.chord.Music
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.theme.AppTheme

/**
 * The chord that sounds now, with its key, under the song title. Tap it for the fingering: the diagram, transpose and
 * capo. Shows nothing while the song is analysed or when there is no analysis for it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChordNowLine(connection: PlayerConnection, songId: String, modifier: Modifier = Modifier) {
    val pos by connection.positionMs.collectAsStateWithLifecycle()
    val analysis by produceState<ChordAnalysis?>(null, songId) {
        value = connection.chords.analysisFor(songId)
    }
    val a = analysis ?: return
    val key = a.keyAt(pos)
    val chord = a.segments.firstOrNull { pos >= it.startMs && pos < it.endMs }?.chord ?: return

    var open by remember { mutableStateOf(false) }
    var transpose by rememberSaveable(songId) { mutableIntStateOf(0) }
    var capo by rememberSaveable(songId) { mutableIntStateOf(0) }

    Row(
        modifier = modifier.clickable { open = true },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(Music.chordName(chord, key), style = AppTheme.type.headline, color = Color.White)
        if (key != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                "Kunci ${Music.keyName(key)}",
                style = AppTheme.type.footnote,
                color = Color.White.copy(alpha = 0.75f),
            )
        }
    }

    if (open) {
        ModalBottomSheet(
            onDismissRequest = { open = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = AppTheme.colors.elevated,
        ) {
            ChordFingering(
                analysis = a,
                chord = chord,
                key = key,
                transpose = transpose,
                capo = capo,
                onTranspose = { transpose = it },
                onCapo = { capo = it },
            )
        }
    }
}

@Composable
private fun ChordFingering(
    analysis: ChordAnalysis,
    chord: Chord,
    key: com.aurova.music.chord.Key?,
    transpose: Int,
    capo: Int,
    onTranspose: (Int) -> Unit,
    onCapo: (Int) -> Unit,
) {
    val shown = Music.shown(chord, transpose, capo, simplify = false)
    val shape = GuitarShapes.shapeFor(shown.shape)
    val suggested = remember(analysis) { EasyChords.choose(analysis.segments, 0, analysis.key).capo }

    Column(
        modifier = Modifier.fillMaxWidth().padding(PaddingValues(start = 24.dp, end = 24.dp, bottom = 32.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Chord sekarang", style = AppTheme.type.footnote, color = AppTheme.colors.secondaryLabel)
        Text(
            Music.chordName(shown.shape, key),
            style = AppTheme.type.title2,
            color = AppTheme.colors.label,
        )
        Text(
            "Dimainkan ${Music.chordName(shown.sounding, key)}",
            style = AppTheme.type.footnote,
            color = AppTheme.colors.secondaryLabel,
        )
        Spacer(Modifier.height(16.dp))
        ChordDiagram(shape, Modifier.size(width = 150.dp, height = 170.dp))
        Spacer(Modifier.height(20.dp))

        Stepper("Transpose", transpose, -6, 6, onTranspose)
        Spacer(Modifier.height(10.dp))
        Stepper("Capo", capo, 0, 7, onCapo)
        if (suggested != capo) {
            Spacer(Modifier.height(12.dp))
            Text(
                "Saran capo: $suggested",
                style = AppTheme.type.footnote,
                color = AppTheme.colors.accent,
                modifier = Modifier.clickable { onCapo(suggested) },
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Transpose dan capo cuma ganti bentuk jari, tidak ngubah lagunya.",
            style = AppTheme.type.caption2,
            color = AppTheme.colors.secondaryLabel,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Stepper(title: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = AppTheme.type.body, color = AppTheme.colors.label)
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton("−", enabled = value > min) { onChange(value - 1) }
            Text(
                if (value > 0 && title == "Transpose") "+$value" else value.toString(),
                style = AppTheme.type.headline,
                color = AppTheme.colors.label,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            StepButton("+", enabled = value < max) { onChange(value + 1) }
        }
    }
}

@Composable
private fun StepButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Text(
            text,
            style = AppTheme.type.title3,
            color = if (enabled) AppTheme.colors.accent else AppTheme.colors.secondaryLabel,
        )
    }
}

/** A fingering on a five-fret grid: strings low E (left) to high E (right); X muted, O open. */
@Composable
private fun ChordDiagram(shape: GuitarShape, modifier: Modifier = Modifier) {
    val label = AppTheme.colors.label
    val accent = AppTheme.colors.accent
    Canvas(modifier) {
        val strings = 6
        val frets = 5
        val topPad = size.height * 0.16f
        val left = size.width * 0.1f
        val gridW = size.width * 0.8f
        val gridH = size.height - topPad - size.height * 0.04f
        val dx = gridW / (strings - 1)
        val dy = gridH / frets
        val base = shape.baseFret
        val stroke = 2.dp.toPx()

        // Nut (thick line) when the shape starts at the first fret, else the fret number.
        if (base <= 1) {
            drawLine(label, Offset(left, topPad), Offset(left + gridW, topPad), stroke * 2.5f, StrokeCap.Round)
        }
        for (f in 0..frets) {
            val y = topPad + f * dy
            drawLine(label.copy(alpha = 0.5f), Offset(left, y), Offset(left + gridW, y), stroke / 2)
        }
        for (s in 0 until strings) {
            val x = left + s * dx
            drawLine(label.copy(alpha = 0.5f), Offset(x, topPad), Offset(x, topPad + gridH), stroke / 2)
        }

        if (shape.barre > 0 && shape.barreFrom >= 0) {
            val y = topPad + (shape.barre - base + 0.5f) * dy
            drawLine(
                accent,
                Offset(left + shape.barreFrom * dx, y),
                Offset(left + shape.barreTo * dx, y),
                stroke * 3.2f,
                StrokeCap.Round,
            )
        }
        val r = dx * 0.32f
        for (s in 0 until strings) {
            val x = left + s * dx
            val fret = shape.frets[s]
            when {
                fret < 0 -> {
                    val c = topPad - dy * 0.45f
                    val k = r * 0.7f
                    drawLine(label, Offset(x - k, c - k), Offset(x + k, c + k), stroke)
                    drawLine(label, Offset(x - k, c + k), Offset(x + k, c - k), stroke)
                }
                fret == 0 -> drawCircle(label, r * 0.7f, Offset(x, topPad - dy * 0.45f), style = Stroke(stroke))
                fret in base until base + frets -> {
                    val y = topPad + (fret - base + 0.5f) * dy
                    drawCircle(accent, r, Offset(x, y))
                }
            }
        }
    }
}

/** The fingering of [chord] in its own sheet (opened by tapping a chord over the lyrics). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChordFingeringSheet(analysis: ChordAnalysis, chord: Chord, key: com.aurova.music.chord.Key?, onDismiss: () -> Unit) {
    var transpose by rememberSaveable(chord) { mutableIntStateOf(0) }
    var capo by rememberSaveable(chord) { mutableIntStateOf(0) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        containerColor = AppTheme.colors.elevated,
    ) {
        ChordFingering(
            analysis = analysis,
            chord = chord,
            key = key,
            transpose = transpose,
            capo = capo,
            onTranspose = { transpose = it },
            onCapo = { capo = it },
        )
    }
}
