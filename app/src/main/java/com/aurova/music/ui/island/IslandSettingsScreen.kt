package com.aurova.music.ui.island

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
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
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aurova.music.island.IslandPrefs
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.glass.glassChip
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val Orange = Color(0xFFFFB020)

@Composable
fun IslandSettingsScreen(onBack: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var granted by remember { mutableStateOf(IslandPrefs.hasPermission(ctx)) }
    var sub by rememberSaveable { mutableStateOf("") }
    val owner = LocalLifecycleOwner.current

    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) granted = IslandPrefs.hasPermission(ctx)
        }
        owner.lifecycle.addObserver(obs)
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> tick++ }
        IslandPrefs.prefs(ctx).registerOnSharedPreferenceChangeListener(l)
        onDispose {
            owner.lifecycle.removeObserver(obs)
            IslandPrefs.prefs(ctx).unregisterOnSharedPreferenceChangeListener(l)
        }
    }
    BackHandler(enabled = sub.isNotEmpty()) { sub = "" }
    val tickRead = tick

    val title = when (sub) {
        "color" -> tr("Color and light", "Warna dan cahaya")
        "capsule" -> tr("Capsule", "Kapsul")
        "card" -> tr("Card", "Kartu")
        "place" -> tr("Position and size", "Letak dan ukuran")
        "touch" -> tr("Touch", "Sentuhan")
        else -> tr("Dynamic Island and widget", "Dynamic Island dan widget")
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 12.dp)) {
            Box(
                Modifier.align(Alignment.CenterStart).size(48.dp).bounceClick(0.88f) {
                    if (sub.isNotEmpty()) sub = "" else onBack()
                }.glassChip(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    tr("Back", "Geri"),
                    tint = c.label,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                title,
                style = AppTheme.type.headline,
                color = c.label,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 60.dp),
                maxLines = 1,
            )
        }
        Preview(ctx)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 6.dp)) {
            when (sub) {
                "color" -> ColorPage(ctx)
                "capsule" -> CapsulePage(ctx)
                "card" -> CardPage(ctx)
                "place" -> PlacePage(ctx)
                "touch" -> TouchPage(ctx)
                else -> MainPage(ctx, granted) { sub = it }
            }
            Spacer(Modifier.height(150.dp))
        }
    }
}

@Composable
private fun Preview(ctx: Context) {
    val style = IslandPrefs.style(ctx)
    val (bg, _) = IslandPrefs.palette(style, true, 0xFF2A5C8A.toInt())
    val w = IslandPrefs.width(ctx)
    val h = IslandPrefs.height(ctx)
    val radius = (h / 2f * IslandPrefs.corner(ctx) / 100f).coerceAtLeast(6f)
    val infinite = rememberInfiniteTransition(label = "eq")
    val t by infinite.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    Box(
        Modifier.padding(horizontal = Gutter).fillMaxWidth().height(86.dp).clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF26364A), Color(0xFF111A26)))),
    ) {
        Row(Modifier.padding(start = 18.dp, top = 22.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) {
                Box(Modifier.size(width = 9.dp, height = 5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.75f)))
            }
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(end = 18.dp, top = 20.dp).size(width = 24.dp, height = 11.dp)
                .clip(CircleShape).border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape),
        )
        Box(
            Modifier.align(Alignment.TopCenter)
                .offset(x = IslandPrefs.offsetX(ctx).dp / 2, y = (14 + IslandPrefs.offsetY(ctx) / 2).dp)
                .size(width = (w * 0.9f).dp, height = (h * 0.9f).dp)
                .clip(RoundedCornerShape((radius * 0.9f).dp))
                .background(
                    if (style == IslandPrefs.GRADIENT) Brush.horizontalGradient(listOf(Color(bg), Color.Black))
                    else Brush.horizontalGradient(listOf(Color(bg), Color(bg))),
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (IslandPrefs.showCover(ctx)) {
                Box(
                    Modifier.padding(start = 4.dp).size((h * 0.9f - 8).dp)
                        .clip(if (IslandPrefs.coverRound(ctx)) CircleShape else RoundedCornerShape(7.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF2E6FB5), Color(0xFF0E6B5C)))),
                )
            }
            if (IslandPrefs.eq(ctx)) {
                Row(
                    Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).height((h * 0.45f).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val col = if (IslandPrefs.eqColor(ctx) == 1) Color.White else Orange
                    repeat(if (IslandPrefs.eqShape(ctx) == 2) 3 else 5) { i ->
                        val f = 0.3f + 0.7f * abs(sin(2 * PI * (t * (1 + i % 2) + i * 0.23))).toFloat()
                        val s = IslandPrefs.eqShape(ctx)
                        Box(
                            Modifier.size(width = if (s == 2) 5.dp else 3.dp, height = if (s == 2) 5.dp else (h * 0.45f * f).dp)
                                .clip(CircleShape).background(col),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(t: String) =
    Text(
        t,
        style = AppTheme.type.footnote,
        color = AppTheme.colors.secondaryLabel,
        modifier = Modifier.padding(start = Gutter + 16.dp, top = 20.dp, bottom = 8.dp),
    )

@Composable
private fun Card(content: @Composable () -> Unit) = Column(
    Modifier.padding(horizontal = Gutter).fillMaxWidth().clip(RoundedCornerShape(20.dp))
        .background(AppTheme.colors.elevated),
) { content() }

@Composable
private fun IconBox(icon: ImageVector) = Box(
    Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = 0.22f)),
    contentAlignment = Alignment.Center,
) { Icon(icon, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(20.dp)) }

@Composable
private fun NavRow(icon: ImageVector, label: String, value: String = "", onClick: () -> Unit) {
    val c = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().bounceClick(0.98f, onClick).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBox(icon)
        Spacer(Modifier.width(14.dp))
        Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
        if (value.isNotEmpty()) Text(value, style = AppTheme.type.body, color = c.secondaryLabel)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.secondaryLabel)
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    label: String,
    sub: String = "",
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val c = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBox(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = AppTheme.type.body, color = c.label)
            if (sub.isNotEmpty()) Text(sub, style = AppTheme.type.footnote, color = c.secondaryLabel)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Segments(
    icon: ImageVector,
    label: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val c = AppTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        IconBox(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = AppTheme.type.body, color = c.label)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).padding(3.dp)) {
                options.forEachIndexed { i, o ->
                    Box(
                        Modifier.weight(1f).clip(CircleShape)
                            .background(if (i == selected) Color.White.copy(alpha = 0.2f) else Color.Transparent)
                            .bounceClick(0.96f) { onSelect(i) }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(o, style = AppTheme.type.subhead, color = c.label) }
                }
            }
        }
    }
}

@Composable
private fun SliderRow(
    icon: ImageVector,
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val c = AppTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
        IconBox(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row {
                Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                Text(valueText, style = AppTheme.type.body, color = c.secondaryLabel)
            }
            Slider(
                value = value,
                onValueChange = onChange,
                valueRange = range,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                ),
            )
        }
    }
}

@Composable
private fun StyleTile(style: Int, label: String, selected: Boolean, onClick: () -> Unit) {
    val c = AppTheme.colors
    val (bg, _) = IslandPrefs.palette(style, true, 0xFF2A5C8A.toInt())
    Column(Modifier.width(96.dp).bounceClick(0.94f, onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF0E1013))
                .border(
                    BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.15f)),
                    RoundedCornerShape(18.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(width = 66.dp, height = 24.dp).clip(CircleShape).background(
                    if (style == IslandPrefs.AUTO) Brush.horizontalGradient(
                        listOf(Color.Black, Color.Black, Color(0xFFF2F2F7), Color(0xFFF2F2F7)),
                    )
                    else if (style == IslandPrefs.GRADIENT) Brush.horizontalGradient(listOf(Color(bg), Color.Black))
                    else Brush.horizontalGradient(listOf(Color(bg), Color(bg))),
                ).border(
                    0.8.dp,
                    Color.White.copy(alpha = if (style == IslandPrefs.BLUR || style == IslandPrefs.CLEAR) 0.35f else 0f),
                    CircleShape,
                ),
            ) {
                Box(
                    Modifier.align(Alignment.CenterStart).padding(start = 3.dp).size(17.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF2E6FB5), Color(0xFF0E6B5C)))),
                )
                Row(
                    Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).height(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(6, 10, 7).forEach {
                        Box(Modifier.size(width = 2.dp, height = it.dp).clip(CircleShape).background(Orange))
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = AppTheme.type.body, color = c.label)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.size(24.dp).clip(CircleShape)
                .background(if (selected) Color.White else Color.Transparent)
                .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun MainPage(ctx: Context, granted: Boolean, open: (String) -> Unit) {
    val c = AppTheme.colors
    val style = IslandPrefs.style(ctx)
    val preset = IslandPrefs.preset(ctx)
    fun askPermission() = ctx.startActivity(
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    fun pickStyle(s: Int) {
        IslandPrefs.putInt(ctx, "style", s)
        IslandPrefs.putInt(ctx, "preset", -1)
    }

    Text(
        tr("Tap the capsule to open the card.", "Ketuk kapsul untuk membuka kartu."),
        style = AppTheme.type.subhead,
        color = c.secondaryLabel,
        modifier = Modifier.padding(horizontal = Gutter + 4.dp, vertical = 8.dp),
    )
    Card {
        SwitchRow(
            Icons.Rounded.PhoneAndroid,
            "Dynamic Island",
            tr("Music shows on top of other apps", "Lagu tampil di atas aplikasi lain"),
            IslandPrefs.enabled(ctx),
        ) {
            IslandPrefs.setEnabled(ctx, it)
            if (it && !IslandPrefs.hasPermission(ctx)) askPermission()
        }
        Row(
            Modifier.fillMaxWidth().bounceClick(0.98f) { askPermission() }.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBox(Icons.Rounded.Shield)
            Spacer(Modifier.width(14.dp))
            Text(tr("Android permission", "Izin Android"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
            Text(
                if (granted) tr("Granted", "Diberikan") else tr("Grant", "Beri izin"),
                style = AppTheme.type.body,
                color = c.secondaryLabel,
            )
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.secondaryLabel)
        }
    }

    Header(tr("Style", "Gaya"))
    Card {
        Column(Modifier.padding(16.dp)) {
            Text(tr("Solid", "Polos"), style = AppTheme.type.subhead, color = c.secondaryLabel)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StyleTile(IslandPrefs.BLACK, tr("Black", "Hitam"), style == IslandPrefs.BLACK && preset < 0) { pickStyle(IslandPrefs.BLACK) }
                StyleTile(IslandPrefs.WHITE, tr("White", "Putih"), style == IslandPrefs.WHITE && preset < 0) { pickStyle(IslandPrefs.WHITE) }
                StyleTile(IslandPrefs.AUTO, tr("Automatic", "Otomatis"), style == IslandPrefs.AUTO) { pickStyle(IslandPrefs.AUTO) }
            }
            Spacer(Modifier.height(16.dp))
            Text(tr("Glass", "Kaca"), style = AppTheme.type.subhead, color = c.secondaryLabel)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StyleTile(IslandPrefs.BLUR, tr("Frosted", "Buram"), style == IslandPrefs.BLUR && preset < 0) { pickStyle(IslandPrefs.BLUR) }
                StyleTile(IslandPrefs.CLEAR, tr("Clear", "Bening"), style == IslandPrefs.CLEAR && preset < 0) { pickStyle(IslandPrefs.CLEAR) }
            }
            Spacer(Modifier.height(16.dp))
            Text(tr("Color", "Warna"), style = AppTheme.type.subhead, color = c.secondaryLabel)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StyleTile(IslandPrefs.COVER, tr("Cover", "Sampul"), style == IslandPrefs.COVER) { pickStyle(IslandPrefs.COVER) }
                StyleTile(IslandPrefs.GRADIENT, tr("Gradient", "Gradasi"), style == IslandPrefs.GRADIENT && preset < 0) { pickStyle(IslandPrefs.GRADIENT) }
            }
        }
    }

    Header(tr("Ready to use", "Siap pakai"))
    Card {
        val names = listOf(tr("Night", "Malam"), tr("Day", "Siang"), tr("Dew", "Embun"), tr("Crystal", "Kristal"), tr("Dusk", "Senja"))
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            names.forEachIndexed { i, n ->
                Column(Modifier.width(60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.fillMaxWidth().height(50.dp).bounceClick(0.9f) {
                            IslandPrefs.putInt(ctx, "style", IslandPrefs.PRESET_STYLES[i])
                            IslandPrefs.putInt(ctx, "preset", i)
                        }.clip(RoundedCornerShape(15.dp)).background(Color(0xFF0E1013))
                            .border(
                                if (preset == i) 2.dp else 1.dp,
                                if (preset == i) Color.White else Color.White.copy(alpha = 0.15f),
                                RoundedCornerShape(15.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val (bg, _) = IslandPrefs.palette(IslandPrefs.PRESET_STYLES[i], true, 0xFF2A5C8A.toInt())
                        Box(
                            Modifier.size(width = 40.dp, height = 14.dp).clip(CircleShape).background(Color(bg))
                                .border(0.6.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(n, style = AppTheme.type.footnote, color = c.label, maxLines = 1)
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier.size(22.dp).clip(CircleShape)
                            .background(if (preset == i) Color.White else Color.Transparent)
                            .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (preset == i) Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }

    Header(tr("Settings", "Atur"))
    Card {
        NavRow(Icons.Rounded.Palette, tr("Color and light", "Warna dan cahaya")) { open("color") }
        NavRow(Icons.Rounded.PhoneAndroid, tr("Capsule", "Kapsul")) { open("capsule") }
        NavRow(Icons.Rounded.ViewAgenda, tr("Card", "Kartu")) { open("card") }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp).bounceClick(0.98f) {
                IslandPrefs.putInt(ctx, "coverShape", if (IslandPrefs.coverRound(ctx)) 0 else 1)
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBox(Icons.Rounded.Image)
            Spacer(Modifier.width(14.dp))
            Text(tr("Cover", "Sampul"), style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
            Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).padding(horizontal = 16.dp, vertical = 9.dp)) {
                Text(
                    if (IslandPrefs.coverRound(ctx)) tr("Round", "Bulat") else tr("Square", "Kotak"),
                    style = AppTheme.type.subhead,
                    color = c.label,
                )
            }
        }
        val sizeNames = listOf(tr("Small", "Kecil"), tr("Medium", "Sedang"), tr("Large", "Besar"), tr("Jumbo", "Jumbo"))
        NavRow(
            Icons.Rounded.Place,
            tr("Position and size", "Letak dan ukuran"),
            sizeNames.getOrElse(IslandPrefs.sizeIndex(ctx)) { tr("Custom", "Khusus") },
        ) { open("place") }
        NavRow(
            Icons.Rounded.TouchApp,
            tr("Touch", "Sentuhan"),
            listOf(tr("Open card", "Buka kartu"), tr("Play / pause", "Putar / jeda"), tr("Next song", "Lagu berikutnya"))[IslandPrefs.tap(ctx).coerceIn(0, 2)],
        ) { open("touch") }
    }

    Spacer(Modifier.height(18.dp))
    Card {
        Row(
            Modifier.fillMaxWidth().bounceClick(0.98f) { IslandPrefs.reset(ctx) }.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBox(Icons.Rounded.Restore)
            Spacer(Modifier.width(14.dp))
            Text(tr("Reset Dynamic Island", "Atur ulang Dynamic Island"), style = AppTheme.type.body, color = c.label)
        }
    }

    Header("Widget")
    Card {
        NavRow(Icons.Rounded.Widgets, tr("Add widget", "Tambah widget")) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(ctx)
                if (mgr.isRequestPinAppWidgetSupported) {
                    mgr.requestPinAppWidget(ComponentName(ctx, "com.aurova.music.widget.NowPlayingWidget"), null, null)
                }
            }
        }
    }
}

@Composable
private fun ColorPage(ctx: Context) {
    Header(tr("Equalizer color", "Warna equalizer"))
    Card {
        Segments(
            Icons.Rounded.Palette,
            tr("Color", "Warna"),
            listOf(tr("Orange", "Oranye"), tr("White", "Putih"), tr("Cover", "Sampul")),
            IslandPrefs.eqColor(ctx),
        ) { IslandPrefs.putInt(ctx, "eqColor", it) }
    }
}

@Composable
private fun CapsulePage(ctx: Context) {
    Header(tr("Content", "Isi"))
    Card {
        SwitchRow(Icons.Rounded.Image, tr("Cover", "Sampul"), checked = IslandPrefs.showCover(ctx)) {
            IslandPrefs.putBool(ctx, "cover", it)
        }
        Segments(
            Icons.Rounded.ViewAgenda,
            tr("Text", "Teks"),
            listOf(tr("None", "Tanpa"), tr("Title", "Judul")),
            IslandPrefs.text(ctx),
        ) { IslandPrefs.putInt(ctx, "text", it) }
        SwitchRow(Icons.Rounded.GraphicEq, "Equalizer", checked = IslandPrefs.eq(ctx)) {
            IslandPrefs.putBool(ctx, "eq", it)
        }
        Segments(
            Icons.Rounded.GraphicEq,
            tr("Equalizer shape", "Bentuk equalizer"),
            listOf(tr("Bars", "Batang"), tr("Wave", "Gelombang"), tr("Dots", "Titik")),
            IslandPrefs.eqShape(ctx),
        ) { IslandPrefs.putInt(ctx, "eqShape", it) }
    }
    Header(tr("Size", "Ukuran"))
    Card {
        SliderRow(
            Icons.Rounded.CropFree,
            tr("Width", "Lebar"),
            "${IslandPrefs.width(ctx)} dp",
            IslandPrefs.width(ctx).toFloat(),
            100f..320f,
        ) { IslandPrefs.putInt(ctx, "width", it.toInt()) }
        SliderRow(
            Icons.Rounded.CropFree,
            tr("Height", "Tinggi"),
            "${IslandPrefs.height(ctx)} dp",
            IslandPrefs.height(ctx).toFloat(),
            28f..64f,
        ) { IslandPrefs.putInt(ctx, "height", it.toInt()) }
        SliderRow(
            Icons.Rounded.CropFree,
            tr("Corners", "Sudut"),
            if (IslandPrefs.corner(ctx) >= 100) tr("Capsule", "Kapsul") else "${IslandPrefs.corner(ctx)}%",
            IslandPrefs.corner(ctx).toFloat(),
            0f..100f,
        ) { IslandPrefs.putInt(ctx, "corner", it.toInt()) }
    }
    Header(tr("Front camera", "Kamera depan"))
    Card {
        SwitchRow(
            Icons.Rounded.CropFree,
            tr("Hug the top edge", "Menyatu dengan tepi atas"),
            tr("Wraps around the front camera", "Melingkari kamera depan"),
            IslandPrefs.hugTop(ctx),
        ) { IslandPrefs.putBool(ctx, "hug", it) }
    }
}

@Composable
private fun CardPage(ctx: Context) {
    Header(tr("Card content", "Isi kartu"))
    Card {
        SwitchRow(Icons.Rounded.ViewAgenda, tr("Artist", "Artis"), checked = IslandPrefs.cardArtist(ctx)) {
            IslandPrefs.putBool(ctx, "cardArtist", it)
        }
        SwitchRow(Icons.Rounded.GraphicEq, tr("Progress bar", "Bilah progres"), checked = IslandPrefs.cardProgress(ctx)) {
            IslandPrefs.putBool(ctx, "cardProgress", it)
        }
        SwitchRow(Icons.Rounded.TouchApp, tr("Playback buttons", "Tombol putar"), checked = IslandPrefs.cardControls(ctx)) {
            IslandPrefs.putBool(ctx, "cardControls", it)
        }
    }
}

@Composable
private fun PlacePage(ctx: Context) {
    val c = AppTheme.colors
    fun nudge(k: String, d: Int) = IslandPrefs.putInt(ctx, k, (IslandPrefs.prefs(ctx).getInt(k, 0) + d).coerceIn(-160, 160))
    Text(
        tr("Move the capsule with the arrows, or hold it to drag it.", "Geser kapsul dengan panah, atau tahan lalu seret langsung."),
        style = AppTheme.type.subhead,
        color = c.secondaryLabel,
        modifier = Modifier.padding(horizontal = Gutter + 4.dp, vertical = 8.dp),
    )
    Row(Modifier.fillMaxWidth().padding(horizontal = Gutter), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf(
            Icons.Rounded.KeyboardArrowLeft to { nudge("ox", -4) },
            Icons.Rounded.KeyboardArrowUp to { nudge("oy", -4) },
            Icons.Rounded.KeyboardArrowDown to { nudge("oy", 4) },
            Icons.AutoMirrored.Rounded.KeyboardArrowRight to { nudge("ox", 4) },
        ).forEach { (ic, act) ->
            Box(
                Modifier.size(60.dp).bounceClick(0.86f, act).glassChip(Color.White.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) { Icon(ic, null, tint = c.label, modifier = Modifier.size(30.dp)) }
        }
    }
    Spacer(Modifier.height(18.dp))
    Card {
        SliderRow(
            Icons.Rounded.Place,
            tr("Distance from top", "Jarak dari atas"),
            "${IslandPrefs.offsetY(ctx)} dp",
            IslandPrefs.offsetY(ctx).toFloat(),
            -24f..80f,
        ) { IslandPrefs.putInt(ctx, "oy", it.toInt()) }
        val idx = IslandPrefs.sizeIndex(ctx)
        Segments(
            Icons.Rounded.CropFree,
            tr("Size", "Ukuran"),
            listOf(tr("Small", "Kecil"), tr("Medium", "Sedang"), tr("Large", "Besar"), "Jumbo"),
            idx,
        ) { IslandPrefs.setSize(ctx, it) }
        NavRow(Icons.Rounded.CropFree, tr("Place on the front camera", "Taruh di kamera depan")) {
            IslandPrefs.putInt(ctx, "ox", 0)
            IslandPrefs.putInt(ctx, "oy", -4)
            IslandPrefs.putBool(ctx, "hug", true)
        }
        NavRow(Icons.Rounded.Place, tr("Back to center", "Kembali ke tengah")) {
            IslandPrefs.putInt(ctx, "ox", 0)
            IslandPrefs.putInt(ctx, "oy", 0)
            IslandPrefs.putBool(ctx, "hug", false)
        }
    }
    Text(
        tr("Horizontal position is saved by itself.", "Posisi mendatar disimpan sendiri."),
        style = AppTheme.type.subhead,
        color = c.secondaryLabel,
        modifier = Modifier.padding(horizontal = Gutter + 4.dp, vertical = 10.dp),
    )
}

@Composable
private fun TouchPage(ctx: Context) {
    val c = AppTheme.colors
    Header(tr("Tap and hold", "Ketuk dan tahan"))
    Card {
        Segments(
            Icons.Rounded.TouchApp,
            tr("Tap", "Ketuk"),
            listOf(tr("Open card", "Buka kartu"), tr("Play/pause", "Putar/jeda"), tr("Next", "Berikutnya")),
            IslandPrefs.tap(ctx),
        ) { IslandPrefs.putInt(ctx, "tap", it) }
        Segments(
            Icons.Rounded.TouchApp,
            tr("Hold", "Tahan"),
            listOf(tr("Move", "Pindahkan"), tr("Hide", "Sembunyikan")),
            IslandPrefs.hold(ctx),
        ) { IslandPrefs.putInt(ctx, "hold", it) }
        SliderRow(
            Icons.Rounded.Timer,
            tr("Close by itself after", "Tutup sendiri setelah"),
            "${IslandPrefs.autoClose(ctx)} " + tr("sec", "dtk"),
            IslandPrefs.autoClose(ctx).toFloat(),
            2f..15f,
        ) { IslandPrefs.putInt(ctx, "autoClose", it.toInt()) }
        SwitchRow(
            Icons.Rounded.Vibration,
            tr("Vibrate on touch", "Getar saat disentuh"),
            checked = IslandPrefs.haptic(ctx),
        ) { IslandPrefs.putBool(ctx, "haptic", it) }
    }
    Text(
        tr(
            "Swipe the capsule up to hide it until the next song. Swipe the card up to close it.",
            "Usap kapsul ke atas untuk menyembunyikannya sampai lagu berikutnya. Usap kartu ke atas untuk menutupnya.",
        ),
        style = AppTheme.type.subhead,
        color = c.secondaryLabel,
        modifier = Modifier.padding(horizontal = Gutter + 4.dp, vertical = 10.dp),
    )
}
