package com.wander.android.ui.components

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/**
 * Hands a long-pressed row's place on screen to its menu — a track's, an album's or a playlist's —
 * so the menu can lift that very row out of the list and fan its arc out above it rather than
 * cover the list with a sheet. While the row is held up, it also passes on where the finger that
 * pressed it goes ([finger]), so sliding onto a shape of the arc and letting go chooses it.
 *
 * The row reports itself just before it asks for the menu, and the menu claims the report by the
 * row's key as it opens. A report nobody claims at once is stale — a long press that opened some
 * other menu, or none — and is dropped, so a menu opened later from somewhere else never lifts a
 * row that is no longer under the finger. Provided once by the shell; without it, nothing lifts.
 */
@Stable
internal class TrackMenuAnchor {
    private var pressed: PressedRow? = null
    private var held: Held? by mutableStateOf(null)

    /** Where the finger that opened the menu is, in screen pixels, from the menu's first frame. */
    var finger: MenuFinger? by mutableStateOf(null)
        private set

    /** Where, from the press, the finger has left the arc behind; null while no arc is up. */
    var arc: ArcReach? = null

    fun press(row: PressedRow) {
        pressed = row
    }

    /** The row just long-pressed under [key], if there is one, handed over once. */
    fun claim(key: String, now: Long = SystemClock.uptimeMillis()): PressedRow? {
        val row = pressed?.takeIf { it.key == key && now - it.at <= CLAIM_WINDOW_MS }
        pressed = null
        return row
    }

    /**
     * Holds the row [token] names up, with [hidden] saying how much of it to leave out of its list
     * from frame to frame: all of it while its copy is up, less and less as the copy comes back down
     * over it, so the row is already drawn by the time the copy goes.
     */
    fun lift(token: Any, hidden: () -> Float) {
        held = Held(token, hidden)
        finger = null
    }

    fun drop(token: Any) {
        if (held?.token !== token) return
        held = null
        finger = null
        arc = null
    }

    /** Whether the row [token] names is the one held up. */
    fun holds(token: Any): Boolean = held?.token === token

    /** The held row's finger is at [at] on screen, still [down] or just let go. */
    fun follow(token: Any, at: Offset, down: Boolean) {
        if (holds(token)) finger = MenuFinger(at, down)
    }

    /** How much of the row [token] names to leave out, from 0 (all of it drawn) to 1. */
    fun hidden(token: Any): Float = held?.takeIf { it.token === token }?.hidden?.invoke()?.coerceIn(0f, 1f) ?: 0f

    private class Held(val token: Any, val hidden: () -> Float)
}

/**
 * One long press: which row, under which key, where it was on screen in pixels and when, and how
 * to draw a copy of it for the menu to lift.
 *
 * [bounds] is the row as it looked under the finger, pressed down a little; [rest] is where it
 * settles once let go, which is where its copy has to land when the menu closes. [copy] draws the
 * row's content as it looks at rest, to be measured at [rest]'s width.
 */
@Immutable
internal class PressedRow(
    val token: Any,
    val key: String,
    val bounds: Rect,
    val rest: Rect,
    val at: Long,
    val copy: @Composable () -> Unit,
    /** Where the finger came down, in screen pixels; null when the row did not see it. */
    val touch: Offset? = null,
    /** Whether the row swipes for the everyday actions, most of which its arc then leaves out. */
    val swipes: Boolean = false
)

/** The finger that opened a menu, where it is on screen and whether it is still down. */
@Immutable
internal class MenuFinger(val at: Offset, val down: Boolean)

/**
 * How far the arc reaches from the press: past [outer] in any direction, or more than [away] to
 * the side the arc is not on, the finger has left it behind — which, on Home, carries the cover
 * off for a bridge instead.
 */
@Immutable
internal class ArcReach(val below: Boolean, val outer: Float, val away: Float) {
    fun leftBehind(travel: Offset): Boolean =
        travel.getDistance() > outer || (if (below) -travel.y else travel.y) > away
}

internal val LocalTrackMenuAnchor = staticCompositionLocalOf<TrackMenuAnchor?> { null }

/** A long press opens its menu at once; a report older than this was for some other menu. */
private const val CLAIM_WINDOW_MS = 1_000L
