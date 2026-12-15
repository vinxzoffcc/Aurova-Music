package com.aurova.music.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Official Spotify sign-in (Authorization Code + PKCE, no client secret).
 * Needs a public Client ID from developer.spotify.com with redirect URI [REDIRECT].
 * Only reads playlists; nothing is ever written to Spotify.
 */
object SpotifyAuth {
    /** Public Client ID (safe to ship, it is not a secret). Empty = Spotify sign-in hidden, link import still works. */
    const val CLIENT_ID = "0ce9489dfc2a4601881f7a8acdf1d311"
    const val REDIRECT = "aurova://spotify"
    private const val SCOPE = "playlist-read-private playlist-read-collaborative user-library-read"

    data class Pl(val id: String, val name: String, val count: Int)

    /** Off until the app owner has Premium (Spotify returns 403 otherwise). Link import is used instead. */
    const val ENABLED = false
    val available get() = ENABLED && CLIENT_ID.isNotBlank()
    private fun p(c: Context) = c.getSharedPreferences("spotify_auth", Context.MODE_PRIVATE)
    fun connected(c: Context) = !p(c).getString("refresh", null).isNullOrBlank()
    fun disconnect(c: Context) = p(c).edit().clear().apply()

    /** Opens Spotify's own sign-in page in the browser. */
    fun start(c: Context) {
        val bytes = ByteArray(48).also { SecureRandom().nextBytes(it) }
        val verifier = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val challenge = Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        p(c).edit().putString("verifier", verifier).apply()
        val url = Uri.parse("https://accounts.spotify.com/authorize").buildUpon()
            .appendQueryParameter("client_id", CLIENT_ID).appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT).appendQueryParameter("scope", SCOPE)
            .appendQueryParameter("code_challenge_method", "S256").appendQueryParameter("code_challenge", challenge).build()
        c.startActivity(Intent(Intent.ACTION_VIEW, url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun post(form: String): JSONObject {
        val con = URL("https://accounts.spotify.com/api/token").openConnection() as HttpURLConnection
        con.requestMethod = "POST"; con.doOutput = true; con.connectTimeout = 15_000; con.readTimeout = 20_000
        con.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        con.outputStream.use { it.write(form.toByteArray()) }
        val ok = con.responseCode in 200..299
        val body = (if (ok) con.inputStream else con.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (!ok) error("token $body")
        return JSONObject(body)
    }

    private fun save(c: Context, j: JSONObject) {
        p(c).edit().putString("access", j.getString("access_token"))
            .putLong("exp", System.currentTimeMillis() + j.optLong("expires_in", 3600) * 1000 - 60_000)
            .apply { j.optString("refresh_token").takeIf { it.isNotBlank() }?.let { putString("refresh", it) } }.apply()
    }

    /** Finishes sign-in with the code from the redirect. */
    suspend fun finish(c: Context, code: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val v = p(c).getString("verifier", null) ?: error("no verifier")
            save(c, post("client_id=$CLIENT_ID&grant_type=authorization_code&code=${Uri.encode(code)}&redirect_uri=${Uri.encode(REDIRECT)}&code_verifier=$v"))
        }.isSuccess
    }

    private fun token(c: Context): String {
        val sp = p(c)
        if (System.currentTimeMillis() < sp.getLong("exp", 0)) sp.getString("access", null)?.let { return it }
        val r = sp.getString("refresh", null) ?: error("not connected")
        save(c, post("client_id=$CLIENT_ID&grant_type=refresh_token&refresh_token=${Uri.encode(r)}"))
        return sp.getString("access", null) ?: error("no token")
    }

    private fun get(c: Context, url: String): JSONObject {
        val con = URL(url).openConnection() as HttpURLConnection
        con.setRequestProperty("Authorization", "Bearer " + token(c)); con.connectTimeout = 15_000; con.readTimeout = 20_000
        val code = con.responseCode
        val body = (if (code in 200..299) con.inputStream else con.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) error("HTTP $code: ${body.take(200)}")
        return JSONObject(body)
    }

    suspend fun playlists(c: Context): Result<List<Pl>> = withContext(Dispatchers.IO) {
        runCatching {
            val out = ArrayList<Pl>()
            val liked = get(c, "https://api.spotify.com/v1/me/tracks?limit=1").optInt("total")
            if (liked > 0) out.add(Pl("liked", "Liked Songs", liked))
            var next: String? = "https://api.spotify.com/v1/me/playlists?limit=50"
            var pages = 0
            while (next != null && pages++ < 6) {
                val j = get(c, next)
                val a = j.getJSONArray("items")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val cnt = o.optJSONObject("tracks")?.optInt("total") ?: o.optJSONObject("items")?.optInt("total") ?: 0
                    out.add(Pl(o.getString("id"), o.optString("name"), cnt))
                }
                next = j.optString("next").takeIf { it.isNotBlank() && it != "null" }
            }
            out
        }
    }

    suspend fun tracks(c: Context, pl: Pl): Result<SpotifyImport.Imported> = withContext(Dispatchers.IO) {
        runCatching {
            val list = ArrayList<Pair<String, String>>()
            fun fetch(start: String) {
                var next: String? = start
                var pages = 0
                while (next != null && pages++ < 30) {
                    val j = get(c, next)
                    val a = j.getJSONArray("items")
                    for (i in 0 until a.length()) {
                        val it = a.optJSONObject(i) ?: continue
                        val t = it.optJSONObject("track") ?: it.optJSONObject("item") ?: continue
                        val title = t.optString("name")
                        val artist = t.optJSONArray("artists")?.optJSONObject(0)?.optString("name").orEmpty()
                        if (title.isNotBlank()) list.add(title to artist)
                    }
                    next = j.optString("next").takeIf { it.isNotBlank() && it != "null" }
                }
            }
            if (pl.id == "liked") fetch("https://api.spotify.com/v1/me/tracks?limit=50")
            else runCatching { fetch("https://api.spotify.com/v1/playlists/${pl.id}/items?limit=100") }
                .recoverCatching { list.clear(); fetch("https://api.spotify.com/v1/playlists/${pl.id}/tracks?limit=100") }
                .getOrThrow()
            if (list.isEmpty()) error("empty")
            SpotifyImport.Imported(if (pl.id == "liked") "Liked Songs" else pl.name, list)
        }
    }
}
