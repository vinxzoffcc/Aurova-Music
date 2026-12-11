package com.aurova.music.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** One chat message. */
data class ChatMessage(val key: String, val name: String, val text: String, val ts: Long)

/**
 * Online chat over a Firebase Realtime Database (plain REST, no SDK).
 * Rooms: "umum" (public) or "r_CODE" (private room, joined with a code).
 */
object ChatRepo {
    const val DB = "https://aurova-9f560-default-rtdb.asia-southeast1.firebasedatabase.app"

    private fun room(r: String) = r.filter { it.isLetterOrDigit() || it == '_' }.take(24)

    suspend fun fetch(roomId: String): Result<List<ChatMessage>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode("\"\$key\"", "UTF-8")
            val body = request("$DB/chat/${room(roomId)}.json?orderBy=$q&limitToLast=80", "GET", null)
            if (body == "null" || body.isBlank()) emptyList() else {
                val o = JSONObject(body)
                o.keys().asSequence().map { k ->
                    val m = o.getJSONObject(k)
                    ChatMessage(k, m.optString("n", "?"), m.optString("t"), m.optLong("ts"))
                }.sortedBy { it.key }.toList()
            }
        }
    }

    suspend fun send(roomId: String, name: String, text: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val j = JSONObject().put("n", name.take(32)).put("t", text.take(500))
                .put("ts", JSONObject().put(".sv", "timestamp"))
            request("$DB/chat/${room(roomId)}.json", "POST", j.toString())
            Unit
        }
    }

    private fun request(url: String, method: String, body: String?): String {
        val c = URL(url).openConnection() as HttpURLConnection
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
}
