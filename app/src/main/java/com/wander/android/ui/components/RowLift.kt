package com.wander.android.ui.components

import android.os.SystemClock
import android.view.View
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalView

/** A row's side of [TrackMenuAnchor]: it remembers where it was laid out and reports that. */
@Stable
internal class RowLift(
    private val anchor: TrackMenuAnchor?,
    private val key: String,
    private val view: View
) {
    val token = Any()
    internal var coordinates: LayoutCoordinates? = null

    /** Where the last finger came down on the row, in the row's own pixels. */
    internal var down: Offset? = null

    /**
     * Called on long press, before the menu is asked for, with the scale the press has shrunk the
     * row to — the row springs back to full size as the finger lifts, and its copy must too — and
     * the [copy] the menu lifts in its place.
     */
    fun report(pressScale: Float, swipes: Boolean = false, copy: @Composable () -> Unit) {
        val anchor = anchor ?: return
        val placed = coordinates?.takeIf { it.isAttached } ?: return
        val bounds = placed.wholeBoundsInWindow().translate(screenOrigin())
        val touch = down?.let { placed.localToWindow(it) + screenOrigin() }
        anchor.press(
            PressedRow(token, key, bounds, bounds.unscaled(pressScale), SystemClock.uptimeMillis(), copy, touch, swipes)
        )
    }

    /**
     * Passes the pressing finger, at [local] in the row's pixels and still [pressed] or not, on to
     * the menu while this row is held up; false, and nothing passed, otherwise.
     */
    fun follow(local: Offset, pressed: Boolean): Boolean {
        val anchor = anchor?.takeIf { it.holds(token) }
        val placed = coordinates?.takeIf { it.isAttached }
        if (anchor == null || placed == null) return false
        anchor.follow(token, placed.localToWindow(local) + screenOrigin(), pressed)
        return true
    }

    private fun screenOrigin(): Offset {
        val window = IntArray(2).also { view.rootView.getLocationOnScreen(it) }
        return Offset(window[0].toFloat(), window[1].toFloat())
    }

    internal fun alpha(): Float = 1f - (anchor?.hidden(token) ?: 0f)
}

/**
 * Where this sits in the window, all of it: a row or card half scrolled out of its list is lifted
 * whole, where `boundsInWindow` would cut it to the part the list still shows.
 */
private fun LayoutCoordinates.wholeBoundsInWindow(): Rect {
    val root = findRootCoordinates()
    val box = root.localBoundingBoxOf(this, clipBounds = false)
    return Rect(root.localToWindow(box.topLeft), root.localToWindow(box.bottomRight))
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
 * Where [lift] measures the row from, where the finger that presses it is followed, and where the
 * row steps aside while it is lifted. Read at
 * draw time, so lifting and dropping only redraw the row. Placed inside the row's press scale, so
 * the row's own shrink on press is what [RowLift.report] undoes.
 */
internal fun Modifier.liftable(lift: RowLift): Modifier = this
    // `onPlaced` keeps the row's coordinates, which stay live; where they are on screen is read
    // only on a long press. `onGloballyPositioned` here ran for every row of every list on every
    // frame of a scroll.
    .onPlaced { lift.coordinates = it }
    // Watches touches on the way down without taking them, so the row's press, tap and long press
    // behave as before; only once the menu holds this row up are its moves taken, for the arc,
    // which also keeps the list from scrolling under it.
    .pointerInput(lift) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            lift.down = down.position
            followHeld(lift, down.id)
        }
    }
    .graphicsLayer { alpha = lift.alpha() }

/** Hands the finger [id] on to the menu for as long as it is down, whenever the menu holds [lift]. */
private suspend fun AwaitPointerEventScope.followHeld(lift: RowLift, id: PointerId) {
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == id } ?: return
        if (lift.follow(change.position, change.pressed) && change.pressed) change.consume()
        if (!change.pressed) return
    }
}
