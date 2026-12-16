package com.aurova.music.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/** One chat message; [songId] is set when it is a shared song card. */
data class ChatMessage(
    val key: String, val uid: String, val name: String, val photo: String?, val text: String, val ts: Long,
    val songId: String? = null, val songTitle: String? = null, val songArtist: String? = null, val songCover: String? = null,
    /** Reply: who and what is being answered. */
    val replyName: String? = null, val replyText: String? = null,
    /** Room invite card: room code and its name. */
    val roomCode: String? = null, val roomName: String? = null,
    /** Key of the message that this one answers (lets the quote jump to the original). */
    val replyKey: String? = null,
)

/**
 * Online chat over a Firebase Realtime Database (plain REST, no SDK).
 * Rooms: "umum" (public) or "r_CODE" (private room, joined with a code).
 */
object ChatRepo {
    const val DB = "https://aurova-9f560-default-rtdb.asia-southeast1.firebasedatabase.app"

    private fun room(r: String) = r.filter { it.isLetterOrDigit() || it == '_' }.take(24)

    /** Stable id of the chat identity: "u_username" once a username is claimed, else the per-install id. */
    @Suppress("UNUSED_PARAMETER")
    fun userId(c: Context, handle: String?): String = ProfileStore.uid(c) ?: installId(c)

    // ------------------------------------------------------------ usernames (claimed under users/_names)

    private fun nameKey(canon: String) = canon.filter { it.isLetterOrDigit() || it == '_' }.take(24)

    /** Valid username: 3-16 of a-z 0-9 . _ (dots allowed, but at least 3 other characters). */
    fun validUsername(v: String) = v.length in 3..16 && v.all { it in 'a'..'z' || it in '0'..'9' || it == '.' || it == '_' } &&
        ProfileStore.canon(v).length >= 3

    /** null = free, otherwise the install id that owns it. */
    private fun nameOwner(canon: String): String? {
        val body = request("$DB/users/_names/${nameKey(canon)}.json", "GET", null).trim()
        return if (body == "null" || body.isBlank()) null else body.trim('"')
    }

    /** True when [username] is free or already ours. */
    suspend fun usernameAvailable(c: Context, username: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching { val o = nameOwner(ProfileStore.canon(username)); o == null || o == installId(c) }
    }

    /** Claims [username] for this install. True = it is ours now; false = somebody else has it. */
    suspend fun claimUsername(c: Context, username: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val canon = ProfileStore.canon(username)
            val me = installId(c)
            val owner = nameOwner(canon)
            if (owner != null && owner != me) false else {
                if (owner == null) request("$DB/users/_names/${nameKey(canon)}.json", "PUT", "\"$me\"")
                true
            }
        }
    }

    /** Frees a username this install owns. */
    suspend fun releaseUsername(c: Context, username: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val canon = ProfileStore.canon(username)
            if (nameOwner(canon) == installId(c)) request("$DB/users/_names/${nameKey(canon)}.json", "DELETE", null)
            Unit
        }
    }

    /** Random id per install; tells "my" messages apart from others'. */
    fun installId(c: Context): String {
        val p = c.applicationContext.getSharedPreferences("chat", Context.MODE_PRIVATE)
        return p.getString("uid", null) ?: UUID.randomUUID().toString().take(12).also { p.edit().putString("uid", it).apply() }
    }

    suspend fun fetch(roomId: String): Result<List<ChatMessage>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode("\"\$key\"", "UTF-8")
            val body = request("$DB/chat/${room(roomId)}.json?orderBy=$q&limitToLast=80", "GET", null)
            if (body == "null" || body.isBlank()) emptyList() else {
                val o = JSONObject(body)
                o.keys().asSequence().map { k ->
                    val m = o.getJSONObject(k)
                    ChatMessage(
                        k, m.optString("u"), m.optString("n", "?"), m.optString("p").ifBlank { null }, m.optString("t"), m.optLong("ts"),
                        m.optString("sid").ifBlank { null }, m.optString("st").ifBlank { null },
                        m.optString("sa").ifBlank { null }, m.optString("sc").ifBlank { null },
                        m.optString("rn").ifBlank { null }, m.optString("rt").ifBlank { null },
                        m.optString("rc").ifBlank { null }, m.optString("rm").ifBlank { null },
                        m.optString("rk").ifBlank { null },
                    )
                }.sortedBy { it.key }.toList()
            }
        }
    }

    suspend fun send(
        roomId: String, uid: String, name: String, photo: String?, text: String,
        song: com.enes.innertube.models.SongItem? = null,
        replyName: String? = null, replyText: String? = null, roomCode: String? = null, roomName: String? = null,
        replyKey: String? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(!ChatGuard.blocked(text)) { "blocked" }
            val j = JSONObject().put("u", uid).put("n", name.take(32)).put("t", if (text.startsWith("data:image/webp;base64,")) text.take(200_000) else text.take(500))
                .put("ts", JSONObject().put(".sv", "timestamp"))
            if (!photo.isNullOrBlank()) j.put("p", photo)
            if (song != null) j.put("sid", song.id).put("st", song.title.take(80)).put("sa", song.artists.take(80))
                .put("sc", song.thumbnailUrl ?: "")
            if (!replyName.isNullOrBlank()) j.put("rn", replyName.take(32)).put("rt", (replyText ?: "").take(120))
            if (!replyKey.isNullOrBlank()) j.put("rk", replyKey.take(40))
            if (!roomCode.isNullOrBlank()) j.put("rc", roomCode).put("rm", (roomName ?: "").take(40))
            request("$DB/chat/${room(roomId)}.json", "POST", j.toString())
            Unit
        }
    }

    /** "I'm here" ping, then count everyone who pinged in the last minute. */
    suspend fun online(uid: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            request("$DB/presence/$uid.json", "PUT", JSONObject().put("ts", System.currentTimeMillis()).toString())
            val body = request("$DB/presence.json", "GET", null)
            if (body == "null" || body.isBlank()) 1 else {
                val o = JSONObject(body); val now = System.currentTimeMillis()
                o.keys().asSequence().count { now - o.getJSONObject(it).optLong("ts") < 60_000 }.coerceAtLeast(1)
            }
        }
    }

    /** Adds the Firebase token to database URLs, so the rules can see who is asking. */
    internal fun dbUrl(url: String): String {
        if (!url.startsWith(DB)) return url
        val t = FirebaseAuth.token() ?: return url
        return url + (if (url.contains('?')) "&" else "?") + "auth=" + t
    }

    internal fun request(url: String, method: String, body: String?): String {
        val c = URL(dbUrl(url)).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = 8000
            c.readTimeout = 8000
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    // ------------------------------------------------------------ profiles

    private fun uidKey(uid: String) = uid.filter { it.isLetterOrDigit() || it == '_' }.take(40)

    suspend fun saveProfile(p: UserProfile): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val j = JSONObject().put("n", p.name.take(32)).put("u", p.username.take(24)).put("j", p.joined).put("s", p.showStats)
            if (!p.photo.isNullOrBlank()) j.put("p", p.photo)
            if (p.showStats) {
                j.put("sk", p.streak).put("mn", p.minutes).put("pl", p.plays)
                val arr = org.json.JSONArray()
                p.top.take(8).forEach { arr.put(JSONObject().put("t", it.title.take(80)).put("a", it.artist.take(80)).put("c", it.cover ?: "")) }
                j.put("top", arr)
            }
            request("$DB/users/${uidKey(p.uid)}.json", "PUT", j.toString())
            Unit
        }
    }

    suspend fun loadProfile(uid: String): Result<UserProfile?> = withContext(Dispatchers.IO) {
        runCatching {
            val body = request("$DB/users/${uidKey(uid)}.json", "GET", null)
            if (body == "null" || body.isBlank()) null else {
                val o = JSONObject(body)
                val top = o.optJSONArray("top")?.let { a ->
                    (0 until a.length()).map { i -> a.getJSONObject(i).let { t -> TopSong(t.optString("t"), t.optString("a"), t.optString("c").ifBlank { null }) } }
                }.orEmpty()
                UserProfile(
                    uid, o.optString("n", "?"), o.optString("u"), o.optString("p").ifBlank { null }, o.optLong("j"),
                    o.optBoolean("s", true), o.optInt("sk"), o.optInt("mn"), o.optInt("pl"), top,
                )
            }
        }
    }

    suspend fun deleteProfile(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { request("$DB/users/${uidKey(uid)}.json", "DELETE", null); Unit }
    }
}

/** A song in somebody's "top songs". */
data class TopSong(val title: String, val artist: String, val cover: String?)

/** What other people see on a profile. [photo] is a web address or a small "data:image/jpeg;base64,..." picture. */
data class UserProfile(
    val uid: String, val name: String, val username: String, val photo: String?, val joined: Long,
    val showStats: Boolean, val streak: Int, val minutes: Int, val plays: Int, val top: List<TopSong>,
)

/** Room invite links. A room code is 3-12 letters/digits. */
object RoomLink {
    fun link(code: String) = "https://${AppLinks.WEB_HOST}/t/$code"

    /** Pulls the room code out of a link, a scanned QR, or a plainly typed code. Null if it isn't one. */
    fun parse(text: String): String? {
        val t = text.trim()
        Regex("""(?:aurova://room/|/t/)([A-Za-z0-9]{3,12})""").find(t)?.let { return it.groupValues[1].uppercase() }
        if (t.contains("://") || t.contains('/') || t.contains(' ')) return null
        val plain = t.filter { it.isLetterOrDigit() }.uppercase()
        return plain.takeIf { it.length in 3..12 }
    }
}
