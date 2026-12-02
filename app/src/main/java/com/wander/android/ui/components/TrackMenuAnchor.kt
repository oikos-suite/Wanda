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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView

/**
 * Hands a long-pressed [TrackRow]'s place on screen to the track menu, so the menu can lift that
 * very row out of the list and open its bubble under it rather than cover the list with a sheet.
 *
 * The row reports itself just before it asks for the menu, and the menu claims the report for its
 * track as it opens. A report nobody claims at once is stale — a long press that opened some other
 * menu, or none — and is dropped, so a menu opened later from somewhere else never lifts a row
 * that is no longer under the finger. Provided once by the shell; without it, nothing lifts.
 */
@Stable
internal class TrackMenuAnchor {
    private var pressed: PressedRow? = null

    /** The row an open menu is holding up. It draws nothing meanwhile: its copy is above it. */
    var lifted: Any? by mutableStateOf(null)
        private set

    fun press(row: PressedRow) {
        pressed = row
    }

    /** The row just long-pressed for [trackId], if there is one, handed over once. */
    fun claim(trackId: String, now: Long = SystemClock.uptimeMillis()): PressedRow? {
        val row = pressed?.takeIf { it.trackId == trackId && now - it.at <= CLAIM_WINDOW_MS }
        pressed = null
        return row
    }

    fun lift(token: Any) {
        lifted = token
    }

    fun drop(token: Any) {
        if (lifted === token) lifted = null
    }
}

/** One long press: which row, whose track, where it was on screen in pixels, and when. */
@Immutable
internal class PressedRow(val token: Any, val trackId: String, val bounds: Rect, val at: Long)

internal val LocalTrackMenuAnchor = staticCompositionLocalOf<TrackMenuAnchor?> { null }

/** A row's side of [TrackMenuAnchor]: it remembers where it was laid out and reports that. */
@Stable
internal class RowLift(
    private val anchor: TrackMenuAnchor?,
    private val trackId: String,
    private val view: View
) {
    val token = Any()
    internal var coordinates: LayoutCoordinates? = null

    /** Called on long press, before the menu is asked for. */
    fun report() {
        val anchor = anchor ?: return
        val placed = coordinates?.takeIf { it.isAttached } ?: return
        val window = IntArray(2).also { view.rootView.getLocationOnScreen(it) }
        val bounds = placed.boundsInWindow().translate(window[0].toFloat(), window[1].toFloat())
        anchor.press(PressedRow(token, trackId, bounds, SystemClock.uptimeMillis()))
    }

    internal fun isLifted(): Boolean = anchor?.lifted === token
}

@Composable
internal fun rememberRowLift(trackId: String): RowLift {
    val anchor = LocalTrackMenuAnchor.current
    val view = LocalView.current
    return remember(anchor, trackId, view) { RowLift(anchor, trackId, view) }
}

/**
 * Where [lift] measures the row from, and where the row steps aside while it is lifted. Read at
 * draw time, so lifting and dropping only redraw the row.
 */
internal fun Modifier.liftable(lift: RowLift): Modifier = this
    .onGloballyPositioned { lift.coordinates = it }
    .graphicsLayer { alpha = if (lift.isLifted()) 0f else 1f }

/** A long press opens its menu at once; a report older than this was for some other menu. */
private const val CLAIM_WINDOW_MS = 1_000L
