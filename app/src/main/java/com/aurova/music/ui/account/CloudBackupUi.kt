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

/** Settings › Cadangan: one tap to back up, one tap to restore. No files, codes or typing. */
@Composable
fun CloudBackupSection(connection: PlayerConnection) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val signedIn = CloudBackup.key(ctx) != null
    var last by remember { mutableStateOf(CloudBackup.lastAt(ctx)) }
    var busy by remember { mutableStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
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
                Text(tr("Backup", "Cadangan"), style = AppTheme.type.headline, color = c.label)
                Text(
                    when {
                        !signedIn -> tr("Sign in with Google first (You tab)", "Login Google dulu (tab Kamu)")
                        last > 0 -> tr("Last backup ", "Cadangan terakhir ") + android.text.format.DateUtils.getRelativeTimeSpanString(last, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS)
                        else -> tr("No backup yet", "Belum ada cadangan")
                    },
                    style = AppTheme.type.footnote, color = c.secondaryLabel,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            tr("Favorites, stats, history and settings are saved online to your Google account. Nothing to type, no files.",
                "Favorit, statistik, riwayat, dan pengaturan disimpan online ke akun Google lu. Nggak ada yang diketik, nggak ada file."),
            style = AppTheme.type.footnote, color = c.secondaryLabel,
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill(if (busy == 1) tr("Backing up…", "Mencadangkan…") else tr("Back up", "Cadangkan"), Modifier.weight(1f)) {
                if (!signedIn) { toast(tr("Sign in with Google first", "Login Google dulu")); return@Pill }
                if (busy == 0) { busy = 1; connection.library.saveStats()
                    scope.launch {
                        CloudBackup.backup(ctx).onSuccess { last = CloudBackup.lastAt(ctx); toast(tr("Backed up", "Berhasil dicadangkan")) }
                            .onFailure { toast(tr("Couldn't back up. Check your connection.", "Gagal mencadangkan. Cek koneksi.")) }
                        busy = 0
                    }
                }
            }
            Pill(if (busy == 2) tr("Restoring…", "Memulihkan…") else tr("Restore", "Pulihkan"), Modifier.weight(1f)) {
                if (!signedIn) { toast(tr("Sign in with Google first", "Login Google dulu")); return@Pill }
                if (busy == 0) confirm = true
            }
        }
        if (confirm) {
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.fill).padding(14.dp)) {
                Text(tr("Replace the data on this phone with your last backup?", "Ganti data di HP ini dengan cadangan terakhir?"), style = AppTheme.type.subhead, color = c.label)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill(tr("Cancel", "Batal"), Modifier.weight(1f)) { confirm = false }
                    Pill(tr("Restore", "Pulihkan"), Modifier.weight(1f)) {
                        confirm = false; busy = 2
                        scope.launch {
                            CloudBackup.restore(ctx)
                                .onSuccess { com.aurova.music.data.Backup.restart(ctx) }
                                .onFailure { toast(tr("No backup found for this account", "Belum ada cadangan untuk akun ini")); busy = 0 }
                        }
                    }
                }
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
