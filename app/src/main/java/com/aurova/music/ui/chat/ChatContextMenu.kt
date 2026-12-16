package com.aurova.music.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aurova.music.data.ChatMessage
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

/** iOS-style menu for a chat message: the bubble is shown lifted, with Reply and Copy under it. */
@Composable
fun ChatContextMenu(m: ChatMessage, mine: Boolean, onReply: () -> Unit, onDismiss: () -> Unit) {
    val c = AppTheme.colors
    val clipboard = LocalClipboardManager.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.padding(horizontal = Gutter),
                horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            ) {
                Column(
                    Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (mine) Color.White.copy(alpha = 0.16f) else c.elevated)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (m.text.isNotBlank()) ChatBody(m.text, c.label)
                    else Text(m.songTitle.orEmpty(), style = AppTheme.type.body, color = c.label)
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    Modifier
                        .width(240.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF1C1C1E).copy(alpha = 0.97f)),
                ) {
                    MenuRow(Icons.AutoMirrored.Rounded.Reply, tr("Reply", "Balas"), onReply)
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.12f)))
                    MenuRow(Icons.Rounded.ContentCopy, tr("Copy", "Salin")) {
                        clipboard.setText(AnnotatedString(m.text.ifBlank { m.songTitle.orEmpty() }))
                        onDismiss()
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AppTheme.type.body, color = Color.White, modifier = Modifier.weight(1f))
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}
