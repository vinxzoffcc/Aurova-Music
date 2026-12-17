package com.aurova.music.ui.player

import android.content.ClipData
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.components.Artwork
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.enes.innertube.models.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

/** Opened from a song's ⋯ menu. Holds the song the poster is for. */
object PosterHost {
    val song = kotlinx.coroutines.flow.MutableStateFlow<SongItem?>(null)
}

private val RATIOS = listOf("9:16 Story" to (9 to 16), "4:5 Feed" to (4 to 5), "1:1 Persegi" to (1 to 1), "16:9 Video" to (16 to 9))
private val LAYOUTS = listOf("lingkar" to "Lingkar", "kisi" to "Kisi", "utama" to "Utama")
private val QUALITIES = listOf(1080 to "1080p HD", 1440 to "1440p 2K", 2160 to "2160p 4K")
private val GLASSES = listOf("kaca" to "Kaca iOS", "solid" to "Solid", "mati" to "Mati")
private val BGS = listOf("sampul" to "Sampul lagu", "gradien" to "Gradien", "warna" to "Warna polos")

private val COVER_COLORS = listOf(
    0xFF2B5876.toInt() to 0xFF4E4376.toInt(), 0xFFF7971E.toInt() to 0xFFFFD200.toInt(),
    0xFF11998E.toInt() to 0xFF38EF7D.toInt(), 0xFFEE0979.toInt() to 0xFFFF6A00.toInt(),
    0xFF373B44.toInt() to 0xFF4286F4.toInt(), 0xFF8E2DE2.toInt() to 0xFF4A00E0.toInt(),
)

private data class Slot(val x: Float, val y: Float, val w: Float, val rot: Float)

private fun slots(layout: String, n: Int): List<Slot> = List(n) { i ->
    when (layout) {
        "kisi" -> {
            val cols = if (n <= 4) 2 else 3
            val rows = (n + cols - 1) / cols
            val cw = 0.92f / cols
            Slot(0.04f + (i % cols) * cw + 0.015f, 0.06f + (i / cols) * (0.88f / rows), cw - 0.03f, 0f)
        }
        "utama" -> {
            val mid = (n - 1) / 2f
            Slot(0.31f + (i - mid) * 0.03f, 0.30f + kotlin.math.abs(i - mid) * 0.025f, 0.38f,
                -14f + 28f * (if (n > 1) i / (n - 1f) else 0.5f))
        }
        else -> {
            val a = -Math.PI / 2 + i * 2 * Math.PI / n
            val r = if (n <= 4) 0.26 else 0.30
            Slot((0.5 + r * Math.cos(a) - 0.19).toFloat(), (0.52 + r * 1.45 * Math.sin(a) - 0.05).toFloat(), 0.38f, (Math.cos(a) * 6).toFloat())
        }
    }
}

@Composable
fun PosterSheet(song: SongItem, connection: PlayerConnection, onClose: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val history by connection.history.collectAsStateWithLifecycle()

    var ratio by remember { mutableStateOf(0) }
    var layout by remember { mutableStateOf("lingkar") }
    var count by remember { mutableStateOf(5) }
    var quality by remember { mutableStateOf(1080) }
    var glass by remember { mutableStateOf("kaca") }
    var bg by remember { mutableStateOf("sampul") }
    var showTitle by remember { mutableStateOf(true) }
    var showStreak by remember { mutableStateOf(true) }
    val streak = remember { com.aurova.music.data.Streak.count(ctx) }
    var shuffled by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val pool = remember(history, song) { (listOf(song) + history.map { it.song }).distinctBy { it.id } }
    val ordered = remember(pool, shuffled) { if (shuffled) pool.shuffled() else pool }
    val shown = remember(ordered, count) { ordered.take(count) }
    val (rw, rh) = RATIOS[ratio].second

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(c.background).padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Kembali"), tint = c.label,
                    modifier = Modifier.size(24.dp).clickable { onClose() })
                Spacer(Modifier.width(12.dp))
                Text(tr("Song poster", "Poster lagu"), style = AppTheme.type.title2, color = c.label, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.Shuffle, tr("Shuffle", "Acak"), tint = c.label,
                    modifier = Modifier.size(24.dp).clickable { shuffled = !shuffled })
            }

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.align(Alignment.CenterHorizontally).width(250.dp).aspectRatio(rw.toFloat() / rh)) {
                    PosterPreview(shown, layout, glass, bg, showTitle, showStreak, streak, song.title)
                }
                Spacer(Modifier.height(14.dp))

                PickRow(tr("Ratio", "Rasio"), RATIOS[ratio].first) { picking = "ratio" }
                PickRow(tr("Layout", "Susunan"), LAYOUTS.first { it.first == layout }.second) { picking = "layout" }
                PickRow(tr("Songs", "Jumlah lagu"), "$count") { picking = "count" }
                PickRow(tr("Background", "Latar"), BGS.first { it.first == bg }.second) { picking = "bg" }
                PickRow(tr("Glass effect", "Efek kaca"), GLASSES.first { it.first == glass }.second) { picking = "glass" }
                PickRow(tr("Save quality", "Kualitas simpan"), QUALITIES.first { it.first == quality }.second) { picking = "quality" }
                ToggleRow(tr("Show title", "Tampilkan judul"), showTitle) { showTitle = it }
                ToggleRow(tr("Show streak", "Tampilkan streak"), showStreak) { showStreak = it }
                Spacer(Modifier.height(12.dp))
            }

            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionButton(Icons.Rounded.Download, tr("Save", "Simpan"), accent = true, enabled = !busy, modifier = Modifier.weight(1f)) {
                    busy = true
                    scope.launch {
                        val bmp = renderPoster(shown, RATIOS[ratio].second, quality, layout, glass, bg, showTitle, showStreak, streak, song.title)
                        val uri = withContext(Dispatchers.IO) { savePng(ctx, bmp) }
                        busy = false
                        Toast.makeText(ctx, if (uri != null) tr("Saved to Pictures/Aurova", "Tersimpan di Pictures/Aurova") else tr("Failed to save", "Gagal menyimpan"), Toast.LENGTH_SHORT).show()
                    }
                }
                ActionButton(Icons.Rounded.Share, tr("Share", "Bagikan"), accent = false, enabled = !busy, modifier = Modifier.weight(1f)) {
                    busy = true
                    scope.launch {
                        val bmp = renderPoster(shown, RATIOS[ratio].second, quality, layout, glass, bg, showTitle, showStreak, streak, song.title)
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
            }
        }
    }

    when (picking) {
        "ratio" -> PickDialog(tr("Ratio", "Rasio"), RATIOS.mapIndexed { i, r -> i to r.first }, ratio, { ratio = it }) { picking = null }
        "layout" -> PickDialog(tr("Layout", "Susunan"), LAYOUTS, layout, { layout = it }) { picking = null }
        "count" -> PickDialog(tr("Songs", "Jumlah lagu"), listOf(3 to "3", 5 to "5", 7 to "7"), count, { count = it }) { picking = null }
        "bg" -> PickDialog(tr("Background", "Latar"), BGS, bg, { bg = it }) { picking = null }
        "glass" -> PickDialog(tr("Glass effect", "Efek kaca"), GLASSES, glass, { glass = it }) { picking = null }
        "quality" -> PickDialog(tr("Save quality", "Kualitas simpan"), QUALITIES, quality, { quality = it }) { picking = null }
    }
}

@Composable
private fun PosterPreview(songs: List<SongItem>, layout: String, glass: String, bg: String, showTitle: Boolean, showStreak: Boolean, streak: Int, caption: String) {
    val c = AppTheme.colors
    BoxWithConstraints(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))) {
        val w = maxWidth
        val h = maxHeight
        when (bg) {
            "gradien" -> Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF7A2E3E), Color(0xFF2A1B33), Color(0xFF0C0C0F)))))
            "warna" -> Box(Modifier.fillMaxSize().background(Color(0xFF2B5876)))
            else -> {
                val first = songs.firstOrNull()?.thumbnailUrl
                Box(Modifier.fillMaxSize().background(Color(0xFF0C0C0F))) {
                    if (first != null) Artwork(first, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.3f; scaleY = 1.3f }.blur(40.dp), corner = 0.dp)
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
                }
            }
        }
        if (showTitle) Text(
            caption, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = h * 0.05f).padding(horizontal = 12.dp),
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        val slotList = slots(layout, songs.size)
        songs.forEachIndexed { i, s ->
            val p = slotList[i]
            val cardBg = when (glass) {
                "solid" -> Color(0xF0181820)
                "mati" -> Color(0xFF1C1C22)
                else -> Color.White.copy(alpha = 0.14f)
            }
            Column(
                Modifier.offset(x = w * p.x, y = h * p.y).width(w * p.w).graphicsLayer { rotationZ = p.rot }
                    .clip(RoundedCornerShape(14.dp)).background(cardBg)
                    .padding(7.dp),
            ) {
                Artwork(s.thumbnailUrl, Modifier.fillMaxWidth().aspectRatio(1f), corner = 9.dp, small = true)
                Spacer(Modifier.height(5.dp))
                Text(s.title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.artists, color = Color.White.copy(alpha = 0.75f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = h * 0.04f).clip(CircleShape).background(Color.Black.copy(alpha = 0.4f)).padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
            Spacer(Modifier.width(6.dp))
            Text(if (showStreak) "Aurova  ·  streak $streak" else "Aurova", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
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
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(22.dp)).background(c.elevated).padding(vertical = 8.dp)) {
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

/** Draws the poster into a bitmap at the chosen size (short side = quality). */
private suspend fun renderPoster(
    songs: List<SongItem>, ratio: Pair<Int, Int>, quality: Int, layout: String, glass: String,
    bg: String, showTitle: Boolean, showStreak: Boolean, streak: Int, caption: String,
): Bitmap = withContext(Dispatchers.IO) {
    val (rw, rh) = ratio
    val (w, h) = if (rw >= rh) Pair(Math.round(quality.toFloat() * rw / rh), quality) else Pair(quality, Math.round(quality.toFloat() * rh / rw))
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = AndroidCanvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val bgPaint = Paint()
    bgPaint.shader = when (bg) {
        "warna" -> null
        "gradien" -> android.graphics.LinearGradient(0f, 0f, w * 0.4f, h.toFloat(), intArrayOf(0xFF7A2E3E.toInt(), 0xFF2A1B33.toInt(), 0xFF0C0C0F.toInt()), null, android.graphics.Shader.TileMode.CLAMP)
        else -> android.graphics.LinearGradient(0f, 0f, w * 0.4f, h.toFloat(), intArrayOf(COVER_COLORS[0].first, COVER_COLORS[0].second, 0xFF0C0C0F.toInt()), null, android.graphics.Shader.TileMode.CLAMP)
    }
    if (bg == "warna") bgPaint.color = 0xFF2B5876.toInt()
    cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val slotList = slots(layout, songs.size)
    val fam = Typeface.DEFAULT
    songs.forEachIndexed { i, s ->
        val p = slotList[i]
        val cw = p.w * w
        val ch = cw * 1.28f
        val x = p.x * w
        val y = p.y * h
        val pad = cw * 0.05f
        cv.save()
        cv.translate(x + cw / 2, y + ch / 2)
        cv.rotate(p.rot)
        val fill = when (glass) {
            "solid" -> 0xF0181820.toInt()
            "mati" -> 0xFF1C1C22.toInt()
            else -> 0x8C1E1E26.toInt()
        }
        paint.style = Paint.Style.FILL
        paint.color = fill
        cv.drawRoundRect(RectF(-cw / 2, -ch / 2, cw / 2, ch / 2), cw * 0.07f, cw * 0.07f, paint)
        val cs = cw - pad * 2
        val rect = RectF(-cs / 2, -ch / 2 + pad, cs / 2, -ch / 2 + pad + cs)
        val cover = s.thumbnailUrl?.let { loadBitmap(it) }
        if (cover != null) {
            cv.save()
            val clip = android.graphics.Path().apply { addRoundRect(rect, cw * 0.05f, cw * 0.05f, android.graphics.Path.Direction.CW) }
            cv.clipPath(clip)
            cv.drawBitmap(cover, null, rect, paint)
            cv.restore()
        } else {
            val cc = COVER_COLORS[i % COVER_COLORS.size]
            paint.shader = android.graphics.LinearGradient(rect.left, rect.top, rect.right, rect.bottom, cc.first, cc.second, android.graphics.Shader.TileMode.CLAMP)
            cv.drawRoundRect(rect, cw * 0.05f, cw * 0.05f, paint)
            paint.shader = null
        }
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.White.toArgb(); textSize = cw * 0.09f; typeface = Typeface.create(fam, Typeface.BOLD) }
        cv.drawText(s.title.take(24), -cs / 2, -ch / 2 + pad + cs + cw * 0.12f, tp)
        tp.textSize = cw * 0.075f; tp.typeface = fam; tp.color = 0xBFFFFFFF.toInt()
        cv.drawText(s.artists.take(28), -cs / 2, -ch / 2 + pad + cs + cw * 0.22f, tp)
        cv.restore()
    }

    val title = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = w * 0.045f; typeface = Typeface.create(fam, Typeface.BOLD); textAlign = Paint.Align.CENTER }
    if (showTitle) cv.drawText(caption.take(40), w / 2f, h * 0.08f, title)

    run {
        val fs = w * 0.03f
        val label = if (showStreak) "Aurova  \u00B7  streak $streak" else "Aurova"
        val wp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = fs; typeface = Typeface.create(fam, Typeface.BOLD) }
        val tw = wp.measureText(label)
        val ph = fs * 2.3f
        val pw = tw + ph * 1.1f
        val px0 = w / 2f - pw / 2f
        val py = h * 0.95f - ph / 2f
        paint.shader = null
        paint.color = 0x66000000
        cv.drawRoundRect(RectF(px0, py, px0 + pw, py + ph), ph / 2, ph / 2, paint)
        paint.color = 0xFFFFFFFF.toInt()
        cv.drawCircle(px0 + ph * 0.5f, py + ph / 2, ph * 0.2f, paint)
        cv.drawText(label, px0 + ph * 0.85f, py + ph / 2 + fs * 0.35f, wp)
    }
    bmp
}

private fun Color.toArgb(): Int = android.graphics.Color.argb(
    (alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt(),
)

private fun loadBitmap(url: String): Bitmap? = runCatching {
    URL(com.enes.innertube.hiResThumbnail(url, 544)).openStream().use { BitmapFactory.decodeStream(it) }
}.getOrNull()

private fun savePng(ctx: android.content.Context, bmp: Bitmap): Uri? {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "aurova_poster_${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Aurova")
    }
    val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
    val ok = ctx.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: false
    return if (ok) uri else null
}
