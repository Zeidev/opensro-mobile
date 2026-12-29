package com.opensro.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val JOYSTICK_DEAD_ZONE = 0.25f

/**
 * On-screen joystick for the click-to-move world: reports a normalized direction
 * (-1..1) while held and (0, 0) on release.
 */
@Composable
internal fun VirtualJoystickOverlay(
    opacity: Float,
    onDirection: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val radiusPx = with(LocalDensity.current) { 42.dp.toPx() }
    var knob by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(124.dp)
            .pointerInput(radiusPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    fun update(position: Offset) {
                        val delta = position - center
                        val len = delta.getDistance()
                        knob = if (len > radiusPx) delta * (radiusPx / len) else delta
                        val nx = knob.x / radiusPx
                        val ny = knob.y / radiusPx
                        if (nx * nx + ny * ny > JOYSTICK_DEAD_ZONE * JOYSTICK_DEAD_ZONE) {
                            onDirection(nx, ny)
                        } else {
                            onDirection(0f, 0f)
                        }
                    }
                    update(down.position)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        update(change.position)
                        change.consume()
                        if (!change.pressed) break
                    }
                    knob = Offset.Zero
                    onDirection(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(124.dp),
            shape = CircleShape,
            color = SroColors.Surface.copy(alpha = opacity),
            border = BorderStroke(1.dp, SroColors.GoldDim.copy(alpha = 0.8f)),
        ) {}
        Box(
            modifier = Modifier
                .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                .size(46.dp)
                .clip(CircleShape)
                .background(SroColors.GoldPrimary.copy(alpha = 0.85f)),
        )
    }
}
