package com.aurova.music.ui.library

import androidx.compose.ui.draw.shadow
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.aurova.music.ui.components.isLandscape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MicExternalOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aurova.music.data.MusicRepository
import com.aurova.music.playback.LocalPlayerConnection
import com.aurova.music.ui.components.CollectionCard
import com.aurova.music.ui.components.EmptyState
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.LargeTitle
import com.aurova.music.ui.components.LoadingBox
import com.aurova.music.ui.components.LocalBottomInset
import com.aurova.music.ui.components.LocalNavActions
import com.aurova.music.ui.components.PlayShuffleButtons
import com.aurova.music.ui.components.SectionHeader
import com.aurova.music.ui.components.SongCard
import com.aurova.music.ui.components.SongRow
import com.aurova.music.ui.home.AccountButton
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.components.ScreenScaffold
import com.aurova.music.ui.components.appear
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import com.aurova.music.ui.components.LocalOverlay
import com.aurova.music.ui.components.MenuAction
import com.aurova.music.ui.components.PromptSpec
import com.aurova.music.ui.components.bounceClick
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.enes.innertube.models.CollectionItem
import com.enes.innertube.models.CollectionType
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.aurova.music.ui.components.LocalMenus
import com.aurova.music.ui.components.Artwork
import com.aurova.music.ui.components.pressMenu
import com.aurova.music.ui.components.FilterChips
import com.aurova.music.ui.components.CollectionRow
import com.aurova.music.ui.components.GlassGroup
import com.aurova.music.ui.components.GlassGroupRow
import com.aurova.music.ui.components.SongShelf
import com.enes.innertube.models.SongItem
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.ArrowCircleDown
import com.aurova.music.ui.glass.glassChip
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Insights
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.aurova.music.ui.theme.tr
import com.aurova.music.ui.theme.trd

/** Library list kinds backed by YouTube Music (signed in). */
enum class LibraryKind(val route: String, val browseId: String) {
    Playlists("playlists", "FEmusic_liked_playlists"),
    Albums("albums", "FEmusic_liked_albums"),
    Artists("artists", "FEmusic_library_corpus_track_artists");

        fun title(): String = when (this) {
        Playlists -> tr("Playlists", "Çalma Listeleri")
        Albums -> tr("Albums", "Albümler")
        Artists -> tr("Artists", "Sanatçılar")
    }
}

@Composable
fun LibraryScreen(onOpenList: (String) -> Unit, onOpenLibrary: (String) -> Unit) {
    val connection = LocalPlayerConnection.current ?: return
    val nav = LocalNavActions.current
    val c = AppTheme.colors
    val recents by connection.library.recents.collectAsStateWithLifecycle()
    val favorites by connection.library.favorites.collectAsStateWithLifecycle()
    val loggedIn by connection.auth.isLoggedIn.collectAsStateWithLifecycle()
    val downloadMap by connection.downloads.downloads.collectAsStateWithLifecycle()
    val autoIds by connection.downloads.autoIds.collectAsStateWithLifecycle()
    // Everything with the downloaded badge, whether you or the Offline Mix downloaded it.
    val downloaded = downloadMap.values.filter { it.isDone }.map { it.song }
    val cachedSongs by connection.playCache.cached.collectAsStateWithLifecycle()
    val offlineMix = (downloadMap.values.filter { it.isDone && it.song.id in autoIds }.map { it.song } +
        cachedSongs.filter { downloadMap[it.id]?.isDone != true }).distinctBy { it.id }
    val smartOn by connection.settings.smartDownloads.collectAsStateWithLifecycle()
    val mixPlan by connection.smart.mix.collectAsStateWithLifecycle()
    val play: (List<SongItem>, Int) -> Unit = { songs, i -> connection.play(songs, i) }
    val listening by connection.library.listening.collectAsStateWithLifecycle()
    val replayArt = remember(listening) {
        listening.entries.maxByOrNull { it.key }?.value.orEmpty().entries.sortedByDescending { it.value }
            .mapNotNull { connection.library.songFor(it.key)?.thumbnailUrl }.distinct().take(4)
    }

    val localLists by com.aurova.music.data.LocalPlaylists.all.collectAsStateWithLifecycle()
    var myLists by remember { mutableStateOf(emptyList<CollectionItem>()) }
    androidx.compose.runtime.LaunchedEffect(loggedIn) {
        myLists = if (loggedIn) connection.myPlaylists().filter { it.type == com.enes.innertube.models.CollectionType.PLAYLIST } else emptyList()
    }

    // Pinned cards: real artwork collages, like Apple Music's pinned items.
    val pins = buildList {
        add(PinCard(tr("Favorite Songs", "Favori Şarkılar"), songCount(favorites.size), favorites.art(), Icons.Rounded.Star, PinRed) { onOpenList("favorites") })
        add(PinCard(tr("Recently Played", "Son Çalınanlar"), songCount(recents.size), recents.art(), Icons.Rounded.History, PinBlue) { onOpenList("recents") })
        add(PinCard(tr("Replay", "Replay"), tr("Your month in music", "Aylık müzik özeti"), replayArt, Icons.Rounded.Insights, PinOrange) { onOpenList("replay") })
        if (loggedIn) add(PinCard(tr("Liked Songs", "Beğenilen Şarkılar"), tr("Your likes", "Yang kamu suka"), emptyList(), Icons.Rounded.Favorite, PinPink) { nav.openCollection("VLLM") })
        add(PinCard(tr("Downloaded", "İndirilenler"), songCount(downloaded.size), downloaded.art(), Icons.Rounded.DownloadDone, PinGreen, offline = true) { onOpenList("downloads") })
    }

    val overlay = LocalOverlay.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var plusMenu by remember { mutableStateOf(false) }
    fun startPlaylist() = overlay.prompt(
        PromptSpec(
            title = tr("New Playlist", "Mulai playlist"),
            message = tr("It\u2019s created in your library.", "Dibuat di pustaka kamu."),
            placeholder = tr("Playlist Name", "Nama playlist"),
            confirm = tr("Create", "Buat"),
            onConfirm = { name -> connection.createPlaylist(name, emptyList()) { id -> nav.openCollection("VL$id") } },
        )
    )
    fun importPlaylist() = overlay.prompt(
        PromptSpec(
            title = tr("Import a playlist", "Bawa playlist"),
            message = tr("Paste a playlist link. It is saved to your library.", "Tempel link playlist. Playlist-nya disimpan ke pustaka kamu."),
            placeholder = "https://\u2026/playlist?list=\u2026",
            confirm = tr("Import", "Bawa"),
            onConfirm = { link ->
                val id = Regex("list=([A-Za-z0-9_-]+)").find(link)?.groupValues?.get(1) ?: link.trim().takeIf { it.length > 12 && !it.contains(' ') }
                if (id == null) android.widget.Toast.makeText(context, tr("That doesn\u2019t look like a playlist link", "Itu bukan link playlist"), android.widget.Toast.LENGTH_SHORT).show()
                else {
                    connection.savePlaylist(id.removePrefix("VL"), save = true)
                    android.widget.Toast.makeText(context, tr("Playlist saved to your library", "Playlist disimpan ke pustaka"), android.widget.Toast.LENGTH_SHORT).show()
                }
            },
        )
    )
    var spotifyPick by remember { mutableStateOf(false) }
    if (spotifyPick) com.aurova.music.ui.account.SpotifyPicker({ spotifyPick = false }) { id -> nav.openCollection("VL$id") }
    fun importFromLink() = overlay.prompt(
        PromptSpec(
            title = tr("Import from Spotify", "Impor dari Spotify"),
            message = tr("Paste the link of a public Spotify playlist or album. The songs are matched and saved as a new playlist.", "Tempel link playlist atau album Spotify yang publik. Lagunya dicocokkan lalu disimpan jadi playlist baru."),
            placeholder = "https://open.spotify.com/playlist/\u2026",
            confirm = tr("Import", "Bawa"),
            onConfirm = { link ->
                if (!com.aurova.music.data.SpotifyImport.isSpotify(link))
                    android.widget.Toast.makeText(context, tr("That isn\u2019t a Spotify playlist link", "Itu bukan link playlist Spotify"), android.widget.Toast.LENGTH_SHORT).show()
                else connection.importSpotify(link) { id -> nav.openCollection("VL$id") }
            },
        )
    )
    fun importFromSpotify() { if (com.aurova.music.data.SpotifyAuth.available && com.aurova.music.data.SpotifyAuth.connected(context)) spotifyPick = true else importFromLink() }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.aurova.music.ui.navigation.PendingNav.spotifyImport.collect { go ->
            if (go) { com.aurova.music.ui.navigation.PendingNav.spotifyImport.value = false; importFromSpotify() }
        }
    }
    var filter by rememberSaveable { mutableStateOf(LibFilter.All) }
    val progress by connection.importProgress.collectAsStateWithLifecycle()
    val smart = com.aurova.music.data.SmartPlaylists.all(connection.library, downloadMap).filter { it.songs.isNotEmpty() }
    val quick = buildList {
        if (loggedIn) {
            add(QuickAction(Icons.AutoMirrored.Rounded.QueueMusic, tr("Playlists", "Playlist")) { onOpenLibrary(LibraryKind.Playlists.route) })
            add(QuickAction(Icons.Rounded.MicExternalOn, tr("Artists", "Artis")) { onOpenLibrary(LibraryKind.Artists.route) })
            add(QuickAction(Icons.Rounded.Album, tr("Albums", "Album")) { onOpenLibrary(LibraryKind.Albums.route) })
        }
    }
    Box(Modifier.fillMaxSize()) {
    ScreenScaffold(tr("Library", "Pustaka"), trailing = {
        Box {
            Box(
                Modifier.size(44.dp).bounceClick(0.88f) { plusMenu = true }.glassChip(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Add, tr("New", "Baru"), tint = c.label, modifier = Modifier.size(24.dp)) }
            androidx.compose.material3.DropdownMenu(expanded = plusMenu, onDismissRequest = { plusMenu = false }) {
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(tr("Start a playlist", "Mulai playlist"), style = AppTheme.type.body, color = c.label) },
                    trailingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, tint = c.label) },
                    onClick = { plusMenu = false; startPlaylist() },
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(tr("Import a playlist", "Bawa playlist"), style = AppTheme.type.body, color = c.label) },
                    trailingIcon = { Icon(Icons.Rounded.FileDownload, null, tint = c.label) },
                    onClick = { plusMenu = false; importPlaylist() },
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(tr("Import from Spotify", "Impor dari Spotify"), style = AppTheme.type.body, color = c.label) },
                    trailingIcon = { Icon(Icons.Rounded.LibraryMusic, null, tint = c.label) },
                    onClick = { plusMenu = false; importFromSpotify() },
                )
            }
        }
    }) {
        // Summary: three glass tiles with your counts.
        item(key = "stats") {
            LibraryStats(
                listOf(
                    tr("Favorites", "Favorit") to favorites.size,
                    tr("Playlists", "Playlist") to (localLists.size + myLists.size),
                    tr("Downloaded", "Diunduh") to downloaded.size,
                ),
                Modifier.appear(0),
            )
        }
        // Quick actions: a scrolling strip of glass pills.
        item(key = "quick") {
            androidx.compose.foundation.lazy.LazyRow(
                Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp).appear(0),
                contentPadding = PaddingValues(horizontal = Gutter),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(quick) { q ->
                    Row(
                        Modifier.bounceClick(0.92f, q.onClick).glassChip(Color.White.copy(alpha = 0.10f)).padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(q.icon, null, tint = c.label, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(q.label, style = AppTheme.type.subhead.copy(fontWeight = FontWeight.SemiBold), color = c.label, maxLines = 1)
                    }
                }
            }
        }
        item(key = "filters") {
            FilterChips(LibFilter.entries, filter, { it.label }, { filter = it }, Modifier.padding(bottom = 6.dp).appear(1))
        }

        // Your collections: glass rows with a fanned stack of covers.
        if (filter == LibFilter.All || filter == LibFilter.Collections || filter == LibFilter.Offline) {
            val shownPins = pins.filter { filter != LibFilter.Offline || it.offline }
            item(key = "pins") {
                Column(Modifier.padding(top = 8.dp).appear(2)) {
                    shownPins.forEach { pin -> PinRow(pin) }
                    if (filter != LibFilter.Offline) localLists.forEach { pl ->
                        PinRow(PinCard(pl.name, trd("${pl.songs.size} songs", "${pl.songs.size} lagu"), pl.songs.mapNotNull { it.thumbnailUrl }.take(4), Icons.AutoMirrored.Rounded.QueueMusic, PinPurple) { nav.openCollection("VLlocal:${pl.id}") })
                    }
                    if (filter != LibFilter.Offline) myLists.forEach { pl ->
                        PinRow(PinCard(pl.title, pl.subtitle ?: tr("Playlist", "Playlist"), listOfNotNull(pl.thumbnailUrl), Icons.AutoMirrored.Rounded.QueueMusic, PinPurple) { nav.openCollection(pl.browseId) })
                    }
                }
            }
        }

        // Smart collections: a horizontal strip of tiles in different shapes.
        if ((filter == LibFilter.All || filter == LibFilter.Smart) && smart.isNotEmpty()) {
            item(key = "smart") {
                Column(Modifier.appear(3)) {
                    SectionHeader(tr("Smart collections", "Koleksi pintar"))
                    androidx.compose.foundation.lazy.LazyRow(
                        Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = Gutter),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        itemsIndexed(smart) { i, sp -> SmartTile(i, sp.title, sp.songs.size, sp.songs.art(), smartGradient(sp.id)) { onOpenList(sp.id) } }
                    }
                }
            }
        }
        if (filter == LibFilter.Smart && smart.isEmpty()) {
            item(key = "smart-empty") {
                EmptyState(
                    Icons.Rounded.AutoAwesome,
                    tr("Nothing here yet", "Belum ada apa-apa"),
                    tr("Play a few songs and your smart collections fill themselves.", "Putar beberapa lagu, koleksi pintar akan terisi sendiri."),
                )
            }
        }

        if (!loggedIn) {
            item {
                Text(
                    tr("Sign in with Google to see your playlists, albums, artists and liked songs.", "Masuk dengan Google untuk melihat playlist, album, artis, dan lagu yang kamu suka."),
                    style = AppTheme.type.footnote,
                    color = c.secondaryLabel,
                    modifier = Modifier
                        .clickable(onClick = nav.openAccount)
                        .padding(horizontal = Gutter + 4.dp, vertical = 12.dp),
                )
            }
        }

        if (filter == LibFilter.All || filter == LibFilter.Collections) {
            if (recents.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Rounded.LibraryMusic,
                        tr("Nothing played yet", "Belum ada yang diputar"),
                        tr("Songs you play and favorite will show up here.", "Lagu yang kamu putar dan favoritkan akan muncul di sini."),
                    )
                }
            } else {
                item(key = "recent-shelf") {
                    Box(Modifier.appear(4)) {
                        SongShelf(tr("Recently Played", "Terakhir diputar"), recents.take(15), play, onHeaderClick = { onOpenList("recents") })
                    }
                }
            }
        }
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = progress != null,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = androidx.compose.animation.slideInVertically(androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 380f)) { it } + fadeIn(),
        exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut(),
    ) {
        val last = remember { mutableStateOf<com.aurova.music.playback.PlayerConnection.ImportProgress?>(null) }
        progress?.let { last.value = it }
        last.value?.let { ImportCard(it) { connection.dismissImportProgress() } }
    }
    }
}

private enum class LibFilter(private val en: String, private val id: String) {
    All("All", "Semua"), Collections("Collections", "Koleksi"), Smart("Smart", "Pintar"), Offline("Offline", "Unduhan");
    val label get() = tr(en, id)
}

/** Three glass tiles that summarize the library. */
@Composable
private fun LibraryStats(stats: List<Pair<String, Int>>, modifier: Modifier = Modifier) {
    val c = AppTheme.colors
    Row(
        modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        stats.forEach { (label, n) ->
            Column(
                Modifier.weight(1f).glassChip(Color.White.copy(alpha = 0.10f)).padding(vertical = 14.dp, horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("$n", style = AppTheme.type.title2.copy(fontWeight = FontWeight.Bold), color = c.label, maxLines = 1)
                Text(label, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1)
            }
        }
    }
}

private class QuickAction(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/** A collection row: a fanned stack of covers on a tinted glass card. */
@Composable
private fun PinRow(pin: PinCard) {
    val c = AppTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Row(
        Modifier
            .padding(horizontal = Gutter, vertical = 5.dp)
            .fillMaxWidth()
            .bounceClick(0.97f, pin.onClick)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(pin.gradient[0].copy(alpha = 0.26f), Color.White.copy(alpha = 0.05f))))
            .border(0.5.dp, Color.White.copy(alpha = 0.14f), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StackedCovers(pin.art, pin.icon, pin.gradient)
        Spacer(Modifier.size(16.dp))
        Column(Modifier.weight(1f)) {
            Text(pin.title, style = AppTheme.type.headline, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(pin.subtitle, style = AppTheme.type.subhead, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = c.tertiaryLabel, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun StackedCovers(art: List<String>, icon: ImageVector, gradient: List<Color>) {
    val c = AppTheme.colors
    Box(Modifier.width(80.dp).height(60.dp)) {
        val shown = art.take(3)
        if (shown.isEmpty()) {
            Box(
                Modifier.align(Alignment.CenterStart).size(60.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(gradient)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
        } else {
            for (i in shown.indices.reversed()) {
                val sz = (60 - i * 9).dp
                AsyncImage(
                    shown[i], null, contentScale = ContentScale.Crop,
                    modifier = Modifier.align(Alignment.CenterStart).offset(x = (i * 10).dp).size(sz)
                        .clip(RoundedCornerShape(14.dp)).background(c.elevated)
                        .border(1.dp, c.background.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                )
            }
        }
    }
}

/** A smart collection tile. The shape changes with the position (rounded, arch, wide). */
@Composable
private fun SmartTile(index: Int, title: String, count: Int, art: List<String>, gradient: List<Color>, onClick: () -> Unit) {
    val shape = when (index % 3) {
        0 -> RoundedCornerShape(38.dp)
        1 -> RoundedCornerShape(topStart = 80.dp, topEnd = 80.dp, bottomStart = 26.dp, bottomEnd = 26.dp)
        else -> RoundedCornerShape(topStart = 30.dp, topEnd = 66.dp, bottomStart = 66.dp, bottomEnd = 30.dp)
    }
    val h = when (index % 3) { 0 -> 190.dp; 1 -> 210.dp; else -> 170.dp }
    Box(
        Modifier.width(if (index % 3 == 2) 178.dp else 150.dp).height(h)
            .bounceClick(0.95f, onClick).clip(shape).background(Brush.linearGradient(gradient)),
    ) {
        if (art.isNotEmpty()) {
            AsyncImage(art.first(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.30f })
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f))))
        Icon(
            Icons.Rounded.AutoAwesome, null, tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.align(if (index % 3 == 1) Alignment.TopCenter else Alignment.TopStart).padding(top = if (index % 3 == 1) 30.dp else 16.dp, start = if (index % 3 == 1) 0.dp else 18.dp).size(24.dp),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 18.dp, vertical = 18.dp)) {
            Text(title, style = AppTheme.type.subhead.copy(fontWeight = FontWeight.Bold, lineHeight = 17.sp), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(songCount(count), style = AppTheme.type.caption, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
        }
    }
}

/** Bottom card while a playlist import runs: determinate bar, counts, then a summary. */
@Composable
private fun ImportCard(p: com.aurova.music.playback.PlayerConnection.ImportProgress, onClose: () -> Unit) {
    val c = AppTheme.colors
    val shape = RoundedCornerShape(28.dp)
    val frac by androidx.compose.animation.core.animateFloatAsState(
        when {
            p.stage >= 2 -> 1f
            p.total > 0 -> p.done.toFloat() / p.total
            else -> 0f
        },
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 200f), label = "importBar",
    )
    androidx.compose.runtime.LaunchedEffect(p.stage) {
        if (p.stage == 3) { kotlinx.coroutines.delay(9000); onClose() }
    }
    val title = when (p.stage) {
        0 -> tr("Reading link\u2026", "Membaca tautan\u2026")
        1 -> trd("Matching ${p.done}/${p.total}", "Mencocokkan ${p.done}/${p.total}")
        2 -> tr("Saving playlist\u2026", "Menyimpan playlist\u2026")
        3 -> tr("Done", "Selesai")
        else -> tr("Import failed", "Impor gagal")
    }
    Column(
        Modifier
            .padding(horizontal = Gutter)
            .padding(bottom = LocalBottomInset.current + 6.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(c.elevated)
            .border(0.6.dp, Color.White.copy(alpha = 0.16f), shape)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = AppTheme.type.headline, color = c.label, maxLines = 1)
                if (p.name.isNotBlank()) Text(p.name, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (p.stage >= 3) Box(Modifier.size(32.dp).bounceClick(0.85f, onClose), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Cancel, null, tint = c.secondaryLabel, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.12f))) {
            Box(
                Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).fillMaxSize().clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(if (p.stage == 4) listOf(PinRed[0], PinRed[1]) else listOf(Color(0xFFFFB020), Color(0xFFFF5E62)))),
            )
        }
        Spacer(Modifier.height(10.dp))
        val detail = when (p.stage) {
            1 -> if (p.current.isBlank()) "" else p.current
            2 -> trd("${p.found} songs found", "${p.found} lagu ditemukan")
            3 -> trd("${p.found} of ${p.total} songs added to your new playlist", "${p.found} dari ${p.total} lagu masuk ke playlist barumu")
            4 -> p.message
            else -> p.message
        }
        if (detail.isNotBlank()) Text(detail, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (p.stage in 1..3) {
            Text(
                trd("Found ${p.found} \u00B7 Not found ${p.missing}", "Ketemu ${p.found} \u00B7 Tidak ketemu ${p.missing}"),
                style = AppTheme.type.caption, color = c.tertiaryLabel, modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

private val PinRed = listOf(Color(0xFFFF5E62), Color(0xFFD7263D))
private val PinBlue = listOf(Color(0xFF4FACFE), Color(0xFF2B5BD7))
private val PinPink = listOf(Color(0xFFFF6CAB), Color(0xFFB33AA8))
private val PinGreen = listOf(Color(0xFF43E97B), Color(0xFF1E9E63))
private val PinPurple = listOf(Color(0xFFB27CFF), Color(0xFF5B3CC4))
private val PinOrange = listOf(Color(0xFFFFB347), Color(0xFFE5532D))

private fun smartGradient(id: String) = when (id) {
    com.aurova.music.data.SmartPlaylists.ON_REPEAT -> listOf(Color(0xFFFF7EB3), Color(0xFFFF4E50))
    com.aurova.music.data.SmartPlaylists.MOST_PLAYED -> listOf(Color(0xFFF7B733), Color(0xFFFC4A1A))
    com.aurova.music.data.SmartPlaylists.FORGOTTEN -> listOf(Color(0xFF7F7FD5), Color(0xFF5B6CC4))
    "smart-time-morning" -> listOf(Color(0xFFFFD86F), Color(0xFFFC6262))
    "smart-time-afternoon" -> listOf(Color(0xFF56CCF2), Color(0xFF2F80ED))
    "smart-time-evening" -> listOf(Color(0xFFEE9CA7), Color(0xFF7B4397))
    "smart-time-night" -> listOf(Color(0xFF3A6073), Color(0xFF16222A))
    else -> listOf(Color(0xFF38EF7D), Color(0xFF11998E))
}

/** Up to four distinct covers for a collage. */
private fun List<SongItem>.art() = mapNotNull { it.thumbnailUrl }.distinct().take(4)

/** A 2×2 collage of the list's covers (one cover if fewer, or the list's icon if none). */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.CollageArt(art: List<String>, icon: ImageVector, iconSize: Dp) {
    when {
        art.size >= 4 -> Column(Modifier.fillMaxSize()) {
            art.take(4).chunked(2).forEach { pair ->
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    pair.forEach { url ->
                        AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                    }
                }
            }
        }
        art.isNotEmpty() -> AsyncImage(art.first(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else -> Icon(
            icon, null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.align(Alignment.Center).size(iconSize),
        )
    }
}

/** The big cover at the top of Favorites / Downloaded / Offline Mix / Recently Played. */
@Composable
private fun ListCover(art: List<String>, icon: ImageVector, gradient: List<Color>, subtitle: String) {
    val c = AppTheme.colors
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val shape = RoundedCornerShape(18.dp)
        Box(
            Modifier
                .size(if (isLandscape()) 150.dp else 210.dp)
                .shadow(28.dp, shape, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.5f))
                .clip(shape)
                .background(Brush.linearGradient(gradient)),
        ) {
            CollageArt(art, icon, iconSize = 84.dp)
        }
        Spacer(Modifier.height(12.dp))
        Text(subtitle.uppercase(), style = AppTheme.type.caption.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp), color = c.secondaryLabel)
    }
}

private class PinCard(
    val title: String,
    val subtitle: String,
    val art: List<String>,
    val icon: ImageVector,
    val gradient: List<Color>,
    val offline: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * A pinned library item: a square of real artwork (a 2×2 collage when there are four
 * covers, one cover otherwise, a colour gradient when empty), title and count on a
 * soft shade at the bottom, and a small glass badge with the item's symbol.
 */
@Composable
private fun PinnedCard(pin: PinCard, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .aspectRatio(1f)
            .bounceClick(pressedScale = 0.96f, onClick = pin.onClick)
            .clip(shape)
            .background(Brush.linearGradient(pin.gradient)),
    ) {
        CollageArt(pin.art, pin.icon, iconSize = 52.dp)
        // Soft shade so the title always reads.
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.72f))),
        )
        if (pin.art.isNotEmpty()) {
            Box(
                Modifier
                    .padding(10.dp)
                    .size(30.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Brush.linearGradient(pin.gradient)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(pin.icon, null, tint = Color.White, modifier = Modifier.size(17.dp))
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 12.dp, vertical = 11.dp)) {
            // Narrow cards (six across in landscape) wrap the title instead of cutting it off.
            Text(pin.title, style = AppTheme.type.subhead.copy(fontWeight = FontWeight.Bold, lineHeight = 17.sp), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(pin.subtitle, style = AppTheme.type.caption, color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Apple Music's library row: red symbol, large label, chevron, inset hairline. */
@Composable
private fun LibraryMenuRow(
    icon: ImageVector,
    label: String,
    showDivider: Boolean = true,
    onClick: () -> Unit,
) {
    val c = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().pressMenu(onClick = onClick, menu = null, highlight = true).padding(start = Gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(16.dp))
        Box(Modifier.weight(1f).height(54.dp)) {
            Row(
                Modifier.fillMaxWidth().align(Alignment.CenterStart).padding(end = Gutter - 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    style = AppTheme.type.title3.copy(fontWeight = FontWeight.Normal),
                    color = c.label,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Rounded.ChevronRight, null, tint = c.tertiaryLabel, modifier = Modifier.size(24.dp))
            }
            if (showDivider) {
                HorizontalDivider(Modifier.align(Alignment.BottomStart), thickness = 0.5.dp, color = c.separator.copy(alpha = if (c.isDark) 0.55f else 0.7f))
            }
        }
    }
}

/**
 * Round back button for pages without a glass backdrop (Account, sign-in). Matches the
 * Liquid Glass back buttons elsewhere. [label] is used for accessibility only.
 */
@Composable
fun BackRow(label: String, onBack: () -> Unit) {
    val c = AppTheme.colors
    Box(
        Modifier
            .statusBarsPadding()
            .padding(start = 14.dp, top = 5.dp)
            .size(44.dp)
            .bounceClick(pressedScale = 0.86f, onClick = onBack)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(if (c.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.ChevronLeft, label, tint = c.label, modifier = Modifier.size(30.dp))
    }
}

/** Recently Played: every device (YouTube Music history) or only this one. */
enum class RecentSource(private val en: String, private val trText: String) {
    All("All Devices", "Tüm Cihazlar"), Device("This Device", "Bu Cihaz");
    val label get() = tr(en, trText)
}

/** Downloaded list: everything, what you downloaded yourself, or what the Offline Mix did. */
enum class DownloadSource(private val en: String, private val trText: String) {
    All("All", "Tümü"), Mine("By You", "Sizin"), Auto("Automatic", "Otomatik");
    val label get() = tr(en, trText)
}

/** Sorting for local song lists. */
enum class SongSort(private val en: String, private val trText: String) {
    Recent("Recent", "Son"), Title("Title", "Ad"), Artist("Artist", "Sanatçı");
    val label get() = tr(en, trText)
}

/** Favorites / Downloaded / Recently Played, in the same style as the playlist pages. */
@Composable
fun SongListScreen(kind: String, onBack: () -> Unit) {
    val connection = LocalPlayerConnection.current ?: return
    val favorites by connection.library.favorites.collectAsStateWithLifecycle()
    val recents by connection.library.recents.collectAsStateWithLifecycle()
    val downloadMap by connection.downloads.downloads.collectAsStateWithLifecycle()
    val autoIds by connection.downloads.autoIds.collectAsStateWithLifecycle()
    var source by rememberSaveable { mutableStateOf(DownloadSource.All) }
    val cachedSongs by connection.playCache.cached.collectAsStateWithLifecycle()
    val mixPlan by connection.smart.mix.collectAsStateWithLifecycle()
    val online by connection.network.online.collectAsStateWithLifecycle()
    val onCellularToo by connection.settings.smartOnCellular.collectAsStateWithLifecycle()
    val cachedIds = remember(cachedSongs) { cachedSongs.map { it.id }.toSet() }
    /** Why a song in this list isn't on the phone yet (null = it is). */
    fun pendingStatus(song: SongItem): String? {
        if (kind != "offline" && kind != "downloads") return null
        if (song.id in cachedIds) return null
        val d = downloadMap[song.id]
        return when {
            d?.isDone == true -> null
            d?.state == androidx.media3.exoplayer.offline.Download.STATE_FAILED -> tr("Couldn\u2019t download", "İndirilemedi")
            !online -> tr("Waiting for a connection", "Bağlantı bekleniyor")
            d?.state == androidx.media3.exoplayer.offline.Download.STATE_DOWNLOADING && d.percent > 0f -> tr("Downloading ${d.percent.toInt()}%", "İndiriliyor %${d.percent.toInt()}")
            d?.state == androidx.media3.exoplayer.offline.Download.STATE_DOWNLOADING -> tr("Downloading\u2026", "İndiriliyor…")
            !onCellularToo && kind == "offline" && !connection.network.isUnmetered() -> tr("Waiting for Wi-Fi", "Wi-Fi bekleniyor")
            else -> tr("Waiting to download", "İndirmeyi bekliyor")
        }
    }
    // Recently Played: everywhere (your YouTube Music history) or just this device.
    val loggedIn by connection.auth.isLoggedIn.collectAsStateWithLifecycle()
    var recentSource by rememberSaveable { mutableStateOf(RecentSource.All) }
    val accountHistory by connection.accountHistory.collectAsStateWithLifecycle()
    val lastPlayed by connection.library.lastPlayed.collectAsStateWithLifecycle()
    if (kind == "recents" && loggedIn) {
        androidx.compose.runtime.LaunchedEffect(Unit) { connection.refreshAccountHistory() }
    }
    val allRecents = remember(recents, accountHistory, lastPlayed) {
        val remote = accountHistory
        if (remote == null) recents
        else {
            // Played here in the last few minutes may not be in YouTube's list yet: keep those on top.
            val fresh = System.currentTimeMillis() - 10 * 60_000L
            val top = remote.take(20).map { it.id }.toSet()
            (recents.filter { (lastPlayed[it.id] ?: 0L) > fresh && it.id !in top } + remote).distinctBy { it.id }
        }
    }
    val (title, songs) = when (kind) {
        "favorites" -> tr("Favorite Songs", "Favori Şarkılar") to favorites
        // Finished downloads first, then the ones still on their way (shown greyed out).
        "downloads" -> tr("Downloaded", "İndirildi") to downloadMap.values.sortedBy { !it.isDone }.filter { d ->
            (d.isDone || d.isActive || d.state == androidx.media3.exoplayer.offline.Download.STATE_FAILED) && when (source) {
                DownloadSource.All -> true
                DownloadSource.Mine -> d.song.id !in autoIds
                DownloadSource.Auto -> d.song.id in autoIds
            }
        }.map { it.song }
        // The whole mix right away: what's ready first, then what's still downloading.
        "offline" -> tr("Offline Mix", "Çevrimdışı Miks") to run {
            val ready = (cachedSongs.filter { downloadMap[it.id]?.isDone != true } +
                downloadMap.values.filter { it.isDone && it.song.id in autoIds }.map { it.song }).distinctBy { it.id }
            val readyIds = ready.map { it.id }.toSet()
            ready + mixPlan.filter { it.id !in readyIds }
        }
        else -> if (kind.startsWith("smart-")) {
            com.aurova.music.data.SmartPlaylists.all(connection.library, downloadMap)
                .firstOrNull { it.id == kind }?.let { it.title to it.songs } ?: (tr("Smart Playlist", "Akıllı Liste") to emptyList())
        } else tr("Recently Played", "Son Çalınanlar") to (if (loggedIn && recentSource == RecentSource.All) allRecents else recents)
    }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(SongSort.Recent) }
    val shown = remember(songs, query, sort) {
        val q = query.trim()
        val list = if (q.isEmpty()) songs
        // Forgiving, like the main search: typos, accents, any word order; best match first.
        else com.aurova.music.data.FuzzySearch.filter(songs, q) { listOf(it.title, it.artists, it.album) }
        when (sort) {
            SongSort.Recent -> list
            SongSort.Title -> list.sortedBy { it.title.lowercase() }
            SongSort.Artist -> list.sortedWith(compareBy({ it.artists.lowercase() }, { it.title.lowercase() }))
        }
    }
    val done = songs.count { downloadMap[it.id]?.isDone == true }
    val downloading = songs.any { downloadMap[it.id]?.isActive == true }
    val allDownloaded = songs.isNotEmpty() && done == songs.size

    val (coverIcon, coverGradient, coverText) = when (kind) {
        "favorites" -> Triple(Icons.Rounded.Star, PinRed, tr("Your favorites", "Favorileriniz"))
        "downloads" -> Triple(Icons.Rounded.DownloadDone, PinGreen, tr("On this device", "Bu cihazda"))
        "offline" -> Triple(Icons.Rounded.AutoAwesome, PinPurple, tr("Made for offline · Auto", "Çevrimdışı için · Otomatik"))
        else -> if (kind.startsWith("smart-")) Triple(
            Icons.Rounded.AutoAwesome, smartGradient(kind),
            com.aurova.music.data.SmartPlaylists.all(connection.library, downloadMap).firstOrNull { it.id == kind }?.subtitle ?: tr("Smart playlist", "Akıllı liste"),
        ) else Triple(Icons.Rounded.History, PinBlue, tr("Your listening history", "Dinleme geçmişiniz"))
    }
    ScreenScaffold(title, onBack = onBack, backdropUrl = songs.firstOrNull()?.thumbnailUrl, backdropGlow = true) {
        item(key = "cover") { ListCover(songs.art(), coverIcon, coverGradient, coverText) }
        if (kind == "recents" && loggedIn) {
            item(key = "recent-source") {
                FilterChips(
                    options = RecentSource.entries,
                    selected = recentSource,
                    label = { it.label },
                    onSelect = {
                        recentSource = it
                        if (it == RecentSource.All) connection.refreshAccountHistory()
                    },
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                )
            }
        }
        if (kind == "downloads" && autoIds.isNotEmpty()) {
            item(key = "source") {
                FilterChips(
                    options = DownloadSource.entries,
                    selected = source,
                    label = { it.label },
                    onSelect = { source = it },
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                )
            }
        }
        if (songs.isEmpty()) {
            item {
                EmptyState(
                    when (kind) {
                        "favorites" -> Icons.Rounded.Star
                        "downloads" -> Icons.Rounded.DownloadDone
                        "offline" -> Icons.Rounded.AutoAwesome
                        else -> Icons.Rounded.History
                    },
                    tr("Nothing here yet", "Henüz bir şey yok"),
                    when (kind) {
                        "favorites" -> tr("Tap the star on the player to favorite a song.", "Bir şarkıyı favorilere eklemek için oynatıcıdaki yıldıza dokunun.")
                        "offline" -> tr("Songs you listen to are saved here as they play, plus a smart mix of your favorites, liked and most-played songs downloaded on Wi-Fi.", "Dinlediğiniz şarkılar çalarken buraya kaydedilir; ayrıca Wi-Fi'da indirilen favori, beğenilen ve en çok dinlenenlerden akıllı bir miks.")
                        "downloads" -> tr("Download songs or whole albums from their ••• menu to listen offline.", "Çevrimdışı dinlemek için şarkıları veya albümleri ••• menüsünden indirin.")
                        else -> tr("Songs you play will show up here.", "Çaldığınız şarkılar burada görünür.")
                    },
                )
            }
            return@ScreenScaffold
        }
        item(key = "actions") {
            com.aurova.music.ui.collection.PlayActionRow(
                onPlay = { connection.play(shown) },
                left = com.aurova.music.ui.collection.SideAction(Icons.Rounded.Shuffle, tr("Shuffle", "Karıştır")) { connection.shufflePlay(shown) },
                right = if (kind == "downloads" || kind == "offline") null else com.aurova.music.ui.collection.SideAction(
                    if (allDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.ArrowCircleDown,
                    when { allDownloaded -> tr("Downloaded", "İndirildi"); downloading -> tr("Downloading", "İndiriliyor"); else -> tr("Download All", "Tümünü İndir") },
                    enabled = !allDownloaded && !downloading,
                    active = allDownloaded || downloading,
                ) { connection.downloads.download(songs) },
            )
        }
        if (songs.size > 6) {
            item(key = "find") { FindField(query, "Find in $title") { query = it } }
        }
        if (songs.size > 1) {
            item(key = "sort") {
                FilterChips(
                    options = SongSort.entries,
                    selected = sort,
                    label = { it.label },
                    onSelect = { sort = it },
                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                )
            }
        }
        if (shown.isEmpty()) {
            item { EmptyState(Icons.Rounded.Search, tr("No matches", "Eşleşme yok"), tr("Try another search.", "Başka bir arama deneyin.")) }
        }
        itemsIndexed(shown, key = { _, s -> s.id }) { i, song ->
            SongRow(
                song,
                onClick = { connection.play(shown, i) },
                showDivider = i != shown.lastIndex,
                status = pendingStatus(song),
                modifier = Modifier.animateItem(),
            )
        }
        if (kind == "offline" || kind == "downloads") {
            val waiting = songs.count { pendingStatus(it) != null }
            if (waiting > 0) {
                item(key = "pending-note") {
                    Text(
                        tr("${songs.size - waiting} of ${songs.size} ready offline \u00B7 $waiting still downloading", "${songs.size} şarkıdan ${songs.size - waiting} tanesi çevrimdışı hazır \u00B7 $waiting tanesi indiriliyor"),
                        style = AppTheme.type.footnote,
                        color = AppTheme.colors.secondaryLabel,
                        modifier = Modifier.padding(horizontal = Gutter).padding(top = 14.dp),
                    )
                }
            }
        }
        item(key = "count") {
            Text(
                songCount(songs.size),
                style = AppTheme.type.footnote,
                color = AppTheme.colors.secondaryLabel,
                modifier = Modifier.padding(horizontal = Gutter, vertical = 18.dp),
            )
        }
    }
}

// ------------------------------------------------ YouTube Music library grids

data class LibraryGridState(val items: List<CollectionItem> = emptyList(), val isLoading: Boolean = true, val error: Boolean = false)

@HiltViewModel
class LibraryGridViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: MusicRepository,
) : ViewModel() {
    val kind: LibraryKind = LibraryKind.entries.firstOrNull { it.route == savedState.get<String>("kind") } ?: LibraryKind.Playlists
    private val _state = MutableStateFlow(LibraryGridState())
    val state: StateFlow<LibraryGridState> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = LibraryGridState()
        viewModelScope.launch {
            repository.library(kind.browseId)
                .onSuccess { _state.value = LibraryGridState(items = it, isLoading = false) }
                .onFailure { _state.value = LibraryGridState(isLoading = false, error = true) }
        }
    }
}

@Composable
fun LibraryGridScreen(onBack: () -> Unit, viewModel: LibraryGridViewModel = hiltViewModel()) {
    val nav = LocalNavActions.current
    val overlay = LocalOverlay.current
    val connection = LocalPlayerConnection.current ?: return
    val state by viewModel.state.collectAsStateWithLifecycle()
    val kind = viewModel.kind
    val across = if (isLandscape()) 4 else 2
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(LibraryFilter.All) }
    val account by connection.auth.account.collectAsStateWithLifecycle()
    val filters = LibraryFilter.forKind(kind)
    val shown = remember(state.items, query, filter, account) {
        val q = query.trim()
        val me = account?.name
        var list = if (q.isEmpty()) state.items
        else com.aurova.music.data.FuzzySearch.filter(state.items, q) { listOf(it.title, it.subtitle) }
        list = when (filter) {
            // Your own playlists show your name first in the subtitle ("Estan · 59 tracks").
            LibraryFilter.ByYou -> list.filter { me != null && it.subtitle?.startsWith(me) == true }
            LibraryFilter.Saved -> list.filter { me == null || it.subtitle?.startsWith(me) != true }
            LibraryFilter.AtoZ -> list.sortedBy { it.title.lowercase() }
            LibraryFilter.All -> list
        }
        list
    }

    fun newPlaylist() = overlay.prompt(
        PromptSpec(
            title = tr("New Playlist", "Yeni Çalma Listesi"),
            message = tr("It’s created in your library.", "Dibuat di pustaka kamu."),
            placeholder = tr("Playlist Name", "Çalma Listesi Adı"),
            confirm = tr("Create", "Oluştur"),
            onConfirm = { name ->
                connection.createPlaylist(name, emptyList()) { id ->
                    viewModel.load()
                    nav.openCollection("VL$id")
                }
            },
        )
    )

    fun removeAction(item: CollectionItem) = if (item.type != CollectionType.ARTIST) listOf(
        MenuAction(tr("Remove from Library", "Kitaplıktan Kaldır"), Icons.Rounded.RemoveCircleOutline, destructive = true) {
            connection.savePlaylist(item.browseId, save = false)
            viewModel.load()
        },
    ) else emptyList()

    ScreenScaffold(kind.title(), onBack = onBack, backdropUrl = state.items.firstOrNull()?.thumbnailUrl, backdropGlow = true) {
        if (state.items.size > 6) {
            item(key = "find") { FindField(query, tr("Find in ${kind.title()}", "${kind.title()} içinde ara")) { query = it } }
        }
        if (state.items.size > 1) {
            item(key = "filters") {
                FilterChips(
                    options = filters,
                    selected = filter,
                    label = { it.label() },
                    onSelect = { filter = it },
                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                )
            }
        }
        when {
            state.isLoading -> item { LoadingBox() }
            state.error -> item {
                EmptyState(Icons.Rounded.WifiOff, tr("Couldn't load", "Yüklenemedi"), tr("Check your connection and try again.", "Bağlantınızı kontrol edip tekrar deneyin."),
                    action = tr("Try Again", "Tekrar Dene") to viewModel::load)
            }
            kind == LibraryKind.Albums -> {
                if (shown.isEmpty()) item { EmptyState(Icons.Rounded.Album, tr("No albums", "Albüm yok"), tr("Albums you add show up here.", "Album yang kamu tambahkan muncul di sini.")) }
                itemsIndexed(shown.chunked(across), key = { i, _ -> "row-$i" }) { row, pair ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Gutter).padding(top = 10.dp, bottom = 8.dp).appear(row),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        pair.forEach { item ->
                            CollectionCard(item, Modifier.weight(1f), menuExtra = removeAction(item)) { nav.openCollection(item.browseId) }
                        }
                        repeat(across - pair.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            else -> {
                if (kind == LibraryKind.Playlists && query.isBlank() && filter != LibraryFilter.Saved) {
                    item(key = "new") { NewPlaylistRow(::newPlaylist) }
                }
                if (shown.isEmpty() && kind == LibraryKind.Artists) {
                    item { EmptyState(Icons.Rounded.MicExternalOn, tr("No artists", "Sanatçı yok"), tr("Artists from songs in your library show up here.", "Kitaplığınızdaki şarkıların sanatçıları burada görünür.")) }
                }
                if (shown.isEmpty() && kind == LibraryKind.Playlists && filter != LibraryFilter.All) {
                    item {
                        EmptyState(
                            Icons.AutoMirrored.Rounded.QueueMusic,
                            if (filter == LibraryFilter.ByYou) tr("No playlists by you", "Oluşturduğunuz çalma listesi yok") else tr("No saved playlists", "Kayıtlı çalma listesi yok"),
                            if (filter == LibraryFilter.ByYou) tr("Playlists you create show up here.", "Oluşturduğunuz çalma listeleri burada görünür.") else tr("Playlists you add from others show up here.", "Başkalarından eklediğiniz çalma listeleri burada görünür."),
                        )
                    }
                }
                itemsIndexed(shown, key = { _, it -> it.browseId }) { i, item ->
                    CollectionRow(
                        item,
                        showDivider = i != shown.lastIndex,
                        modifier = Modifier.appear(i.coerceAtMost(8)),
                        menuExtra = removeAction(item),
                    ) { nav.openCollection(item.browseId) }
                }
            }
        }
    }
}

@Composable
private fun NewPlaylistRow(onClick: () -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .pressMenu(onClick = onClick, menu = null, highlight = true)
            .padding(start = Gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(58.dp).clip(RoundedCornerShape(7.dp)).background(if (c.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.05f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, null, tint = c.accent, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.width(14.dp))
        Box(Modifier.weight(1f).height(74.dp), contentAlignment = Alignment.CenterStart) {
            Text(tr("New Playlist…", "Yeni Çalma Listesi…"), style = AppTheme.type.callout.copy(fontSize = 17.sp), color = c.accent)
            HorizontalDivider(Modifier.align(Alignment.BottomStart), thickness = 0.5.dp, color = c.separator.copy(alpha = if (c.isDark) 0.55f else 0.7f))
        }
    }
}

/** iOS search-in-list field. */
@Composable
fun FindField(value: String, placeholder: String, onChange: (String) -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier
            .padding(horizontal = Gutter, vertical = 6.dp)
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (c.isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.055f))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = c.secondaryLabel, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, style = AppTheme.type.body, color = c.secondaryLabel, maxLines = 1)
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = AppTheme.type.body.copy(color = c.label),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                Icons.Rounded.Cancel, tr("Clear", "Temizle"),
                tint = c.tertiaryLabel,
                modifier = Modifier.size(20.dp).clickable { onChange("") },
            )
        }
    }
}

/** Filters for library lists: ownership for playlists, sorting for albums and artists. */
enum class LibraryFilter {
    All, ByYou, Saved, AtoZ;

        fun label(): String = when (this) {
        All -> tr("All", "Tümü")
        ByYou -> tr("By You", "Sizin Oluşturduklarınız")
        Saved -> tr("Saved", "Kaydedilenler")
        AtoZ -> tr("A–Z", "A–Z")
    }

    companion object {
        fun forKind(kind: LibraryKind) =
            if (kind == LibraryKind.Playlists) listOf(All, ByYou, Saved, AtoZ) else listOf(All, AtoZ)
    }
}

/** "1 song", "12 songs". */
@Composable
private fun songCount(n: Int) = if (n == 1) tr("1 song", "1 lagu") else trd("$n songs", "$n lagu")
