package com.aurova.music.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import com.aurova.music.ui.components.GlassButton
import com.aurova.music.ui.components.glassCard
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

    LaunchedEffect(reload) {
        val r = withContext(Dispatchers.IO) { runCatching { AdminRepo.role() }.getOrDefault("user") }
        role = r
        if (r == "user") return@LaunchedEffect
        logs = withContext(Dispatchers.IO) { runCatching { AdminRepo.recentLogs() }.getOrDefault(emptyList()) }
        if (r == "owner") admins = withContext(Dispatchers.IO) { runCatching { AdminRepo.admins() }.getOrDefault(emptyMap()) }
    }

    fun act(label: String, block: () -> Unit) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { block() }.isSuccess }
            msg = if (ok) tr("$label: done", "$label: berhasil") else tr("$label failed", "$label gagal")
            reload++
        }
    }

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (val r = role) {
            null -> Text(tr("Checking…", "Mengecek…"), style = AppTheme.type.body, color = c.secondaryLabel)
            "user" -> Text(tr("No access.", "Kamu tidak punya akses."), style = AppTheme.type.body, color = c.secondaryLabel)
            else -> {
                Text(if (r == "owner") "Owner" else "Admin", style = AppTheme.type.title3, color = c.label)

                if (r == "owner") {
                    Column(Modifier.fillMaxWidth().glassCard(20.dp, solid = true).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr("Update", "Update"), style = AppTheme.type.headline, color = c.label)
                        AdminField(tr("Version (e.g. 1.2.3)", "Versi (contoh 1.2.3)"), ver) { ver = it }
                        AdminField(tr("APK link", "Link APK"), url) { url = it }
                        AdminField(tr("Notes", "Catatan"), notes) { notes = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassButton(tr("Send to beta", "Kirim ke beta"), {
                                act(tr("Beta", "Beta")) {
                                    AdminRepo.setBeta(ver.trim(), notes.trim(), url.trim())
                                    AdminRepo.log("kirim beta", ver.trim())
                                }
                            }, Modifier.weight(1f))
                            GlassButton(tr("Release to all", "Rilis ke semua"), {
                                act(tr("Release", "Rilis")) {
                                    AdminRepo.publishBeta()
                                    AdminRepo.log("rilis publik", ver.trim())
                                }
                            }, Modifier.weight(1f), prominent = true)
                        }
                    }

                    Column(Modifier.fillMaxWidth().glassCard(20.dp, solid = true).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr("Admins", "Admin"), style = AppTheme.type.headline, color = c.label)
                        AdminField(tr("User UID", "UID user"), newAdmin) { newAdmin = it }
                        GlassButton(tr("Add admin", "Tambah admin"), {
                            val uid = newAdmin.trim()
                            if (uid.isNotEmpty()) act(tr("Add admin", "Tambah admin")) { AdminRepo.setAdmin(uid, true) }
                        })
                        admins.keys.sorted().forEach { uid ->
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(uid, style = AppTheme.type.footnote, color = c.label, modifier = Modifier.weight(1f))
                                GlassButton(tr("Remove", "Hapus"), { act(tr("Remove", "Hapus")) { AdminRepo.setAdmin(uid, false) } })
                            }
                        }
                    }
                }

                if (r == "owner") {
                    Column(Modifier.fillMaxWidth().glassCard(20.dp, solid = true).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr("Features", "Fitur"), style = AppTheme.type.headline, color = c.label)
                        listOf("chat" to tr("Chat and Listen Together", "Chat dan Dengarkan Bersama")).forEach { (key, label) ->
                            val on = flags[key] ?: true
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                                GlassButton(if (on) tr("On", "Nyala") else tr("Off", "Mati"), { act(label) { AdminRepo.setFeature(key, !on) } })
                            }
                        }
                    }
                }

                Column(Modifier.fillMaxWidth().glassCard(20.dp, solid = true).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Announcement", "Pengumuman"), style = AppTheme.type.headline, color = c.label)
                    AdminField(tr("Title", "Judul"), annTitle) { annTitle = it }
                    AdminField(tr("Message", "Isi"), annBody) { annBody = it }
                    GlassButton(tr("Post", "Kirim pengumuman"), {
                        val t = annTitle.trim()
                        val b = annBody.trim()
                        if (t.isNotEmpty()) act(tr("Announcement", "Pengumuman")) { AdminRepo.postAnnouncement(t, b) }
                    }, prominent = true)
                }

                Column(Modifier.fillMaxWidth().glassCard(20.dp, solid = true).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Titles", "Gelar"), style = AppTheme.type.headline, color = c.label)
                    AdminField(tr("User UID", "UID user"), badgeUid) { badgeUid = it }
                    AdminField(tr("Title", "Gelar"), badgeLabel) { badgeLabel = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassButton(tr("Give", "Beri"), {
                            val uid = badgeUid.trim(); val label = badgeLabel.trim()
                            if (uid.isNotEmpty() && label.isNotEmpty()) act(tr("Title", "Gelar")) { AdminRepo.grantBadge(uid, label) }
                        }, Modifier.weight(1f))
                        GlassButton(tr("Remove", "Cabut"), {
                            val uid = badgeUid.trim(); val label = badgeLabel.trim()
                            if (uid.isNotEmpty() && label.isNotEmpty()) act(tr("Title", "Gelar")) { AdminRepo.revokeBadge(uid, label) }
                        }, Modifier.weight(1f))
                    }
                }

                Column(Modifier.fillMaxWidth().glassCard(20.dp, solid = true).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Log", "Log"), style = AppTheme.type.headline, color = c.label)
                    if (logs.isEmpty()) Text(tr("No log yet.", "Belum ada log."), style = AppTheme.type.footnote, color = c.secondaryLabel)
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
            modifier = Modifier.fillMaxWidth().glassCard(12.dp, solid = true).padding(12.dp),
        )
    }
}
