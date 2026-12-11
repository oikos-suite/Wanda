package com.wander.android.ui.components

import android.os.SystemClock
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalView

/**
 * A row's side of [TrackMenuAnchor]: it remembers where its cover was laid out ([menuCover]) and,
 * on a long press, reports that cover for the menu to fly into the sheet's header.
 */
@Stable
internal class RowLift(
    private val anchor: TrackMenuAnchor?,
    private val key: String,
    private val view: View
) {
    val token = Any()
    internal var cover: LayoutCoordinates? = null

    /**
     * Called on long press, before the menu is asked for, with the row's cover as it looks at
     * rest ([face]), drawn at whatever size the flight has it at.
     */
    fun report(face: @Composable () -> Unit) {
        val anchor = anchor ?: return
        if (cover?.isAttached != true) return
        anchor.press(PressedRow(token, key, SystemClock.uptimeMillis(), ::coverOnScreen, face))
    }

    /**
     * Where the cover is on screen now, in pixels, press scale and all: the flight leaves from it
     * while the row is still springing back, and lands back on it once the row is at rest.
     */
    private fun coverOnScreen(): Rect? {
        val placed = cover?.takeIf { it.isAttached } ?: return null
        val window = IntArray(2).also { view.rootView.getLocationOnScreen(it) }
        return placed.wholeBoundsInWindow().translate(Offset(window[0].toFloat(), window[1].toFloat()))
    }

    internal fun alpha(): Float = 1f - (anchor?.hidden(token) ?: 0f)
}

/**
 * Where this sits in the window, all of it: a cover half scrolled out of its list flies whole,
 * where `boundsInWindow` would cut it to the part the list still shows.
 */
private fun LayoutCoordinates.wholeBoundsInWindow(): Rect {
    val root = findRootCoordinates()
    val box = root.localBoundingBoxOf(this, clipBounds = false)
    return Rect(root.localToWindow(box.topLeft), root.localToWindow(box.bottomRight))
}

@Composable
internal fun rememberRowLift(key: String): RowLift {
    val anchor = LocalTrackMenuAnchor.current
    val view = LocalView.current
    return remember(anchor, key, view) { RowLift(anchor, key, view) }
}

/**
 * Marks this as the cover a long press flies into the menu, and takes it out of its row while it
 * is away there. Read at draw time, so the cover leaving and coming back only redraws it.
 */
internal fun Modifier.menuCover(lift: RowLift): Modifier = this
    // `onPlaced` keeps the cover's coordinates, which stay live; where they are on screen is read
    // only while a menu flies it. `onGloballyPositioned` here ran for every row of every list on
    // every frame of a scroll.
    .onPlaced { lift.cover = it }
    .graphicsLayer { alpha = lift.alpha() }
