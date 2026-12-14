package com.wander.android.ui.navigation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntRect
import com.wander.android.ui.components.Haptics
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The shortcuts of one dock button: whether they are showing, which one a finger is over, and
 * where they sit in the window, so a finger that never lifted from the button can pick one.
 */
@Stable
internal class DockShortcutsState {
    var open by mutableStateOf(false)
    var hovered by mutableIntStateOf(NONE)
        private set

    /** Set by the popover as it is placed and laid out; read only by the finger. */
    internal var placed: IntRect = IntRect.Zero
    internal var listTop = 0f
    internal var rowHeight = 0f
    internal var count = 0
    internal var anchor: LayoutCoordinates? = null

    /** The row under [window], a point in window coordinates, or [NONE]. */
    fun rowAt(window: Offset): Int {
        val bounds = placed
        val inside = open && rowHeight > 0f && bounds.width > 0 &&
            window.x >= bounds.left && window.x <= bounds.right
        val index = if (inside) ((window.y - bounds.top - listTop) / rowHeight).toInt() else NONE
        return if (window.y >= bounds.top + listTop && index in 0 until count) index else NONE
    }

    fun hover(index: Int) {
        hovered = index
    }

    fun close() {
        open = false
        hovered = NONE
    }

    companion object {
        const val NONE = -1
    }
}

/**
 * Holding the button opens its shortcuts; sliding onto one and letting go picks it, with a tick
 * for every row the finger crosses. Letting go on the button leaves them open to be tapped;
 * anywhere else closes them. A plain tap never gets this far and stays the button's own.
 *
 * Watches on the initial pass and consumes only once the hold is reached, so the button's click
 * is cancelled exactly when the shortcuts take over.
 */
internal fun Modifier.holdForShortcuts(
    state: DockShortcutsState,
    haptics: Haptics,
    onPick: (Int) -> Unit
): Modifier = onGloballyPositioned { state.anchor = it }.pointerInput(state) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val endedFirst = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            var ended = false
            while (!ended) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                ended = change == null || !change.pressed ||
                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop
            }
            true
        }
        if (endedFirst == null) {
            haptics.heldDown()
            state.open = true
            followFinger(state, down.id, haptics, onPick)
        }
    }
}

private suspend fun AwaitPointerEventScope.followFinger(
    state: DockShortcutsState,
    id: PointerId,
    haptics: Haptics,
    onPick: (Int) -> Unit
) {
    var lifted = false
    while (!lifted) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == id } ?: return
        change.consume()
        val window = state.anchor?.localToWindow(change.position) ?: return
        val row = state.rowAt(window)
        lifted = !change.pressed
        when {
            !lifted && row != state.hovered -> {
                if (row != DockShortcutsState.NONE) haptics.tick()
                state.hover(row)
            }
            lifted && row != DockShortcutsState.NONE -> onPick(row)
            lifted && !onButton(change.position, size.width, size.height) -> state.close()
            lifted -> state.hover(DockShortcutsState.NONE)
        }
    }
}

private fun onButton(position: Offset, width: Int, height: Int): Boolean =
    position.x in 0f..width.toFloat() && position.y in 0f..height.toFloat()
