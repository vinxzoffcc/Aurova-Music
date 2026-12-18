package com.aurova.music.ui.collection

import com.aurova.music.ui.components.glassCard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.aurova.music.data.LocalPlaylists
import com.aurova.music.data.PlaylistShare
import com.aurova.music.playback.LocalPlayerConnection
import com.aurova.music.ui.components.LocalMenus
import com.aurova.music.ui.components.Artwork
import com.aurova.music.ui.components.MenuAction
import com.aurova.music.ui.components.MenuSpec
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.components.menuButton
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.aurova.music.ui.theme.trd
import com.enes.innertube.models.SongItem
import kotlinx.coroutines.delay

/**
 * A playlist kept on this phone. Layout follows the Auvalys playlist page: a cover collage
 * with the title over it, Play / Shuffle, a sort chip, and a ⋯ menu per song.
 */
@Composable
fun LocalPlaylistScreen(id: String, onBack: () -> Unit) {
    val c = AppTheme.colors
    val all by LocalPlaylists.all.collectAsStateWithLifecycle()
    val conn = LocalPlayerConnection.current
    val menus = LocalMenus.current
    val pl = all.firstOrNull { it.id == id }
    var adding by remember { mutableStateOf(false) }
    var coverSheet by remember { mutableStateOf(false) }
    // Sort is remembered per playlist: 0 = your order, 1 = title, 2 = artist.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val sortPrefs = remember { ctx.getSharedPreferences("local_playlist_sort", android.content.Context.MODE_PRIVATE) }
    var sort by remember(id) { mutableIntStateOf(runCatching { sortPrefs.getInt(id, 0) }.getOrDefault(0)) }
    fun setSort(i: Int) {
        sort = i
        runCatching { sortPrefs.edit().putInt(id, i).apply() }
    }
    var query by remember { mutableStateOf("") }    // search inside the "Add songs" dialog
    // Custom cover picked from the gallery, remembered per playlist.
    val coverPrefs = remember { ctx.getSharedPreferences("local_playlist_cover", android.content.Context.MODE_PRIVATE) }
    var cover by remember(id) { mutableStateOf(runCatching { coverPrefs.getString(id, null) }.getOrNull()) }
    val pickCover = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            runCatching { coverPrefs.edit().putString(id, uri.toString()).apply() }
            cover = uri.toString()
        }
    }

    if (pl == null) {
        Column(Modifier.fillMaxSize().background(c.background).padding(20.dp)) {
            Text(tr("This playlist is gone.", "Playlist ini sudah hilang."), style = AppTheme.type.body, color = c.secondaryLabel)
        }
        return
    }

    val songs: List<SongItem> = when (sort) {
        1 -> pl.songs.sortedBy { it.title.lowercase() }
        2 -> pl.songs.sortedBy { it.artists.lowercase() }
        else -> pl.songs
    }

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().verticalScroll(rememberScrollState())) {
        // ---- cover collage with the title over it
        Box(Modifier.fillMaxWidth().height(300.dp)) {
            if (cover != null) Artwork(cover, Modifier.fillMaxSize(), corner = 0.dp)
            else Collage(pl.songs.map { it.thumbnailUrl }, Modifier.fillMaxSize())
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(colorStops = arrayOf(0.5f to Color.Transparent, 1f to c.background)))) {}
            Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 20.dp, bottom = 14.dp)) {
                Text(pl.name, style = AppTheme.type.title1, color = c.label, maxLines = 2)
                Spacer(Modifier.height(4.dp))
                Text(
                    trd("${songs.size} songs", "${songs.size} lagu") + " · " + tr("Saved on this phone", "Disimpan di perangkat ini"),
                    style = AppTheme.type.footnote, color = c.secondaryLabel,
                )
            }
            // Back and ⋯ buttons float over the top of the cover.
            Box(
                Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 14.dp).size(42.dp)
                    .clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)).bounceClick(0.88f, onBack),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Kembali"), tint = Color.White, modifier = Modifier.size(22.dp)) }
            Box(
                Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 14.dp).size(40.dp)
                    .clip(CircleShape).background(Color.Black.copy(alpha = 0.55f))
                    .menuButton(Offset(0f, 40f)) {
                        MenuSpec(
                            title = pl.name,
                            subtitle = trd("${pl.songs.size} songs", "${pl.songs.size} lagu"),
                            artworkUrl = pl.songs.firstOrNull()?.thumbnailUrl,
                            groups = listOf(
                                listOf(
                                    MenuAction(tr("Add songs", "Tambah lagu"), Icons.Rounded.Add) { adding = true },
                                    MenuAction(tr("Download all", "Unduh semua"), Icons.Rounded.Download) { conn?.downloads?.download(pl.songs) },
                                    MenuAction(tr("Change cover", "Ubah sampul"), Icons.Rounded.Image) {
                                        pickCover.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    MenuAction(tr("Share", "Bagikan"), Icons.Rounded.Share) {
                                        conn?.share(pl.name, PlaylistShare.url(pl.name, pl.songs))
                                    },
                                ),
                            ),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.MoreHoriz, tr("More", "Lainnya"), tint = Color.White, modifier = Modifier.size(22.dp)) }
            // Pencil: change or remove the cover.
            Box(
                Modifier.align(Alignment.TopEnd).padding(end = 66.dp, top = 14.dp).size(40.dp)
                    .clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)).bounceClick(0.88f) { coverSheet = true },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Edit, trd("Cover", "Sampul"), tint = Color.White, modifier = Modifier.size(20.dp)) }
        }

        // ---- Play / Shuffle
        Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.weight(1f).bounceClick(0.95f) { conn?.play(songs) }.clip(RoundedCornerShape(1000.dp)).background(c.label).padding(vertical = 13.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = c.background, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Play", "Putar"), style = AppTheme.type.subhead, color = c.background)
            }
            Row(
                Modifier.weight(1f).bounceClick(0.95f) { conn?.play(songs, shuffle = true) }.clip(RoundedCornerShape(1000.dp)).background(c.fill).padding(vertical = 13.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Shuffle, null, tint = c.label, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Shuffle", "Acak"), style = AppTheme.type.subhead, color = c.label)
            }
        }
        // ---- sort chip: tap opens a menu to pick the order
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 14.dp).clip(RoundedCornerShape(1000.dp)).background(c.fill)
                .menuButton(Offset(0f, 40f)) {
                    fun pick(i: Int, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector) =
                        MenuAction(label, if (sort == i) Icons.Rounded.Check else icon) { setSort(i) }
                    MenuSpec(
                        title = tr("Sort by", "Urutkan"),
                        groups = listOf(listOf(
                            pick(0, tr("Your order", "Susunan kamu"), Icons.Rounded.MusicNote),
                            pick(1, tr("Title", "Judul"), Icons.Rounded.MusicNote),
                            pick(2, tr("Artist", "Artis"), Icons.Rounded.MusicNote),
                        )),
                    )
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                when (sort) {
                    1 -> tr("Title", "Judul")
                    2 -> tr("Artist", "Artis")
                    else -> tr("Your order", "Susunan kamu")
                },
                style = AppTheme.type.subhead, color = c.label,
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ExpandMore, null, tint = c.label, modifier = Modifier.size(18.dp))
        }

        if (songs.isEmpty()) {
            Text(
                tr("No songs yet. Add some from your recent or favourite songs.", "Belum ada lagu. Tambah dari lagu terbaru atau favorit kamu."),
                style = AppTheme.type.body, color = c.secondaryLabel,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        // ---- song rows
        songs.forEachIndexed { i, s ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clickable { conn?.play(songs, startIndex = i) }, verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).glassCard(10.dp)) {
                        s.thumbnailUrl?.let { AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, style = AppTheme.type.headline, color = c.label, maxLines = 1)
                        Text(s.artists, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1)
                    }
                }
                Box(
                    Modifier.size(40.dp).menuButton(Offset(0f, 30f)) {
                        menus?.song(
                            s,
                            extra = listOf(
                                MenuAction(tr("Remove from playlist", "Keluarkan dari playlist"), Icons.Rounded.Delete, destructive = true) {
                                    LocalPlaylists.remove(pl.id, s.id)
                                },
                            ),
                        )
                    },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.MoreHoriz, tr("More", "Lainnya"), tint = c.secondaryLabel, modifier = Modifier.size(22.dp)) }
            }
        }
        Spacer(Modifier.height(120.dp))
    }

    // Sampul playlist: pilih foto atau hapus sampul (kembali ke gabungan sampul lagu).
    if (coverSheet) {
        Dialog(onDismissRequest = { coverSheet = false }) {
            Column(Modifier.fillMaxWidth().glassCard(24.dp, solid = true).padding(vertical = 8.dp)) {
                Text(trd("Playlist cover", "Sampul playlist"), style = AppTheme.type.headline, color = c.label, modifier = Modifier.padding(16.dp))
                CoverAction(trd("Choose photo", "Pilih foto")) {
                    coverSheet = false
                    pickCover.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                CoverAction(trd("Remove cover", "Hapus sampul")) {
                    coverSheet = false
                    runCatching { coverPrefs.edit().remove(id).apply() }
                    cover = null
                }
            }
        }
    }

    if (adding && conn != null) {
        val recents by conn.library.recents.collectAsStateWithLifecycle()
        val favorites by conn.library.favorites.collectAsStateWithLifecycle()
        val inList = remember { pl.songs.map { it.id }.toSet() }
        var addedNow by remember { mutableStateOf(setOf<String>()) }
        val candidates: List<SongItem> = (favorites + recents).distinctBy { it.id }.filterNot { it.id in inList }
        // Search runs on YouTube Music (same search as the Search tab), after a short pause while typing.
        var results by remember { mutableStateOf<List<SongItem>?>(null) }
        LaunchedEffect(query) {
            results = null
            if (query.isBlank()) return@LaunchedEffect
            delay(350)
            results = runCatching { conn.searchSongList(query.trim()) }.getOrNull().orEmpty().filterNot { it.id in inList }
        }
        val shown = if (query.isBlank()) candidates else results.orEmpty()
        Dialog(onDismissRequest = { adding = false; query = "" }) {
            Column(Modifier.glassCard(28.dp).padding(20.dp)) {
                Text(tr("Add songs", "Tambah lagu"), style = AppTheme.type.title3, color = c.label)
                if (addedNow.isNotEmpty()) Text(trd("${addedNow.size} added", "${addedNow.size} lagu ditambahkan"), style = AppTheme.type.footnote, color = c.secondaryLabel)
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("Search YouTube Music, or tap a song you played or liked.", "Cari di YouTube Music, atau tap lagu yang pernah kamu putar atau sukai."),
                    style = AppTheme.type.footnote, color = c.secondaryLabel,
                )
                Spacer(Modifier.height(12.dp))
                // Search field: filters the list below by title or artist.
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(1000.dp)).background(c.fill).padding(horizontal = 16.dp, vertical = 11.dp)) {
                    if (query.isEmpty()) Text(tr("Search songs", "Cari lagu"), style = AppTheme.type.body, color = c.secondaryLabel)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = AppTheme.type.body.copy(color = c.label),
                        cursorBrush = SolidColor(c.label),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (query.isBlank() && candidates.isEmpty()) {
                    Text(tr("Play a few songs first, they show up here.", "Putar beberapa lagu dulu, nanti muncul di sini."), style = AppTheme.type.body, color = c.secondaryLabel, modifier = Modifier.padding(vertical = 8.dp))
                } else if (query.isNotBlank() && results == null) {
                    Text(tr("Searching…", "Mencari…"), style = AppTheme.type.body, color = c.secondaryLabel, modifier = Modifier.padding(vertical = 8.dp))
                } else if (shown.isEmpty()) {
                    Text(tr("No match.", "Tidak ada yang cocok."), style = AppTheme.type.body, color = c.secondaryLabel, modifier = Modifier.padding(vertical = 8.dp))
                }
                Column(Modifier.height(340.dp).verticalScroll(rememberScrollState())) {
                    shown.take(60).forEach { s ->
                        Row(
                            Modifier.fillMaxWidth().bounceClick(0.97f) { LocalPlaylists.add(pl.id, listOf(s)); addedNow = addedNow + s.id }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(44.dp).glassCard(8.dp)) {
                                s.thumbnailUrl?.let { AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.title, style = AppTheme.type.headline, color = c.label, maxLines = 1)
                                Text(s.artists, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1)
                            }
                            if (s.id in addedNow) Icon(Icons.Rounded.Check, trd("Added", "Sudah ditambahkan"), tint = c.label, modifier = Modifier.size(20.dp))
                            else Icon(Icons.Rounded.Add, tr("Add", "Tambah"), tint = c.label, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier.fillMaxWidth().bounceClick(0.95f) { adding = false; query = "" }.clip(RoundedCornerShape(1000.dp)).background(c.label).padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(tr("Done", "Selesai"), style = AppTheme.type.subhead, color = c.background)
                }
            }
        }
    }
}

/** 2x2 grid of the first four covers; a single icon when the playlist is empty. */
@Composable
private fun Collage(urls: List<String?>, modifier: Modifier) {
    val c = AppTheme.colors
    val tiles = urls.filterNotNull().take(4)
    if (tiles.isEmpty()) {
        Box(modifier.background(c.elevated), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = c.secondaryLabel, modifier = Modifier.size(56.dp))
        }
        return
    }
    Column(modifier) {
        Row(Modifier.weight(1f)) {
            CollageTile(tiles.getOrNull(0), Modifier.weight(1f))
            CollageTile(tiles.getOrNull(1), Modifier.weight(1f))
        }
        Row(Modifier.weight(1f)) {
            CollageTile(tiles.getOrNull(2), Modifier.weight(1f))
            CollageTile(tiles.getOrNull(3), Modifier.weight(1f))
        }
    }
}

@Composable
private fun CollageTile(url: String?, modifier: Modifier) {
    Box(modifier.background(AppTheme.colors.elevated)) {
        if (url != null) AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun CoverAction(label: String, onClick: () -> Unit) {
    val c = AppTheme.colors
    Box(Modifier.fillMaxWidth().bounceClick(0.97f, onClick).padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(label, style = AppTheme.type.body, color = c.label)
    }
}
