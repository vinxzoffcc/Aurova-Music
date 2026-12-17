package com.aurova.music.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Konfigurasi yang diatur owner dari panel: saklar fitur, pengumuman, owner, dan gelar.
 * Dibaca saat app dibuka (refresh). Blocking, panggil dari thread IO.
 */
object AppConfig {
    data class Announcement(val id: String, val title: String, val body: String)

    private val _flags = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val flags: StateFlow<Map<String, Boolean>> = _flags.asStateFlow()

    private val _announcement = MutableStateFlow<Announcement?>(null)
    val announcement: StateFlow<Announcement?> = _announcement.asStateFlow()

    private val _ownerUid = MutableStateFlow<String?>(null)
    val ownerUid: StateFlow<String?> = _ownerUid.asStateFlow()

    private val _badges = MutableStateFlow<List<String>>(emptyList())
    val badges: StateFlow<List<String>> = _badges.asStateFlow()

    /** Fitur nyala kalau belum diatur. */
    fun enabled(key: String): Boolean = _flags.value[key] ?: true

    fun refresh() {
        runCatching { AdminRepo.touchAccount() }
        val me = FirebaseAuth.cachedUid()
        runCatching {
            val body = ChatRepo.request("${ChatRepo.DB}/config/features.json", "GET", null).trim()
            _flags.value = if (body.isEmpty() || body == "null") emptyMap() else {
                val o = JSONObject(body)
                o.keys().asSequence().associateWith { o.optBoolean(it, true) }
            }
        }
        runCatching {
            val owner = ChatRepo.request("${ChatRepo.DB}/owner.json", "GET", null).trim().trim('"')
            _ownerUid.value = owner.takeIf { it.isNotEmpty() && it != "null" }
        }
        runCatching {
            val body = ChatRepo.request("${ChatRepo.DB}/announcements.json?orderBy=%22ts%22&limitToLast=1", "GET", null).trim()
            _announcement.value = if (body.isEmpty() || body == "null") null else {
                val o = JSONObject(body)
                val k = o.keys().next()
                val a = o.getJSONObject(k)
                if (a.optBoolean("active", true)) Announcement(k, a.optString("title"), a.optString("body")) else null
            }
        }
        runCatching {
            if (me != null) {
                _banned.value = ChatRepo.request("${ChatRepo.DB}/banned/$me.json", "GET", null).trim() == "true"
            }
        }
        runCatching {
            if (me != null) {
                val body = ChatRepo.request("${ChatRepo.DB}/badges/$me.json", "GET", null).trim()
                _badges.value = if (body.isEmpty() || body == "null") emptyList() else {
                    val o = JSONObject(body)
                    o.keys().asSequence().map { o.optString(it) }.filter { it.isNotBlank() }.toList()
                }
            }
        }
    }

    fun isOwner(uid: String?): Boolean = uid != null && uid == _ownerUid.value

    private val _banned = MutableStateFlow(false)
    val banned: StateFlow<Boolean> = _banned.asStateFlow()

    /** Akun ini sedang diblokir dari chat. */
    fun isBanned(): Boolean = _banned.value
}
