package com.wander.android.ui.screens.home.bridge

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.ArcReach
import com.wander.android.ui.components.LocalTrackMenuAnchor

/**
 * Makes this track one end of a bridge on Home: held down, it opens its menu as always, and if the
 * finger then moves on — past the menu's arc, where the row has one, since sliding within the arc
 * chooses from it — its cover comes away under it to be dropped on another track ([BridgeDrag]).
 * Under a carried cover it grows and takes a ring in the shape of its own [shape].
 *
 * Watches touches on the way down rather than taking them, so the press, tap and long press
 * underneath behave exactly as they did; only the moves of a carry are consumed, which keeps the
 * list and pagers around it still. Does nothing outside Home, where no [LocalBridgeDrag] is given.
 */
@Composable
internal fun Modifier.bridgeEnd(track: UnifiedTrack, shape: Shape): Modifier {
    val drag = LocalBridgeDrag.current ?: return this
    val anchor = LocalTrackMenuAnchor.current
    val key = remember { Any() }
    val where = remember { Where() }
    // Registered once per track, not on every frame the cover moves: where it is on screen is
    // worked out from [where] only when a carry asks.
    DisposableEffect(drag, key, track) {
        drag.place(key, track, where::bounds)
        onDispose { drag.forget(key) }
    }

    val targeted by remember(drag, key) { derivedStateOf { drag.targetKey === key } }
    val lifted by remember(drag, key) { derivedStateOf { drag.sourceKey === key } }
    // How far into "this is the target" it is, 0 to 1: the growth and the ring both follow it, so
    // the ring fades in and out with the growth instead of popping on and off around it.
    val lit by animateFloatAsState(
        targetValue = if (targeted) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "bridgeTarget"
    )
    val fade by animateFloatAsState(
        targetValue = if (lifted) LIFTED_ALPHA else 1f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "bridgeSource"
    )
    val ring = MaterialTheme.colorScheme.primary
    val actions = bridgeActions(drag, track)

    return this
        // `onPlaced`, not `onGloballyPositioned`: the latter ran for every cover on Home on every
        // frame of a scroll, and made a new rectangle each time, for a carry that rarely comes.
        .onPlaced { where.coordinates = it }
        .pointerInput(drag, key, anchor) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val slop = viewConfiguration.touchSlop
                val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    awaitMoveOrLift(down.id, down.position, slop)
                }
                // Held still for a long press: the menu has opened. Moving on carries the cover —
                // once the finger has left the menu's arc behind, and before the arc is up, once
                // it has gone further than a thumb held still wanders.
                val moved = if (early == null) {
                    awaitCarryStart(down.id, down.position, CarryDistance.toPx()) { anchor?.arc }
                } else {
                    null
                }
                if (moved != null && moved.pressed) carry(drag, key, moved) { where.toRoot(it) }
            }
        }
        .graphicsLayer {
            // The same few dp on every side whatever the size: a whole row grown by a cover's
            // share of its width ran off both edges of the screen and over the rows around it.
            val grown = 1f + lit.coerceAtLeast(0f) * minOf(MAX_GROWTH, TargetGrowth.toPx() * 2 / size.width)
            scaleX = grown
            scaleY = grown
            alpha = fade
        }
        .drawWithContent {
            drawContent()
            if (lit > 0f) {
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    color = ring,
                    alpha = lit.coerceAtMost(1f),
                    style = Stroke(RingWidth.toPx())
                )
            }
        }
        .semantics { customActions = actions }
}

/** Follows the carried cover until the finger lets go, then drops it. */
private suspend fun AwaitPointerEventScope.carry(
    drag: BridgeDrag,
    key: Any,
    first: PointerInputChange,
    toRoot: (Offset) -> Offset
) {
    drag.lift(key, toRoot(first.position))
    var change = first
    try {
        while (change.pressed) {
            change.consume()
            drag.moveTo(toRoot(change.position))
            change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == first.id } ?: change
        }
        drag.drop()
    } finally {
        drag.cancel()
    }
}

/**
 * Waits until pointer [id] lifts, or has gone far enough from [origin] to carry the cover: out of
 * the [arc] the menu has opened, or past [distance] while it has none. Returns that change.
 */
private suspend fun AwaitPointerEventScope.awaitCarryStart(
    id: PointerId,
    origin: Offset,
    distance: Float,
    arc: () -> ArcReach?
): PointerInputChange {
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == id } ?: continue
        val travel = change.position - origin
        val away = arc()?.leftBehind(travel) ?: (travel.getDistance() > distance)
        if (!change.pressed || away) return change
    }
}

/** Waits until pointer [id] has moved past [slop] from [origin], or lifted, and returns that change. */
private suspend fun AwaitPointerEventScope.awaitMoveOrLift(
    id: PointerId,
    origin: Offset,
    slop: Float
): PointerInputChange {
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == id }
        if (change != null && (!change.pressed || (change.position - origin).getDistance() > slop)) return change
    }
}

/** The screen reader's way to the same thing: pick this track as one end, then another as the other. */
@Composable
private fun bridgeActions(drag: BridgeDrag, track: UnifiedTrack): List<CustomAccessibilityAction> {
    val from = drag.armed?.takeIf { it.id != track.id }
    val label = if (from == null) {
        stringResource(R.string.bridge_a11y_from)
    } else {
        stringResource(R.string.bridge_a11y_to, from.title)
    }
    return remember(drag, track, from, label) {
        listOf(
            CustomAccessibilityAction(label) {
                if (from == null) drag.arm(track) else drag.bridgeTo(track)
                true
            }
        )
    }
}

/** Where the modified element was last placed, to turn a touch into root coordinates. */
private class Where {
    var coordinates: LayoutCoordinates? = null

    fun toRoot(local: Offset): Offset = checkNotNull(coordinates) { "touched before placed" }.localToRoot(local)

    /** Where this sits in root coordinates now, or null while it is not on screen. */
    fun bounds(): Rect? = coordinates?.takeIf { it.isAttached }?.let { Rect(it.positionInRoot(), it.size.toSize()) }
}

/**
 * How far a held finger goes before it carries the cover off while no arc is up to say: the menu's
 * own few frames to open, or a menu without one. Touch slop, the few pixels a thumb wanders while
 * it holds still, closed the menu it had just opened and stuck the cover to the finger.
 */
private val CarryDistance = 48.dp

/** How much a target grows on each side, and the most a small cover may grow by. */
private val TargetGrowth = 4.dp
private const val MAX_GROWTH = 0.08f
private const val LIFTED_ALPHA = 0.22f
private val RingWidth = 3.dp
