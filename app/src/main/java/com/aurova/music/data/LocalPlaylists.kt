package com.aurova.music.data

import android.content.Context
import com.enes.innertube.models.SongItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Playlists kept on this phone. They need no account and work offline. */
object LocalPlaylists {
    @Serializable
    data class Playlist(val id: String, val name: String, val songs: List<SongItem>)

    private val ser: KSerializer<List<Playlist>> = ListSerializer(Playlist.serializer())
    private val json = Json { ignoreUnknownKeys = true }
    private var prefs: android.content.SharedPreferences? = null
    private val _all = MutableStateFlow<List<Playlist>>(emptyList())
    val all: StateFlow<List<Playlist>> = _all.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences("local_playlists", Context.MODE_PRIVATE)
        _all.value = runCatching {
            json.decodeFromString(ser, prefs?.getString("data", null) ?: "[]")
        }.getOrDefault(emptyList())
    }

    fun get(id: String): Playlist? = _all.value.firstOrNull { it.id == id }

    fun create(name: String, songs: List<SongItem>): String {
        val id = System.currentTimeMillis().toString()
        save(_all.value + Playlist(id, name.ifBlank { "Playlist" }, songs.distinctBy { it.id }))
        return id
    }

    fun add(id: String, songs: List<SongItem>) = edit(id) { p -> p.copy(songs = (p.songs + songs).distinctBy { it.id }) }

    fun remove(id: String, songId: String) = edit(id) { p -> p.copy(songs = p.songs.filterNot { it.id == songId }) }

    fun rename(id: String, name: String) = edit(id) { p -> p.copy(name = name.ifBlank { p.name }) }

    fun delete(id: String) = save(_all.value.filterNot { it.id == id })

    private fun edit(id: String, f: (Playlist) -> Playlist) {
        save(_all.value.map { if (it.id == id) f(it) else it })
    }

    private fun save(list: List<Playlist>) {
        _all.value = list
        runCatching { prefs?.edit()?.putString("data", json.encodeToString(ser, list))?.apply() }
    }
}
