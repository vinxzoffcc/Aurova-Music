package com.aurova.music.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Pull-down-to-close state for a bottom sheet, like the iOS sheets. */
class SheetDrag internal constructor(
    internal val offset: Animatable<Float, AnimationVector1D>,
    internal val scope: CoroutineScope,
    internal val threshold: Float,
    internal val dismiss: () -> Unit,
) {
    /** Slide the sheet away, then close it. */
    fun close() {
        scope.launch {
            offset.animateTo(1600f, tween(180))
            dismiss()
        }
    }
}

@Composable
fun rememberSheetDrag(onDismiss: () -> Unit): SheetDrag {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val threshold = with(LocalDensity.current) { 110.dp.toPx() }
    val latest = rememberUpdatedState(onDismiss)
    return remember(offset, scope) { SheetDrag(offset, scope, threshold) { latest.value() } }
}

/** Moves the sheet with the finger. Put it on the sheet's outer element. */
fun Modifier.sheetDragOffset(drag: SheetDrag): Modifier =
    this.offset { IntOffset(0, drag.offset.value.roundToInt()) }

/** Drag gesture for the handle or title. Pulling far enough down closes the sheet. */
fun Modifier.sheetDragGesture(drag: SheetDrag): Modifier = this.pointerInput(drag) {
    detectVerticalDragGestures(
        onDragEnd = {
            drag.scope.launch {
                if (drag.offset.value > drag.threshold) drag.close()
                else drag.offset.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 420f))
            }
        },
        onDragCancel = { drag.scope.launch { drag.offset.animateTo(0f) } },
    ) { change, dy ->
        change.consume()
        drag.scope.launch { drag.offset.snapTo((drag.offset.value + dy).coerceAtLeast(0f)) }
    }
}

/** Taps on the sheet itself do nothing; taps on empty space outside it close it. */
@Composable
fun Modifier.tapOutside(onClose: () -> Unit): Modifier =
    this.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onClose)

@Composable
fun Modifier.consumeTaps(): Modifier =
    this.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = {})

/** Small grey handle at the top of a sheet. */
@Composable
fun SheetGrabber(color: Color) {
    Box(
        Modifier
            .padding(top = 6.dp, bottom = 10.dp)
            .width(38.dp).height(5.dp)
            .clip(CircleShape).background(color),
    )
}
