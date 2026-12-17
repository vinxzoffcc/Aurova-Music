package com.aurova.music.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.aurova.music.data.AdminRepo
import com.aurova.music.data.AppConfig
import com.aurova.music.data.ReportRepo
import com.aurova.music.ui.components.GlassButton
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Panel admin di Pengaturan. Owner: kirim update dan kelola admin. Admin: lihat log. */
@Composable
fun AdminPanel() {
    val c = AppTheme.colors
    val scope = rememberCoroutineScope()
    var role by remember { mutableStateOf<String?>(null) }
    var logs by remember { mutableStateOf<List<org.json.JSONObject>>(emptyList()) }
    var admins by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var ver by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var newAdmin by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var badgeUid by remember { mutableStateOf("") }
    var badgeLabel by remember { mutableStateOf("") }
    val flags by AppConfig.flags.collectAsState()
    var stats by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var reports by remember { mutableStateOf<List<Pair<String, org.json.JSONObject>>>(emptyList()) }
    var bans by remember { mutableStateOf<List<String>>(emptyList()) }
    var anns by remember { mutableStateOf<List<Pair<String, org.json.JSONObject>>>(emptyList()) }
    var banUid by remember { mutableStateOf("") }
    var accounts by remember { mutableStateOf<List<AdminRepo.Account>>(emptyList()) }
    var accountQuery by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf("") }

    LaunchedEffect(reload) {
        val r = withContext(Dispatchers.IO) { runCatching { AdminRepo.role() }.getOrDefault("user") }
        role = r
        if (r == "user") return@LaunchedEffect
        logs = withContext(Dispatchers.IO) { runCatching { AdminRepo.recentLogs() }.getOrDefault(emptyList()) }
        if (r == "owner") {
            admins = withContext(Dispatchers.IO) { runCatching { AdminRepo.admins() }.getOrDefault(emptyMap()) }
            reports = withContext(Dispatchers.IO) { runCatching { ReportRepo.recent() }.getOrDefault(emptyList()) }
            stats = withContext(Dispatchers.IO) { runCatching { AdminRepo.stats() }.getOrNull() }
        }
        bans = withContext(Dispatchers.IO) { runCatching { AdminRepo.banned() }.getOrDefault(emptyList()) }
        accounts = withContext(Dispatchers.IO) { runCatching { AdminRepo.accounts() }.getOrDefault(emptyList()) }
        anns = withContext(Dispatchers.IO) { runCatching { AdminRepo.announcements() }.getOrDefault(emptyList()) }
    }

    fun act(label: String, block: () -> Unit) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { block() }.isSuccess }
            msg = if (ok) "$label: berhasil" else "$label gagal"
            reload++
        }
    }

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (val r = role) {
            null -> Text("Mengecek…", style = AppTheme.type.body, color = c.secondaryLabel)
            "user" -> Text("Kamu tidak punya akses.", style = AppTheme.type.body, color = c.secondaryLabel)
            else -> {
                Text(if (r == "owner") "Owner" else "Admin", style = AppTheme.type.title3, color = c.label)

                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.elevated).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Akun", style = AppTheme.type.headline, color = c.label)
                    AdminField("Cari nama atau email", accountQuery) { accountQuery = it }
                    val q = accountQuery.trim().lowercase()
                    val shown = accounts.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.email.lowercase().contains(q) }.take(40)
                    if (shown.isEmpty()) Text("Belum ada akun.", style = AppTheme.type.footnote, color = c.secondaryLabel)
                    shown.forEach { a ->
                        Column(
                            Modifier.fillMaxWidth().clickable {
                                picked = a.name.ifBlank { a.email }
                                newAdmin = a.uid; banUid = a.uid; badgeUid = a.uid
                            }.padding(vertical = 6.dp),
                        ) {
                            Text(a.name.ifBlank { "(tanpa nama)" }, style = AppTheme.type.body, color = c.label)
                            Text(a.email, style = AppTheme.type.caption2, color = c.secondaryLabel)
                        }
                    }
                    if (picked.isNotEmpty()) Text("Dipilih: $picked. UID sudah terisi di bagian bawah.", style = AppTheme.type.footnote, color = c.secondaryLabel)
                }

                if (r == "owner") {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.elevated).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Update", style = AppTheme.type.headline, color = c.label)
                        AdminField("Versi (contoh 1.2.3)", ver) { ver = it }
                        AdminField("Link APK", url) { url = it }
                        AdminField("Catatan", notes) { notes = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassButton("Kirim ke beta", {
                                act("Beta") {
                                    AdminRepo.setBeta(ver.trim(), notes.trim(), url.trim())
                                    AdminRepo.log("kirim beta", ver.trim())
                                }
                            }, Modifier.weight(1f))
                            GlassButton("Rilis ke semua", {
                                act("Rilis") {
                                    AdminRepo.publishBeta()
                                    AdminRepo.log("rilis publik", ver.trim())
                                }
                            }, Modifier.weight(1f), prominent = true)
                        }
                    }

                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.elevated).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Admin", style = AppTheme.type.headline, color = c.label)
                        AdminField("UID user", newAdmin) { newAdmin = it }
                        GlassButton("Tambah admin", {
                            val uid = newAdmin.trim()
                            if (uid.isNotEmpty()) act("Tambah admin") { AdminRepo.setAdmin(uid, true) }
                        })
                        admins.keys.sorted().forEach { uid ->
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(uid, style = AppTheme.type.footnote, color = c.label, modifier = Modifier.weight(1f))
                                GlassButton("Hapus", { act("Hapus") { AdminRepo.setAdmin(uid, false) } })
                            }
                        }
                    }
                }

                if (r == "owner") {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.elevated).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Fitur", style = AppTheme.type.headline, color = c.label)
                        listOf("chat" to "Chat dan Dengarkan Bersama").forEach { (key, label) ->
                            val on = flags[key] ?: true
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                                GlassButton(if (on) "Nyala" else "Mati", { act(label) { AdminRepo.setFeature(key, !on) } })
                            }
                        }
                    }
                }

                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.elevated).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pengumuman", style = AppTheme.type.headline, color = c.label)
                    AdminField("Judul", annTitle) { annTitle = it }
                    AdminField("Isi", annBody) { annBody = it }
                    GlassButton("Kirim pengumuman", {
                        val t = annTitle.trim()
                        val b = annBody.trim()
                        if (t.isNotEmpty()) act("Pengumuman") { AdminRepo.postAnnouncement(t, b) }
                    }, prominent = true)
                }

                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.elevated).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Gelar", style = AppTheme.type.headline, color = c.label)
                    AdminField("UID user", badgeUid) { badgeUid = it }
                    AdminField("Gelar", badgeLabel) { badgeLabel = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassButton("Beri", {
                            val uid = badgeUid.trim(); val label = badgeLabel.trim()
                            if (uid.isNotEmpty() && label.isNotEmpty()) act("Gelar") { AdminRepo.grantBadge(uid, label) }
                        }, Modifier.weight(1f))
                        GlassButton("Cabut", {
                            val uid = badgeUid.trim(); val label = badgeLabel.trim()
                            if (uid.isNotEmpty() && label.isNotEmpty()) act("Gelar") { AdminRepo.revokeBadge(uid, label) }
                        }, Modifier.weight(1f))
                    }
                }

                if (r == "owner") {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.elevated).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Statistik", style = AppTheme.type.headline, color = c.label)
                        val st = stats
                        Text(
                            if (st == null) "Memuat…" else "Akun: ${st.first} · Online sekarang: ${st.second}",
                            style = AppTheme.type.body, color = c.secondaryLabel,
                        )
                    }

                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.elevated).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Laporan", style = AppTheme.type.headline, color = c.label)
                        if (reports.isEmpty()) Text("Belum ada laporan.", style = AppTheme.type.footnote, color = c.secondaryLabel)
                        reports.forEach { (id, rep) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${rep.optString("cat")} · ${rep.optString("status")} · ${stamp(rep.optLong("ts"))}", style = AppTheme.type.caption2, color = c.secondaryLabel)
                                Text(rep.optString("text"), style = AppTheme.type.body, color = c.label)
                                if (rep.optString("info").isNotBlank()) Text(rep.optString("info"), style = AppTheme.type.caption2, color = c.secondaryLabel)
                                Text("UID: " + rep.optString("by"), style = AppTheme.type.caption2, color = c.secondaryLabel)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassButton("Selesai", { act("Laporan") { ReportRepo.markDone(id) } }, Modifier.weight(1f))
                                    GlassButton("Hapus", { act("Laporan") { ReportRepo.delete(id) } }, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.elevated).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Blokir chat", style = AppTheme.type.headline, color = c.label)
                    AdminField("UID user", banUid) { banUid = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassButton("Blokir", {
                            val uid = banUid.trim()
                            if (uid.isNotEmpty()) act("Blokir") { AdminRepo.setBanned(uid, true) }
                        }, Modifier.weight(1f))
                        GlassButton("Buka blokir", {
                            val uid = banUid.trim()
                            if (uid.isNotEmpty()) act("Buka blokir") { AdminRepo.setBanned(uid, false) }
                        }, Modifier.weight(1f))
                    }
                    bans.forEach { uid ->
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(uid, style = AppTheme.type.footnote, color = c.label, modifier = Modifier.weight(1f))
                            GlassButton("Buka", { act("Buka blokir") { AdminRepo.setBanned(uid, false) } })
                        }
                    }
                }

                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.elevated).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pengumuman sebelumnya", style = AppTheme.type.headline, color = c.label)
                    if (anns.isEmpty()) Text("Belum ada.", style = AppTheme.type.footnote, color = c.secondaryLabel)
                    anns.forEach { (id, a) ->
                        val on = a.optBoolean("active", true)
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(a.optString("title"), style = AppTheme.type.body, color = c.label)
                                Text(stamp(a.optLong("ts")) + " · " + (if (on) "Aktif" else "Mati"), style = AppTheme.type.caption2, color = c.secondaryLabel)
                            }
                            GlassButton(if (on) "Matikan" else "Aktifkan", { act("Pengumuman") { AdminRepo.setAnnouncementActive(id, !on) } })
                        }
                    }
                }

                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.elevated).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Log", style = AppTheme.type.headline, color = c.label)
                    if (logs.isEmpty()) Text("Belum ada log.", style = AppTheme.type.footnote, color = c.secondaryLabel)
                    val fmt = SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID"))
                    logs.forEach { l ->
                        Text(
                            "${fmt.format(Date(l.optLong("ts")))} · ${l.optString("action")} · ${l.optString("detail")}",
                            style = AppTheme.type.footnote, color = c.secondaryLabel,
                        )
                    }
                }
                if (msg.isNotEmpty()) Text(msg, style = AppTheme.type.footnote, color = c.secondaryLabel)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun stamp(ts: Long): String = SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")).format(Date(ts))

@Composable
private fun AdminField(label: String, value: String, onChange: (String) -> Unit) {
    val c = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = AppTheme.type.caption2, color = c.secondaryLabel)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = AppTheme.type.body.copy(color = c.label),
            cursorBrush = SolidColor(c.label),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.fill).padding(12.dp),
        )
    }
}
