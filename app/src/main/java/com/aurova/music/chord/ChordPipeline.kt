package com.aurova.music.chord

import android.content.Context
import com.aurova.music.data.MusicRepository
import com.enes.innertube.models.StreamInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Turns a song into its chord analysis: fetches the Opus stream, reads its packets, decodes them to 12 kHz mono and
 * runs [ChordAnalyzer]. Results are kept as JSON in the app's files, so each song is analysed once. Only Opus-in-WebM
 * streams are analysed; anything else (AAC/mp4) gives null and the player shows no chords for it.
 */
@Singleton
class ChordPipeline @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: MusicRepository,
) {
    private val dir: File by lazy { File(context.filesDir, "chords").apply { mkdirs() } }
    private val gate = Mutex()
    private val memory = ConcurrentHashMap<String, ChordAnalysis>()

    /** The stored analysis of [videoId], if one exists. Reads the disk only once per song. */
    fun cached(videoId: String): ChordAnalysis? {
        memory[videoId]?.let { return it }
        val file = File(dir, "$videoId.json")
        if (!file.exists()) return null
        return runCatching { ChordAnalysis.fromJson(file.readText()) }.getOrNull()?.also { memory[videoId] = it }
    }

    /** The analysis of [videoId]: the stored one, or a new one that is stored for next time. Null when not possible. */
    suspend fun analysisFor(videoId: String): ChordAnalysis? = withContext(Dispatchers.IO) {
        if (!videoId.matches(SAFE_ID)) return@withContext null
        cached(videoId)?.let { return@withContext it }
        gate.withLock {
            cached(videoId)?.let { return@withLock it }
            val result = runCatching { analyse(videoId) }.getOrNull() ?: return@withLock null
            runCatching { File(dir, "$videoId.json").writeText(result.toJson()) }
            memory[videoId] = result
            result
        }
    }

    private suspend fun analyse(videoId: String): ChordAnalysis? {
        val stream = repository.resolveStream(videoId, false) ?: return null
        val audio = download(stream) ?: return null
        val opus = WebmOpus.read(audio.size.toLong(), false, WebmOpus.Bytes { pos, buf, off, len ->
            if (pos >= audio.size) {
                -1
            } else {
                val n = minOf(len.toLong(), audio.size - pos).toInt()
                System.arraycopy(audio, pos.toInt(), buf, off, n)
                n
            }
        }) ?: return null
        if (!OpusMono.supports(opus.head)) return null

        val decoder = OpusMono(RATE)
        val analyzer = ChordAnalyzer(RATE)
        val out = FloatArray(decoder.maxSamples)
        for (i in 0 until opus.count) {
            val start = opus.offset(i).toInt()
            val n = opus.size(i)
            if (n <= 0 || start < 0 || start + n > audio.size) continue
            val packet = audio.copyOfRange(start, start + n)
            val samples = try {
                decoder.decode(packet, n, out)
            } catch (e: Exception) {
                continue // one bad packet does not spoil the song
            }
            if (samples > 0) analyzer.push(out, samples)
        }
        if (analyzer.seconds < 5.0) return null
        return analyzer.finish()
    }

    /** The whole stream in memory (songs are a few MB). Null when it cannot be fetched or is too big. */
    private fun download(stream: StreamInfo): ByteArray? {
        val premium = stream.clientName.contains("Premium")
        val conn = (URL(stream.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", stream.userAgent)
            if (premium) {
                setRequestProperty("Origin", "https://music.youtube.com")
                setRequestProperty("Referer", "https://music.youtube.com/")
            }
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            if (conn.contentLengthLong > MAX_BYTES) return null
            conn.inputStream.use { it.readBytes() }.takeIf { it.size <= MAX_BYTES }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        /** The analyser's rate: enough for chords, cheap to decode. */
        const val RATE = 12_000
        private const val MAX_BYTES = 40L * 1024 * 1024
        private val SAFE_ID = Regex("[A-Za-z0-9_-]{4,20}")
    }
}
