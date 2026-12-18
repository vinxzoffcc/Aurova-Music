package com.aurova.music.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.aurova.music.data.AdminRepo
import com.aurova.music.data.AppConfig
import com.aurova.music.data.ReportRepo
import com.aurova.music.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Panel admin. Owner: semua. Admin: akun, gelar, blokir, pengumuman, log. */
@Composable
fun AdminPanel() {
    val c = AppTheme.colors
    val scope = rememberCoroutineScope()
    var role by remember { mutableStateOf<String?>(null) }
    var logs by remember { mutableStateOf<List<org.json.JSONObject>>(emptyList()) }
    var admins by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var accounts by remember { mutableStateOf<List<AdminRepo.Account>>(emptyList()) }
    var reports by remember { mutableStateOf<List<Pair<String, org.json.JSONObject>>>(emptyList()) }
    var bans by remember { mutableStateOf<List<String>>(emptyList()) }
    var anns by remember { mutableStateOf<List<Pair<String, org.json.JSONObject>>>(emptyList()) }
    var stats by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val flags by AppConfig.flags.collectAsState()

    var ver by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var sha by remember { mutableStateOf("") }
    var forced by remember { mutableStateOf(false) }
    var uid by remember { mutableStateOf("") }
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        val r = withContext(Dispatchers.IO) {
            AppConfig.refresh()
            runCatching { AdminRepo.role() }.getOrDefault("user")
        }
        role = r
        if (r == "user") return@LaunchedEffect
        val isOwner = r == "owner"
        coroutineScope {
            val lg = async(Dispatchers.IO) { runCatching { AdminRepo.recentLogs(15) }.getOrDefault(emptyList<org.json.JSONObject>()) }
            val ac = async(Dispatchers.IO) { runCatching { AdminRepo.accounts() }.getOrDefault(emptyList<AdminRepo.Account>()) }
            val bn = async(Dispatchers.IO) { runCatching { AdminRepo.banned() }.getOrDefault(emptyList<String>()) }
            val an = async(Dispatchers.IO) { runCatching { AdminRepo.announcements(5) }.getOrDefault(emptyList<Pair<String, org.json.JSONObject>>()) }
            val ad = async(Dispatchers.IO) { if (isOwner) runCatching { AdminRepo.admins() }.getOrDefault(emptyMap<String, Boolean>()) else emptyMap<String, Boolean>() }
            val rp = async(Dispatchers.IO) { if (isOwner) runCatching { ReportRepo.recent(20) }.getOrDefault(emptyList<Pair<String, org.json.JSONObject>>()) else emptyList<Pair<String, org.json.JSONObject>>() }
            val st = async(Dispatchers.IO) { if (isOwner) runCatching { AdminRepo.stats() }.getOrNull() else null }
            logs = lg.await(); accounts = ac.await(); bans = bn.await(); anns = an.await()
            admins = ad.await(); reports = rp.await(); stats = st.await()
        }
    }

    fun act(block: () -> Unit) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { block() }.isSuccess }
            msg = if (ok) "Berhasil" else "Gagal"
            reload++
        }
    }

    val card = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.elevated).padding(16.dp)
    val isOwner = role == "owner"

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val r = role
        if (r == null) {
            Text("Memuat…", style = AppTheme.type.body, color = c.secondaryLabel)
        } else if (r == "user") {
            Text("Tidak ada akses.", style = AppTheme.type.body, color = c.secondaryLabel)
        } else {
            Text(if (isOwner) "Owner" else "Admin", style = AppTheme.type.caption2, color = c.secondaryLabel)

            if (isOwner) {
                Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val st = stats
                    Text("Statistik", style = AppTheme.type.headline, color = c.label)
                    Text(
                        if (st == null) "…" else "${st.first} akun · ${st.second} online",
                        style = AppTheme.type.body, color = c.secondaryLabel,
                    )
                }

                Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Update", style = AppTheme.type.headline, color = c.label)
                    FlatButton("Ambil dari build terbaru", {
                        scope.launch {
                            val b = withContext(Dispatchers.IO) { runCatching { AdminRepo.latestBuild() }.getOrNull() }
                            if (b == null) msg = "Build terbaru tidak ditemukan"
                            else {
                                ver = b.versionName; url = b.apkUrl; notes = b.notes; sha = b.sha256
                                msg = "Terisi dari build ${b.versionName}"
                            }
                        }
                    }, Modifier.fillMaxWidth())
                    Field("Versi", ver) { ver = it }
                    Field("Link APK", url) { url = it; Regex("""\d+\.\d+\.\d+""").find(it)?.value?.let { v -> ver = v } }
                    Field("Catatan", notes) { notes = it }
                    Field("SHA-256 APK (kosongkan kalau tidak ada)", sha) { sha = it }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Wajib update", style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                        Switch(checked = forced, onCheckedChange = { forced = it }, colors = SwitchDefaults.colors(checkedTrackColor = c.accent))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlatButton("Ke beta", {
                            act {
                                AdminRepo.setBeta(ver.trim(), notes.trim(), url.trim(), sha.trim(), forced)
                                AdminRepo.log("kirim beta", ver.trim() + if (forced) " (wajib)" else "")
                            }
                        }, Modifier.weight(1f))
                        FlatButton("Rilis", {
                            act { AdminRepo.publishBeta(); AdminRepo.log("rilis publik", ver.trim()) }
                        }, Modifier.weight(1f), prominent = true)
                    }
                }

                Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Fitur", style = AppTheme.type.headline, color = c.label)
                    listOf("chat" to "Chat dan Dengarkan Bersama").forEach { (key, name) ->
                        val on = flags[key] ?: true
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(name, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                            FlatButton(if (on) "Nyala" else "Mati", { act { AdminRepo.setFeature(key, !on) } })
                        }
                    }
                }
            }

            Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Akun", style = AppTheme.type.headline, color = c.label)
                Field("Cari", search) { search = it }
                val q = search.trim().lowercase()
                if (accounts.isEmpty()) Text("Belum ada akun. Muncul setelah user membuka app.", style = AppTheme.type.caption2, color = c.secondaryLabel)
                accounts.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.email.lowercase().contains(q) }
                    .take(25)
                    .forEach { a ->
                        Column(Modifier.fillMaxWidth().clickable { uid = a.uid }.padding(vertical = 6.dp)) {
                            Text(a.name.ifBlank { a.email }, style = AppTheme.type.body, color = c.label)
                            if (a.email.isNotBlank()) Text(a.email, style = AppTheme.type.caption2, color = c.secondaryLabel)
                        }
                    }
                Field("UID terpilih", uid) { uid = it }
            }

            if (isOwner) {
                Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Admin", style = AppTheme.type.headline, color = c.label)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlatButton("Jadikan admin", {
                            val id = uid.trim(); if (id.isNotEmpty()) act { AdminRepo.setAdmin(id, true) }
                        }, Modifier.weight(1f))
                    }
                    admins.keys.sorted().forEach { id ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(id, style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.weight(1f))
                            FlatButton("Hapus", { act { AdminRepo.setAdmin(id, false) } })
                        }
                    }
                }
            }

            Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gelar", style = AppTheme.type.headline, color = c.label)
                Field("Nama gelar", label) { label = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlatButton("Beri", {
                        val id = uid.trim(); val l = label.trim()
                        if (id.isNotEmpty() && l.isNotEmpty()) act { AdminRepo.grantBadge(id, l) }
                    }, Modifier.weight(1f))
                    FlatButton("Cabut", {
                        val id = uid.trim(); val l = label.trim()
                        if (id.isNotEmpty() && l.isNotEmpty()) act { AdminRepo.revokeBadge(id, l) }
                    }, Modifier.weight(1f))
                }
            }

            Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Blokir chat", style = AppTheme.type.headline, color = c.label)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlatButton("Blokir", {
                        val id = uid.trim(); if (id.isNotEmpty()) act { AdminRepo.setBanned(id, true) }
                    }, Modifier.weight(1f))
                    FlatButton("Buka", {
                        val id = uid.trim(); if (id.isNotEmpty()) act { AdminRepo.setBanned(id, false) }
                    }, Modifier.weight(1f))
                }
                bans.forEach { id ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(id, style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.weight(1f))
                        FlatButton("Buka", { act { AdminRepo.setBanned(id, false) } })
                    }
                }
            }

            Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pengumuman", style = AppTheme.type.headline, color = c.label)
                Field("Judul", annTitle) { annTitle = it }
                Field("Isi", annBody) { annBody = it }
                FlatButton("Kirim", {
                    val t = annTitle.trim(); val b = annBody.trim()
                    if (t.isNotEmpty()) act { AdminRepo.postAnnouncement(t, b) }
                }, prominent = true)
                anns.forEach { (id, a) ->
                    val on = a.optBoolean("active", true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(a.optString("title"), style = AppTheme.type.footnote, color = c.label, modifier = Modifier.weight(1f))
                        FlatButton(if (on) "Matikan" else "Aktifkan", { act { AdminRepo.setAnnouncementActive(id, !on) } })
                    }
                }
            }

            if (isOwner) {
                Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Laporan", style = AppTheme.type.headline, color = c.label)
                    if (reports.isEmpty()) Text("Kosong", style = AppTheme.type.footnote, color = c.secondaryLabel)
                    reports.forEach { (id, rep) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(rep.optString("text"), style = AppTheme.type.body, color = c.label)
                            Text(
                                "${rep.optString("cat")} · ${rep.optString("status")} · ${stamp(rep.optLong("ts"))}",
                                style = AppTheme.type.caption2, color = c.secondaryLabel,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FlatButton("Selesai", { act { ReportRepo.markDone(id) } }, Modifier.weight(1f))
                                FlatButton("Hapus", { act { ReportRepo.delete(id) } }, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Column(card, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Log", style = AppTheme.type.headline, color = c.label)
                logs.forEach { l ->
                    Text(
                        "${stamp(l.optLong("ts"))} · ${l.optString("action")}",
                        style = AppTheme.type.caption2, color = c.secondaryLabel,
                    )
                }
            }

            if (msg.isNotEmpty()) Text(msg, style = AppTheme.type.caption2, color = c.secondaryLabel)
        }
    }
}

private fun stamp(ts: Long): String = SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")).format(Date(ts))

@Composable
private fun FlatButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, prominent: Boolean = false) {
    val c = AppTheme.colors
    Box(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (prominent) c.accent else c.fill)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = AppTheme.type.footnote.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = if (prominent) androidx.compose.ui.graphics.Color.White else c.label)
    }
}

@Composable
private fun Field(hint: String, value: String, onChange: (String) -> Unit) {
    val c = AppTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = AppTheme.type.body.copy(color = c.label),
        cursorBrush = SolidColor(c.label),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.fill).padding(horizontal = 12.dp, vertical = 10.dp)) {
                if (value.isEmpty()) Text(hint, style = AppTheme.type.body, color = c.tertiaryLabel)
                inner()
            }
        },
    )
}

/** Halaman panel admin sendiri, dibuka dari tombol di tab Kamu. */
@Composable
fun AdminScreen(onBack: () -> Unit) {
    val c = AppTheme.colors
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 32.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(c.fill).clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = c.label, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(12.dp))
            Text("Panel admin", style = AppTheme.type.title2, color = c.label)
        }
        Spacer(Modifier.height(12.dp))
        AdminPanel()
    }
}
