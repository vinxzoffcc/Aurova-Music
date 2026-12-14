package com.aurova.music.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aurova.music.data.ProfileStore
import com.aurova.music.ui.chat.GoogleGate
import com.aurova.music.ui.chat.UsernameGate
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

/** Sign-in: 0 pick Google account, 1 choose username, then done. Stage 2 (optional music account) is only opened from "Connect account". */
@Composable
fun LoginSteps(stage: Int, onStage: (Int) -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val c = AppTheme.colors
    when (stage) {
        0 -> GoogleGate { if (ProfileStore.claimed(ctx) == null) onStage(1) else onDone() }
        1 -> UsernameGate(ProfileStore.googleName(ctx)) { onDone() }
        else -> Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Text(tr("You're in", "Udah masuk"), style = AppTheme.type.title2, color = c.label)
            ProfileStore.googleEmail(ctx)?.let { Text(it, style = AppTheme.type.subhead, color = c.secondaryLabel) }
            Spacer(Modifier.size(14.dp))
            Text(
                tr("Connect your music account to get your own Home, Library and Liked Songs. Your email is filled in already, you only type the password.",
                    "Hubungkan akun musik biar Beranda, Pustaka, dan Lagu Disukai lu muncul. Email udah keisi, lu tinggal masukin sandi."),
                style = AppTheme.type.footnote, color = c.secondaryLabel, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.size(22.dp))
            Box(
                Modifier.fillMaxWidth().clip(CircleShape).background(Color(0xFFFFB020)).bounceClick(0.96f) { onStage(3) }.padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) { Text(tr("Connect", "Hubungkan"), style = AppTheme.type.headline, color = Color(0xFF1A1100)) }
            Spacer(Modifier.size(12.dp))
            Text(tr("Later", "Nanti aja"), style = AppTheme.type.subhead, color = c.secondaryLabel, modifier = Modifier.bounceClick(0.95f) { onDone() }.padding(8.dp))
        }
    }
}
