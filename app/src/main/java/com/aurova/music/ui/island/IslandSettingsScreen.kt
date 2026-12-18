package com.aurova.music.ui.island

import com.aurova.music.ui.components.GlassSlider
import com.aurova.music.ui.components.glassCard

import com.aurova.music.ui.components.GlassSwitch

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aurova.music.R
import com.aurova.music.island.IslandPrefs
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.glass.glassChip
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr

private val Orange = Color(0xFFFFB020)

/** Dynamic Island and widget settings, with a live preview pinned on top. */
@Composable
fun IslandSettingsScreen(onBack: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var granted by remember { mutableStateOf(IslandPrefs.hasPermission(ctx)) }
    val owner = LocalLifecycleOwner.current

    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) granted = IslandPrefs.hasPermission(ctx) }
        owner.lifecycle.addObserver(obs)
        val l = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> tick++ }
        IslandPrefs.prefs(ctx).registerOnSharedPreferenceChangeListener(l)
        onDispose { owner.lifecycle.removeObserver(obs); IslandPrefs.prefs(ctx).unregisterOnSharedPreferenceChangeListener(l) }
    }
    val version by IslandPrefs.version.collectAsState()
    val tickRead = tick + version   // reading these makes the page and preview redraw when a setting changes

    val title = tr("Dynamic Island", "Dynamic Island")

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 12.dp)) {
            Box(
                Modifier.align(Alignment.CenterStart).size(48.dp).bounceClick(0.88f) { onBack() }
                    .glassChip(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Geri"), tint = c.label, modifier = Modifier.size(24.dp)) }
            Text(title, style = AppTheme.type.headline, color = c.label, modifier = Modifier.align(Alignment.Center).padding(horizontal = 60.dp), maxLines = 1)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 6.dp)) {
            MainPage(ctx, granted, tickRead)
            Spacer(Modifier.height(150.dp))
        }
    }
}

// ============================================================== preview
/** The expanded island card, drawn live over a colourful backdrop so the glass is visible. */
@Composable
private fun Preview(ctx: android.content.Context, @Suppress("UNUSED_PARAMETER") tick: Int) {
    val style = IslandPrefs.style(ctx)
    val (bg, fg) = IslandPrefs.palette(style, true, 0xFF2A5C8A.toInt())
    val fgc = Color(fg); val soft = fgc.copy(alpha = 0.62f)
    val infinite = rememberInfiniteTransition(label = "eq")
    val t by infinite.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "t")
    val glass = style == IslandPrefs.BLUR || style == IslandPrefs.CLEAR
    val shape = RoundedCornerShape(34.dp)
    var expanded by remember { mutableStateOf(true) }   // tap the preview: card <-> capsule
    Column(Modifier.padding(horizontal = Gutter).fillMaxWidth()) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1E5AA8), Color(0xFFFFB020), Color(0xFF0E6B5C)))).padding(14.dp)
            .clickable { expanded = !expanded },
    ) {
        if (!expanded) Row(
            Modifier.align(Alignment.Center).clip(CircleShape).background(Color(bg)).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2E6FB5), Color(0xFF0E6B5C)))))
            Spacer(Modifier.width(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { i -> Box(Modifier.size(width = 3.dp, height = (8 + 4 * i).dp).clip(CircleShape).background(fgc)) }
            }
        } else Column(
            Modifier.fillMaxWidth().clip(shape)
                .background(if (style == IslandPrefs.GRADIENT) Brush.horizontalGradient(listOf(Color(bg), Color.Black)) else Brush.horizontalGradient(listOf(Color(bg), Color(bg))))
                .then(if (glass) Modifier.background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent))).border(1.dp, Color.White.copy(alpha = 0.28f), shape) else Modifier)
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2E6FB5), Color(0xFF0E6B5C)))))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Sample song", "Lagu contoh"), style = AppTheme.type.headline, color = fgc, maxLines = 1)
                    if (IslandPrefs.cardArtist(ctx)) Text(tr("Artist", "Penyanyi"), style = AppTheme.type.subhead, color = soft, maxLines = 1)
                    Text(tr("A lyric line plays here", "Baris lirik berjalan di sini"), style = AppTheme.type.footnote, color = fgc, maxLines = 1)
                }
                Row(Modifier.height(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(4) { i ->
                        val f = 0.3f + 0.7f * kotlin.math.abs(kotlin.math.sin(2 * Math.PI * (t * (1 + i % 2) + i * 0.23))).toFloat()
                        Box(Modifier.size(width = 3.dp, height = (18 * f).dp).clip(CircleShape).background(if (IslandPrefs.eqColor(ctx) == 1) fgc else Orange))
                    }
                }
            }
            if (IslandPrefs.cardProgress(ctx)) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("1:04", style = AppTheme.type.footnote, color = soft)
                    Box(Modifier.weight(1f).padding(horizontal = 8.dp).height(4.dp).clip(CircleShape).background(soft.copy(alpha = 0.3f))) {
                        Box(Modifier.fillMaxWidth(0.32f).height(4.dp).clip(CircleShape).background(fgc))
                    }
                    Text("-2:28", style = AppTheme.type.footnote, color = soft)
                }
            }
            if (IslandPrefs.cardControls(ctx)) {
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_isl_lyrics), tr("Lyrics", "Lirik"), tint = soft, modifier = Modifier.size(22.dp))
                    Icon(Icons.Rounded.SkipPrevious, null, tint = fgc, modifier = Modifier.size(34.dp))
                    Icon(Icons.Rounded.Pause, null, tint = fgc, modifier = Modifier.size(44.dp))
                    Icon(Icons.Rounded.SkipNext, null, tint = fgc, modifier = Modifier.size(34.dp))
                    Icon(painterResource(R.drawable.ic_isl_menu), tr("Song options", "Atur lagu"), tint = soft, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
    Text(
        if (expanded) tr("Tap the card to shrink it back to a capsule.", "Ketuk kartu untuk mengecilkan jadi kapsul.")
        else tr("Tap the capsule to open the card.", "Ketuk kapsul untuk membuka kartu."),
        style = AppTheme.type.footnote, color = AppTheme.colors.secondaryLabel,
        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
    )
    }
}

// ============================================================== pieces
@Composable private fun Header(t: String) =
    Text(t, style = AppTheme.type.footnote, color = AppTheme.colors.secondaryLabel, modifier = Modifier.padding(start = Gutter + 16.dp, top = 20.dp, bottom = 8.dp))

@Composable private fun Card(content: @Composable () -> Unit) = Column(
    Modifier.padding(horizontal = Gutter).fillMaxWidth().glassCard(20.dp, solid = true),
) { content() }

@Composable private fun IconBox(icon: ImageVector) = Box(
    Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center,
) { Icon(icon, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(20.dp)) }

@Composable private fun NavRow(icon: ImageVector, label: String, value: String = "", onClick: () -> Unit) {
    val c = AppTheme.colors
    Row(Modifier.fillMaxWidth().bounceClick(0.98f, onClick).padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBox(icon); Spacer(Modifier.width(14.dp))
        Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
        if (value.isNotEmpty()) Text(value, style = AppTheme.type.body, color = c.secondaryLabel)
    }
}

@Composable private fun SwitchRow(icon: ImageVector, label: String, sub: String = "", checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = AppTheme.colors
    // Keep its own state so the switch moves on tap instead of waiting for a recomposition.
    var on by remember { mutableStateOf(checked) }
    LaunchedEffect(checked) { on = checked }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBox(icon); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = AppTheme.type.body, color = c.label)
            if (sub.isNotEmpty()) Text(sub, style = AppTheme.type.footnote, color = c.secondaryLabel)
        }
        GlassSwitch(checked = on, onCheckedChange = { on = it; onChange(it) })
    }
}

@Composable private fun Segments(icon: ImageVector, label: String, options: List<String>, selected: Int, sub: String = "", onSelect: (Int) -> Unit) {
    val c = AppTheme.colors
    var pick by remember(selected) { mutableIntStateOf(selected) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        IconBox(icon); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = AppTheme.type.body, color = c.label)
            if (sub.isNotEmpty()) Text(sub, style = AppTheme.type.footnote, color = c.secondaryLabel)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).padding(3.dp)) {
                options.forEachIndexed { i, o ->
                    Box(
                        Modifier.weight(1f).clip(CircleShape).background(if (i == pick) Color.White.copy(alpha = 0.2f) else Color.Transparent)
                            .bounceClick(0.96f) { pick = i; onSelect(i) }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(o, style = AppTheme.type.subhead, color = c.label) }
                }
            }
        }
    }
}

@Composable private fun SliderRow(icon: ImageVector, label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val c = AppTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
        IconBox(icon); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row { Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f)); Text(valueText, style = AppTheme.type.body, color = c.secondaryLabel) }
            GlassSlider(
                value = value, onValueChange = onChange, valueRange = range,
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = 0.18f)),
            )
        }
    }
}

/** Mini capsule picture + radio, like the Auvalys style grid. */
@Composable private fun StyleTile(style: Int, label: String, selected: Boolean, onClick: () -> Unit) {
    val c = AppTheme.colors
    val (bg, _) = IslandPrefs.palette(style, true, 0xFF2A5C8A.toInt())
    Column(Modifier.width(96.dp).bounceClick(0.94f, onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF0E1013))
                .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.15f)), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(width = 66.dp, height = 24.dp).clip(CircleShape).background(
                    if (style == IslandPrefs.AUTO) Brush.horizontalGradient(listOf(Color.Black, Color.Black, Color(0xFFF2F2F7), Color(0xFFF2F2F7)))
                    else if (style == IslandPrefs.GRADIENT) Brush.horizontalGradient(listOf(Color(bg), Color.Black)) else Brush.horizontalGradient(listOf(Color(bg), Color(bg))),
                ).border(0.8.dp, Color.White.copy(alpha = if (style == IslandPrefs.BLUR || style == IslandPrefs.CLEAR) 0.35f else 0f), CircleShape),
            ) {
                Box(Modifier.align(Alignment.CenterStart).padding(start = 3.dp).size(17.dp).clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2E6FB5), Color(0xFF0E6B5C)))))
                Row(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).height(10.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(6, 10, 7).forEach { Box(Modifier.size(width = 2.dp, height = it.dp).clip(CircleShape).background(Orange)) }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = AppTheme.type.body, color = c.label)
        Spacer(Modifier.height(6.dp))
        Box(Modifier.size(24.dp).clip(CircleShape).background(if (selected) Color.White else Color.Transparent).border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape), contentAlignment = Alignment.Center) {
            if (selected) Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(16.dp))
        }
    }
}

// ============================================================== pages
private class Theme(val style: Int, val name: String, val a: Color, val b: Color)

/** Theme card: a wallpaper swatch with a mini island drawn in that theme, its name, and a tick. */
@Composable private fun ThemeCard(t: Theme, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val light = t.style == IslandPrefs.WHITE
    val ink = if (light) Color(0xFF1C1C1E) else Color.White
    val pill: Brush = when (t.style) {
        IslandPrefs.BLACK -> Brush.verticalGradient(listOf(Color(0xFF0B0B0D), Color(0xFF000000)))
        IslandPrefs.WHITE -> Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE9E9EE)))
        IslandPrefs.CLEAR -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f)))
        IslandPrefs.BLUR -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), Color(0xFF3A3A40).copy(alpha = 0.55f)))
        IslandPrefs.GRADIENT -> Brush.horizontalGradient(listOf(Color(0xFFFF9F0A), Color(0xFFBF5AF2)))
        IslandPrefs.COVER -> Brush.horizontalGradient(listOf(Color(0xFF0A5C6B), Color(0xFF30D158)))
        else -> Brush.horizontalGradient(listOf(Color(0xFF000000), Color(0xFFF2F2F7)))
    }
    Column(
        modifier.clip(shape).background(Brush.linearGradient(listOf(t.a, t.b)))
            .border(if (selected) 2.dp else 0.8.dp, if (selected) Color.White else Color.White.copy(alpha = 0.18f), shape)
            .bounceClick(0.95f, onClick).padding(10.dp),
    ) {
        Box {
            Row(
                Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(18.dp)).background(pill)
                    .border(0.7.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp)).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(ink.copy(alpha = 0.28f)))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth(0.7f).height(6.dp).clip(CircleShape).background(ink.copy(alpha = 0.85f)))
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.fillMaxWidth(0.45f).height(5.dp).clip(CircleShape).background(ink.copy(alpha = 0.45f)))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t.name, style = AppTheme.type.headline, color = if (light) Color(0xFF1C1C1E) else Color.White, modifier = Modifier.weight(1f), maxLines = 1)
            if (selected) Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun MainPage(ctx: android.content.Context, granted: Boolean, @Suppress("UNUSED_PARAMETER") tick: Int) {
    val c = AppTheme.colors
    // The picked look is kept here too, so the tick moves the moment a card is tapped.
    var style by remember(tick) { mutableIntStateOf(IslandPrefs.style(ctx)) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    fun askPermission() = ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    // --- status
    Card {
        SwitchRow(Icons.Rounded.PhoneAndroid, "Dynamic Island", if (granted) tr("Active on top of every app", "Aktif di atas semua aplikasi") else tr("Needs one-time permission", "Butuh izin sekali aja"), IslandPrefs.enabled(ctx)) {
            IslandPrefs.setEnabled(ctx, it); if (it && !IslandPrefs.hasPermission(ctx)) askPermission()
        }
    }
    if (!granted) Column(
        Modifier.padding(horizontal = Gutter, vertical = 10.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Orange.copy(alpha = 0.16f))
            .bounceClick(0.98f) { askPermission() }.padding(14.dp),
    ) {
        Text(tr("Turn it on", "Aktifkan sekarang"), style = AppTheme.type.headline, color = Orange)
        Text(
            tr("Settings > Accessibility > Installed apps > Aurova Island. It only draws the island, it never reads your screen.",
                "Pengaturan > Aksesibilitas > Aplikasi terpasang > Aurova Island. Cuma buat menggambar island, layar lu nggak dibaca."),
            style = AppTheme.type.footnote, color = c.secondaryLabel,
        )
    }

    // --- tabs
    Spacer(Modifier.height(14.dp))
    val tabs = listOf(tr("Theme", "Tema"), tr("Capsule", "Kapsul"), tr("Card", "Kartu"), tr("Motion", "Gerak"))
    Row(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).padding(4.dp),
    ) {
        tabs.forEachIndexed { i, n ->
            Box(
                Modifier.weight(1f).clip(CircleShape).background(if (i == tab) Color.White.copy(alpha = 0.2f) else Color.Transparent)
                    .bounceClick(0.95f) { tab = i }.padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) { Text(n, style = AppTheme.type.subhead, color = c.label, maxLines = 1) }
        }
    }

    when (tab) {
        0 -> {
            val themes = listOf(
                Theme(IslandPrefs.BLUR, tr("Dew", "Embun"), Color(0xFF6E8DB8), Color(0xFF2A2F45)),
                Theme(IslandPrefs.CLEAR, tr("Crystal", "Kristal"), Color(0xFF5AC8FA), Color(0xFF8E7CFF)),
                Theme(IslandPrefs.BLACK, tr("Night", "Malam"), Color(0xFF3A3A55), Color(0xFF1A1A28)),
                Theme(IslandPrefs.WHITE, tr("Day", "Siang"), Color(0xFFFFD6A5), Color(0xFFA0C4FF)),
                Theme(IslandPrefs.GRADIENT, tr("Dusk", "Senja"), Color(0xFF7B2FF7), Color(0xFFF107A3)),
                Theme(IslandPrefs.COVER, tr("From cover", "Dari sampul"), Color(0xFF11998E), Color(0xFF38EF7D)),
            )
            Header(tr("Pick a look", "Pilih tampilan"))
            themes.chunked(2).forEach { row ->
                Row(Modifier.padding(horizontal = Gutter, vertical = 5.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { t -> ThemeCard(t, style == t.style, Modifier.weight(1f)) {
                        style = t.style
                        IslandPrefs.putInt(ctx, "style", t.style)
                        IslandPrefs.putInt(ctx, "preset", -1)
                    } }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            ColorPage(ctx, tick = tick)
            Header(tr("Cover shape", "Bentuk sampul"))
            Card { Segments(Icons.Rounded.Image, tr("Cover", "Sampul"), listOf(tr("Square", "Kotak"), tr("Round", "Bulat")), if (IslandPrefs.coverRound(ctx)) 1 else 0, tr("Shape of the song cover in the card", "Bentuk gambar lagu di kartu")) { IslandPrefs.putInt(ctx, "coverShape", it) } }
        }
        1 -> { CapsulePage(ctx, tick = tick); PlacePage(ctx, tick = tick) }
        2 -> {
            CardPage(ctx, tick = tick)
            Header(tr("On a new song", "Saat lagu baru"))
            Card { SwitchRow(Icons.Rounded.GraphicEq, tr("Peek", "Intip sebentar"), tr("The island opens briefly when a song starts", "Island terbuka sebentar saat lagu mulai"), IslandPrefs.peek(ctx)) { IslandPrefs.putBool(ctx, "peek", it) } }
        }
        else -> TouchPage(ctx, tick = tick)
    }

    Header("Widget")
    Card {
        NavRow(Icons.Rounded.Widgets, tr("Add widget", "Tambah widget")) {
            runCatching {
                val mgr = android.appwidget.AppWidgetManager.getInstance(ctx)
                if (mgr.isRequestPinAppWidgetSupported)
                    mgr.requestPinAppWidget(android.content.ComponentName(ctx, "com.aurova.music.widget.NowPlayingWidget"), null, null)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Card { Row(Modifier.fillMaxWidth().bounceClick(0.98f) { IslandPrefs.reset(ctx) }.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBox(Icons.Rounded.Restore); Spacer(Modifier.width(14.dp)); Text(tr("Reset Dynamic Island", "Atur ulang Dynamic Island"), style = AppTheme.type.body, color = c.label)
    } }
}

@Composable private fun ColorPage(ctx: android.content.Context, @Suppress("UNUSED_PARAMETER") tick: Int) {
    Header(tr("Equalizer color", "Warna equalizer"))
    Card { Segments(Icons.Rounded.Palette, tr("Color", "Warna"), listOf(tr("Orange", "Oranye"), tr("White", "Putih"), tr("Cover", "Sampul")), IslandPrefs.eqColor(ctx), tr("Color of the equalizer bars on the card", "Warna batang equalizer di kartu")) { IslandPrefs.putInt(ctx, "eqColor", it) } }
}

@Composable private fun CapsulePage(ctx: android.content.Context, @Suppress("UNUSED_PARAMETER") tick: Int) {
    Header(tr("Content", "Isi"))
    Card {
        SwitchRow(Icons.Rounded.Image, tr("Cover", "Sampul"), checked = IslandPrefs.showCover(ctx)) { IslandPrefs.putBool(ctx, "cover", it) }
        Segments(Icons.Rounded.ViewAgenda, tr("Text", "Teks"), listOf(tr("None", "Tanpa"), tr("Title", "Judul")), IslandPrefs.text(ctx), tr("What shows next to the capsule", "Apa yang tampil di samping kapsul")) { IslandPrefs.putInt(ctx, "text", it) }
        SwitchRow(Icons.Rounded.GraphicEq, "Equalizer", checked = IslandPrefs.eq(ctx)) { IslandPrefs.putBool(ctx, "eq", it) }
        Segments(Icons.Rounded.GraphicEq, tr("Equalizer shape", "Bentuk equalizer"), listOf(tr("Bars", "Batang"), tr("Wave", "Gelombang"), tr("Dots", "Titik")), IslandPrefs.eqShape(ctx), tr("Look of the moving equalizer", "Tampilan equalizer yang bergerak")) { IslandPrefs.putInt(ctx, "eqShape", it) }
    }
    Header(tr("Size", "Ukuran"))
    Card {
        SliderRow(Icons.Rounded.CropFree, tr("Width", "Lebar"), "${IslandPrefs.width(ctx)} dp", IslandPrefs.width(ctx).toFloat(), 100f..320f) { IslandPrefs.putInt(ctx, "width", it.toInt()) }
        SliderRow(Icons.Rounded.CropFree, tr("Height", "Tinggi"), "${IslandPrefs.height(ctx)} dp", IslandPrefs.height(ctx).toFloat(), 28f..64f) { IslandPrefs.putInt(ctx, "height", it.toInt()) }
        SliderRow(Icons.Rounded.CropFree, tr("Corners", "Sudut"), if (IslandPrefs.corner(ctx) >= 100) tr("Capsule", "Kapsul") else "${IslandPrefs.corner(ctx)}%", IslandPrefs.corner(ctx).toFloat(), 0f..100f) { IslandPrefs.putInt(ctx, "corner", it.toInt()) }
    }
    Header(tr("Front camera", "Kamera depan"))
    Card {
        SwitchRow(Icons.Rounded.CropFree, tr("Hug the top edge", "Menyatu dengan tepi atas"), tr("Wraps around the front camera", "Melingkari kamera depan"), IslandPrefs.hugTop(ctx)) { IslandPrefs.putBool(ctx, "hug", it) }
        if (IslandPrefs.hugTop(ctx)) SwitchRow(Icons.Rounded.CropFree, tr("Curved edges", "Sudut melengkung"), tr("Top corners curve into the screen edge", "Sudut atas melengkung ke tepi layar"), IslandPrefs.flare(ctx)) { IslandPrefs.putBool(ctx, "flare", it) }
    }
}

@Composable private fun CardPage(ctx: android.content.Context, @Suppress("UNUSED_PARAMETER") tick: Int) {
    Header(tr("Card content", "Isi kartu"))
    Card {
        SwitchRow(Icons.Rounded.ViewAgenda, tr("Artist", "Artis"), checked = IslandPrefs.cardArtist(ctx)) { IslandPrefs.putBool(ctx, "cardArtist", it) }
        SwitchRow(Icons.Rounded.ViewAgenda, tr("Show album next to artist", "Tampilkan album di samping artis"), checked = IslandPrefs.showAlbum(ctx)) { IslandPrefs.putBool(ctx, "showAlbum", it) }
        SwitchRow(Icons.Rounded.TouchApp, tr("Colored progress bar", "Bar progres berwarna"), checked = IslandPrefs.accentBar(ctx)) { IslandPrefs.putBool(ctx, "accentBar", it) }
        SwitchRow(Icons.Rounded.GraphicEq, tr("Progress bar", "Bilah progres"), checked = IslandPrefs.cardProgress(ctx)) { IslandPrefs.putBool(ctx, "cardProgress", it) }
        SwitchRow(Icons.Rounded.TouchApp, tr("Playback buttons", "Tombol putar"), checked = IslandPrefs.cardControls(ctx)) { IslandPrefs.putBool(ctx, "cardControls", it) }
    }
}

@Composable private fun PlacePage(ctx: android.content.Context, @Suppress("UNUSED_PARAMETER") tick: Int) {
    val c = AppTheme.colors
    fun nudge(k: String, d: Int) = IslandPrefs.putInt(ctx, k, (IslandPrefs.prefs(ctx).getInt(k, 0) + d).coerceIn(-160, 160))
    Text(tr("Use the arrows, or hold and drag.", "Pakai panah, atau tahan lalu seret."), style = AppTheme.type.subhead, color = c.secondaryLabel, modifier = Modifier.padding(horizontal = Gutter + 4.dp, vertical = 8.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = Gutter), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf(Icons.Rounded.KeyboardArrowLeft to { nudge("ox", -4) }, Icons.Rounded.KeyboardArrowUp to { nudge("oy", -4) },
            Icons.Rounded.KeyboardArrowDown to { nudge("oy", 4) }, Icons.AutoMirrored.Rounded.KeyboardArrowRight to { nudge("ox", 4) }).forEach { (ic, act) ->
            Box(Modifier.size(60.dp).bounceClick(0.86f, act).glassChip(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { Icon(ic, null, tint = c.label, modifier = Modifier.size(30.dp)) }
        }
    }
    Spacer(Modifier.height(18.dp))
    Card {
        SliderRow(Icons.Rounded.Place, tr("Distance from top", "Jarak dari atas"), "${IslandPrefs.offsetY(ctx)} dp", IslandPrefs.offsetY(ctx).toFloat(), -24f..80f) { IslandPrefs.putInt(ctx, "oy", it.toInt()) }
        val idx = IslandPrefs.sizeIndex(ctx)
        Segments(Icons.Rounded.CropFree, tr("Size", "Ukuran"), listOf(tr("Small", "Kecil"), tr("Medium", "Sedang"), tr("Large", "Besar"), "Jumbo"), idx, tr("Overall size of the capsule", "Ukuran keseluruhan kapsul")) { IslandPrefs.setSize(ctx, it) }
        NavRow(Icons.Rounded.CropFree, tr("Place on the front camera", "Taruh di kamera depan")) { IslandPrefs.putInt(ctx, "ox", 0); IslandPrefs.putInt(ctx, "oy", -4); IslandPrefs.putBool(ctx, "hug", true) }
        NavRow(Icons.Rounded.Place, tr("Back to center", "Kembali ke tengah")) { IslandPrefs.putInt(ctx, "ox", 0); IslandPrefs.putInt(ctx, "oy", 0); IslandPrefs.putBool(ctx, "hug", false) }
    }
    Text(tr("Side position saves itself.", "Posisi samping tersimpan otomatis."), style = AppTheme.type.subhead, color = c.secondaryLabel, modifier = Modifier.padding(horizontal = Gutter + 4.dp, vertical = 10.dp))
}

@Composable private fun TouchPage(ctx: android.content.Context, @Suppress("UNUSED_PARAMETER") tick: Int) {
    val c = AppTheme.colors
    Header(tr("Tap and hold", "Ketuk dan tahan"))
    Card {
        Segments(Icons.Rounded.TouchApp, tr("Tap", "Ketuk"), listOf(tr("Open card", "Buka kartu"), tr("Play/pause", "Putar/jeda"), tr("Next", "Berikutnya")), IslandPrefs.tap(ctx), tr("What a single tap on the capsule does", "Apa yang terjadi saat kapsul diketuk")) { IslandPrefs.putInt(ctx, "tap", it) }
        Segments(Icons.Rounded.TouchApp, tr("Hold", "Tahan"), listOf(tr("Move", "Pindahkan"), tr("Hide", "Sembunyikan")), IslandPrefs.hold(ctx), tr("What holding the capsule does", "Apa yang terjadi saat kapsul ditahan")) { IslandPrefs.putInt(ctx, "hold", it) }
        SliderRow(Icons.Rounded.Timer, tr("Close by itself after", "Tutup sendiri setelah"), "${IslandPrefs.autoClose(ctx)} " + tr("sec", "dtk"), IslandPrefs.autoClose(ctx).toFloat(), 2f..15f) { IslandPrefs.putInt(ctx, "autoClose", it.toInt()) }
        SwitchRow(Icons.Rounded.Vibration, tr("Vibrate on touch", "Getar saat disentuh"), checked = IslandPrefs.haptic(ctx)) { IslandPrefs.putBool(ctx, "haptic", it) }
    }
    Text(tr("Swipe the capsule up to hide it. Swipe the card up to close it.", "Usap kapsul ke atas untuk menyembunyikan. Usap kartu ke atas untuk menutup."), style = AppTheme.type.subhead, color = c.secondaryLabel, modifier = Modifier.padding(horizontal = Gutter + 4.dp, vertical = 10.dp))
}
