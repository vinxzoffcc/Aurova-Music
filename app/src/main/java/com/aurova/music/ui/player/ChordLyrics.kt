package com.aurova.music.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurova.music.chord.Chord
import com.aurova.music.chord.ChordAnalysis
import com.aurova.music.chord.Key
import com.aurova.music.chord.Music
import com.aurova.music.ui.theme.AppTheme

/**
 * Where the chords of one lyric line go: each chord change in the line lands on the word it is sung over. Word times
 * aren't in the lyrics data, so the line's time is shared out by word length (the same guess the karaoke fill uses).
 * Only changes are kept, so a chord that just keeps sounding is shown once.
 */
fun chordLabelsFor(text: String, start: Long, end: Long, a: ChordAnalysis): Map<Int, Chord> {
    val words = Regex("\\S+").findAll(text).toList()
    if (words.isEmpty()) return emptyMap()
    val lens = words.map { it.value.length }
    val total = lens.sum().coerceAtLeast(1)
    val span = (end - start).coerceAtLeast(1L)
    val out = LinkedHashMap<Int, Chord>()
    var last: Chord? = null
    // the chord already sounding when the line starts goes over its first word
    a.segments.firstOrNull { it.startMs <= start && it.endMs > start }?.chord?.let {
        last = it
        out[0] = it
    }
    for (seg in a.segments) {
        val c = seg.chord ?: continue
        if (seg.startMs <= start || seg.startMs >= end) continue
        if (c == last) continue
        val target = (seg.startMs - start).toDouble() / span * total
        var acc = 0
        var idx = words.lastIndex
        for (i in words.indices) {
            if (acc + lens[i] > target) {
                idx = i
                break
            }
            acc += lens[i]
        }
        out[idx] = c
        last = c
    }
    return out
}

/** A lyric line with its chord names set above the words they are sung over. Tap a chord to see its fingering. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChordWordLine(
    text: String,
    labels: Map<Int, Chord>,
    key: Key?,
    style: TextStyle,
    color: Color,
    onChordTap: (Chord) -> Unit,
) {
    val words = remember(text) { Regex("\\S+").findAll(text).map { it.value }.toList() }
    val accent = AppTheme.colors.accent
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
    ) {
        words.forEachIndexed { i, w ->
            val chord = labels[i]
            Column(Modifier.padding(end = 7.dp)) {
                Text(
                    chord?.let { Music.chordName(it, key) } ?: " ",
                    style = AppTheme.type.caption2.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = accent,
                    modifier = if (chord != null) Modifier.clickable { onChordTap(chord) } else Modifier,
                )
                Text(w, style = style, color = color)
            }
        }
    }
}
