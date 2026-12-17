package com.aurova.music.ui.home

import com.aurova.music.ui.components.glassCard

import com.aurova.music.ui.components.GlassSwitch

import android.content.Intent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aurova.music.data.ExtraPrefs
import com.aurova.music.data.Streak
import com.aurova.music.ui.components.Gutter
import com.aurova.music.ui.components.bounceClick
import com.aurova.music.ui.theme.AppTheme
import com.aurova.music.ui.theme.tr
import com.aurova.music.ui.theme.trd

private class Rank(val name: String, val from: Int)
private val RANKS = listOf(Rank("Percik", 0), Rank("Bara", 3), Rank("Berkobar", 7), Rank("Membara", 14), Rank("Inferno", 30), Rank("Matahari", 60))

private fun rankOf(n: Int) = RANKS.last { n >= it.from }
private fun nextRank(n: Int) = RANKS.firstOrNull { it.from > n }

private class FlamePalette(val outer: List<Color>, val mid: List<Color>, val inner: List<Color>)

/** One flame colour per rank, like TikTok's streak flames: the fire changes as the streak grows. */
private val FLAME_PALETTES = listOf(
    FlamePalette(listOf(Color(0xFFFF3B30), Color(0xFFFF6A2B)), listOf(Color(0xFFFF8A2B), Color(0xFFFFC23A)), listOf(Color(0xFFFFE08A), Color(0xFFFFFFFF))), // Percik: red
    FlamePalette(listOf(Color(0xFFFF6A00), Color(0xFFFF3B30)), listOf(Color(0xFFFFA000), Color(0xFFFFD60A)), listOf(Color(0xFFFFF3B0), Color(0xFFFFFFFF))), // Bara: orange
    FlamePalette(listOf(Color(0xFFFF2D55), Color(0xFFFF9500)), listOf(Color(0xFFFFCC00), Color(0xFFFFF27A)), listOf(Color(0xFFFFFBE0), Color(0xFFFFFFFF))), // Berkobar: pink-red
    FlamePalette(listOf(Color(0xFFBF5AF2), Color(0xFFFF2D92)), listOf(Color(0xFFDA8CFF), Color(0xFFFF9FD0)), listOf(Color(0xFFF5E1FF), Color(0xFFFFFFFF))), // Membara: purple
    FlamePalette(listOf(Color(0xFF0A84FF), Color(0xFF5E5CE6)), listOf(Color(0xFF64D2FF), Color(0xFF5AC8FA)), listOf(Color(0xFFD8F3FF), Color(0xFFFFFFFF))), // Inferno: blue
    FlamePalette(listOf(Color(0xFF00C7BE), Color(0xFF0A84FF)), listOf(Color(0xFF7DF9FF), Color(0xFF64D2FF)), listOf(Color(0xFFEFFFFF), Color(0xFFFFFFFF))), // Matahari: cyan
)

/** A flame that flickers while the streak is alive and is grey when it is not. [rank] picks its colour. */
@Composable
fun Flame(lit: Boolean, size: androidx.compose.ui.unit.Dp, animate: Boolean = true, modifier: Modifier = Modifier, rank: Int = 0) {
    val inf = rememberInfiniteTransition(label = "flame")
    val sy by inf.animateFloat(0.95f, 1.05f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "sy")
    val rot by inf.animateFloat(-2.5f, 2.5f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse), label = "rot")
    val on = lit && animate
    Canvas(
        modifier.size(size).graphicsLayer {
            scaleY = if (on) sy else 1f; rotationZ = if (on) rot else 0f
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
        },
    ) {
        val w = this.size.width; val h = this.size.height
        fun flame(sx: Float, sy2: Float, ox: Float, oy: Float) = Path().apply {
            fun x(v: Float) = ox + v * sx * w
            fun y(v: Float) = oy + v * sy2 * h
            moveTo(x(0.5f), y(0.02f))
            cubicTo(x(0.55f), y(0.25f), x(0.92f), y(0.40f), x(0.88f), y(0.68f))
            cubicTo(x(0.85f), y(0.90f), x(0.68f), y(0.98f), x(0.5f), y(0.98f))
            cubicTo(x(0.32f), y(0.98f), x(0.15f), y(0.90f), x(0.12f), y(0.68f))
            cubicTo(x(0.10f), y(0.50f), x(0.30f), y(0.42f), x(0.34f), y(0.22f))
            cubicTo(x(0.42f), y(0.30f), x(0.46f), y(0.20f), x(0.5f), y(0.02f))
            close()
        }
        val pal = FLAME_PALETTES[rank.coerceIn(0, FLAME_PALETTES.lastIndex)]
        val outer = if (lit) pal.outer else listOf(Color(0xFF6B6B70), Color(0xFF48484D))
        val mid = if (lit) pal.mid else listOf(Color(0xFF8E8E93), Color(0xFF6B6B70))
        val inner = if (lit) pal.inner else listOf(Color(0xFFAEAEB2), Color(0xFFD1D1D6))
        drawPath(flame(1f, 1f, 0f, 0f), Brush.verticalGradient(outer))
        drawPath(flame(0.66f, 0.62f, w * 0.17f, h * 0.36f), Brush.verticalGradient(mid))
        drawPath(flame(0.36f, 0.36f, w * 0.32f, h * 0.62f), Brush.verticalGradient(inner))
    }
}

/** The Home card: flame, day count, rank and the week. Tap it for the details. */
@Composable
fun StreakCard() {
    val ctx = LocalContext.current
    if (!ExtraPrefs.prefs(ctx).getBoolean(ExtraPrefs.STREAK_HOME, true)) return
    val c = AppTheme.colors
    var open by remember { mutableStateOf(false) }
    val now = remember(open) { Streak.current(ctx) }
    val today = remember(open) { Streak.listenedToday(ctx) }
    val week = remember(open) { Streak.week(ctx) }
    val lit = now > 0
    val red = Color(0xFFFF3B30)
    Row(
        Modifier.padding(horizontal = Gutter, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(if (lit) red.copy(alpha = 0.20f) else c.elevated, c.elevated)))
            .border(0.8.dp, (if (lit) red else Color.White).copy(alpha = 0.18f), RoundedCornerShape(26.dp))
            .bounceClick(0.97f) { open = true }.padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Settings › Tampilan › Tema streak: 0 flame, 1 star, 2 no icon.
        val streakStyle = ExtraPrefs.int(ctx, ExtraPrefs.STREAK_STYLE, 0)
        if (streakStyle == 0) Flame(lit, 88.dp, ExtraPrefs.prefs(ctx).getBoolean(ExtraPrefs.STREAK_ANIM, true), rank = RANKS.indexOf(rankOf(now)))
        else if (streakStyle == 1) Icon(Icons.Rounded.Star, null, modifier = Modifier.size(72.dp), tint = if (lit) red else c.secondaryLabel)
        if (streakStyle != 2) Spacer(Modifier.size(16.dp))
        Column(Modifier.weight(1f)) {
            Text(if (lit) trd("$now-day streak", "Streak $now hari") else tr("Start a streak", "Mulai streak"), style = AppTheme.type.title2, color = c.label)
            Text(
                when {
                    !lit -> tr("Play a song today", "Putar lagu hari ini")
                    !today -> tr("Play a song today to keep the fire", "Putar lagu hari ini biar api nggak padam")
                    else -> rankOf(now).name
                },
                style = AppTheme.type.footnote, color = if (lit && !today) red else c.secondaryLabel,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                week.forEach { (_, on) -> Box(Modifier.size(width = 18.dp, height = 6.dp).clip(CircleShape).background(if (on) red else c.fill)) }
            }
        }
    }
    if (open) StreakDialog(now, Streak.best(ctx), Streak.totalDays(ctx), week) { open = false }
}

@Composable
private fun StreakDialog(now: Int, best: Int, total: Int, week: List<Pair<String, Boolean>>, onClose: () -> Unit) {
    val c = AppTheme.colors
    val ctx = LocalContext.current
    val red = Color(0xFFFF3B30)
    val rank = rankOf(now); val next = nextRank(now)
    var home by remember { mutableStateOf(ExtraPrefs.prefs(ctx).getBoolean(ExtraPrefs.STREAK_HOME, true)) }
    var anim by remember { mutableStateOf(ExtraPrefs.prefs(ctx).getBoolean(ExtraPrefs.STREAK_ANIM, true)) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(Modifier.glassCard(32.dp).border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(32.dp)).padding(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Flame(now > 0, 96.dp, anim, rank = RANKS.indexOf(rankOf(now)))
                Spacer(Modifier.size(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(rank.name, style = AppTheme.type.subhead, color = red)
                    Text("$now", style = AppTheme.type.title1, color = c.label)
                    Text(tr("days in a row", "hari berturut-turut"), style = AppTheme.type.subhead, color = c.secondaryLabel)
                }
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(c.fill).bounceClick(0.9f) {
                        val txt = "Aurova: streak $now hari berturut-turut dengerin musik! (${rank.name})"
                        runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, txt), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Share, null, tint = c.label, modifier = Modifier.size(20.dp)) }
            }
            Spacer(Modifier.height(16.dp))
            if (next != null) {
                Text(trd("${next.from - now} more days to ${next.name}", "${next.from - now} hari lagi menuju ${next.name}"), style = AppTheme.type.headline, color = c.label)
                Spacer(Modifier.height(8.dp))
                val frac = ((now - rank.from).toFloat() / (next.from - rank.from)).coerceIn(0.03f, 1f)
                Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(c.fill)) {
                    Box(Modifier.fillMaxWidth(frac).height(10.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(red, Color(0xFFFF9F0A)))))
                }
            } else Text(tr("Top rank reached. Keep it burning!", "Peringkat tertinggi! Jaga terus apinya."), style = AppTheme.type.headline, color = c.label)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.fill).padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat("$best", tr("Longest", "Terpanjang"))
                Stat("$total", tr("Music days", "Hari bermusik"))
                Stat("${week.count { it.second }}/7", tr("This week", "Minggu ini"))
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                week.forEach { (d, on) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(if (on) red else c.separator.copy(alpha = 0.35f)))
                        Text(d, style = AppTheme.type.footnote, color = c.secondaryLabel)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            @Composable fun Opt(label: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f))
                GlassSwitch(on, set, colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF34C759), checkedThumbColor = Color.White))
            }
            Opt(tr("Show streak on Home", "Tampilkan streak di Beranda"), home) { home = it; ExtraPrefs.set(ctx, ExtraPrefs.STREAK_HOME, it) }
            Opt(tr("Flame animation", "Animasi api"), anim) { anim = it; ExtraPrefs.set(ctx, ExtraPrefs.STREAK_ANIM, it) }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    val c = AppTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = AppTheme.type.title3, color = c.label)
        Text(label, style = AppTheme.type.footnote, color = c.secondaryLabel)
    }
}
