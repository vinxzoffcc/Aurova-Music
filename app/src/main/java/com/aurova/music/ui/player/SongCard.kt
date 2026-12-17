package com.aurova.music.ui.player

import com.aurova.music.ui.components.glassCard

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.aurova.music.R
import com.aurova.music.ui.components.SoftBlurTransformation
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.enes.innertube.models.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Song cards for stories (1080×1920): cover, title and artist, in four styles. */
object SongCard {
    val styles = listOf("Kaca", "Sampul", "Foto", "Piringan")
    private const val W = 1080
    private const val H = 1920
    private const val FALLBACK = 0xFF3A3A40.toInt()

    suspend fun cover(context: Context, song: SongItem): Bitmap? = withContext(Dispatchers.IO) {
        val url = song.thumbnailUrl ?: return@withContext null
        val req = ImageRequest.Builder(context).data(com.enes.innertube.hiResThumbnail(url, 544)).allowHardware(false).build()
        (SingletonImageLoader.get(context).execute(req) as? SuccessResult)?.image?.toBitmap()
    }

    suspend fun render(context: Context, song: SongItem, cover: Bitmap?, style: Int): Bitmap = withContext(Dispatchers.Default) {
        val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val pal = cover?.let { Palette.from(it).generate() }
        val main = pal?.let { it.getVibrantColor(it.getDominantColor(FALLBACK)) } ?: FALLBACK
        val deep = pal?.let { it.getDarkMutedColor(it.getDarkVibrantColor(shade(main, 0.45f))) } ?: shade(FALLBACK, 0.4f)
        val inter = ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.DEFAULT
        fun tp(size: Float, weight: Int, color: Int = Color.WHITE) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = inter; textSize = size; this.color = color
            fontVariationSettings = "'wght' $weight, 'opsz' 32"; letterSpacing = -0.015f
        }
        fun text(s: String, p: TextPaint, x: Float, y: Float, width: Int, align: Layout.Alignment, lines: Int) {
            val l = StaticLayout.Builder.obtain(s, 0, s.length, p, width).setAlignment(align)
                .setEllipsize(TextUtils.TruncateAt.END).setMaxLines(lines).build()
            c.save(); c.translate(x, y); l.draw(c); c.restore()
        }
        val title = song.title
        val artist = song.artists
        when (style) {
            0 -> { // Glass: blurred cover backdrop, floating cover with glow
                if (cover != null) {
                    val b = SoftBlurTransformation(width = 64, radius = 6).transform(cover, coil3.size.Size.ORIGINAL)
                    crop(c, b, RectF(0f, 0f, W.toFloat(), H.toFloat()))
                    c.drawColor(Color.argb(110, 0, 0, 0))
                } else c.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, H.toFloat(), main, deep, Shader.TileMode.CLAMP) })
                val box = RectF(130f, 420f, 950f, 1240f)
                c.drawRoundRect(RectF(box.left, box.top + 40f, box.right, box.bottom + 40f), 70f, 70f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 0, 0, 0); maskFilter = BlurMaskFilter(70f, BlurMaskFilter.Blur.NORMAL) })
                roundCover(c, cover, box, 70f, main)
                text(title, tp(70f, 800), 110f, 1330f, 860, Layout.Alignment.ALIGN_CENTER, 2)
                text(artist, tp(46f, 500, Color.argb(190, 255, 255, 255)), 110f, 1500f, 860, Layout.Alignment.ALIGN_CENTER, 1)
            }
            1 -> { // Poster: colour field, cover on top, huge title
                c.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), main, deep, Shader.TileMode.CLAMP) })
                roundCover(c, cover, RectF(80f, 150f, 1000f, 1070f), 36f, main)
                text(title, tp(120f, 900), 80f, 1150f, 920, Layout.Alignment.ALIGN_NORMAL, 3)
                text(artist, tp(54f, 600, Color.argb(210, 255, 255, 255)), 80f, 1590f, 920, Layout.Alignment.ALIGN_NORMAL, 1)
                text("Aurova", tp(38f, 700, Color.argb(150, 255, 255, 255)), 80f, 1780f, 400, Layout.Alignment.ALIGN_NORMAL, 1)
            }
            2 -> { // Polaroid: light paper, framed cover, tilted
                c.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, H.toFloat(), Color.rgb(246, 240, 230), Color.rgb(226, 216, 200), Shader.TileMode.CLAMP) })
                c.save(); c.rotate(-4f, W / 2f, H / 2f)
                val frame = RectF(150f, 330f, 930f, 1330f)
                c.drawRoundRect(RectF(frame.left, frame.top + 24f, frame.right, frame.bottom + 24f), 18f, 18f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 0, 0, 0); maskFilter = BlurMaskFilter(40f, BlurMaskFilter.Blur.NORMAL) })
                c.drawRoundRect(frame, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
                roundCover(c, cover, RectF(frame.left + 50f, frame.top + 50f, frame.right - 50f, frame.top + 50f + 680f), 6f, main)
                text(title, tp(58f, 800, Color.rgb(30, 28, 26)), frame.left + 50f, frame.top + 790f, 680, Layout.Alignment.ALIGN_NORMAL, 1)
                text(artist, tp(42f, 500, Color.rgb(110, 104, 96)), frame.left + 50f, frame.top + 870f, 680, Layout.Alignment.ALIGN_NORMAL, 1)
                c.restore()
            }
            else -> { // Vinyl: dark, round cover as a record
                c.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, H.toFloat(), shade(deep, 0.5f), Color.BLACK, Shader.TileMode.CLAMP) })
                val cx = W / 2f; val cy = 800f; val r = 400f
                c.drawCircle(cx, cy, r + 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 18, 20) })
                if (cover != null) {
                    c.save()
                    val p = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
                    c.clipPath(p); crop(c, cover, RectF(cx - r, cy - r, cx + r, cy + r)); c.restore()
                } else c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = main })
                for (i in 1..5) c.drawCircle(cx, cy, r - i * 55f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; strokeWidth = 2f; color = Color.argb(40, 0, 0, 0) })
                c.drawCircle(cx, cy, 62f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 12, 14) })
                c.drawCircle(cx, cy, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(200, 255, 255, 255) })
                text(title, tp(68f, 800), 110f, 1330f, 860, Layout.Alignment.ALIGN_CENTER, 2)
                text(artist, tp(44f, 500, Color.argb(180, 255, 255, 255)), 110f, 1500f, 860, Layout.Alignment.ALIGN_CENTER, 1)
            }
        }
        if (style != 1) text("Aurova", tp(36f, 700, if (style == 2) Color.argb(130, 60, 56, 50) else Color.argb(130, 255, 255, 255)), 0f, 1780f, W, Layout.Alignment.ALIGN_CENTER, 1)
        out
    }

    suspend fun share(context: Context, song: SongItem, bmp: Bitmap) {
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            File(dir, "song_card.png").also { f -> f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".share", file)
        val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TEXT, "${song.title} — ${song.artists}").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun crop(c: Canvas, bmp: Bitmap, dst: RectF) {
        val s = maxOf(dst.width() / bmp.width, dst.height() / bmp.height)
        val sw = dst.width() / s; val sh = dst.height() / s
        val l = (bmp.width - sw) / 2f; val t = (bmp.height - sh) / 2f
        c.drawBitmap(bmp, android.graphics.Rect(l.toInt(), t.toInt(), (l + sw).toInt(), (t + sh).toInt()), dst, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun roundCover(c: Canvas, cover: Bitmap?, box: RectF, radius: Float, fill: Int) {
        c.save()
        c.clipPath(Path().apply { addRoundRect(box, radius, radius, Path.Direction.CW) })
        if (cover != null) crop(c, cover, box) else c.drawRect(box, Paint().apply { color = fill })
        c.restore()
    }

    private fun shade(color: Int, f: Float) = Color.rgb((Color.red(color) * f).toInt(), (Color.green(color) * f).toInt(), (Color.blue(color) * f).toInt())
}

/** Pick a style, see it, share it. */
@Composable
fun SongCardSheet(song: SongItem, onDismiss: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var style by remember { mutableIntStateOf(0) }
    var cover by remember { mutableStateOf<Bitmap?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var card by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(song.id) { cover = SongCard.cover(ctx, song); loaded = true }
    LaunchedEffect(style, loaded) { if (loaded) card = SongCard.render(ctx, song, cover, style) }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.glassCard(28.dp).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(tr("Story card", "Kartu lagu"), style = AppTheme.type.title3, color = c.label)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth(0.62f).aspectRatio(9f / 16f).clip(RoundedCornerShape(18.dp)).background(c.fill)) {
                card?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth()) }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SongCard.styles.forEachIndexed { i, n ->
                    Box(
                        Modifier.bounceClick(0.92f) { style = i }.clip(RoundedCornerShape(1000.dp))
                            .background(if (style == i) c.label else c.fill).padding(horizontal = 12.dp, vertical = 8.dp),
                    ) { Text(n, style = AppTheme.type.footnote, color = if (style == i) c.background else c.label, maxLines = 1) }
                }
            }
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier.fillMaxWidth().bounceClick(0.96f) { card?.let { b -> scope.launch { runCatching { SongCard.share(ctx, song, b) } } } }
                    .clip(RoundedCornerShape(1000.dp)).background(c.label).padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text(tr("Share", "Bagikan"), style = AppTheme.type.body, color = c.background) }
        }
    }
}
