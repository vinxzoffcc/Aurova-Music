package com.aurova.music.data

import android.content.Context
import com.enes.innertube.models.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class RoomMeta(
    val code: String, val name: String, val host: String, val hostName: String,
    val listed: Boolean, val allControl: Boolean, val allowRequests: Boolean,
)

/** What the host is playing right now. [at] is the server time when it was written. */
data class RoomState(val sid: String, val title: String, val artist: String, val cover: String?, val posMs: Long, val playing: Boolean, val at: Long)

data class RoomMember(val uid: String, val name: String, val photo: String?, val ts: Long)
data class RoomRequest(val key: String, val song: SongItem, val by: String)
data class RoomSnapshot(
    val meta: RoomMeta?, val state: RoomState?, val members: List<RoomMember>,
    val requests: List<RoomRequest>, val kicked: Set<String>,
)
data class ActiveRoom(val code: String, val name: String, val hostName: String, val title: String, val artist: String, val cover: String?, val listeners: Int)

/** A room I made or joined, with how it is doing right now. [live] is null while that is still being loaded. */
data class MyRoom(
    val code: String, val name: String, val host: Boolean, val hostName: String = "", val live: Int? = null,
    val title: String = "", val artist: String = "", val cover: String? = null,
)

/** Listen-together rooms kept in the same Firebase database, under chat/_meta (so the existing rules cover them). */
object RoomRepo {
    private const val B = ChatRepo.DB + "/chat/_meta"
    private val SV = JSONObject().put(".sv", "timestamp")

    private fun key(s: String) = s.filter { it.isLetterOrDigit() || it == '_' }.take(40)
    private suspend fun <T> io(block: () -> T): Result<T> = withContext(Dispatchers.IO) { runCatching(block) }

    suspend fun create(m: RoomMeta) = io {
        val j = JSONObject().put("meta", JSONObject().put("name", m.name.take(40)).put("host", m.host).put("hn", m.hostName.take(32))
            .put("listed", m.listed).put("ctl", m.allControl).put("req", m.allowRequests).put("ts", SV))
        ChatRepo.request("$B/rooms/${key(m.code)}.json", "PUT", j.toString()); Unit
    }

    suspend fun patchMeta(code: String, patch: JSONObject) = io {
        ChatRepo.request("$B/rooms/${key(code)}/meta.json", "PATCH", patch.toString()); Unit
    }

    suspend fun snapshot(code: String): Result<RoomSnapshot> = io {
        val body = ChatRepo.request("$B/rooms/${key(code)}.json", "GET", null)
        if (body == "null" || body.isBlank()) return@io RoomSnapshot(null, null, emptyList(), emptyList(), emptySet())
        val o = JSONObject(body)
        val meta = o.optJSONObject("meta")?.let {
            RoomMeta(code, it.optString("name"), it.optString("host"), it.optString("hn"), it.optBoolean("listed", true), it.optBoolean("ctl"), it.optBoolean("req", true))
        }
        val state = o.optJSONObject("state")?.let {
            RoomState(it.optString("sid"), it.optString("t"), it.optString("a"), it.optString("c").ifBlank { null }, it.optLong("pos"), it.optBoolean("pl"), it.optLong("at"))
        }?.takeIf { it.sid.isNotBlank() }
        val now = System.currentTimeMillis()
        val members = o.optJSONObject("members")?.let { ms ->
            ms.keys().asSequence().map { k -> ms.getJSONObject(k).let { RoomMember(k, it.optString("n", "?"), it.optString("p").ifBlank { null }, it.optLong("ts")) } }.toList()
        }.orEmpty()
        val newest = members.maxOfOrNull { it.ts } ?: now
        val live = members.filter { newest - it.ts < 45_000 }       // compare with the newest ping: no clock mismatch
        val reqs = o.optJSONObject("rq")?.let { rs ->
            rs.keys().asSequence().map { k ->
                rs.getJSONObject(k).let { RoomRequest(k, SongItem(id = it.optString("sid"), title = it.optString("t"), artists = it.optString("a"), thumbnailUrl = it.optString("c").ifBlank { null }), it.optString("by")) }
            }.sortedBy { it.key }.toList()
        }.orEmpty()
        val kicked = o.optJSONObject("kick")?.keys()?.asSequence()?.toSet().orEmpty()
        RoomSnapshot(meta, state, live, reqs, kicked)
    }

    suspend fun putState(code: String, s: SongItem, posMs: Long, playing: Boolean) = io {
        val j = JSONObject().put("sid", s.id).put("t", s.title.take(80)).put("a", s.artists.take(80)).put("c", s.thumbnailUrl ?: "")
            .put("pos", posMs).put("pl", playing).put("at", SV)
        ChatRepo.request("$B/rooms/${key(code)}/state.json", "PUT", j.toString()); Unit
    }

    suspend fun ping(code: String, uid: String, name: String, photo: String?) = io {
        val j = JSONObject().put("n", name.take(32)).put("ts", SV)
        if (!photo.isNullOrBlank() && !photo.startsWith("data:")) j.put("p", photo)
        ChatRepo.request("$B/rooms/${key(code)}/members/${key(uid)}.json", "PUT", j.toString()); Unit
    }

    suspend fun leave(code: String, uid: String) = io {
        ChatRepo.request("$B/rooms/${key(code)}/members/${key(uid)}.json", "DELETE", null); Unit
    }

    suspend fun kick(code: String, uid: String) = io {
        ChatRepo.request("$B/rooms/${key(code)}/kick/${key(uid)}.json", "PUT", "true")
        ChatRepo.request("$B/rooms/${key(code)}/members/${key(uid)}.json", "DELETE", null); Unit
    }

    suspend fun request(code: String, song: SongItem, by: String) = io {
        val j = JSONObject().put("sid", song.id).put("t", song.title.take(80)).put("a", song.artists.take(80)).put("c", song.thumbnailUrl ?: "").put("by", by.take(32))
        ChatRepo.request("$B/rooms/${key(code)}/rq.json", "POST", j.toString()); Unit
    }

    suspend fun removeRequest(code: String, k: String) = io {
        ChatRepo.request("$B/rooms/${key(code)}/rq/${key(k)}.json", "DELETE", null); Unit
    }

    suspend fun end(code: String) = io {
        ChatRepo.request("$B/rooms/${key(code)}.json", "DELETE", null)
        ChatRepo.request("$B/index/${key(code)}.json", "DELETE", null); Unit
    }

    suspend fun putIndex(m: RoomMeta, state: RoomState?, listeners: Int) = io {
        val j = JSONObject().put("n", m.name).put("hn", m.hostName).put("t", state?.title ?: "").put("a", state?.artist ?: "")
            .put("c", state?.cover ?: "").put("l", listeners).put("ts", SV)
        ChatRepo.request("$B/index/${key(m.code)}.json", "PUT", j.toString()); Unit
    }

    suspend fun unlist(code: String) = io { ChatRepo.request("$B/index/${key(code)}.json", "DELETE", null); Unit }

    suspend fun active(): Result<List<ActiveRoom>> = io {
        val body = ChatRepo.request("$B/index.json", "GET", null)
        if (body == "null" || body.isBlank()) return@io emptyList()
        val o = JSONObject(body)
        val now = System.currentTimeMillis()
        o.keys().asSequence().filter { o.getJSONObject(it).let { e -> now - e.optLong("ts") < 300_000 && e.optInt("l", 1) > 0 } }.map { k ->
            o.getJSONObject(k).let { ActiveRoom(k, it.optString("n"), it.optString("hn"), it.optString("t"), it.optString("a"), it.optString("c").ifBlank { null }, it.optInt("l", 1)) }
        }.sortedByDescending { it.listeners }.toList()
    }

    // ------------------------------------------------------------ "Ruang saya": rooms stay until deleted

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("myrooms", Context.MODE_PRIVATE)

    /** Rooms remembered on this phone (name and role only; the live state comes from [myRooms]). */
    fun localMine(c: Context): List<MyRoom> = runCatching {
        val a = org.json.JSONArray(prefs(c).getString("list", "[]"))
        (0 until a.length()).map { i -> a.getJSONObject(i).let { MyRoom(it.optString("c"), it.optString("n"), it.optBoolean("h")) } }
    }.getOrDefault(emptyList())

    private fun writeLocal(c: Context, list: List<MyRoom>) {
        val a = org.json.JSONArray()
        list.forEach { a.put(JSONObject().put("c", it.code).put("n", it.name).put("h", it.host)) }
        prefs(c).edit().putString("list", a.toString()).apply()
    }

    /** Remember a room I created or joined (phone + online under my id, so it survives reinstalling). */
    suspend fun remember(c: Context, uid: String, code: String, name: String, host: Boolean) = io {
        val list = localMine(c).filter { it.code != code } + MyRoom(code, name, host)
        writeLocal(c, list.takeLast(30))
        runCatching {
            ChatRepo.request("$B/mine/${key(uid)}/${key(code)}.json", "PUT", JSONObject().put("n", name.take(40)).put("h", host).put("ts", SV).toString())
        }
        Unit
    }

    /** Take a room off my list (leaving it for good, being removed, or after it was deleted). */
    suspend fun forget(c: Context, uid: String, code: String) = io { forgetNow(c, uid, code) }

    private fun forgetNow(c: Context, uid: String, code: String) {
        writeLocal(c, localMine(c).filter { it.code != code })
        runCatching { ChatRepo.request("$B/mine/${key(uid)}/${key(code)}.json", "DELETE", null) }
    }

    /** My whole list with live state. A room that no longer exists is dropped; a network failure keeps it as it was. */
    suspend fun myRooms(c: Context, uid: String): Result<List<MyRoom>> = io {
        val remote = runCatching {
            val body = ChatRepo.request("$B/mine/${key(uid)}.json", "GET", null)
            if (body == "null" || body.isBlank()) emptyList() else {
                val o = JSONObject(body)
                o.keys().asSequence().map { k -> o.getJSONObject(k).let { MyRoom(k, it.optString("n"), it.optBoolean("h")) } }.toList()
            }
        }.getOrDefault(emptyList())
        val all = (localMine(c) + remote).distinctBy { it.code }
        val now = System.currentTimeMillis()
        val out = ArrayList<MyRoom>()
        for (r in all) {
            val body = runCatching { ChatRepo.request("$B/rooms/${key(r.code)}.json", "GET", null) }.getOrNull()
            if (body == null) { out.add(r); continue }
            if (body == "null" || body.isBlank()) { forgetNow(c, uid, r.code); continue }       // really deleted
            val o = JSONObject(body)
            val meta = o.optJSONObject("meta")
            if (meta == null) { forgetNow(c, uid, r.code); continue }
            val live = o.optJSONObject("members")?.let { ms -> ms.keys().asSequence().count { now - ms.getJSONObject(it).optLong("ts") < 90_000 } } ?: 0
            val st = o.optJSONObject("state")
            out.add(MyRoom(r.code, meta.optString("name").ifBlank { r.name }, meta.optString("host") == uid, meta.optString("hn"), live,
                st?.optString("t").orEmpty(), st?.optString("a").orEmpty(), st?.optString("c")?.ifBlank { null }))
        }
        // Keep the phone copy in step (also picks up rooms found online after a reinstall).
        writeLocal(c, out.map { MyRoom(it.code, it.name, it.host) }.takeLast(30))
        out.sortedWith(compareByDescending<MyRoom> { (it.live ?: 0) > 0 }.thenByDescending { it.host })
    }
}
