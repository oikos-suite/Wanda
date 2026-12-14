package com.wander.android.ui.screens.library.soundmap

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.Dp
import com.wander.android.data.soundmap.SoundMapPoint

/** What the map does with the finger: [hover] on a point index, then [release] or [cancel]. */
internal class SoundMapGestures(
    val hover: (Int) -> Unit,
    val release: () -> Unit,
    val cancel: () -> Unit
)

/**
 * One finger on the map, from down to up: every position goes to [SoundMapGestures.hover] as the
 * nearest point (and to [onPick], for the tick), then lifting is a release and anything else (the
 * pager taking the gesture, the page leaving) a cancel. The moves are consumed, so the Library's
 * pager does not swipe to the next section under a finger exploring the map.
 */
@Composable
internal fun Modifier.soundMapTouch(
    points: List<SoundMapPoint>,
    gestures: SoundMapGestures,
    inset: Dp,
    onPick: (Int) -> Unit
): Modifier {
    val current by rememberUpdatedState(gestures)
    val picked by rememberUpdatedState(onPick)
    // Read, not keyed: the map gains points while the library is measured, and restarting the
    // touch handler for each one cancelled the finger's gesture and the preview under it.
    val latest by rememberUpdatedState(points)
    return pointerInput(Unit) {
        val pick = { at: Offset ->
            val index = nearestAt(latest, at, size, inset.toPx())
            picked(index)
            current.hover(index)
        }
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            pick(down.position)
            var released = false
            try {
                var change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                while (change != null && change.pressed) {
                    if (change.positionChanged()) pick(change.position)
                    change.consume()
                    change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                }
                released = change != null
            } finally {
                if (released) current.release() else current.cancel()
            }
        }
    }
}
