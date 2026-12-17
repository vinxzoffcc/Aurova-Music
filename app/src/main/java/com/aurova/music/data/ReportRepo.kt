package com.aurova.music.data

import org.json.JSONObject

/** Laporan user masuk ke database. Hanya owner yang bisa baca, ubah, dan hapus. */
object ReportRepo {
    private const val DB = ChatRepo.DB

    /** Simpan laporan. Harus sudah login (aturan database). */
    fun submit(category: String, text: String, info: String) {
        val j = JSONObject()
            .put("cat", category.take(30))
            .put("text", text.take(2000))
            .put("info", info.take(400))
            .put("by", FirebaseAuth.cachedUid() ?: "")
            .put("status", "baru")
            .put("ts", System.currentTimeMillis())
        ChatRepo.request("$DB/reports.json", "POST", j.toString())
    }

    /** Laporan terbaru, paling baru di depan. */
    fun recent(limit: Int = 30): List<Pair<String, JSONObject>> {
        val body = ChatRepo.request("$DB/reports.json?orderBy=%22ts%22&limitToLast=$limit", "GET", null).trim()
        if (body.isEmpty() || body == "null") return emptyList()
        val o = JSONObject(body)
        return o.keys().asSequence().map { it to o.getJSONObject(it) }.sortedByDescending { it.second.optLong("ts") }.toList()
    }

    fun markDone(id: String) {
        ChatRepo.request("$DB/reports/$id/status.json", "PUT", "\"selesai\"")
        AdminRepo.log("laporan selesai", id)
    }

    fun delete(id: String) {
        ChatRepo.request("$DB/reports/$id.json", "DELETE", null)
        AdminRepo.log("hapus laporan", id)
    }
}
