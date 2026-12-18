package com.aurova.music.data

import org.json.JSONObject

/**
 * Peran akun (owner / admin / user), kanal update (beta untuk owner, publik untuk semua),
 * dan catatan log admin. Semua panggilan blocking, jalankan dari thread IO.
 * Keamanan ada di aturan database: app cuma nampilin, server yang nolak kalau nggak berhak.
 */
object AdminRepo {
    private const val DB = ChatRepo.DB

    /** "owner", "admin", atau "user". */
    fun role(): String {
        val me = FirebaseAuth.cachedUid() ?: return "user"
        val owner = ChatRepo.request("$DB/owner.json", "GET", null).trim().trim('"')
        if (owner == me) return "owner"
        val admin = ChatRepo.request("$DB/admins/$me.json", "GET", null).trim()
        return if (admin == "true") "admin" else "user"
    }

    /** Isi kanal: "beta" atau "public". Null kalau belum pernah diisi. */
    fun channel(name: String): JSONObject? {
        val body = ChatRepo.request("$DB/config/$name.json", "GET", null).trim()
        return if (body.isEmpty() || body == "null") null else JSONObject(body)
    }

    /** Owner kirim build ke beta (cuma owner yang dapat). */
    fun setBeta(versionName: String, notes: String, apkUrl: String, sha256: String = "", forced: Boolean = false) {
        val j = JSONObject()
            .put("versionName", versionName)
            .put("notes", notes)
            .put("apkUrl", apkUrl)
            .put("sha256", sha256.trim().lowercase())
            .put("forced", forced)
            .put("sizeBytes", 0)
            .put("ts", System.currentTimeMillis())
        ChatRepo.request("$DB/config/beta.json", "PUT", j.toString())
    }

    /** Salin beta ke publik. Semua user dapat notifikasi update setelah ini. */
    fun publishBeta() {
        val beta = channel("beta") ?: error("Beta kosong")
        beta.put("ts", System.currentTimeMillis())
        ChatRepo.request("$DB/config/public.json", "PUT", beta.toString())
    }

    /** Dipakai AppUpdater: kanal yang sesuai peran. Null = pakai GitHub seperti biasa. */
    /** The newest CI build (GitHub release), to fill the update form in one tap. Null if there is none. */
    data class LatestBuild(val versionName: String, val notes: String, val apkUrl: String, val sha256: String)

    fun latestBuild(): LatestBuild? {
        val conn = (java.net.URL("https://api.github.com/repos/vinxzoffcc/Aurova-Music/releases/latest").openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Aurova-Admin")
        }
        try {
            if (conn.responseCode != 200) return null
            val rel = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val assets = rel.optJSONArray("assets") ?: return null
            var apk: JSONObject? = null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk", ignoreCase = true)) { apk = a; break }
            }
            val file = apk ?: return null
            val version = rel.optString("tag_name").trimStart('v', 'V').trim()
            if (version.isEmpty()) return null
            return LatestBuild(
                versionName = version,
                notes = rel.optString("body").trim(),
                apkUrl = file.optString("browser_download_url"),
                sha256 = file.optString("digest").removePrefix("sha256:"),
            )
        } finally {
            conn.disconnect()
        }
    }

    fun updateFromConfig(): AppUpdater.UpdateInfo? {
        val isOwner = role() == "owner"
        val info = channel(if (isOwner) "beta" else "public") ?: return null
        val version = info.optString("versionName").takeIf { it.isNotBlank() } ?: return null
        return AppUpdater.UpdateInfo(
            versionName = version,
            notes = info.optString("notes"),
            apkUrl = info.optString("apkUrl"),
            sizeBytes = info.optLong("sizeBytes"),
            sha256 = info.optString("sha256"),
            forced = info.optBoolean("forced", false),
        )
    }

    fun admins(): Map<String, Boolean> {
        val body = ChatRepo.request("$DB/admins.json", "GET", null).trim()
        if (body.isEmpty() || body == "null") return emptyMap()
        val o = JSONObject(body)
        return o.keys().asSequence().associateWith { o.optBoolean(it) }
    }

    /** Owner saja (dijaga aturan database). */
    fun setAdmin(uid: String, on: Boolean) {
        val value = if (on) "true" else "null"
        ChatRepo.request("$DB/admins/$uid.json", "PUT", value)
        log(if (on) "tambah admin" else "hapus admin", uid)
    }

    /** Tambah satu catatan log. Catatan nggak bisa diedit atau dihapus. */
    fun log(action: String, detail: String) {
        val me = FirebaseAuth.cachedUid() ?: return
        val j = JSONObject()
            .put("by", me)
            .put("action", action)
            .put("detail", detail)
            .put("ts", System.currentTimeMillis())
        runCatching { ChatRepo.request("$DB/logs.json", "POST", j.toString()) }
    }

    fun recentLogs(limit: Int = 50): List<JSONObject> {
        val body = ChatRepo.request("$DB/logs.json?orderBy=%22ts%22&limitToLast=$limit", "GET", null).trim()
        if (body.isEmpty() || body == "null") return emptyList()
        val o = JSONObject(body)
        return o.keys().asSequence().map { o.getJSONObject(it) }.sortedByDescending { it.optLong("ts") }.toList()
    }

    /** Nyalakan atau matikan fitur (owner saja). Kunci: chat, dll. */
    fun setFeature(key: String, on: Boolean) {
        ChatRepo.request("$DB/config/features/$key.json", "PUT", if (on) "true" else "false")
        log(if (on) "nyalakan fitur" else "matikan fitur", key)
    }

    /** Pengumuman baru. Yang aktif dan paling baru yang dipakai. */
    fun postAnnouncement(title: String, body: String) {
        val j = JSONObject()
            .put("title", title)
            .put("body", body)
            .put("active", true)
            .put("ts", System.currentTimeMillis())
            .put("by", FirebaseAuth.cachedUid() ?: "")
        ChatRepo.request("$DB/announcements.json", "POST", j.toString())
        log("pengumuman", title)
    }

    /** Gelar untuk satu akun. Kuncinya dibuat dari label supaya aman dipakai sebagai node. */
    fun grantBadge(uid: String, label: String) {
        val key = label.lowercase().filter { it.isLetterOrDigit() || it == '_' }.take(30).ifEmpty { "gelar" }
        ChatRepo.request("$DB/badges/$uid/$key.json", "PUT", JSONObject.quote(label.trim().take(30)))
        log("beri gelar", "$label → $uid")
    }

    fun revokeBadge(uid: String, label: String) {
        val key = label.lowercase().filter { it.isLetterOrDigit() || it == '_' }.take(30).ifEmpty { "gelar" }
        ChatRepo.request("$DB/badges/$uid/$key.json", "DELETE", null)
        log("cabut gelar", "$label → $uid")
    }

    /** Jumlah akun dan jumlah yang aktif dalam 5 menit terakhir. */
    fun stats(): Pair<Int, Int> {
        val users = ChatRepo.request("$DB/users.json?shallow=true", "GET", null).trim()
        val userCount = if (users.isEmpty() || users == "null") 0 else JSONObject(users).length()
        val pres = ChatRepo.request("$DB/presence.json", "GET", null).trim()
        val now = System.currentTimeMillis()
        val online = if (pres.isEmpty() || pres == "null") 0 else {
            val o = JSONObject(pres)
            o.keys().asSequence().count { k -> now - o.optJSONObject(k)?.optLong("ts", 0L).orZero() < 5 * 60_000L }
        }
        return userCount to online
    }

    private fun Long?.orZero(): Long = this ?: 0L

    fun banned(): List<String> {
        val body = ChatRepo.request("$DB/banned.json", "GET", null).trim()
        if (body.isEmpty() || body == "null") return emptyList()
        val o = JSONObject(body)
        return o.keys().asSequence().toList()
    }

    /** Blokir atau buka blokir akun dari chat. */
    fun setBanned(uid: String, on: Boolean) {
        ChatRepo.request("$DB/banned/$uid.json", "PUT", if (on) "true" else "null")
        log(if (on) "blokir chat" else "buka blokir", uid)
    }

    fun announcements(limit: Int = 10): List<Pair<String, JSONObject>> {
        val body = ChatRepo.request("$DB/announcements.json?orderBy=%22ts%22&limitToLast=$limit", "GET", null).trim()
        if (body.isEmpty() || body == "null") return emptyList()
        val o = JSONObject(body)
        return o.keys().asSequence().map { it to o.getJSONObject(it) }.sortedByDescending { it.second.optLong("ts") }.toList()
    }

    fun setAnnouncementActive(id: String, on: Boolean) {
        ChatRepo.request("$DB/announcements/$id/active.json", "PUT", if (on) "true" else "false")
        log(if (on) "aktifkan pengumuman" else "matikan pengumuman", id)
    }

    data class Account(val uid: String, val email: String, val name: String)

    /** Daftar akun yang pernah login. Owner dan admin saja. */
    fun accounts(): List<Account> {
        val body = ChatRepo.request("$DB/accounts.json", "GET", null).trim()
        if (body.isEmpty() || body == "null") return emptyList()
        val o = JSONObject(body)
        return o.keys().asSequence().map { k ->
            val a = o.optJSONObject(k)
            Account(k, a?.optString("email").orEmpty(), a?.optString("name").orEmpty())
        }.sortedBy { it.name.lowercase() }.toList()
    }

    /** Catat akun yang sedang login (nama dan email). Aman dipanggil tiap app dibuka. */
    fun touchAccount() {
        val ctx = FirebaseAuth.appContext() ?: return
        val email = FirebaseAuth.current(ctx)?.email?.takeIf { it.isNotBlank() } ?: return
        val name = ProfileStore.googleName(ctx) ?: email.substringBefore('@')
        saveAccount(email, name)
    }

    /** Dipanggil user sendiri setelah login. Menulis ke akunnya sendiri saja. */
    fun saveAccount(email: String, name: String) {
        val me = FirebaseAuth.cachedUid() ?: return
        val j = JSONObject().put("email", email).put("name", name).put("ts", System.currentTimeMillis())
        ChatRepo.request("$DB/accounts/$me.json", "PUT", j.toString())
    }
}
