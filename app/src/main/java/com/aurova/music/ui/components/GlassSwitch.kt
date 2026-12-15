package com.aurova.music.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * Glass on/off switch. The thumb swells while pressed (liquid squish), and can be dragged
 * across the track; release snaps to the nearer side. [colors] is ignored (kept for old call sites).
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: Any? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val density = LocalDensity.current.density
    val currentChecked by rememberUpdatedState(checked)
    val currentOnChange by rememberUpdatedState(onCheckedChange)

    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(0f) }

    val rest by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "glassSwitchRest",
    )
    val progress = if (dragging) dragFrac.coerceIn(0f, 1f) else rest
    val thumbW by animateFloatAsState(
        targetValue = if (pressed || dragging) 36f else 27f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 650f),
        label = "glassSwitchThumb",
    )
    val track = lerp(Color(0xFF787880), Color(0xFF34C759), progress)
    val travel = 47f - thumbW // track 51dp minus 2dp gutters on each side

    Box(
        modifier
            .width(51.dp)
            .height(31.dp)
            .clip(CircleShape)
            .background(track.copy(alpha = if (enabled) 0.8f else 0.35f))
            .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragging = true
                        dragFrac = if (currentChecked) 1f else 0f
                    },
                    onDragEnd = {
                        val target = dragFrac > 0.5f
                        dragging = false
                        if (target != currentChecked) currentOnChange?.invoke(target)
                    },
                    onDragCancel = { dragging = false },
                ) { change, amount ->
                    change.consume()
                    dragFrac += (amount / density) / 20f
                }
            }
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Switch) {
                currentOnChange?.invoke(!currentChecked)
            },
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = (2f + travel * progress).dp)
                .height(27.dp)
                .width(thumbW.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.98f), Color.White.copy(alpha = 0.6f))))
                .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape),
        )
    }
}
