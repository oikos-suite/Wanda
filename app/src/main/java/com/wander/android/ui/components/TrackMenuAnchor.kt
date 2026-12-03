package com.wander.android.ui.components

import android.os.SystemClock
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalView
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.data.model.UnifiedPlaylist
import com.wander.android.data.model.UnifiedTrack

/**
 * Hands a long-pressed row's place on screen to its menu — a track's, an album's or a playlist's —
 * so the menu can lift that very row out of the list and open its bubble under it rather than
 * cover the list with a sheet.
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
    }

    fun drop(token: Any) {
        if (held?.token === token) held = null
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
    val copy: @Composable () -> Unit
)

internal val LocalTrackMenuAnchor = staticCompositionLocalOf<TrackMenuAnchor?> { null }

/** A row's side of [TrackMenuAnchor]: it remembers where it was laid out and reports that. */
@Stable
internal class RowLift(
    private val anchor: TrackMenuAnchor?,
    private val key: String,
    private val view: View
) {
    val token = Any()
    internal var coordinates: LayoutCoordinates? = null

    /**
     * Called on long press, before the menu is asked for, with the scale the press has shrunk the
     * row to — the row springs back to full size as the finger lifts, and its copy must too — and
     * the [copy] the menu lifts in its place.
     */
    fun report(pressScale: Float, copy: @Composable () -> Unit) {
        val anchor = anchor ?: return
        val placed = coordinates?.takeIf { it.isAttached } ?: return
        val window = IntArray(2).also { view.rootView.getLocationOnScreen(it) }
        val bounds = placed.boundsInWindow().translate(window[0].toFloat(), window[1].toFloat())
        anchor.press(PressedRow(token, key, bounds, bounds.unscaled(pressScale), SystemClock.uptimeMillis(), copy))
    }

    internal fun alpha(): Float = 1f - (anchor?.hidden(token) ?: 0f)
}

/** These bounds as they were before being scaled by [scale] about their centre. */
internal fun Rect.unscaled(scale: Float): Rect {
    if (scale <= 0f || scale == 1f) return this
    val halfWidth = width / scale / 2f
    val halfHeight = height / scale / 2f
    return Rect(center.x - halfWidth, center.y - halfHeight, center.x + halfWidth, center.y + halfHeight)
}

@Composable
internal fun rememberRowLift(key: String): RowLift {
    val anchor = LocalTrackMenuAnchor.current
    val view = LocalView.current
    return remember(anchor, key, view) { RowLift(anchor, key, view) }
}

/**
 * Where [lift] measures the row from, and where the row steps aside while it is lifted. Read at
 * draw time, so lifting and dropping only redraw the row. Placed inside the row's press scale, so
 * the row's own shrink on press is what [RowLift.report] undoes.
 */
internal fun Modifier.liftable(lift: RowLift): Modifier = this
    // `onPlaced` keeps the row's coordinates, which stay live; where they are on screen is read
    // only on a long press. `onGloballyPositioned` here ran for every row of every list on every
    // frame of a scroll.
    .onPlaced { lift.coordinates = it }
    .graphicsLayer { alpha = lift.alpha() }

/**
 * Whether a menu opens as the bubble over its lifted row or straight as the sheet, and what each
 * step hands to the next: "More" in the bubble raises the sheet while the bubble folds away.
 */
@Stable
internal class MenuOpening(val pressed: PressedRow?) {
    var bubble by mutableStateOf(pressed != null)
        private set
    var sheet by mutableStateOf(pressed == null)
        private set

    fun more() {
        sheet = true
    }

    /** The bubble has folded away; with no sheet up after it, the menu is closed. */
    fun bubbleClosed(onDismiss: () -> Unit) {
        bubble = false
        if (!sheet) onDismiss()
    }
}

/** Claims the row long-pressed under [key], if one was, and starts the menu from there. */
@Composable
internal fun rememberMenuOpening(key: String): MenuOpening {
    val anchor = LocalTrackMenuAnchor.current
    return remember(key, anchor) { MenuOpening(anchor?.claim(key)) }
}

/** The key a row and its menu share: a track, an album and a playlist may share an id. */
internal val UnifiedTrack.menuKey: String get() = "track:$id"
internal val UnifiedAlbum.menuKey: String get() = "album:$id"
internal val UnifiedPlaylist.menuKey: String get() = "playlist:$id"

/** A long press opens its menu at once; a report older than this was for some other menu. */
private const val CLAIM_WINDOW_MS = 1_000L
