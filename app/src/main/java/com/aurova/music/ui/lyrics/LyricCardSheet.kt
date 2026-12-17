package com.aurova.music.ui.lyrics

import com.aurova.music.ui.components.sheetDragGesture

import com.aurova.music.ui.components.sheetDragOffset

import com.aurova.music.ui.components.rememberSheetDrag

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.aurova.music.ui.components.GlassButton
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class CardThemeStyle(val label: String) {
    COVER_BLUR("Cover"),
    DARK("Dark"),
    LIGHT("Light")
}

@Composable
fun LyricCardSheet(
    songTitle: String,
    artistName: String,
    artworkUrl: String?,
    selectedLines: List<String>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()

    var style by remember { mutableStateOf(CardThemeStyle.COVER_BLUR) }
    var isStoryRatio by remember { mutableStateOf(true) }

    val drag = rememberSheetDrag(onDismiss)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .sheetDragOffset(drag)
                .sheetDragGesture(drag)
                .background(Color(0xFF0E0E10))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lyric Card", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = if (isStoryRatio) "9:16 Story" else "1:1 Square",
                    color = Color(0xFFFF9F0A),
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { isStoryRatio = !isStoryRatio }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(if (isStoryRatio) 0.72f else 0.92f)
                    .aspectRatio(if (isStoryRatio) 9f / 16f else 1f)
                    .clip(RoundedCornerShape(24.dp))
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    }
            ) {
                LyricCardCanvas(
                    songTitle = songTitle,
                    artistName = artistName,
                    artworkUrl = artworkUrl,
                    lines = selectedLines,
                    style = style
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CardThemeStyle.entries.forEach { item ->
                    val active = item == style
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (active) Color.White else Color.White.copy(alpha = 0.1f))
                            .clickable { style = item }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = item.label,
                            color = if (active) Color.Black else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassButton(
                    label = "Simpan",
                    onClick = {
                        scope.launch {
                            val bmp = graphicsLayer.toImageBitmap().asAndroidBitmap()
                            val saved = saveBitmapToGallery(context, bmp)
                            Toast.makeText(
                                context,
                                if (saved) "Tersimpan ke galeri" else "Gagal menyimpan",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )

                GlassButton(
                    label = "Share",
                    onClick = {
                        scope.launch {
                            val bmp = graphicsLayer.toImageBitmap().asAndroidBitmap()
                            shareBitmap(context, bmp, "$songTitle - $artistName")
                        }
                    },
                    modifier = Modifier.weight(1f),
                    prominent = true,
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "Tutup",
                color = Color.Gray,
                fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onDismiss).padding(6.dp)
            )
        }
    }
}

@Composable
private fun LyricCardCanvas(
    songTitle: String,
    artistName: String,
    artworkUrl: String?,
    lines: List<String>,
    style: CardThemeStyle
) {
    val isLight = style == CardThemeStyle.LIGHT
    val textColor = if (isLight) Color(0xFF121214) else Color.White
    val subColor = if (isLight) Color(0xFF4A4A52) else Color.White.copy(alpha = 0.72f)

    Box(modifier = Modifier.fillMaxSize()) {
        when (style) {
            CardThemeStyle.COVER_BLUR -> {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().blur(28.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
            }
            CardThemeStyle.DARK -> Box(Modifier.fillMaxSize().background(Color(0xFF141418)))
            CardThemeStyle.LIGHT -> Box(Modifier.fillMaxSize().background(Color(0xFFF6F5F2)))
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Gray.copy(alpha = 0.25f))
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(songTitle, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(artistName, color = subColor, fontSize = 12.sp, maxLines = 1)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val displayLines = if (lines.isEmpty()) listOf("Pilih baris lirik favoritmu") else lines
                displayLines.forEach { line ->
                    Text(
                        text = line,
                        color = textColor,
                        fontSize = 20.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFF9F0A)))
                    Spacer(Modifier.width(6.dp))
                    Text("Aurova", color = subColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
                Text("Lyrics", color = subColor, fontSize = 11.sp)
            }
        }
    }
}

private suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val filename = "Aurova_Lyric_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Aurova")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false

            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }

private suspend fun shareBitmap(context: Context, bitmap: Bitmap, label: String) {
    val uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "lyric_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, label)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Lyric Card"))
}
