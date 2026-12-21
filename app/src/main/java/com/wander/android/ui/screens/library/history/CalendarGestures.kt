package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.wander.android.ui.components.Haptics
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt

/**
 * Two fingers zoom from the year to a day and back, one level at a time: spreading them goes to
 * what is between them, which [onAim] is told of as they land. It looks at every touch first, so it
 * works over the calendar and over a day's list alike, but takes hold only once the fingers have
 * moved apart or together; until then, and for two fingers sliding side by side, it lets them be.
 */
internal fun Modifier.zoomsHistory(
    state: HistoryZoom,
    mover: HistoryMover,
    haptics: Haptics,
    onAim: (level: HistoryLevel, at: Offset) -> Unit
): Modifier = pointerInput(state, mover, haptics, onAim) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var from = 0f
        var start = 0
        var depth = -1f
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val apart = event.spread()
            if (apart != null && from == 0f) from = apart
            if (apart != null && depth < 0f && abs(apart - from) > viewConfiguration.touchSlop * PINCH_SLOP) {
                from = apart
                start = state.level.ordinal
                depth = start.toFloat()
                onAim(state.level, event.middle())
            }
            if (apart != null && depth >= 0f) {
                depth = (start + log2(apart / from) / SPREAD_PER_LEVEL)
                    .coerceIn(start - 1f, start + 1f).coerceIn(0f, HistoryLevel.DAY.ordinal.toFloat())
                mover.pinchTo(depth)
            }
            if (depth >= 0f) event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
        if (depth >= 0f) {
            val moved = depth - start
            val to = start + if (moved > PINCH_ENOUGH) {
                1
            } else if (moved < -PINCH_ENOUGH) {
                -1
            } else {
                0
            }
            if (to != start) haptics.tick()
            mover.goTo(HistoryLevel.entries[to])
        }
    }
}

private fun PointerEvent.spread(): Float? {
    val (a, b) = changes.filter { it.pressed }.takeIf { it.size >= 2 } ?: return null
    return (a.position - b.position).getDistance().coerceAtLeast(1f)
}

private fun PointerEvent.middle(): Offset {
    val (a, b) = changes.filter { it.pressed }
    return (a.position + b.position) / 2f
}

/** One finger sideways turns to the next month, or with the whole year in view to the next year. */
internal fun Modifier.turnsHistory(state: HistoryZoom, mover: HistoryMover, haptics: Haptics): Modifier =
    pointerInput(state, mover, haptics) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (state.level == HistoryLevel.DAY) return@awaitEachGesture
            val from = mover.page().value.roundToInt()
            var at = mover.page().value
            val tracker = VelocityTracker()
            fun follow(dx: Float) {
                at = (at - dx / size.width).coerceIn(from - 1f, from + 1f)
                mover.followPage(at)
            }
            val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                change.consume()
                follow(over)
            } ?: return@awaitEachGesture
            val lifted = horizontalDrag(start.id) { change ->
                tracker.addPosition(change.uptimeMillis, change.position)
                follow(change.position.x - change.previousPosition.x)
                change.consume()
            }
            val velocity = if (lifted) -tracker.calculateVelocity().x / size.width else 0f
            val to = (at + velocity * FLING_SECONDS).coerceIn(from - 1f, from + 1f)
            if (to.roundToInt() != from) haptics.tick()
            mover.settle(to, velocity)
        }
    }

/** A pinch has begun once the fingers are this many touch slops further apart or closer. */
private const val PINCH_SLOP = 1.5f

/** How many times over the fingers' distance doubles for one level. */
private const val SPREAD_PER_LEVEL = 1.5f

/** How much of a level a pinch must cover for the next one to be meant. */
private const val PINCH_ENOUGH = 0.2f
private const val FLING_SECONDS = 0.16f
