package com.aurova.music.ui.player

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurova.music.chord.ChordAnalysis
import com.aurova.music.chord.Music
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.theme.AppTheme

/**
 * The chord that sounds now, with its key, under the song title. Shows nothing while the song is
 * analysed or when there is no analysis for it.
 */
@Composable
fun ChordNowLine(connection: PlayerConnection, songId: String, modifier: Modifier = Modifier) {
    val pos by connection.positionMs.collectAsStateWithLifecycle()
    val analysis by produceState<ChordAnalysis?>(null, songId) {
        value = connection.chords.analysisFor(songId)
    }
    val a = analysis ?: return
    val key = a.keyAt(pos)
    val chord = a.segments.firstOrNull { pos >= it.startMs && pos < it.endMs }?.chord ?: return
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            Music.chordName(chord, key),
            style = AppTheme.type.headline,
            color = Color.White,
        )
        if (key != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                "Kunci ${Music.keyName(key)}",
                style = AppTheme.type.footnote,
                color = Color.White.copy(alpha = 0.75f),
            )
        }
    }
}
