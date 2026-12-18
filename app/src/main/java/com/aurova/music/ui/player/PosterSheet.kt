package com.aurova.music.ui.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.aurova.music.ui.components.consumeTaps
import com.aurova.music.ui.components.tapOutside
import kotlinx.coroutines.delay

import com.aurova.music.ui.components.GlassSlider
import com.aurova.music.ui.components.GlassCheckbox
import com.aurova.music.ui.components.glassCard

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.components.Artwork
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.aurova.music.ui.theme.trd
import com.enes.innertube.models.SongItem
import com.aurova.music.poster.enhance.PhotoEnhance
import com.aurova.music.poster.enhance.enhancePhoto
import com.aurova.music.poster.motion.PosterMotion
import com.aurova.music.poster.motion.MotionCard
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import kotlin.math.roundToInt
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import com.aurova.music.poster.motion.MotionPose
import java.io.File
import com.aurova.music.poster.stickers.PosterSticker
import com.aurova.music.poster.stickers.StickerKind
import com.aurova.music.poster.stickers.drawPosterSticker
import com.aurova.music.poster.stickers.stickerHit
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.aurova.music.poster.cutout.PersonCutout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding

/** Opened from a song's ⋯ menu. Holds the song the poster is for. */
object PosterHost {
    val song = kotlinx.coroutines.flow.MutableStateFlow<SongItem?>(null)
}

// Ratio: English name, Indonesian name, width to height.
private val RATIOS = listOf(
    Triple("9:16 Story", "9:16 Story", 9 to 16),
    Triple("2:3 Pin", "2:3 Pin", 2 to 3),
    Triple("3:4 Camera", "3:4 Kamera", 3 to 4),
    Triple("4:5 Feed", "4:5 Feed", 4 to 5),
    Triple("1:1 Square", "1:1 Persegi", 1 to 1),
    Triple("4:3 Landscape", "4:3 Kamera mendatar", 4 to 3),
    Triple("3:2 Film", "3:2 Film", 3 to 2),
    Triple("16:9 Video", "16:9 Video", 16 to 9),
    Triple("1.91:1 Link", "1.91:1 Tautan", 191 to 100),
)
private val LAYOUT_KEYS = listOf("lingkar", "kisi", "utama", "pak", "menara")
private val QUALITIES = listOf(1080 to "1080p HD", 1440 to "1440p 2K", 2160 to "2160p 4K")
private val BG_COLORS = listOf(0xFF2B5876.toInt(), 0xFF7A2E3E.toInt(), 0xFF11998E.toInt(), 0xFF0C0C0F.toInt())
private val BLURS = listOf(0, 4, 10, 18)
private val DARKS = listOf(0f, 0.3f, 0.6f)

private val COVER_COLORS = listOf(
    0xFF2B5876.toInt() to 0xFF4E4376.toInt(), 0xFFF7971E.toInt() to 0xFFFFD200.toInt(),
    0xFF11998E.toInt() to 0xFF38EF7D.toInt(), 0xFFEE0979.toInt() to 0xFFFF6A00.toInt(),
    0xFF373B44.toInt() to 0xFF4286F4.toInt(), 0xFF8E2DE2.toInt() to 0xFF4A00E0.toInt(),
)

/** One card's place on the poster, as fractions of the poster width (x, w) and height (y). */
private data class PCard(val x: Float, val y: Float, val w: Float, val rot: Float, val z: Float, val hidden: Boolean = false)

/** A song on the poster together with its card placement. */
private data class PItem(val song: SongItem, val card: PCard)

/** Everything that changes how the poster looks. Used by both the preview and the saved PNG. */
private data class PosterStyle(
    val bg: String, val bgColor: Int, val photo: Bitmap?, val blur: Int, val dark: Float,
    val glass: String, val font: String, val titlePos: String, val title: String, val lyric: String,
    val showTitle: Boolean, val showStreak: Boolean, val streak: Int,
    val stickers: List<PosterSticker> = emptyList(),
    /** The person cut out of the photo, drawn in front of the cards. */
    val person: Bitmap? = null,
)

/** Card slots from the web mockup (its percent math, turned into fractions). */
private fun slotsFor(layout: String, n: Int, cardSize: String): List<PCard> {
    val base0 = when (cardSize) { "kecil" -> 30f; "besar" -> 46f; else -> 38f }
    val base = if (n >= 8) base0 * 0.8f else base0
    return List(n) { i ->
        var x = 0f
        var y = 0f
        var w = base
        var r = 0f
        var z = i.toFloat()
        when (layout) {
            "kisi" -> {
                val cols = if (n <= 4) 2 else 3
                val rows = (n + cols - 1) / cols
                val cw = 92f / cols
                w = cw - 3f
                x = 4f + (i % cols) * cw + (cw - w) / 2f
                y = 6f + (i / cols) * (88f / rows)
            }
            "utama" -> {
                val mid = (n - 1) / 2f
                x = 50f - base / 2f + (i - mid) * 3f
                y = 30f + abs(i - mid) * 2.5f
                r = -14f + 28f * (if (n > 1) i / (n - 1f) else 0.5f)
                z = (n - i).toFloat()
            }
            "pak" -> {
                val step = minOf(base * 0.7f, (92f - base) / maxOf(n - 1, 1))
                x = 4f + i * step
                y = 40f + (i % 2) * 6f
                w = base * 0.9f
            }
            "menara" -> {
                w = minOf(base, 40f)
                x = if (i % 2 == 1) 52f else 6f
                y = 3f + i * (88f / n)
                r = if (i % 2 == 1) 3f else -3f
            }
            else -> {
                val a = -PI / 2 + i * 2 * PI / n
                val rad = if (n <= 4) 26.0 else 30.0
                x = (50 + rad * cos(a) - base / 2).toFloat()
                y = (52 + rad * 1.45 * sin(a) - 10).toFloat()
                r = (cos(a) * 6).toFloat()
            }
        }
        PCard(x / 100f, y / 100f, w / 100f, r, z, false)
    }
}

private fun coverIndex(id: String): Int = (id.hashCode() and 0x7fffffff) % COVER_COLORS.size

private fun <T> labelOf(opts: List<Pair<T, String>>, v: T): String = opts.firstOrNull { it.first == v }?.second ?: ""

@Composable
fun PosterSheet(song: SongItem, connection: PlayerConnection, onClose: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val history by connection.history.collectAsStateWithLifecycle()
    val favs by connection.library.favorites.collectAsStateWithLifecycle()
    val streak = remember { com.aurova.music.data.Streak.count(ctx) }

    var ratio by remember { mutableStateOf(0) }
    var layoutKey by remember { mutableStateOf("lingkar") }
    var count by remember { mutableStateOf(5) }
    var cardSize by remember { mutableStateOf("sedang") }
    var quality by remember { mutableStateOf(1080) }
    var glass by remember { mutableStateOf("kaca") }
    var bg by remember { mutableStateOf("sampul") }
    var bgColor by remember { mutableStateOf(BG_COLORS[0]) }
    var blurLevel by remember { mutableStateOf(0) }
    var darkLevel by remember { mutableStateOf(0f) }
    var font by remember { mutableStateOf("sistem") }
    var titlePos by remember { mutableStateOf("atas") }
    var title by remember { mutableStateOf(song.title) }
    var lyric by remember { mutableStateOf("") }
    var showTitle by remember { mutableStateOf(true) }
    var showStreak by remember { mutableStateOf(true) }
    var source by remember { mutableStateOf("riwayat") }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    // Efek foto: the photo after the Auvalys-style filter (Tajam/HD), made off the main thread when it changes.
    var photoFx by remember { mutableStateOf("off") }
    // Stickers: sparkles and cut-outs, placed on the poster and edited in the Stiker tab.
    val stickers = remember { mutableStateListOf<PosterSticker>() }
    var selSticker by remember { mutableStateOf<String?>(null) }
    var cutSource by remember { mutableStateOf<Bitmap?>(null) }
    // Orang di depan: the person cut out of the photo, on top of the cards (ML Kit, on the device).
    var personOn by remember { mutableStateOf("off") }
    var personImage by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(photo, personOn) {
        val src = photo
        personImage = if (src == null || personOn == "off") null
        else withContext(Dispatchers.IO) { PersonCutout.cut(src) }
    }
    var photoFxImage by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(photo, photoFx) {
        val src = photo
        val level = PhotoEnhance.of(photoFx)
        photoFxImage = if (src == null || level == PhotoEnhance.OFF) null
        else withContext(Dispatchers.IO) { enhancePhoto(src, level) }
    }
    var picking by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    var touched by remember { mutableStateOf(false) }
    var sheetTab by remember { mutableStateOf("latar") }
    // Two steps like the reference poster: pick the songs, then edit the poster.
    var stage by remember { mutableStateOf("pick") }
    val over = remember { mutableStateMapOf<String, PCard>() }
    val picked = remember { mutableStateListOf<String>() }

    // Songs chosen from search or a playlist for a card are kept in the pool too.
    val extra = remember { mutableStateMapOf<String, SongItem>() }
    val extraSongs = extra.values.toList()
    // Song pool: the song from the menu first, then the chosen source.
    val pool = remember(history, favs, source, song, extraSongs) {
        val rest: List<SongItem> = when (source) {
            "disukai" -> favs
            "acak" -> history.map { it.song }.shuffled()
            else -> history.map { it.song }
        }
        (listOf(song) + rest + extraSongs).distinctBy { it.id }
    }
    // Until the user touches the song list, it follows the pool (first 5 songs).
    LaunchedEffect(pool) {
        if (!touched) {
            picked.clear()
            picked.addAll(pool.take(5).map { it.id })
        }
    }

    val shownSongs = picked.take(count).mapNotNull { id -> pool.firstOrNull { it.id == id } }
    val base = slotsFor(layoutKey, shownSongs.size, cardSize)
    val items = shownSongs.mapIndexed { i, s -> PItem(s, over[s.id] ?: base[i]) }
    val visible = items.filter { !it.card.hidden }
    val ratioPair = RATIOS[ratio].third
    val ratioF = ratioPair.first.toFloat() / ratioPair.second
    val style = PosterStyle(
        bg = bg, bgColor = bgColor, photo = photoFxImage ?: photo, blur = blurLevel, dark = darkLevel,
        glass = glass, font = font, titlePos = titlePos, title = title, lyric = lyric,
        showTitle = showTitle, showStreak = showStreak, streak = streak,
        stickers = stickers.toList(),
        person = personImage,
    )

    fun clearOverrides() { over.clear(); selected = null }

    fun editCard(id: String, change: (PCard) -> PCard) {
        val cur = over[id] ?: items.firstOrNull { it.song.id == id }?.card ?: return
        over[id] = change(cur)
    }

    fun replaceSong(oldId: String, newId: String) {
        val idx = picked.indexOf(oldId)
        if (idx < 0 || newId.isEmpty() || picked.contains(newId)) return
        picked[idx] = newId
        val moved = over.remove(oldId)
        if (moved != null) over[newId] = moved
        selected = newId
        touched = true
    }

    fun toggleSong(id: String) {
        touched = true
        if (picked.contains(id)) {
            picked.remove(id)
        } else if (picked.size < 10) {
            picked.add(id)
        }
    }

    fun shuffleAll() {
        layoutKey = LAYOUT_KEYS.random()
        val sh = picked.shuffled()
        picked.clear()
        picked.addAll(sh)
        bgColor = BG_COLORS.random()
        clearOverrides()
        touched = true
    }

    fun showAllCards() {
        for (k in over.keys.toList()) {
            val v = over[k]
            if (v != null && v.hidden) over[k] = v.copy(hidden = false)
        }
    }

    val pickSticker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { loadPhoto(ctx, uri) }
                if (bmp != null) {
                    cutSource = bmp
                    picking = "cut"
                }
            }
        }
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { loadPhoto(ctx, uri) }
                if (bmp != null) {
                    photo = bmp
                    bg = "foto"
                }
            }
        }
    }
    fun launchPhoto() {
        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    fun pickBg(v: String) {
        if (v == "foto" && photo == null) launchPhoto() else bg = v
    }

    val bgOpts = listOf(
        "sampul" to tr("Song cover", "Sampul lagu"), "gradien" to tr("Gradient", "Gradien"),
        "warna" to tr("Solid color", "Warna polos"), "foto" to tr("Photo", "Foto"),
    )
    val colorOpts = BG_COLORS.zip(listOf(tr("Blue", "Biru"), tr("Red", "Merah"), tr("Green", "Hijau"), tr("Black", "Hitam")))
    val glassOpts = listOf("kaca" to tr("iOS glass", "Kaca iOS"), "solid" to tr("Solid", "Solid"), "mati" to tr("Off", "Mati"))
    val personOpts = listOf("off" to tr("Off", "Mati"), "on" to tr("On", "Nyala"))
    val fxOpts = listOf("off" to tr("Off", "Mati"), "sharp" to tr("Sharp", "Tajam"), "hd" to "HD")
    val blurOpts = BLURS.zip(listOf(tr("No", "Tidak"), tr("Light", "Ringan"), tr("Medium", "Sedang"), tr("Strong", "Kuat")))
    val darkOpts = DARKS.zip(listOf(tr("No", "Tidak"), tr("Medium", "Sedang"), tr("Strong", "Kuat")))
    val layoutOpts = listOf(
        "lingkar" to tr("Circle", "Lingkar"), "kisi" to tr("Grid", "Kisi"), "utama" to tr("Spotlight", "Utama"),
        "pak" to tr("Stack", "Pak"), "menara" to tr("Tower", "Menara"),
    )
    val countOpts = listOf(3, 5, 7, 10).map { it to trd("$it songs", "$it lagu") }
    val sizeOpts = listOf("kecil" to tr("Small", "Kecil"), "sedang" to tr("Medium", "Sedang"), "besar" to tr("Large", "Besar"))
    val ratioOpts = RATIOS.mapIndexed { i, r -> i to trd(r.first, r.second) }
    val sourceOpts = listOf("riwayat" to tr("History", "Riwayat"), "disukai" to tr("Liked", "Disukai"), "acak" to tr("Shuffle", "Acak"))
    val titlePosOpts = listOf("atas" to tr("Top", "Atas"), "tengah" to tr("Middle", "Tengah"), "bawah" to tr("Bottom", "Bawah"))
    val fontOpts = listOf("sistem" to tr("System", "Sistem"), "tebal" to tr("Bold", "Tebal"), "tipis" to tr("Thin", "Tipis"), "mono" to tr("Mono", "Mono"))

    var confirmClose by remember { mutableStateOf(false) }
    val dirty = over.isNotEmpty() || photo != null || lyric.isNotEmpty() || title != song.title ||
        layoutKey != "lingkar" || count != 5 || ratio != 0 || bg != "sampul" || glass != "kaca" ||
        blurLevel != 0 || darkLevel != 0f || photoFx != "off" || personOn != "off" || stickers.isNotEmpty() || font != "sistem" || titlePos != "atas" || !showTitle ||
        !showStreak || cardSize != "sedang" || quality != 1080
    fun requestClose() { if (dirty) confirmClose = true else onClose() }
    fun editSticker(uid: String, change: (PosterSticker) -> PosterSticker) {
        val i = stickers.indexOfFirst { it.uid == uid }
        if (i >= 0) stickers[i] = change(stickers[i])
    }

    Dialog(onDismissRequest = { if (stage == "edit") stage = "pick" else requestClose() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val screenH = LocalConfiguration.current.screenHeightDp
        val panelH = (screenH * 0.36f).coerceIn(220f, 340f).dp
        fun doSavePng() {
            busy = true
            scope.launch {
                val bmp = renderPoster(visible, ratioPair, quality, style)
                val uri = withContext(Dispatchers.IO) { savePng(ctx, bmp) }
                busy = false
                Toast.makeText(ctx, if (uri != null) tr("Saved to Pictures/Aurova", "Tersimpan di Pictures/Aurova") else tr("Failed to save", "Gagal menyimpan"), Toast.LENGTH_SHORT).show()
            }
        }
        fun doSaveVideo() {
            busy = true
            Toast.makeText(ctx, tr("Making the video…", "Membuat video…"), Toast.LENGTH_SHORT).show()
            scope.launch {
                val uri = renderPosterVideo(ctx, visible, ratioPair, quality, style) { }
                busy = false
                Toast.makeText(ctx, if (uri != null) tr("Saved to Movies/Aurova", "Tersimpan di Movies/Aurova") else tr("Failed to make the video", "Gagal membuat video"), Toast.LENGTH_SHORT).show()
            }
        }
        fun doSharePng() {
            busy = true
            scope.launch {
                val bmp = renderPoster(visible, ratioPair, quality, style)
                val uri = withContext(Dispatchers.IO) { savePng(ctx, bmp) }
                busy = false
                if (uri != null) {
                    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
                    send.clipData = ClipData.newRawUri("", uri)
                    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }

        if (stage == "pick") {
            // Step 1: choose the songs (up to 10; the first five start picked), then Next.
            Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(c.fill).clickable { requestClose() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Kembali"), tint = c.label, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(tr("Pick songs", "Pilih lagu"), style = AppTheme.type.title2, color = c.label, modifier = Modifier.weight(1f))
                    Pill(tr("First 5", "5 pertama")) {
                        picked.clear(); picked.addAll(pool.take(5).map { it.id }); touched = true
                    }
                }
                Text(trd("Selected ${picked.size} of 10", "Dipilih ${picked.size} dari 10"), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(bottom = 6.dp))
                LazyColumn(Modifier.weight(1f)) {
                    items(pool.take(10), key = { it.id }) { s -> SongRow(s, picked.contains(s.id)) { toggleSong(s.id) } }
                }
                val ready = picked.isNotEmpty()
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp).height(46.dp).clip(RoundedCornerShape(50))
                        .background(if (ready) c.label else c.fill)
                        .clickable(enabled = ready) { stage = "edit" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(tr("Next", "Berikutnya"), style = AppTheme.type.headline, color = if (ready) c.background else c.secondaryLabel)
                }
            }
        } else {
            // Step 2: the poster on top, tabs, and a panel that always shows its controls.
            Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(c.fill).clickable { stage = "pick" }, contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Kembali"), tint = c.label, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(tr("Editor", "Editor"), style = AppTheme.type.title2, color = c.label, modifier = Modifier.weight(1f))
                    Box(Modifier.size(40.dp).clip(CircleShape).background(c.fill).clickable(enabled = !busy) { doSharePng() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Share, tr("Share", "Bagikan"), tint = c.label, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier.height(40.dp).clip(RoundedCornerShape(50)).background(if (busy) c.fill else c.accent)
                            .clickable(enabled = !busy) { doSavePng() }.padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tr("Save", "Simpan"), style = AppTheme.type.footnote.copy(fontWeight = FontWeight.Bold), color = if (busy) c.secondaryLabel else Color.White)
                    }
                }

                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    val fw = minOf(maxWidth, maxHeight * ratioF)
                    PosterPreview(
                        fw = fw, fh = fw / ratioF, items = visible, st = style, selected = selected,
                        onSelect = { id -> selected = id },
                        stickers = stickers.toList(),
                        selSticker = selSticker,
                        onStickerDrag = { id, dx, dy ->
                            editSticker(id) { p -> p.copy(x = (p.x + dx).coerceIn(-0.1f, 1.1f), y = (p.y + dy).coerceIn(-0.1f, 1.1f)) }
                        },
                        onStickerSelect = { id -> selSticker = id },
                        onMove = { id, dx, dy ->
                            editCard(id) { p -> p.copy(x = (p.x + dx).coerceIn(-0.2f, 0.95f), y = (p.y + dy).coerceIn(-0.1f, 0.95f)) }
                        },
                    )
                }

                PosterTabs(sheetTab) { sheetTab = it }

                Box(
                    Modifier.fillMaxWidth().height(panelH).background(c.elevated)
                        .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Column {
                // Card editor, shown when a card is selected.
                val selItem = items.firstOrNull { it.song.id == selected }
                if (selItem != null) {
                    val id = selItem.song.id
                    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Text(selItem.song.title, style = AppTheme.type.footnote, color = c.secondaryLabel,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill(tr("Change song", "Ganti lagu")) { picking = "replace" }
                            Pill(tr("To front", "Ke depan")) {
                                val top = items.maxOfOrNull { it.card.z } ?: 0f
                                editCard(id) { p -> p.copy(z = top + 1f) }
                            }
                            Pill(tr("Straighten", "Luruskan")) { editCard(id) { p -> p.copy(rot = 0f) } }
                            Pill(tr("Reset", "Kembalikan")) { over.remove(id) }
                            Pill(tr("Remove card", "Hapus kartu")) {
                                editCard(id) { p -> p.copy(hidden = true) }
                                selected = null
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("Width", "Lebar"), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.width(56.dp))
                            GlassSlider(
                                value = selItem.card.w.coerceIn(0.2f, 0.6f),
                                onValueChange = { v -> editCard(id) { p -> p.copy(w = v) } },
                                valueRange = 0.2f..0.6f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent),
                            )
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("Rotate", "Putar"), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.width(56.dp))
                            GlassSlider(
                                value = selItem.card.rot.coerceIn(-30f, 30f),
                                onValueChange = { v -> editCard(id) { p -> p.copy(rot = v) } },
                                valueRange = -30f..30f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent),
                            )
                        }
                    }
                }

                when (sheetTab) {
                    "stiker" -> {
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill(tr("Add sparkle", "Tambah kilau")) {
                                val uid = "st${System.nanoTime()}"
                                stickers.add(PosterSticker(uid, StickerKind.SPARKLE, size = 0.14f))
                                selSticker = uid
                            }
                            Pill(tr("Cut from photo", "Potong dari foto")) {
                                pickSticker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        }
                        val sel = stickers.firstOrNull { it.uid == selSticker }
                        if (sel != null) {
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("Size", "Ukuran"), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.width(56.dp))
                                GlassSlider(
                                    value = sel.size.coerceIn(0.05f, 0.8f),
                                    onValueChange = { v -> editSticker(sel.uid) { it.copy(size = v) } },
                                    valueRange = 0.05f..0.8f,
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent),
                                )
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("Rotate", "Putar"), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.width(56.dp))
                                GlassSlider(
                                    value = sel.turn.coerceIn(-180f, 180f),
                                    onValueChange = { v -> editSticker(sel.uid) { it.copy(turn = v) } },
                                    valueRange = -180f..180f,
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent),
                                )
                            }
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp).horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Pill(tr("Mirror", "Balik")) { editSticker(sel.uid) { it.copy(mirror = !it.mirror) } }
                                Pill(tr("Front", "Ke depan")) {
                                    val top = stickers.indexOfFirst { it.uid == sel.uid }
                                    if (top >= 0) { stickers.add(stickers.removeAt(top)) }
                                }
                                Pill(tr("Remove", "Hapus")) {
                                    stickers.removeAll { it.uid == sel.uid }
                                    selSticker = null
                                }
                            }
                        } else {
                            Text(
                                tr("Tap a sticker on the poster to edit it. Drag it to move.", "Ketuk stiker di poster untuk mengedit. Seret untuk memindah."),
                                style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                    "latar" -> {
                        PickRow(tr("Background", "Latar"), labelOf(bgOpts, bg)) { picking = "bg" }
                        if (bg == "warna") PickRow(tr("Background color", "Warna latar"), labelOf(colorOpts, bgColor)) { picking = "bgcolor" }
                        if (photo != null) ActionRow(tr("Change photo", "Ubah foto")) { launchPhoto() }
                        PickRow(tr("Glass effect", "Efek kaca"), labelOf(glassOpts, glass)) { picking = "glass" }
                        PickRow(tr("Blur", "Buram"), labelOf(blurOpts, blurLevel)) { picking = "blur" }
                        if (photo != null) PickRow(tr("Photo effect", "Efek foto"), labelOf(fxOpts, photoFx)) { picking = "fx" }
                        if (photo != null) PickRow(tr("Person in front", "Orang di depan"), labelOf(personOpts, personOn)) { picking = "person" }
                        PickRow(tr("Darken", "Gelapkan"), labelOf(darkOpts, darkLevel)) { picking = "dark" }
                    }
                    "susunan" -> {
                        ActionRow(tr("Shuffle", "Acak")) { shuffleAll() }
                        PickRow(tr("Layout", "Susunan"), labelOf(layoutOpts, layoutKey)) { picking = "layout" }
                        PickRow(tr("Number of songs", "Jumlah lagu"), labelOf(countOpts, count)) { picking = "count" }
                        PickRow(tr("Card size", "Ukuran kartu"), labelOf(sizeOpts, cardSize)) { picking = "size" }
                        PickRow(tr("Ratio", "Rasio"), labelOf(ratioOpts, ratio)) { picking = "ratio" }
                        PickRow(tr("Save quality", "Kualitas simpan"), labelOf(QUALITIES, quality)) { picking = "quality" }
                        if (over.values.any { it.hidden }) ActionRow(tr("Show hidden cards", "Tampilkan semua kartu")) { showAllCards() }
                    }
                    "teks" -> {
                        FieldLabel(tr("Title", "Judul"))
                        PosterField(title) { title = it }
                        FieldLabel(tr("Lyric line", "Baris lirik"))
                        PosterField(lyric) { lyric = it }
                        PickRow(tr("Title position", "Posisi judul"), labelOf(titlePosOpts, titlePos)) { picking = "titlepos" }
                        PickRow(tr("Font", "Font"), labelOf(fontOpts, font)) { picking = "font" }
                        ToggleRow(tr("Show title", "Tampilkan judul"), showTitle) { showTitle = it }
                        ToggleRow(tr("Show streak", "Tampilkan streak"), showStreak) { showStreak = it }
                    }
                    "lagu" -> {
                        PickRow(tr("Source", "Sumber"), labelOf(sourceOpts, source)) { picking = "source" }
                        Text(
                            trd("Selected ${picked.size} of 10", "Dipilih ${picked.size} dari 10"),
                            style = AppTheme.type.footnote, color = c.secondaryLabel,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                        )
                        pool.take(10).forEach { s ->
                            SongRow(s, picked.contains(s.id)) { toggleSong(s.id) }
                        }
                    }
                    "ekspor" -> {
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ActionButton(Icons.Rounded.Download, tr("Save", "Simpan"), accent = true, enabled = !busy, modifier = Modifier.weight(1f)) { doSavePng() }
                            ActionButton(Icons.Rounded.Download, tr("Video", "Video"), accent = false, enabled = !busy, modifier = Modifier.weight(1f)) { doSaveVideo() }
                            ActionButton(Icons.Rounded.Share, tr("Share", "Bagikan"), accent = false, enabled = !busy, modifier = Modifier.weight(1f)) { doSharePng() }
                        }
                    }
                    else -> {}
                }
                Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }

    if (confirmClose) {
        val onAccent = if (c.accent.luminance() > 0.5f) Color.Black else Color.White
        Dialog(onDismissRequest = { confirmClose = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().tapOutside { confirmClose = false }, contentAlignment = Alignment.Center) {
            Column(
                Modifier.consumeTaps().glassCard(22.dp).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(tr("Leave poster?", "Keluar dari poster?"), style = AppTheme.type.headline, color = c.label)
                Spacer(Modifier.height(4.dp))
                Text(tr("Changes not saved.", "Perubahan belum disimpan."), style = AppTheme.type.footnote, color = c.secondaryLabel)
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.accent)
                        .clickable { confirmClose = false; onClose() }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(tr("Leave", "Keluar"), style = AppTheme.type.body, color = onAccent) }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.fill)
                        .clickable { confirmClose = false }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(tr("Stay here", "Tetap di sini"), style = AppTheme.type.body, color = c.label) }
            }
            }
        }
    }

    when (picking) {
        "bg" -> PickDialog(tr("Background", "Latar"), bgOpts, bg, { v -> pickBg(v) }) { picking = null }
        "bgcolor" -> PickDialog(tr("Background color", "Warna latar"), colorOpts, bgColor, { v -> bgColor = v }) { picking = null }
        "glass" -> PickDialog(tr("Glass effect", "Efek kaca"), glassOpts, glass, { v -> glass = v }) { picking = null }
        "blur" -> PickDialog(tr("Blur", "Buram"), blurOpts, blurLevel, { v -> blurLevel = v }) { picking = null }
        "cut" -> cutSource?.let { src ->
            StickerCutDialog(
                source = src,
                onUse = { bmp ->
                    val uid = "st${System.nanoTime()}"
                    stickers.add(PosterSticker(uid, StickerKind.USER, bmp, size = 0.32f))
                    selSticker = uid
                    cutSource = null
                    picking = null
                    sheetTab = "stiker"
                },
                onDismiss = { cutSource = null; picking = null },
            )
        }
        "fx" -> PickDialog(tr("Photo effect", "Efek foto"), fxOpts, photoFx, { v -> photoFx = v }) { picking = null }
        "person" -> PickDialog(tr("Person in front", "Orang di depan"), personOpts, personOn, { v -> personOn = v }) { picking = null }
        "dark" -> PickDialog(tr("Darken", "Gelapkan"), darkOpts, darkLevel, { v -> darkLevel = v }) { picking = null }
        "layout" -> PickDialog(tr("Layout", "Susunan"), layoutOpts, layoutKey, { v -> layoutKey = v; clearOverrides() }) { picking = null }
        "count" -> PickDialog(tr("Number of songs", "Jumlah lagu"), countOpts, count, { v -> count = v; clearOverrides() }) { picking = null }
        "size" -> PickDialog(tr("Card size", "Ukuran kartu"), sizeOpts, cardSize, { v -> cardSize = v; clearOverrides() }) { picking = null }
        "ratio" -> PickDialog(tr("Ratio", "Rasio"), ratioOpts, ratio, { v -> ratio = v }) { picking = null }
        "quality" -> PickDialog(tr("Save quality", "Kualitas simpan"), QUALITIES, quality, { v -> quality = v }) { picking = null }
        "titlepos" -> PickDialog(tr("Title position", "Posisi judul"), titlePosOpts, titlePos, { v -> titlePos = v }) { picking = null }
        "font" -> PickDialog(tr("Font", "Font"), fontOpts, font, { v -> font = v }) { picking = null }
        "source" -> PickDialog(tr("Source", "Sumber"), sourceOpts, source, { v -> source = v; touched = false; clearOverrides() }) { picking = null }
        "replace" -> ReplaceSongDialog(
            connection = connection,
            pool = pool,
            taken = picked.toList(),
            onPick = { s ->
                extra[s.id] = s
                replaceSong(selected ?: "", s.id)
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

@Composable
private fun PosterPreview(
    fw: Dp, fh: Dp, items: List<PItem>, st: PosterStyle, selected: String?,
    onSelect: (String?) -> Unit, onMove: (String, Float, Float) -> Unit,
    stickers: List<PosterSticker>, selSticker: String?,
    onStickerDrag: (String, Float, Float) -> Unit, onStickerSelect: (String?) -> Unit,
) {
    val c = AppTheme.colors
    val density = LocalDensity.current
    val wPx = with(density) { fw.toPx() }
    val hPx = with(density) { fh.toPx() }
    val moveNow by rememberUpdatedState(onMove)
    val stickersNow by rememberUpdatedState(stickers)
    val stickerMove by rememberUpdatedState(onStickerDrag)
    val stickerSelect by rememberUpdatedState(onStickerSelect)
    val dragId = remember { mutableStateOf<String?>(null) }
    val firstCover = items.firstOrNull()?.song?.thumbnailUrl
    val photo = st.photo
    // The Auvalys motion engine (poster/motion): the cards bob and tilt, the light sweeps, the photo breathes.
    val posterHPx = 1080f * (fh / fw)
    val engine = remember(items.map { it.card.x to it.card.y }, posterHPx) {
        PosterMotion(
            lengthMs = 8000L,
            rest = items.map { MotionCard(it.card.x * 1080f, it.card.y * posterHPx) },
            posterW = 1080,
            posterH = posterHPx.roundToInt(),
        )
    }
    var nowMs by remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(engine) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { nowMs = (it - start) / 1_000_000.0 }
    }
    val pose = engine.pose(nowMs)
    val perPoster = fw / 1080f
    val pxPerPoster = wPx / 1080f
    val family = if (st.font == "mono") FontFamily.Monospace else FontFamily.Default
    val weight = when (st.font) {
        "tebal" -> FontWeight.Black
        "tipis" -> FontWeight.Light
        else -> FontWeight.ExtraBold
    }
    Box(
        Modifier.size(width = fw, height = fh).clip(RoundedCornerShape(22.dp)).background(Color(0xFF0C0C0F))
            .clickable { onSelect(null) },
    ) {
        val capMod = when (st.titlePos) {
            "tengah" -> Modifier.align(Alignment.Center)
            "bawah" -> Modifier.align(Alignment.BottomCenter).padding(bottom = fh * 0.12f)
            else -> Modifier.align(Alignment.TopCenter).padding(top = fh * 0.06f)
        }
        when {
            st.bg == "foto" && photo != null -> {
                val img = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = pose.bgZoom; scaleY = pose.bgZoom
                    translationX = pose.bgDx * pxPerPoster; translationY = pose.bgDy * pxPerPoster
                }
                Image(
                    bitmap = photo.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = if (st.blur > 0) img.blur(st.blur.dp) else img,
                )
            }
            st.bg == "warna" -> Box(Modifier.fillMaxSize().background(Color(st.bgColor)))
            st.bg == "gradien" -> Box(Modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(Color(0xFF7A2E3E), Color(0xFF2A1B33), Color(0xFF0C0C0F))),
            ))
            firstCover != null -> Artwork(
                firstCover,
                Modifier.fillMaxSize().graphicsLayer { scaleX = 1.3f; scaleY = 1.3f }.blur(maxOf(st.blur, 24).dp),
                corner = 0.dp,
            )
            else -> Box(Modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(Color(COVER_COLORS[0].first), Color(COVER_COLORS[0].second))),
            ))
        }
        if (st.dark > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = st.dark)))

        Column(
            capMod.padding(horizontal = 12.dp).graphicsLayer {
                translationX = pose.frontDx * pxPerPoster; translationY = pose.frontDy * pxPerPoster
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (st.showTitle) Text(
                st.title, color = Color.White, fontFamily = family, fontWeight = weight, fontSize = 15.sp,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (st.lyric.isNotBlank()) Text(
                st.lyric, color = Color.White.copy(alpha = 0.92f), fontFamily = family,
                fontWeight = FontWeight.SemiBold, fontSize = 12.sp, textAlign = TextAlign.Center,
            )
        }

        items.withIndex().sortedBy { it.value.card.z }.forEach { (i, item) ->
            val id = item.song.id
            val p = item.card
            val isSel = selected == id
            val mc = pose.cards.getOrNull(i)
            Column(
                Modifier
                    .offset(
                        x = fw * p.x + perPoster * pose.cardMoves.getOrElse(i * 2) { 0f },
                        y = fh * p.y + perPoster * pose.cardMoves.getOrElse(i * 2 + 1) { 0f },
                    )
                    .width(fw * p.w)
                    .graphicsLayer {
                        rotationZ = p.rot + (mc?.turn ?: 0f)
                        rotationY = (mc?.tiltSide ?: 0f) * 0.25f
                        rotationX = (mc?.tiltForward ?: 0f) * 0.25f
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardColor(st.glass))
                    .border(
                        if (isSel) 2.dp else 1.dp,
                        if (isSel) c.accent else Color.White.copy(alpha = 0.28f),
                        RoundedCornerShape(14.dp),
                    )
                    .clickable { onSelect(id) }
                    .pointerInput(id, wPx, hPx) {
                        detectDragGestures(
                            onDragStart = { onSelect(id) },
                            onDrag = { change, drag ->
                                change.consume()
                                moveNow(id, drag.x / wPx, drag.y / hPx)
                            },
                        )
                    }
                    .drawWithContent {
                        drawContent()
                        // the light sweep: a soft band across the glass, card after card
                        val sweep = pose.sweeps.getOrElse(i) { -1f }
                        if (sweep >= 0f) {
                            val x0 = size.width * (-0.4f + sweep * 1.8f)
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.32f), Color.Transparent),
                                    start = Offset(x0, 0f),
                                    end = Offset(x0 + size.width * 0.4f, size.height),
                                ),
                            )
                        }
                    }
                    .padding(7.dp),
            ) {
                Artwork(item.song.thumbnailUrl, Modifier.fillMaxWidth().aspectRatio(1f), corner = 9.dp, small = true)
                Spacer(Modifier.height(5.dp))
                Text(item.song.title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.song.artists, color = Color.White.copy(alpha = 0.75f), fontSize = 9.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // The person in front of the cards, moved with the background so they stay on the photo.
        st.person?.let { pi ->
            Image(
                bitmap = pi.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = pose.bgZoom; scaleY = pose.bgZoom
                    translationX = pose.bgDx * pxPerPoster; translationY = pose.bgDy * pxPerPoster
                },
            )
        }

        // Stickers: drawn with the same code as the saved poster; touch to select, drag to move.
        if (stickers.isNotEmpty()) {
            Canvas(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { off ->
                            val hit = stickersNow.lastOrNull { stickerHit(it, off.x, off.y, size.width.toFloat(), size.height.toFloat()) }
                            dragId.value = hit?.uid
                            stickerSelect(hit?.uid)
                        },
                        onDragEnd = { dragId.value = null },
                        onDragCancel = { dragId.value = null },
                        onDrag = { change, drag ->
                            val id = dragId.value
                            if (id != null) {
                                change.consume()
                                stickerMove(id, drag.x / size.width, drag.y / size.height)
                            }
                        },
                    )
                },
            ) {
                val nc = drawContext.canvas.nativeCanvas
                val k = size.width / 1080f
                stickers.forEach { drawPosterSticker(nc, it, size.width, size.height, pose.frontDx * k, pose.frontDy * k) }
                // a thin frame around the selected sticker
                stickers.firstOrNull { it.uid == selSticker }?.let { s ->
                    val r = s.size * size.width / 2f
                    drawCircle(
                        color = c.accent,
                        radius = r,
                        center = Offset(s.x * size.width + pose.frontDx * k, s.y * size.height + pose.frontDy * k),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = fh * 0.04f).clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.4f)).padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
            Spacer(Modifier.width(6.dp))
            Text(
                if (st.showStreak) "Aurova  \u00B7  streak ${st.streak}" else "Aurova",
                color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
            )
        }
    }
}

private fun cardColor(glass: String): Color = when (glass) {
    "solid" -> Color(0xF0181820)
    "mati" -> Color(0xFF1C1C22)
    else -> Color.White.copy(alpha = 0.14f)
}

@Composable
private fun Pill(label: String, onClick: () -> Unit) {
    val c = AppTheme.colors
    Text(
        label, style = AppTheme.type.footnote, color = c.label, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(c.fill).clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun PosterTabs(current: String, onPick: (String) -> Unit) {
    val c = AppTheme.colors
    val tabs = listOf(
        "latar" to tr("Background", "Latar"), "susunan" to tr("Layout", "Susunan"),
        "teks" to tr("Text", "Teks"), "stiker" to tr("Stickers", "Stiker"),
        "lagu" to tr("Songs", "Lagu"), "ekspor" to tr("Export", "Ekspor"),
    )
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tabs.forEach { (key, label) ->
            val on = current == key
            Box(
                Modifier.clip(RoundedCornerShape(50))
                    .background(if (on) c.label else c.fill)
                    .clickable { onPick(key) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = AppTheme.type.footnote, color = if (on) c.background else c.label, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FieldLabel(label: String) {
    val c = AppTheme.colors
    Text(label, style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
}

@Composable
private fun PosterField(value: String, onChange: (String) -> Unit) {
    val c = AppTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = AppTheme.type.body.copy(color = c.label),
        cursorBrush = SolidColor(c.accent),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.fill)
            .padding(horizontal = 12.dp, vertical = 11.dp),
    )
}

@Composable
private fun SongRow(song: SongItem, checked: Boolean, onToggle: () -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable { onToggle() }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(song.thumbnailUrl, Modifier.size(40.dp), corner = 6.dp, small = true)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(song.title, style = AppTheme.type.body, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artists, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        GlassCheckbox(checked = checked, onCheckedChange = { onToggle() }, colors = CheckboxDefaults.colors(checkedColor = c.accent))
    }
}

@Composable
private fun ActionRow(label: String, onClick: () -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 4.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AppTheme.type.body, color = c.accent)
    }
}

@Composable
private fun PickRow(label: String, value: String, onClick: () -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 4.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
        Text(value, style = AppTheme.type.body, color = c.secondaryLabel)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.UnfoldMore, null, tint = c.secondaryLabel, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
        com.aurova.music.ui.components.GlassSwitch(
            checked = checked, onCheckedChange = onChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = Color(0xFF34C759), checkedThumbColor = Color.White),
        )
    }
}

@Composable
private fun <T> PickDialog(title: String, options: List<Pair<T, String>>, selected: T, onPick: (T) -> Unit, onDismiss: () -> Unit) {
    val c = AppTheme.colors
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().tapOutside { onDismiss() }, contentAlignment = Alignment.Center) {
        Column(
            Modifier.consumeTaps().glassCard(22.dp).padding(vertical = 8.dp)
                .heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
        ) {
            Text(title, style = AppTheme.type.headline, color = c.label, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
            options.forEach { (v, label) ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(v); onDismiss() }.padding(horizontal = 18.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                    if (v == selected) Icon(Icons.Rounded.Check, null, tint = c.accent)
                }
            }
        }
        }
    }
}

@Composable
private fun ActionButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, accent: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = AppTheme.colors
    val textOn = if (c.accent.luminance() > 0.5f) Color.Black else Color.White
    Row(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(if (accent) c.accent else c.fill)
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (accent) textOn else c.label, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = AppTheme.type.body, color = if (accent) textOn else c.label, fontWeight = FontWeight.SemiBold)
    }
}

/** Draws the poster into a bitmap at the chosen size (short side = quality). Matches the preview. */
private fun posterSize(ratio: Pair<Int, Int>, quality: Int): Pair<Int, Int> {
    val (rw, rh) = ratio
    return if (rw >= rh) Pair(Math.round(quality.toFloat() * rw / rh), quality) else Pair(quality, Math.round(quality.toFloat() * rh / rw))
}

private suspend fun renderPoster(items: List<PItem>, ratio: Pair<Int, Int>, quality: Int, st: PosterStyle, pose: MotionPose? = null): Bitmap =
    withContext(Dispatchers.IO) {
        val (w, h) = posterSize(ratio, quality)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        paintPoster(AndroidCanvas(bmp), w, h, items, loadCovers(items), st, pose)
        bmp
    }

private fun loadCovers(items: List<PItem>): Map<String, Bitmap?> =
    items.associate { it.song.id to it.song.thumbnailUrl?.let { u -> loadBitmap(u) } }

/**
 * Paints the poster on [cv]. With a [pose] of the Auvalys motion engine the background breathes, the title and lyric
 * move a little, each card bobs, tilts and turns, and the light sweeps across it; without one it is the still poster.
 */
private fun paintPoster(
    cv: AndroidCanvas, w: Int, h: Int, items: List<PItem>, covers: Map<String, Bitmap?>, st: PosterStyle, pose: MotionPose?,
) {
    val fw = w.toFloat()
    val fh = h.toFloat()
    // poster pixels of the motion engine (1080 px wide) to this size
    val k = fw / 1080f
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val photo = st.photo
    val firstCover = items.firstOrNull()?.let { covers[it.song.id] }
    val blurPx = st.blur * fw / 250f

    // Background, same order as the preview.
    if (pose != null) {
        cv.save()
        cv.scale(pose.bgZoom, pose.bgZoom, fw / 2, fh / 2)
        cv.translate(pose.bgDx * k, pose.bgDy * k)
    }
    if (st.bg == "foto" && photo != null) {
        drawCover(cv, photo, w, h, blurPx)
    } else if (st.bg == "warna") {
        cv.drawColor(st.bgColor)
    } else if (st.bg == "gradien") {
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = android.graphics.LinearGradient(0f, 0f, fw * 0.4f, fh,
            intArrayOf(0xFF7A2E3E.toInt(), 0xFF2A1B33.toInt(), 0xFF0C0C0F.toInt()), null, android.graphics.Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, fw, fh, fillPaint)
        fillPaint.shader = null
    } else if (firstCover != null) {
        drawCover(cv, firstCover, w, h, maxOf(blurPx, 24f * fw / 250f))
    } else {
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = android.graphics.LinearGradient(0f, 0f, fw * 0.4f, fh,
            intArrayOf(COVER_COLORS[0].first, COVER_COLORS[0].second), null, android.graphics.Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, fw, fh, fillPaint)
        fillPaint.shader = null
    }
    if (pose != null) cv.restore()
    if (st.dark > 0f) {
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = android.graphics.Color.argb((st.dark * 255).toInt(), 0, 0, 0)
        cv.drawRect(0f, 0f, fw, fh, fillPaint)
    }

    // Title and lyric line (under the cards, as in the preview).
    val capFrac = when (st.titlePos) { "tengah" -> 0.5f; "bawah" -> 0.87f; else -> 0.07f }
    val capY = capFrac * fh
    val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt(); textAlign = Paint.Align.CENTER; typeface = fontFace(st.font, true)
    }
    cv.save()
    if (pose != null) cv.translate(pose.frontDx * k, pose.frontDy * k)
    if (st.showTitle) {
        capPaint.textSize = fw * 0.042f
        cv.drawText(st.title.take(40), fw / 2f, capY, capPaint)
    }
    if (st.lyric.isNotBlank()) {
        capPaint.textSize = fw * 0.03f
        capPaint.typeface = fontFace(st.font, false)
        cv.drawText(st.lyric.take(60), fw / 2f, capY + fw * 0.06f, capPaint)
    }
    cv.restore()

    // Cards, lowest z first.
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    items.withIndex().filter { !it.value.card.hidden }.sortedBy { it.value.card.z }.forEach { (i, item) ->
        val p = item.card
        val cw = p.w * fw
        val ch = cw * 1.28f
        val dx = pose?.cardMoves?.getOrElse(i * 2) { 0f }?.times(k) ?: 0f
        val dy = pose?.cardMoves?.getOrElse(i * 2 + 1) { 0f }?.times(k) ?: 0f
        val motion = pose?.cards?.getOrNull(i)
        val x = p.x * fw + dx
        val y = p.y * fh + dy
        val pad = cw * 0.05f
        cv.save()
        cv.translate(x + cw / 2, y + ch / 2)
        cv.rotate(p.rot + (motion?.turn ?: 0f))
        if (motion != null) {
            // the tilt, drawn as the foreshortening it makes (a close stand-in for the preview's 3-D tilt)
            cv.scale(
                kotlin.math.cos(Math.toRadians((motion.tiltSide * 0.25).toDouble())).toFloat(),
                kotlin.math.cos(Math.toRadians((motion.tiltForward * 0.25).toDouble())).toFloat(),
            )
        }
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = null
        fillPaint.color = when (st.glass) {
            "solid" -> 0xF0181820.toInt()
            "mati" -> 0xFF1C1C22.toInt()
            else -> 0x8C1E1E26.toInt()
        }
        cv.drawRoundRect(RectF(-cw / 2, -ch / 2, cw / 2, ch / 2), cw * 0.07f, cw * 0.07f, fillPaint)
        val cs = cw - pad * 2
        val rect = RectF(-cs / 2, -ch / 2 + pad, cs / 2, -ch / 2 + pad + cs)
        val cover = covers[item.song.id]
        if (cover != null) {
            val clip = android.graphics.Path().apply {
                addRoundRect(rect, cw * 0.05f, cw * 0.05f, android.graphics.Path.Direction.CW)
            }
            cv.save()
            cv.clipPath(clip)
            cv.drawBitmap(cover, null, rect, imgPaint)
            cv.restore()
        } else {
            val cc = COVER_COLORS[coverIndex(item.song.id)]
            fillPaint.shader = android.graphics.LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                cc.first, cc.second, android.graphics.Shader.TileMode.CLAMP)
            cv.drawRoundRect(rect, cw * 0.05f, cw * 0.05f, fillPaint)
            fillPaint.shader = null
        }
        textPaint.color = 0xFFFFFFFF.toInt()
        textPaint.textSize = cw * 0.09f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, 700, false)
        cv.drawText(item.song.title.take(24), -cs / 2, -ch / 2 + pad + cs + cw * 0.12f, textPaint)
        textPaint.color = 0xBFFFFFFF.toInt()
        textPaint.textSize = cw * 0.075f
        textPaint.typeface = Typeface.DEFAULT
        cv.drawText(item.song.artists.take(28), -cs / 2, -ch / 2 + pad + cs + cw * 0.22f, textPaint)

        // the light sweep: a soft band across the glass, card after card
        val sweep = pose?.sweeps?.getOrElse(i) { -1f } ?: -1f
        if (sweep >= 0f) {
            cv.save()
            cv.clipPath(android.graphics.Path().apply {
                addRoundRect(RectF(-cw / 2, -ch / 2, cw / 2, ch / 2), cw * 0.07f, cw * 0.07f, android.graphics.Path.Direction.CW)
            })
            val x0 = -cw / 2 + cw * (-0.4f + sweep * 1.8f)
            fillPaint.style = Paint.Style.FILL
            fillPaint.shader = android.graphics.LinearGradient(x0, 0f, x0 + cw * 0.4f, 0f,
                intArrayOf(0x00FFFFFF, 0x52FFFFFF, 0x00FFFFFF), null, android.graphics.Shader.TileMode.CLAMP)
            cv.drawRect(-cw / 2, -ch / 2, cw / 2, ch / 2, fillPaint)
            fillPaint.shader = null
            cv.restore()
        }
        cv.restore()
    }

    // The person in front of the cards, on the same crop and motion as the photo behind them.
    st.person?.let { person ->
        cv.save()
        cv.scale(pose?.bgZoom ?: 1f, pose?.bgZoom ?: 1f, fw / 2, fh / 2)
        cv.translate((pose?.bgDx ?: 0f) * k, (pose?.bgDy ?: 0f) * k)
        drawCover(cv, person, w, h, 0f)
        cv.restore()
    }

    // Stickers, above the cards (the motion's depth shift applies to them too).
    st.stickers.forEach { drawPosterSticker(cv, it, fw, fh, (pose?.frontDx ?: 0f) * k, (pose?.frontDy ?: 0f) * k) }

    // Watermark (always on).
    run {
        val fs = fw * 0.03f
        val label = if (st.showStreak) "Aurova  \u00B7  streak ${st.streak}" else "Aurova"
        val wp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt(); textSize = fs; typeface = Typeface.create(Typeface.DEFAULT, 700, false)
        }
        val tw = wp.measureText(label)
        val ph = fs * 2.3f
        val pw = tw + ph * 1.1f
        val px0 = fw / 2f - pw / 2f
        val py = fh * 0.95f - ph / 2f
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = null
        fillPaint.color = 0x66000000
        cv.drawRoundRect(RectF(px0, py, px0 + pw, py + ph), ph / 2, ph / 2, fillPaint)
        fillPaint.color = 0xFFFFFFFF.toInt()
        cv.drawCircle(px0 + ph * 0.5f, py + ph / 2, ph * 0.2f, fillPaint)
        cv.drawText(label, px0 + ph * 0.85f, py + ph / 2 + fs * 0.35f, wp)
    }
}

/**
 * Renders the poster with the Auvalys motion as an MP4 (H.264, 30 fps, [lengthMs] long, one loop). Saved to Movies/Aurova.
 * [onProgress] gets 0..1. Returns the saved Uri, or null when it failed.
 */
private suspend fun renderPosterVideo(
    ctx: Context, items: List<PItem>, ratio: Pair<Int, Int>, quality: Int, st: PosterStyle,
    lengthMs: Long = 8000L, onProgress: (Float) -> Unit,
): Uri? = withContext(Dispatchers.IO) {
    val (w0, h0) = posterSize(ratio, quality)
    val w = w0 and 1.inv() // the encoder wants even sizes
    val h = h0 and 1.inv()
    val fps = 30
    val frames = (lengthMs * fps / 1000).toInt()
    val covers = loadCovers(items)
    val engine = PosterMotion(
        lengthMs = lengthMs,
        rest = items.map { MotionCard(it.card.x * 1080f, it.card.y * 1080f * h / w) },
        posterW = 1080,
        posterH = Math.round(1080f * h / w),
    )
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val file = File(ctx.cacheDir, "poster_${System.currentTimeMillis()}.mp4")
    try {
        encodeMp4(file, w, h, fps, frames) { i ->
            val pose = engine.pose(i * 1000.0 / fps)
            paintPoster(AndroidCanvas(bmp), w, h, items, covers, st, pose)
            onProgress((i + 1f) / frames)
            bmp
        }
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "aurova_poster_${System.currentTimeMillis()}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Aurova")
        }
        val uri = ctx.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
        val ok = ctx.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) }; true } ?: false
        if (ok) uri else null
    } catch (e: Exception) {
        null
    } finally {
        bmp.recycle()
        file.delete()
    }
}

/** H.264 MP4 from [frame]s (each a bitmap of w x h, opaque), using the device's encoder. */
private fun encodeMp4(file: File, w: Int, h: Int, fps: Int, frames: Int, frame: (Int) -> Bitmap) {
    val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
        setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
        setInteger(MediaFormat.KEY_BIT_RATE, (w * h * fps * 0.12f).toInt())
        setInteger(MediaFormat.KEY_FRAME_RATE, fps)
        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
    }
    val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
    codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
    codec.start()
    val muxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    var track = -1
    var started = false
    var fed = 0
    var inputDone = false
    var finished = false
    val info = MediaCodec.BufferInfo()
    try {
        while (!finished) {
            if (!inputDone) {
                val idx = codec.dequeueInputBuffer(10_000)
                if (idx >= 0) {
                    val pts = fed * 1_000_000L / fps
                    if (fed >= frames) {
                        codec.queueInputBuffer(idx, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        val image = checkNotNull(codec.getInputImage(idx)) { "no input image" }
                        try {
                            writeYuv(frame(fed), image)
                        } finally {
                            image.close()
                        }
                        codec.queueInputBuffer(idx, 0, w * h * 3 / 2, pts, 0)
                        fed++
                    }
                }
            }
            val out = codec.dequeueOutputBuffer(info, 10_000)
            when {
                out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    track = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    started = true
                }
                out >= 0 -> {
                    val buf = codec.getOutputBuffer(out)
                    if (buf != null && started && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        muxer.writeSampleData(track, buf, info)
                    }
                    codec.releaseOutputBuffer(out, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) finished = true
                }
            }
        }
    } finally {
        runCatching { codec.stop() }
        codec.release()
        if (started) runCatching { muxer.stop() }
        muxer.release()
    }
}

/** ARGB pixels to the encoder's YUV 4:2:0 planes (BT.601, limited range). */
private fun writeYuv(bmp: Bitmap, image: android.media.Image) {
    val w = bmp.width
    val h = bmp.height
    val argb = IntArray(w * h)
    bmp.getPixels(argb, 0, w, 0, 0, w, h)
    val yP = image.planes[0]
    val uP = image.planes[1]
    val vP = image.planes[2]
    val yBuf = yP.buffer
    val uBuf = uP.buffer
    val vBuf = vP.buffer
    for (y in 0 until h) {
        val row = y * yP.rowStride
        for (x in 0 until w) {
            val c = argb[y * w + x]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val yy = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
            yBuf.put(row + x * yP.pixelStride, yy.coerceIn(0, 255).toByte())
        }
    }
    for (y in 0 until h / 2) {
        for (x in 0 until w / 2) {
            var sr = 0
            var sg = 0
            var sb = 0
            for (dy in 0..1) for (dx in 0..1) {
                val c = argb[(2 * y + dy) * w + 2 * x + dx]
                sr += (c shr 16) and 0xFF
                sg += (c shr 8) and 0xFF
                sb += c and 0xFF
            }
            val r = sr / 4
            val g = sg / 4
            val b = sb / 4
            val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
            val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
            uBuf.put(y * uP.rowStride + x * uP.pixelStride, u.toByte())
            vBuf.put(y * vP.rowStride + x * vP.pixelStride, v.toByte())
        }
    }
}

private fun fontFace(font: String, bold: Boolean): Typeface = when (font) {
    "mono" -> Typeface.create(Typeface.MONOSPACE, if (bold) 700 else 400, false)
    "tebal" -> Typeface.create(Typeface.DEFAULT, if (bold) 900 else 500, false)
    "tipis" -> Typeface.create(Typeface.DEFAULT, 300, false)
    else -> Typeface.create(Typeface.DEFAULT, if (bold) 800 else 400, false)
}

/** Draws [src] centred and cropped to fill w x h, softened by [blurPx]. */
private fun drawCover(cv: AndroidCanvas, src: Bitmap, w: Int, h: Int, blurPx: Float) {
    val s = maxOf(w.toFloat() / src.width, h.toFloat() / src.height)
    val sw = w / s
    val sh = h / s
    val l = maxOf(0f, (src.width - sw) / 2f)
    val t = maxOf(0f, (src.height - sh) / 2f)
    val crop = Rect(l.toInt(), t.toInt(), minOf(src.width, (l + sw).toInt()), minOf(src.height, (t + sh).toInt()))
    val dst = RectF(0f, 0f, w.toFloat(), h.toFloat())
    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    if (blurPx < 1f) {
        cv.drawBitmap(src, crop, dst, p)
        return
    }
    // Shrink, then stretch back with filtering: a soft blur that needs no GPU effect.
    val k = maxOf(2f, blurPx / 4f + 1f)
    val smallW = maxOf(1, (w / k).toInt())
    val smallH = maxOf(1, (h / k).toInt())
    val small = Bitmap.createBitmap(smallW, smallH, Bitmap.Config.ARGB_8888)
    AndroidCanvas(small).drawBitmap(src, crop, RectF(0f, 0f, smallW.toFloat(), smallH.toFloat()), p)
    cv.drawBitmap(small, null, dst, p)
    small.recycle()
}

private fun loadBitmap(url: String): Bitmap? = runCatching {
    URL(com.enes.innertube.hiResThumbnail(url, 544)).openStream().use { BitmapFactory.decodeStream(it) }
}.getOrNull()

/** Reads a gallery photo, scaled down so its long side is at most 1440 px. */
private fun loadPhoto(ctx: Context, uri: Uri): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1440) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}.getOrNull()

private fun savePng(ctx: Context, bmp: Bitmap): Uri? {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "aurova_poster_${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Aurova")
    }
    val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
    val ok = ctx.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: false
    return if (ok) uri else null
}

/** Pick a song for one card: search, your history, or a playlist. Tapping outside closes it. */
@Composable
private fun ReplaceSongDialog(
    connection: PlayerConnection,
    pool: List<SongItem>,
    taken: List<String>,
    onPick: (SongItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = AppTheme.colors
    var tab by remember { mutableStateOf("cari") }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SongItem>>(emptyList()) }
    var openPlaylist by remember { mutableStateOf<com.aurova.music.data.LocalPlaylists.Playlist?>(null) }
    val playlists by com.aurova.music.data.LocalPlaylists.all.collectAsStateWithLifecycle()

    LaunchedEffect(query) {
        if (query.isBlank()) { results = emptyList(); return@LaunchedEffect }
        delay(400)
        results = connection.searchSongList(query.trim())
    }

    val shown: List<SongItem> = when (tab) {
        "cari" -> results
        "riwayat" -> pool
        else -> openPlaylist?.songs.orEmpty()
    }.filter { it.id !in taken }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().tapOutside { onDismiss() }.padding(16.dp), contentAlignment = Alignment.Center) {
            Column(
                Modifier.consumeTaps().fillMaxWidth().glassCard(26.dp).padding(16.dp),
            ) {
                Text(tr("Change song", "Ganti lagu"), style = AppTheme.type.headline, color = c.label)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("cari" to tr("Search", "Cari"), "riwayat" to tr("History", "Riwayat"), "playlist" to tr("Playlist", "Playlist")).forEach { (id, label) ->
                        val on = tab == id
                        Box(
                            Modifier.clip(RoundedCornerShape(50))
                                .background(if (on) c.label else c.fill)
                                .clickable { tab = id; openPlaylist = null }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text(label, style = AppTheme.type.subhead, color = if (on) c.background else c.label)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (tab == "cari") {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = AppTheme.type.body.copy(color = c.label),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.fill).padding(horizontal = 14.dp, vertical = 12.dp),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text(tr("Search a song", "Cari lagu"), style = AppTheme.type.body, color = c.secondaryLabel)
                            inner()
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (tab == "playlist" && openPlaylist != null) {
                    Text(
                        "\u2039 " + openPlaylist!!.name, style = AppTheme.type.subhead, color = c.accent,
                        modifier = Modifier.clickable { openPlaylist = null }.padding(vertical = 6.dp),
                    )
                }
                if (tab == "playlist" && openPlaylist == null) {
                    if (playlists.isEmpty()) {
                        Text(tr("No playlists yet.", "Belum ada playlist."), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(vertical = 12.dp))
                    }
                    LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        items(playlists, key = { it.id }) { pl ->
                            Row(
                                Modifier.fillMaxWidth().clickable { openPlaylist = pl }.padding(vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Artwork(pl.songs.firstOrNull()?.thumbnailUrl, Modifier.size(44.dp), corner = 8.dp, small = true)
                                Spacer(Modifier.width(12.dp))
                                Text(pl.name, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${pl.songs.size}", style = AppTheme.type.footnote, color = c.secondaryLabel)
                            }
                        }
                    }
                } else {
                    if (tab == "cari" && query.isNotBlank() && results.isEmpty()) {
                        Text(tr("No results yet.", "Belum ada hasil."), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(vertical = 12.dp))
                    }
                    LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        items(shown, key = { it.id }) { s ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onPick(s) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Artwork(s.thumbnailUrl, Modifier.size(44.dp), corner = 8.dp, small = true)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(s.title, style = AppTheme.type.body, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(s.artists, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
