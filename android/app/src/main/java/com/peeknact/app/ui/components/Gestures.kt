package com.peeknact.app.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned

/** Callbacks for one notification row. Positions are in root (window content) coordinates. */
class PeekGestureCallbacks(
    val onTap: () -> Unit,
    val onLongPress: (Offset) -> Unit,
    /** Return true to enter drag mode (radial menu); then [onDrag] and [onRelease] follow. */
    val wantsDrag: () -> Boolean,
    val onDrag: (Offset) -> Unit,
    val onRelease: () -> Unit,
)

/**
 * One gesture detector for tap, long-press and press-hold-drag, so that the three never fight.
 * It yields to the parent list's scroll when the finger moves before the long-press timeout.
 */
@Composable
fun Modifier.peekGestures(key: Any, callbacks: PeekGestureCallbacks): Modifier {
    val cb = rememberUpdatedState(callbacks)
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onGloballyPositioned { holder[0] = it }
        .pointerInput(key) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = true)
                val toRoot = { p: Offset -> holder[0]?.takeIf { it.isAttached }?.localToRoot(p) ?: p }
                // 1 = tap, 2 = cancelled (scroll or consumed), null = long-press reached
                val early: Int? = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    var r = 0
                    while (r == 0) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id }
                        r = when {
                            ch == null -> 2
                            ch.isConsumed -> 2
                            ch.changedToUp() -> { ch.consume(); 1 }
                            (ch.position - down.position).getDistance() > viewConfiguration.touchSlop -> 2
                            else -> 0
                        }
                    }
                    r
                }
                when (early) {
                    1 -> cb.value.onTap()
                    2 -> Unit
                    else -> {
                        val dragMode = cb.value.wantsDrag()
                        cb.value.onLongPress(toRoot(down.position))
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            ch.consume()
                            if (ch.changedToUp() || !ch.pressed) break
                            if (dragMode) cb.value.onDrag(toRoot(ch.position))
                        }
                        if (dragMode) cb.value.onRelease()
                    }
                }
            }
        }
}
