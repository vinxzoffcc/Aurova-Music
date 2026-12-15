package com.aurova.music.ui.chat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurova.music.ui.theme.AppTheme

/** Stickers: built-in emoji stickers (sent as "emo:") and your own pictures (sent as WebP data). */
object Stickers {
    const val EMO = "emo:"
    const val IMG = "data:image/webp;base64,"
    val builtIn: List<String> = listOf(
        "😀", "😂", "🥹", "😍", "😎", "🤩", "😭", "😡", "🥳", "😴", "🙏", "👍",
        "👏", "🔥", "❤️", "💯", "🎵", "🎧", "🎤", "🎉", "🥂", "😱", "🤣", "💀",
    )
    private const val PREF = "aurova_stickers"
    private const val KEY = "list"

    fun saved(ctx: Context): List<String> = try {
        val a = org.json.JSONArray(ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, "[]"))
        List(a.length()) { a.getString(it) }
    } catch (e: Exception) { emptyList() }

    fun add(ctx: Context, data: String) {
        val list = (saved(ctx) + data).takeLast(30)
        val a = org.json.JSONArray()
        list.forEach { a.put(it) }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, a.toString()).apply()
    }

    /** Crops a picked picture to a square, shrinks it to 256px and keeps it as WebP. */
    fun fromUri(ctx: Context, uri: Uri): String? = try {
        val src = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
        val side = minOf(src.width, src.height)
        val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val small = Bitmap.createScaledBitmap(square, 256, 256, true)
        val out = java.io.ByteArrayOutputStream()
        @Suppress("DEPRECATION")
        small.compress(Bitmap.CompressFormat.WEBP, 90, out)
        IMG + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (e: Exception) { null }

    fun decode(data: String): Bitmap? = try {
        val b = Base64.decode(data.removePrefix(IMG), Base64.DEFAULT)
        BitmapFactory.decodeByteArray(b, 0, b.size)
    } catch (e: Exception) { null }
}

/** How a chat message body is shown: emoji sticker, picture sticker, or plain text. */
@Composable
fun ChatBody(text: String, color: Color) {
    when {
        text.startsWith(Stickers.EMO) -> Text(
            text.removePrefix(Stickers.EMO), fontSize = 64.sp, modifier = Modifier.padding(horizontal = 4.dp),
        )
        text.startsWith(Stickers.IMG) -> {
            val bmp = remember(text) { Stickers.decode(text) }
            if (bmp != null) Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.size(140.dp))
        }
        else -> Text(text, style = AppTheme.type.body, color = color, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

@Composable
fun MiniTab(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = AppTheme.colors
    Box(
        Modifier.clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = AppTheme.type.footnote, color = c.label) }
}

/** Emoji grid. Tapping one hands it to [onPick]. */
@Composable
fun EmojiGrid(modifier: Modifier, onPick: (String) -> Unit) {
    LazyVerticalGrid(columns = GridCells.Fixed(8), modifier = modifier) {
        items(EmojiList.all) { e ->
            Box(Modifier.size(40.dp).clickable { onPick(e) }, contentAlignment = Alignment.Center) {
                Text(e, style = AppTheme.type.title2)
            }
        }
    }
}

/** Sticker tab: built-in stickers, your saved pictures, and a + to add one from the gallery. */
@Composable
fun StickerGrid(modifier: Modifier, onSend: (String) -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    var mine by remember { mutableStateOf(Stickers.saved(ctx)) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) Stickers.fromUri(ctx, uri)?.let { Stickers.add(ctx, it); mine = Stickers.saved(ctx) }
    }
    LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = modifier) {
        item {
            Box(
                Modifier.padding(4.dp).size(72.dp).clip(RoundedCornerShape(16.dp)).background(c.fill).clickable { pick.launch("image/*") },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Add, null, tint = c.label) }
        }
        items(mine) { d ->
            Box(Modifier.padding(4.dp).size(72.dp).clip(RoundedCornerShape(16.dp)).clickable { onSend(d) }, contentAlignment = Alignment.Center) {
                val bmp = remember(d) { Stickers.decode(d) }
                if (bmp != null) Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.size(68.dp))
            }
        }
        items(Stickers.builtIn) { e ->
            Box(Modifier.padding(4.dp).size(72.dp).clip(RoundedCornerShape(16.dp)).clickable { onSend(Stickers.EMO + e) }, contentAlignment = Alignment.Center) {
                Text(e, fontSize = 36.sp)
            }
        }
    }
}

/** A short one-line preview of a message, for reply bars: stickers show as words, not raw data. */
fun previewText(text: String): String = when {
    text.startsWith(Stickers.IMG) -> "Stiker"
    text.startsWith(Stickers.EMO) -> text.removePrefix(Stickers.EMO)
    else -> text
}
