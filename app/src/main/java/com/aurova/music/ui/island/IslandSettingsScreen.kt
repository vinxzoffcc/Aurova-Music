package com.aurova.music.ui.island

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aurova.music.island.IslandPrefs
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.LargeTitle
import com.aurova.music.ui.library.BackRow
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

/** Dynamic Island settings: on/off, Android permission, look, size and position. */
@Composable
fun IslandSettingsScreen(onBack: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    var enabled by remember { mutableStateOf(IslandPrefs.enabled(ctx)) }
    var granted by remember { mutableStateOf(IslandPrefs.hasPermission(ctx)) }
    var style by remember { mutableIntStateOf(IslandPrefs.style(ctx)) }
    var size by remember { mutableIntStateOf(IslandPrefs.size(ctx)) }
    var offset by remember { mutableIntStateOf(IslandPrefs.offset(ctx)) }

    // Coming back from the Android settings page: re-check the permission.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) granted = IslandPrefs.hasPermission(ctx) }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }

    @Composable
    fun Card(content: @Composable () -> Unit) = Column(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.elevated),
    ) { content() }

    @Composable
    fun Header(t: String) = Text(t, style = AppTheme.type.footnote, color = c.secondaryLabel,
        modifier = Modifier.padding(start = Gutter + 16.dp, top = 22.dp, bottom = 6.dp))

    @Composable
    fun Choice(label: String, selected: Boolean, onClick: () -> Unit) = Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
        if (selected) Text("\u2713", style = AppTheme.type.body, color = c.accent)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BackRow(tr("Back", "Geri"), onBack)
        LargeTitle(tr("Dynamic Island", "Dynamic Island"), withStatusBar = false)
        Text(
            tr("Tap the capsule to open the card.", "Ketuk kapsul untuk membuka kartu."),
            style = AppTheme.type.footnote, color = c.secondaryLabel, modifier = Modifier.padding(horizontal = Gutter + 16.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(10.dp))
        Card {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Dynamic Island", style = AppTheme.type.body, color = c.label)
                    Text(tr("Music shows on top of other apps", "Lagu tampil di atas aplikasi lain"), style = AppTheme.type.footnote, color = c.secondaryLabel)
                }
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it; IslandPrefs.setEnabled(ctx, it)
                    if (it && !IslandPrefs.hasPermission(ctx))
                        ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                })
            }
            Row(
                Modifier.fillMaxWidth().clickable {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("Android permission", "Izin Android"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                Text(if (granted) tr("Granted", "Diberikan") else tr("Grant", "Beri izin"), style = AppTheme.type.body, color = if (granted) c.secondaryLabel else c.accent)
            }
        }

        Header(tr("Style", "Gaya"))
        Card {
            val opts = listOf(
                IslandPrefs.BLACK to tr("Black", "Hitam"), IslandPrefs.WHITE to tr("White", "Putih"), IslandPrefs.AUTO to tr("Automatic", "Otomatis"),
                IslandPrefs.BLUR to tr("Glass \u00b7 Frosted", "Kaca \u00b7 Buram"), IslandPrefs.CLEAR to tr("Glass \u00b7 Clear", "Kaca \u00b7 Bening"),
                IslandPrefs.COVER to tr("Color \u00b7 Cover", "Warna \u00b7 Sampul"), IslandPrefs.GRADIENT to tr("Color \u00b7 Gradient", "Warna \u00b7 Gradasi"),
            )
            opts.forEach { (id, label) -> Choice(label, style == id) { style = id; IslandPrefs.setStyle(ctx, id) } }
        }

        Header(tr("Size", "Ukuran"))
        Card {
            listOf(tr("Small", "Kecil"), tr("Medium", "Sedang"), tr("Large", "Besar")).forEachIndexed { i, l ->
                Choice(l, size == i) { size = i; IslandPrefs.setSize(ctx, i) }
            }
        }

        Header(tr("Position (so it never covers the status bar)", "Letak (biar tidak menabrak bilah status)"))
        Card {
            listOf(0 to tr("Centered in the status bar", "Di tengah bilah status"), 12 to tr("A bit lower", "Sedikit lebih bawah"), 28 to tr("Below the status bar", "Di bawah bilah status")).forEach { (v, l) ->
                Choice(l, offset == v) { offset = v; IslandPrefs.setOffset(ctx, v) }
            }
        }

        Spacer(Modifier.height(24.dp))
        Card {
            Choice(tr("Reset Dynamic Island", "Atur ulang Dynamic Island"), false) {
                IslandPrefs.reset(ctx); enabled = false; style = 0; size = 1; offset = 0
            }
        }
        Spacer(Modifier.height(140.dp))
    }
}
