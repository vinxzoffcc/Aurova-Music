package com.aurova.music.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL

/** Reads a public Spotify playlist or album (title + artist per track) from its embed page. */
object SpotifyImport {
    data class Imported(val name: String, val tracks: List<Pair<String, String>>)

    private val LINK = Regex("open\\.spotify\\.com/(?:intl-[a-z]+/)?(playlist|album)/([A-Za-z0-9]+)")

    fun isSpotify(link: String) = LINK.containsMatchIn(link)

    suspend fun load(link: String): Result<Imported> = withContext(Dispatchers.IO) {
        runCatching {
            val m = LINK.find(link) ?: error("not a Spotify link")
            val (type, id) = m.destructured
            val c = URL("https://open.spotify.com/embed/$type/$id").openConnection()
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
            c.connectTimeout = 10_000; c.readTimeout = 20_000
            val html = c.getInputStream().bufferedReader().use { it.readText() }
            val json = Regex("<script id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>", RegexOption.DOT_MATCHES_ALL).find(html)?.groupValues?.get(1)
                ?: error("no data")
            val ent = findTrackList(JSONObject(json)) ?: error("no tracks")
            val name = ent.optString("name").ifBlank { ent.optString("title") }.ifBlank { "Spotify" }
            val arr = ent.getJSONArray("trackList")
            val tracks = (0 until arr.length()).mapNotNull { i ->
                val t = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = t.optString("title")
                if (title.isBlank()) null else title to t.optString("subtitle").replace("\u00a0", " ")
            }
            if (tracks.isEmpty()) error("empty")
            Imported(name, tracks)
        }
    }

    private fun findTrackList(o: Any?): JSONObject? {
        when (o) {
            is JSONObject -> {
                if (o.has("trackList")) return o
                for (k in o.keys()) findTrackList(o.opt(k))?.let { return it }
            }
            is JSONArray -> for (i in 0 until o.length()) findTrackList(o.opt(i))?.let { return it }
        }
        return null
    }
}
