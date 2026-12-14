package com.aurova.music.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Automatic online backup. Saved under the user's identity (claimed username or Google email) in the cloud (compressed),
 * refreshed by itself every few hours while the app is used. A new phone restores with the email plus the recovery code.
 */
object CloudBackup {
    private fun p(c: Context) = c.applicationContext.getSharedPreferences("cloud_backup", Context.MODE_PRIVATE)
    private const val SIX_HOURS = 6 * 60 * 60 * 1000L

    fun enabled(c: Context) = p(c).getBoolean("on", true)
    fun setEnabled(c: Context, v: Boolean) = p(c).edit().putBoolean("on", v).apply()
    fun lastAt(c: Context) = p(c).getLong("last", 0L)

    /** Recovery code (8 characters, no dash). Created once, kept on this phone. */
    fun code(c: Context): String {
        p(c).getString("code", null)?.let { return it }
        val abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val r = java.security.SecureRandom()
        val v = (1..8).map { abc[r.nextInt(abc.length)] }.joinToString("")
        p(c).edit().putString("code", v).apply()
        return v
    }
    fun codePretty(c: Context) = code(c).chunked(4).joinToString("-")

    private fun http(url: String, method: String, body: String?): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method; conn.connectTimeout = 15_000; conn.readTimeout = 40_000
            if (body != null) { conn.doOutput = true; conn.setRequestProperty("Content-Type", "application/json"); conn.outputStream.use { it.write(body.toByteArray()) } }
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally { conn.disconnect() }
    }

    suspend fun backup(c: Context): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val user = ProfileStore.identity(c) ?: error("no identity")
            val f = File(c.cacheDir, "cloud-backup.json")
            Backup.export(c, Uri.fromFile(f)).getOrThrow()
            val raw = f.readBytes(); f.delete()
            val gz = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(raw) } }.toByteArray()
            val now = System.currentTimeMillis()
            val body = JSONObject().put("ts", now).put("code", code(c)).put("data", Base64.encodeToString(gz, Base64.NO_WRAP)).toString()
            http("${ChatRepo.DB}/users/_bk/$user.json", "PUT", body)
            p(c).edit().putLong("last", now).apply()
        }
    }

    /** Called when the app opens: refreshes the backup if it is older than a few hours. */
    suspend fun maybeRun(c: Context) {
        if (!enabled(c) || ProfileStore.identity(c) == null) return
        if (System.currentTimeMillis() - lastAt(c) < SIX_HOURS) return
        backup(c)
    }

    suspend fun restore(c: Context, username: String, codeIn: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val u = ProfileStore.canon(username)
            val body = http("${ChatRepo.DB}/users/_bk/$u.json", "GET", null)
            if (body == "null" || body.isBlank()) error("not found")
            val o = JSONObject(body)
            if (o.optString("code") != codeIn.uppercase().filter { it.isLetterOrDigit() }) error("wrong code")
            val gz = Base64.decode(o.getString("data"), Base64.DEFAULT)
            val raw = GZIPInputStream(gz.inputStream()).use { it.readBytes() }
            val f = File(c.cacheDir, "cloud-restore.json"); f.writeBytes(raw)
            Backup.restore(c, Uri.fromFile(f)).getOrThrow()
            f.delete()
            Unit
        }
    }
}
