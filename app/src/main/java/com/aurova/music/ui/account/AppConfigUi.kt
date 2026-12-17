package com.aurova.music.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aurova.music.data.AppConfig
import com.aurova.music.ui.chat.ChatScreen
import com.aurova.music.ui.components.GlassButton
import com.aurova.music.ui.components.glassCard
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

/** Halaman chat, atau catatan kalau owner mematikan fitur chat. */
@Composable
fun ChatOrOff(onBack: () -> Unit, onSignIn: () -> Unit, onOpenProfile: () -> Unit) {
    val flags by AppConfig.flags.collectAsState()
    if (flags["chat"] == false) {
        val c = AppTheme.colors
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(tr("Chat is off for now.", "Chat sedang dimatikan dulu."), style = AppTheme.type.body, color = c.secondaryLabel)
        }
    } else {
        ChatScreen(onBack = onBack, onSignIn = onSignIn, onOpenProfile = onOpenProfile)
    }
}

/** Pengumuman dari owner. Muncul sekali per pengumuman, lalu diingat di HP ini. */
@Composable
fun AnnouncementHost() {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val item by AppConfig.announcement.collectAsState()
    val current = item ?: return
    val prefs = ctx.getSharedPreferences("announce", android.content.Context.MODE_PRIVATE)
    var dismissed by remember(current.id) { mutableStateOf(prefs.getString("seen", null) == current.id) }
    if (dismissed) return
    Dialog(onDismissRequest = {
        prefs.edit().putString("seen", current.id).apply()
        dismissed = true
    }) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp).glassCard(24.dp, solid = true).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(current.title, style = AppTheme.type.title3, color = c.label)
            Text(current.body, style = AppTheme.type.body, color = c.secondaryLabel)
            GlassButton(tr("Got it", "Oke"), {
                prefs.edit().putString("seen", current.id).apply()
                dismissed = true
            }, prominent = true)
        }
    }
}
