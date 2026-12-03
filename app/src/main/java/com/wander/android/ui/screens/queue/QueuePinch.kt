package com.wander.android.ui.screens.queue

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Two fingers drawn together call [onPinchIn]; drawn apart, [onPinchOut]. Once per gesture.
 *
 * Read on the initial pass and left unconsumed until it fires, so one finger still scrolls, drags
 * and swipes the list underneath exactly as before. After it fires the rest of that gesture is
 * consumed: the fingers lifting off a list that has just turned into a timeline should not also
 * scroll it.
 */
internal fun Modifier.pinchToggle(onPinchIn: () -> Unit, onPinchOut: () -> Unit): Modifier = composed {
    val pinchIn by rememberUpdatedState(onPinchIn)
    val pinchOut by rememberUpdatedState(onPinchOut)
    pointerInput(Unit) {
        awaitEachGesture {
            var zoom = 1f
            var fired = false
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (fired) {
                    event.changes.forEach { it.consume() }
                } else if (event.changes.count { it.pressed } >= 2) {
                    zoom *= event.calculateZoom()
                    when {
                        zoom < PINCH_IN_ZOOM -> pinchIn()
                        zoom > PINCH_OUT_ZOOM -> pinchOut()
                    }
                    fired = zoom !in PINCH_IN_ZOOM..PINCH_OUT_ZOOM
                }
            } while (event.changes.any { it.pressed })
        }
    }
}

/** How far the fingers travel before it counts: a third closer together, or a third further apart. */
private const val PINCH_IN_ZOOM = 0.75f
private const val PINCH_OUT_ZOOM = 1.33f
