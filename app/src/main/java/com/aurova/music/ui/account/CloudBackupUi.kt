package com.aurova.music.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aurova.music.data.CloudBackup
import com.aurova.music.data.ProfileStore
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import kotlinx.coroutines.launch

/** Settings › Cadangan: automatic online backup (no files to manage). */
@Composable
fun CloudBackupSection(connection: PlayerConnection) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val user = ProfileStore.identity(ctx)
    var on by remember { mutableStateOf(CloudBackup.enabled(ctx)) }
    var last by remember { mutableStateOf(CloudBackup.lastAt(ctx)) }
    var busy by remember { mutableStateOf(false) }
    var showCode by remember { mutableStateOf(false) }
    var ru by remember { mutableStateOf("") }
    var rc by remember { mutableStateOf("") }
    fun toast(s: String) = android.widget.Toast.makeText(ctx, s, android.widget.Toast.LENGTH_LONG).show()

    Column(Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(26.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF34C759).copy(alpha = 0.16f), c.elevated)))
        .border(0.8.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(26.dp)).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF34C759).copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.CloudDone, null, tint = Color(0xFF34C759), modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Automatic backup", "Cadangan otomatis"), style = AppTheme.type.headline, color = c.label)
                Text(
                    when {
                        user == null -> tr("Sign in with Google first (Profile)", "Login Google dulu (Profil)")
                        !on -> tr("Off", "Mati")
                        last > 0 -> tr("Last backup ", "Cadangan terakhir ") + android.text.format.DateUtils.getRelativeTimeSpanString(last, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS)
                        else -> tr("Will back up by itself", "Akan dicadangkan sendiri")
                    },
                    style = AppTheme.type.footnote, color = c.secondaryLabel,
                )
            }
            Switch(on, { on = it; CloudBackup.setEnabled(ctx, it) }, colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF34C759), checkedThumbColor = Color.White))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            tr("Favorites, stats, history and settings are saved online under your account, no files needed.",
                "Favorit, statistik, riwayat, dan pengaturan disimpan online atas akun lu, tanpa file."),
            style = AppTheme.type.footnote, color = c.secondaryLabel,
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill(if (busy) tr("Backing up…", "Mencadangkan…") else tr("Back up now", "Cadangkan sekarang"), Modifier.weight(1f)) {
                if (user == null) { toast(tr("Sign in with Google first", "Login Google dulu")); return@Pill }
                if (!busy) { busy = true; connection.library.saveStats()
                    scope.launch {
                        CloudBackup.backup(ctx).onSuccess { last = CloudBackup.lastAt(ctx); toast(tr("Backed up", "Berhasil dicadangkan")) }
                            .onFailure { toast(tr("Couldn't back up. Check your connection.", "Gagal mencadangkan. Cek koneksi.")) }
                        busy = false
                    }
                }
            }
            Pill(tr("Recovery code", "Kode pemulihan"), Modifier.weight(1f)) { showCode = !showCode }
        }
        if (showCode) {
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.fill).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(CloudBackup.codePretty(ctx), style = AppTheme.type.title2, color = c.label)
                Text(tr("Keep it. A new phone needs your email (or username) and this code.", "Simpan ya. HP baru butuh email (atau username) dan kode ini."), style = AppTheme.type.footnote, color = c.secondaryLabel)
            }
        }
    }

    Spacer(Modifier.height(18.dp))
    Text(tr("RESTORE ON A NEW PHONE", "PULIHKAN DI HP BARU"), style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(start = Gutter + 14.dp, bottom = 6.dp))
    Column(Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(c.elevated).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Field(ru, tr("Email or username", "Email atau username")) { ru = it }
        Field(rc, tr("Recovery code", "Kode pemulihan")) { rc = it }
        Pill(tr("Restore", "Pulihkan"), Modifier.fillMaxWidth()) {
            if (ru.isBlank() || rc.isBlank()) { toast(tr("Fill in both", "Isi dua-duanya")); return@Pill }
            scope.launch {
                CloudBackup.restore(ctx, ru, rc)
                    .onSuccess { com.aurova.music.data.Backup.restart(ctx) }
                    .onFailure { toast(tr("Not found, or the code is wrong", "Tidak ketemu, atau kodenya salah")) }
            }
        }
    }
}

@Composable
private fun Pill(label: String, modifier: Modifier, onClick: () -> Unit) {
    val c = AppTheme.colors
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.12f)).border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp)).bounceClick(0.95f, onClick).padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
        Text(label, style = AppTheme.type.subhead, color = c.label)
    }
}

@Composable
private fun Field(value: String, hint: String, onChange: (String) -> Unit) {
    val c = AppTheme.colors
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.fill).padding(horizontal = 14.dp, vertical = 12.dp)) {
        if (value.isEmpty()) Text(hint, style = AppTheme.type.body, color = c.tertiaryLabel)
        BasicTextField(value, onChange, singleLine = true, textStyle = AppTheme.type.body.copy(color = c.label), cursorBrush = SolidColor(Color(0xFFFFB020)), modifier = Modifier.fillMaxWidth())
    }
}
