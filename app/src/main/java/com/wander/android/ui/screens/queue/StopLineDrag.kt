package com.wander.android.ui.screens.queue

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import com.wander.android.ui.components.Haptics

/**
 * Where the timeline's stop line is being held: [dragged] is how many blocks it keeps while a
 * finger is on it, and after the finger lifts, until the timer it set comes back and [settle]
 * hands the line back to the timer.
 */
@Stable
internal class StopLineDrag {
    var dragged by mutableStateOf<Int?>(null)
        private set
    private var dragging by mutableStateOf(false)

    fun start(kept: Int) {
        dragged = kept
        dragging = true
    }

    /** Moves the held line; true when it crossed onto another track's end. */
    fun moveTo(kept: Int): Boolean {
        val moved = kept != dragged
        dragged = kept
        return moved
    }

    fun release(): Int? {
        dragging = false
        return dragged
    }

    fun cancel() {
        dragging = false
        dragged = null
    }

    /** The timer has caught up: the line follows it again, unless a finger is still on it. */
    fun settle() {
        if (!dragging) dragged = null
    }
}

/** What a drag reads at the moment it starts or moves, rather than what it captured when it began. */
internal class StopLineFrame(val spans: List<TimelineSpan>, val scale: TimelineScale, val shown: Int)

/**
 * The stop line's vertical drag: it starts from wherever the line is drawn, follows the finger in
 * time rather than pixels, ticks on every track end it crosses, and hands [onStop] the count kept
 * when the finger lifts. The drag is consumed, so neither the timeline's scroll nor the drawer
 * moves under it.
 */
internal fun Modifier.stopLineDrag(
    drag: StopLineDrag,
    read: () -> StopLineFrame,
    haptics: Haptics,
    onStop: (kept: Int) -> Unit
): Modifier = composed {
    val frame by rememberUpdatedState(read)
    val stop by rememberUpdatedState(onStop)
    pointerInput(drag) {
        var fingerY = 0f
        detectVerticalDragGestures(
            onDragStart = {
                val now = frame()
                fingerY = now.scale.at(now.spans[now.shown - 1].endMs).toPx()
                drag.start(now.shown)
                haptics.heldDown()
            },
            onVerticalDrag = { change, dy ->
                change.consume()
                fingerY += dy
                val now = frame()
                if (drag.moveTo(keptCount(now.spans, now.scale.timeAt(fingerY.toDp())))) haptics.tick()
            },
            onDragEnd = {
                drag.release()?.let { stop(it) }
                haptics.settled()
            },
            onDragCancel = { drag.cancel() }
        )
    }
}
