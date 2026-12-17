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
 * Online backup in one tap. Saved under a key made from the signed-in Google account (no code, nothing to type);
 * "Pulihkan" finds it again by itself on any phone signed in to the same Google account.
 */
object CloudBackup {
    private fun p(c: Context) = c.applicationContext.getSharedPreferences("cloud_backup", Context.MODE_PRIVATE)

    fun lastAt(c: Context) = p(c).getLong("last", 0L)

    /** Stable cloud key for the signed-in account, or null when not signed in. */
    fun key(c: Context): String? {
        val mail = ProfileStore.googleEmail(c)?.trim()?.lowercase() ?: return null
        val h = java.security.MessageDigest.getInstance("SHA-256").digest(("aurova:" + mail).toByteArray())
        return "g_" + h.joinToString("") { "%02x".format(it) }.take(40)
    }

    private fun http(url: String, method: String, body: String?): String {
        val conn = URL(FirebaseAuth.authUrl(url)).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method; conn.connectTimeout = 15_000; conn.readTimeout = 40_000
            if (body != null) { conn.doOutput = true; conn.setRequestProperty("Content-Type", "application/json"); conn.outputStream.use { it.write(body.toByteArray()) } }
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally { conn.disconnect() }
    }

    suspend fun backup(c: Context): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val user = key(c) ?: error("no account")
            val f = File(c.cacheDir, "cloud-backup.json")
            Backup.export(c, Uri.fromFile(f)).getOrThrow()
            val raw = f.readBytes(); f.delete()
            val gz = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(raw) } }.toByteArray()
            val now = System.currentTimeMillis()
            val body = JSONObject().put("ts", now).put("data", Base64.encodeToString(gz, Base64.NO_WRAP)).toString()
            http("${ChatRepo.DB}/users/_bk/$user.json", "PUT", body)
            p(c).edit().putLong("last", now).apply()
        }
    }

    /** Restores the backup of the signed-in account. Fails with "not found" when this account never backed up. */
    suspend fun restore(c: Context): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val u = key(c) ?: error("no account")
            val body = http("${ChatRepo.DB}/users/_bk/$u.json", "GET", null)
            if (body == "null" || body.isBlank()) error("not found")
            val o = JSONObject(body)
            val gz = Base64.decode(o.getString("data"), Base64.DEFAULT)
            val raw = GZIPInputStream(gz.inputStream()).use { it.readBytes() }
            val f = File(c.cacheDir, "cloud-restore.json"); f.writeBytes(raw)
            Backup.restore(c, Uri.fromFile(f)).getOrThrow()
            f.delete()
            Unit
        }
    }
}
