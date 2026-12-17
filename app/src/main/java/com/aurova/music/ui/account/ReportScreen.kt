package com.aurova.music.ui.account

import com.aurova.music.ui.components.glassCard

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.aurova.music.data.ProblemReport
import com.aurova.music.ui.components.FilterChips
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * "Report a problem": text, a category, optional screenshots and the phone's version info.
 * Sending opens the mail app with everything filled in; the destination lives only in code.
 */
@Composable
fun ReportForm() {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cats = remember { listOf("bug", "crash", "audio", "island", "chat", "idea") }
    var cat by rememberSaveable { mutableStateOf("bug") }
    var text by rememberSaveable { mutableStateOf("") }
    var withInfo by rememberSaveable { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    val shots = remember { mutableStateListOf<Uri>() }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
        uris.forEach { if (it !in shots && shots.size < 5) shots.add(it) }
    }
    fun catLabel(k: String) = when (k) {
        "bug" -> tr("Bug", "Hata")
        "crash" -> tr("App closes", "Uygulama kapanıyor")
        "audio" -> tr("Sound or playback", "Ses veya çalma")
        "island" -> tr("Dynamic Island", "Dynamic Island")
        "chat" -> tr("Chat and rooms", "Sohbet ve odalar")
        else -> tr("Idea", "Fikir")
    }
    val canSend = !sending && (text.isNotBlank() || shots.isNotEmpty())

    Column(Modifier.fillMaxWidth().padding(horizontal = Gutter)) {
        Text(
            tr("Ceritakan masalahnya. Screenshot membantu.", "Neyin yanlış gittiğini anlatın. Ekran görüntüsü çok yardımcı olur."),
            style = AppTheme.type.subhead, color = c.secondaryLabel,
        )
        Spacer(Modifier.height(14.dp))
        FilterChips(options = cats, selected = cat, label = { catLabel(it) }, onSelect = { cat = it }, edge = 0.dp)
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.fillMaxWidth().heightIn(min = 150.dp).glassCard(22.dp, solid = true).padding(16.dp),
        ) {
            BasicTextField(
                value = text, onValueChange = { text = it.take(2000) },
                cursorBrush = SolidColor(c.label), textStyle = AppTheme.type.body.copy(color = c.label),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (text.isEmpty()) Text(
                        tr("What happened? What were you doing?", "Ne oldu? Ne yapıyordunuz?"),
                        style = AppTheme.type.body, color = c.tertiaryLabel,
                    )
                    inner()
                },
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            shots.toList().forEach { u ->
                Box(Modifier.size(78.dp).clip(RoundedCornerShape(16.dp)).background(c.fill)) {
                    AsyncImage(u, null, contentScale = ContentScale.Crop, modifier = Modifier.size(78.dp))
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f))
                            .bounceClick(0.85f) { shots.remove(u) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                }
            }
            if (shots.size < 5) Box(
                Modifier.size(78.dp).glassCard(16.dp, solid = true)
                    .bounceClick(0.92f) { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.AddPhotoAlternate, tr("Add screenshot", "Ekran görüntüsü ekle"), tint = c.label, modifier = Modifier.size(30.dp)) }
        }
        Spacer(Modifier.height(14.dp))
        // The phone info that comes along; tap to remove or add it back.
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(if (withInfo) c.accent.copy(alpha = 0.18f) else c.elevated)
                .bounceClick(0.95f) { withInfo = !withInfo }.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.PhoneAndroid, null, tint = c.label, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(
                if (withInfo) tr("Phone info included", "Telefon bilgisi dahil") else tr("Add phone info", "Telefon bilgisi ekle"),
                style = AppTheme.type.footnote, color = c.label,
            )
            if (withInfo) {
                Spacer(Modifier.size(8.dp))
                Icon(Icons.Rounded.Close, null, tint = c.secondaryLabel, modifier = Modifier.size(15.dp))
            }
        }
        if (withInfo) {
            Spacer(Modifier.height(6.dp))
            Text(ProblemReport.deviceInfo(ctx).replace("\n", " · "), style = AppTheme.type.footnote, color = c.secondaryLabel)
        }
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp))
                .background(if (canSend) Brush.linearGradient(listOf(Color(0xFFFFB020), Color(0xFFFF6B35))) else Brush.linearGradient(listOf(c.elevated, c.elevated)))
                .bounceClick(0.96f) {
                    if (!canSend) return@bounceClick
                    scope.launch {
                        sending = true
                        val files = withContext(Dispatchers.IO) {
                            shots.toList().mapIndexedNotNull { i, u ->
                                runCatching {
                                    val ext = when (ctx.contentResolver.getType(u)) { "image/png" -> "png"; "image/webp" -> "webp"; else -> "jpg" }
                                    val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
                                    val f = File(dir, "report_${System.currentTimeMillis()}_$i.$ext")
                                    ctx.contentResolver.openInputStream(u)!!.use { input -> f.outputStream().use { input.copyTo(it) } }
                                    FileProvider.getUriForFile(ctx, ctx.packageName + ".share", f)
                                }.getOrNull()
                            }
                        }
                        val body = buildString {
                            appendLine("[" + catLabel(cat) + "]")
                            appendLine()
                            appendLine(text.trim())
                            if (withInfo) { appendLine(); appendLine("—"); appendLine(ProblemReport.deviceInfo(ctx)) }
                        }
                        val saved = withContext(Dispatchers.IO) {
                            runCatching { com.aurova.music.data.ReportRepo.submit(catLabel(cat), text.trim(), if (withInfo) ProblemReport.deviceInfo(ctx) else "") }.isSuccess
                        }
                        if (saved) Toast.makeText(ctx, tr("Report sent to the owner.", "Laporan terkirim ke owner."), Toast.LENGTH_LONG).show()
                        val mailed = saved || runCatching { ProblemReport.email(ctx, "Laporan Aurova · " + catLabel(cat), body, files) }.isSuccess
                        if (!mailed) {
                            ctx.getSystemService(android.content.ClipboardManager::class.java)
                                ?.setPrimaryClip(android.content.ClipData.newPlainText("Laporan Aurova", body))
                            Toast.makeText(ctx, tr("Nggak ada app email. Laporan disalin, kirim lewat Telegram.", "Tidak ada aplikasi email. Laporan sudah disalin, kirim ke kami lewat Telegram."), Toast.LENGTH_LONG).show()
                            runCatching {
                                ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(com.aurova.music.data.Contact.TELEGRAM)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                        sending = false
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (sending) tr("Preparing…", "Hazırlanıyor…") else tr("Send report", "Raporu gönder"),
                style = AppTheme.type.headline, color = if (canSend) Color.Black else c.tertiaryLabel,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            tr("App email terbuka dengan laporan. Tekan kirim di sana.", "E-posta uygulamanız rapor hazır olarak açılır. Orada gönder'e basana kadar hiçbir şey gönderilmez."),
            style = AppTheme.type.footnote, color = c.secondaryLabel,
        )
    }
}
