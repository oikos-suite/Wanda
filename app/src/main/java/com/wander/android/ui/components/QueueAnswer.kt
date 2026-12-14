package com.wander.android.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.toSize

/** Where a track just went: straight after the current one, or to the end of the queue. */
internal enum class QueueKind { NEXT, END }

/** A track a menu just queued, and where its cover was on screen when it did. */
@Immutable
internal class QueuedTrack(
    val title: String,
    val artworkUrl: String?,
    val kind: QueueKind,
    val from: Rect?,
    /** When it was queued, from [System.nanoTime]; also tells two answers for one track apart. */
    val at: Long
)

/**
 * The visible answer to "Play next" and "Add to queue", which used to close the menu and leave
 * the listener wondering whether anything happened: the menu's tile turns into a check, then the
 * cover drops into the mini player ([QueueFlight]) and the strip says what comes next for a moment.
 *
 * Held once for the process, like [MenuDragPick]: the menu that queues and the strip that answers
 * live in different windows, and neither knows the other.
 */
internal object QueueAnswer {
    /** The latest answer, published as the menu that gave it closes. */
    var latest by mutableStateOf<QueuedTrack?>(null)
        private set

    /** The open menu's cover on screen, for an answer's flight to start from. */
    internal var menuCover: Rect? = null

    /** The mini player's cover on screen, for the flight to land on, and whether it shows. */
    internal var miniCover: Rect? = null
    internal var miniShown: () -> Boolean = { false }

    fun publish(track: QueuedTrack) {
        latest = track
    }

    /** Whether [track] is recent enough still to be answered, rather than an old one met again. */
    fun isFresh(track: QueuedTrack, now: Long = System.nanoTime()): Boolean = now - track.at < FRESH_NANOS

    private const val FRESH_NANOS = 4_000_000_000L
}

/** Reports where this sits on screen whenever it moves. */
internal fun Modifier.reportsScreenBounds(onBounds: (Rect) -> Unit): Modifier = onGloballyPositioned {
    if (it.isAttached) onBounds(Rect(it.localToScreen(Offset.Zero), it.size.toSize()))
}
