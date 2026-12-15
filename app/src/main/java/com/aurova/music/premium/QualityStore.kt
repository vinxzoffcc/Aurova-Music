package com.aurova.music.premium

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remembers which songs were last fetched as Premium 256kbps streams. Downloads and the
 * listening cache both fetch through the same resolver, so this tells us which stored
 * copies are high quality and which still need upgrading.
 */
@Singleton
class QualityStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("quality", Context.MODE_PRIVATE)
    private val _premium = MutableStateFlow(prefs.getStringSet(KEY, emptySet()).orEmpty().toSet())
    /** Video ids whose stored copy (or last stream) is 256kbps. */
    val premiumIds: StateFlow<Set<String>> = _premium.asStateFlow()

    fun mark(videoId: String, premium: Boolean) {
        val now = _premium.value
        val next = if (premium) now + videoId else now - videoId
        if (next == now) return
        _premium.value = next
        prefs.edit().putStringSet(KEY, next).apply()
    }

    fun isPremium(videoId: String) = videoId in _premium.value

    // Stored as "videoId<TAB>label" lines, so the badge survives an app restart.
    private val _formats = MutableStateFlow(
        prefs.getStringSet(FORMAT_KEY, emptySet()).orEmpty().mapNotNull { line ->
            line.split('\t', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] }
        }.toMap(),
    )
    /** Video id -> label like "Opus · 132 kbps", for the player's quality badge. */
    val formats: StateFlow<Map<String, String>> = _formats.asStateFlow()

    /** Remember the codec and bitrate of the stream that was just resolved for [videoId]. */
    fun setFormat(videoId: String, mimeType: String, bitrate: Int) {
        val codec = when {
            mimeType.contains("opus", ignoreCase = true) -> "Opus"
            mimeType.contains("mp4a", ignoreCase = true) || mimeType.contains("mp4", ignoreCase = true) -> "AAC"
            else -> "Audio"
        }
        val label = if (bitrate > 0) "$codec • ${bitrate / 1000} kbps" else codec
        if (_formats.value[videoId] == label) return
        _formats.value = _formats.value + (videoId to label)
        prefs.edit().putStringSet(FORMAT_KEY, _formats.value.map { "${it.key}\t${it.value}" }.toSet()).apply()
    }

    private val loudPrefs = prefs
    /** Track loudness (dB vs YouTube's reference), kept so Sound Check works offline too. */
    fun setLoudness(videoId: String, db: Float) {
        loudPrefs.edit().putFloat("l_$videoId", db).apply()
    }

    fun loudness(videoId: String): Float? =
        if (loudPrefs.contains("l_$videoId")) loudPrefs.getFloat("l_$videoId", 0f) else null

    private companion object { const val KEY = "premium_ids"; const val FORMAT_KEY = "format_labels" }
}
