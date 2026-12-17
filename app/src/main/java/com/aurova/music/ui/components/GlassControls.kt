package com.aurova.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.gestures.detectTapGestures
import com.aurova.music.ui.glass.glassChip
import com.aurova.music.ui.theme.AppTheme
import kotlin.math.roundToInt

/** Frosted glass card fill for any panel that used to be a flat `elevated` box. */
@Composable
fun Modifier.glassCard(corner: Dp = 22.dp, solid: Boolean = false): Modifier {
    val c = AppTheme.colors
    val dark = c.isDark
    // solid: a near-opaque base under the glass, for settings and text-heavy cards.
    val base = if (solid) this.clip(RoundedCornerShape(corner)).background(c.elevated) else this
    return base.glassChip(tint = glassCardTint(dark), corner = corner, rim = if (dark) 0.3f else 0.8f)
}

/**
 * Glass slider, same call shape as the Material one (colors are ignored).
 * Tap or drag to set; [steps] snaps to evenly spaced stops.
 */
@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: Any? = null,
) {
    val c = AppTheme.colors
    val start = valueRange.start
    val end = valueRange.endInclusive
    val span = (end - start).coerceAtLeast(0.0001f)
    val fraction = ((value.coerceIn(start, end) - start) / span).coerceIn(0f, 1f)
    val thumbR = with(LocalDensity.current) { 14.dp.toPx() }
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentFinished by rememberUpdatedState(onValueChangeFinished)
    var width by remember { mutableFloatStateOf(1f) }
    var dragFrac by remember { mutableFloatStateOf(-1f) }
    val shown = if (dragFrac >= 0f) dragFrac else fraction

    fun snap(f: Float): Float {
        val raw = start + f.coerceIn(0f, 1f) * span
        if (steps <= 0) return raw
        val step = span / (steps + 1)
        return (start + ((raw - start) / step).roundToInt() * step).coerceIn(start, end)
    }
    fun fracAt(x: Float): Float = ((x - thumbR) / (width - 2 * thumbR).coerceAtLeast(1f)).coerceIn(0f, 1f)

    val dragState = rememberDraggableState { delta ->
        val base = if (dragFrac >= 0f) dragFrac else fraction
        dragFrac = (base + delta / (width - 2 * thumbR).coerceAtLeast(1f)).coerceIn(0f, 1f)
        currentOnChange(snap(dragFrac))
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .onSizeChanged { width = it.width.toFloat() }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { o ->
                    val f = fracAt(o.x)
                    currentOnChange(snap(f))
                    currentFinished?.invoke()
                }
            }
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                enabled = enabled,
                onDragStarted = { dragFrac = fraction },
                onDragStopped = { dragFrac = -1f; currentFinished?.invoke() },
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val trackH = 6.dp.toPx()
            val cy = size.height / 2f
            val x0 = thumbR
            val x1 = size.width - thumbR
            val tx = x0 + (x1 - x0) * shown
            val inactive = if (c.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f)
            val active = if (c.isDark) Color.White.copy(alpha = 0.92f) else c.accent
            drawRoundRect(inactive, Offset(0f, cy - trackH / 2), Size(size.width, trackH), CornerRadius(trackH / 2))
            drawRoundRect(active, Offset(0f, cy - trackH / 2), Size(tx.coerceAtLeast(trackH), trackH), CornerRadius(trackH / 2))
            drawCircle(Color.Black.copy(alpha = 0.18f), thumbR, Offset(tx, cy + 1.dp.toPx()))
            drawCircle(Color.White, thumbR, Offset(tx, cy))
        }
    }
}

/** Glass checkbox: a rounded square that fills with the accent colour and shows a tick. */
@Composable
fun GlassCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    colors: Any? = null,
) {
    val c = AppTheme.colors
    val base = if (onCheckedChange != null) Modifier.clickable { onCheckedChange(!checked) } else Modifier
    Box(
        modifier
            .size(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (checked) c.accent else glassCardTint(c.isDark))
            .border(0.8.dp, Color.White.copy(alpha = if (c.isDark) 0.18f else 0.6f), RoundedCornerShape(8.dp))
            .then(base),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

/** Glass pill button. [prominent] fills it with the accent colour. */
@Composable
fun GlassButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, prominent: Boolean = false) {
    val c = AppTheme.colors
    Box(
        modifier
            .height(50.dp)
            .bounceClick(0.96f, onClick)
            .glassChip(
                tint = if (prominent) c.accent.copy(alpha = 0.9f) else glassCardTint(c.isDark),
                corner = 25.dp,
                rim = if (c.isDark) 0.3f else 0.8f,
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = AppTheme.type.headline.copy(fontWeight = FontWeight.SemiBold),
            color = if (prominent) Color.White else c.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

data class GlassMenuItem(val label: String, val icon: ImageVector? = null, val checked: Boolean = false, val onClick: () -> Unit)

/**
 * Glass popup list anchored below its parent. Put it inside a Box that also has
 * `Modifier.onSizeChanged { anchorH = it.height }` and pass that height as [anchorHeight].
 */
@Composable
fun GlassMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    items: List<GlassMenuItem>,
    anchorHeight: Int = 0,
) {
    if (!expanded) return
    val c = AppTheme.colors
    val gapPx = with(LocalDensity.current) { 6.dp.roundToPx() }
    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, anchorHeight + gapPx),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            Modifier
                .widthIn(min = 210.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(c.elevated.copy(alpha = 0.94f))
                .glassChip(tint = glassCardTint(c.isDark), corner = 22.dp, rim = if (c.isDark) 0.3f else 0.8f)
                .padding(vertical = 6.dp),
        ) {
            items.forEach { item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onDismiss(); item.onClick() }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(item.label, style = AppTheme.type.body, color = c.label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(12.dp))
                    when {
                        item.checked -> Icon(Icons.Rounded.Check, null, tint = c.accent, modifier = Modifier.size(18.dp))
                        item.icon != null -> Icon(item.icon, null, tint = c.label, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
