package com.aurova.music.ui.account

import com.aurova.music.ui.components.glassCard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aurova.music.playback.LocalPlayerConnection
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.LargeTitle
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.library.BackRow
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

/** Optional music account: only needed for a personal Home, Library, Liked Songs and playlist import. Signing in to Aurova never needs it. */
@Composable
fun MusicAccountScreen(onBack: () -> Unit, onConnect: () -> Unit) {
    val connection = LocalPlayerConnection.current ?: return
    val c = AppTheme.colors
    val on by connection.auth.isLoggedIn.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BackRow(tr("Back", "Kembali"), onBack)
        LargeTitle(tr("Music account", "Akun musik"), withStatusBar = false)
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.padding(horizontal = Gutter).fillMaxWidth().glassCard(22.dp, solid = true).padding(18.dp),
        ) {
            Text(
                if (on) tr("Connected", "Tersambung") else tr("Not connected", "Belum tersambung"),
                style = AppTheme.type.title3, color = c.label,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                tr(
                    "You are already signed in to Aurova. Connect a music account only if you want your own Home, Library, Liked Songs and to import playlists. It is optional.",
                    "Lu sudah masuk ke Aurova. Hubungkan akun musik cuma kalau mau Beranda, Pustaka, Lagu Disukai pribadi dan impor playlist. Ini opsional.",
                ),
                style = AppTheme.type.footnote, color = c.secondaryLabel,
            )
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(if (on) Color(0x33FF453A) else Color.White)
                    .bounceClick(0.97f) { if (on) connection.auth.logout() else onConnect() }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (on) tr("Disconnect", "Putuskan") else tr("Connect", "Hubungkan"),
                    style = AppTheme.type.headline, color = if (on) Color(0xFFFF453A) else Color(0xFF1C1C1E),
                )
            }
        }
        Spacer(Modifier.height(140.dp))
    }
}
