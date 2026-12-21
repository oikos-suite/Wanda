package com.wander.android.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.navigation.NavBackStackEntry
import java.lang.ref.WeakReference

/**
 * Which destination the last finger came down on, for [navigateSettled] to tell a tap on the
 * screen arriving from one on the screen still leaving. Null when it came down outside every
 * destination: the dock, the rail, the player.
 *
 * Weak, so a popped entry is not kept alive by the last touch it took.
 */
internal object TouchOrigin {
    private var last: WeakReference<NavBackStackEntry>? = null
    private var point = TransformOrigin.Center

    val entry: NavBackStackEntry? get() = last?.get()

    /** Records a finger down on [entry], at [point] as shares of its width and height. */
    fun set(entry: NavBackStackEntry?, point: TransformOrigin = TransformOrigin.Center) {
        last = entry?.let(::WeakReference)
        this.point = point
    }

    /**
     * Where a page opened from [entry] unfolds from: the spot that was touched there, or the
     * middle when what opened it was not on [entry] at all.
     */
    fun pointOn(entry: NavBackStackEntry): TransformOrigin =
        if (this.entry == entry) point else TransformOrigin.Center

    /** The same, asked by [page] itself as it first shows: where what opened it was touched. */
    fun openerOf(page: NavBackStackEntry): TransformOrigin =
        if (entry != null && entry != page) point else TransformOrigin.Center
}

/**
 * Where the page of [entry] unfolded from, kept for as long as it is on the back stack, so a back
 * swipe can fold it into the same spot however many pages were opened over it since.
 */
@Composable
internal fun rememberOpener(entry: NavBackStackEntry): TransformOrigin =
    rememberSaveable(saver = OriginSaver) { TouchOrigin.openerOf(entry) }

private val OriginSaver = listSaver<TransformOrigin, Float>(
    save = { listOf(it.pivotFractionX, it.pivotFractionY) },
    restore = { (x, y) -> TransformOrigin(x, y) }
)

/**
 * Notes every finger-down that reaches here as coming from [entry]. On the initial pass, so it is
 * seen before anything inside handles it, and never consumed. The shell's root records null first
 * ([clearsTouchOrigin]); a destination's own record, deeper in the same pass, then overrides it.
 */
internal fun Modifier.recordsTouchOrigin(entry: NavBackStackEntry): Modifier = pointerInput(entry) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type == PointerEventType.Press && size.width > 0 && size.height > 0) {
                val at = event.changes.first().position
                TouchOrigin.set(entry, TransformOrigin(at.x / size.width, at.y / size.height))
            }
        }
    }
}

/** On the shell's root: a finger that lands on no destination came from none. */
internal fun Modifier.clearsTouchOrigin(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type == PointerEventType.Press) TouchOrigin.set(null)
        }
    }
}

/**
 * A screen on its way out takes no taps. Opening a page, a tap on an empty spot of the arriving one
 * fell through to the screen under it, still composed for its exit, and pressed whatever row sat
 * there: it went to the old screen. Consumed on the initial pass, before anything inside sees it.
 */
@Composable
internal fun Modifier.inertWhileLeaving(scope: AnimatedVisibilityScope): Modifier {
    val leaving = scope.transition.targetState == EnterExitState.PostExit
    if (!leaving) return this
    return pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }
    }
}
