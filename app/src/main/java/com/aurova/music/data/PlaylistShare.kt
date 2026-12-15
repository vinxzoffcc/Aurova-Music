package com.aurova.music.data

import android.util.Base64
import com.enes.innertube.models.SongItem
import org.json.JSONArray
import org.json.JSONObject

/**
 * Builds a web link for a playlist. The whole list travels inside the link (after the #),
 * so the website can show it without a server. The page is playlist.html on the website.
 */
object PlaylistShare {
    /** Address of the shared-playlist page. Change this if the website domain is different. */
    const val BASE = "https://aurova-web.vercel.app/playlist"

    fun url(name: String, songs: List<SongItem>): String {
        val list = JSONArray()
        songs.take(200).forEach { s ->
            list.put(JSONArray().put(s.id).put(s.title).put(s.artists))
        }
        val json = JSONObject().put("n", name).put("s", list).toString()
        val payload = Base64.encodeToString(
            json.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        return "$BASE#$payload"
    }
}
