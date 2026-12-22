package com.wander.android.ui.screens.player.lens

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * A tap goes there; a hold or a sideways drag opens the lens, and letting go seeks to where it
 * looks. Raised off the bar, the finger moves it more finely. A drag up or down that comes first is
 * left to the player sheet. [inset] is how far the track stands in from each end of this.
 */
@Composable
internal fun Modifier.lensGestures(lens: SeekLens, inset: Dp, mirrored: Boolean, calls: LensCalls): Modifier {
    val current by rememberUpdatedState(calls)
    return pointerInput(lens, inset, mirrored) {
        val edge = inset.toPx()
        val track = (size.width - 2 * edge).coerceAtLeast(1f)
        val along = { x: Float -> ((x - edge) / track).coerceIn(0f, 1f).let { if (mirrored) 1f - it else it } }
        awaitEachGesture {
            val down = awaitFirstDown()
            when (awaitIntent(down)) {
                Intent.TAP -> current.onSeek(along(down.position.x))
                Intent.HOLD -> {
                    lens.grab(current.playing(), along(down.position.x))
                    current.onGrab()
                    val isLetGo = follow(down.id) { change ->
                        val by = change.positionChange().x / track
                        val lift = down.position.y - change.position.y
                        lens.move(if (mirrored) -by else by, finenessAt(lift, LiftUnit.toPx()))
                    }
                    lens.letGo()
                    if (isLetGo) current.onSeek(lens.at)
                }
                Intent.OTHER -> Unit
            }
        }
    }
}

private enum class Intent { TAP, HOLD, OTHER }

/** What the finger that came [down] turns out to want. */
private suspend fun AwaitPointerEventScope.awaitIntent(down: PointerInputChange): Intent = try {
    withTimeout(HOLD_MS) {
        var intent: Intent? = null
        while (intent == null) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
            intent = when {
                change == null || change.isConsumed -> Intent.OTHER
                !change.pressed -> Intent.TAP
                else -> (change.position - down.position).intent(viewConfiguration.touchSlop)
            }
            if (intent == Intent.HOLD || intent == Intent.TAP) change?.consume()
        }
        intent
    }
} catch (_: PointerEventTimeoutCancellationException) {
    // Still there, and still: held.
    Intent.HOLD
}

private fun Offset.intent(slop: Float): Intent? = when {
    abs(x) > slop && abs(x) >= abs(y) -> Intent.HOLD
    abs(y) > slop -> Intent.OTHER
    else -> null
}

/** Hands every move of [finger] to [onMove] until it lifts, which is true, or is taken away. */
private suspend fun AwaitPointerEventScope.follow(finger: PointerId, onMove: (PointerInputChange) -> Unit): Boolean {
    var isLetGo = false
    do {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == finger && !it.isConsumed }
        if (change != null) {
            if (change.pressed) onMove(change) else isLetGo = true
            change.consume()
        }
    } while (change != null && !isLetGo)
    return isLetGo
}

/** Short enough that resting a finger on the bar opens it, long enough to tell from a tap. */
private const val HOLD_MS = 220L

/** Each of these the finger is raised by makes it one step finer. */
private val LiftUnit = 34.dp
