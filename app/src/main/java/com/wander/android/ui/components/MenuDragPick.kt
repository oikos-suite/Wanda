package com.wander.android.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.awaitCancellation

/**
 * Press, slide, release: the long press that opens a menu can carry on into it. Android keeps a
 * touch with the window it began in, so the menu's own window never hears that finger; the shell
 * watches it instead ([followsMenuDrag]) and the menu's actions say where they are on screen
 * ([menuDragTarget]). The action under the finger lights up as it would under a press, with a
 * tick, and letting go on it is a tap. Letting go anywhere else leaves the menu open as usual.
 *
 * One finger and one menu at a time, like [com.wander.android.ui.navigation.TouchOrigin], so it is
 * held once for the process rather than threaded through every screen that opens a menu.
 */
internal object MenuDragPick {
    private var fingerDown = false

    /** True from a menu opening under a held finger until that finger lifts. */
    var armed by mutableStateOf(false)
        private set

    /** The key of the action under the finger, or null. */
    var hovered by mutableStateOf<Any?>(null)
        private set

    private val targets = mutableMapOf<Any, Target>()

    private class Target(var bounds: Rect, var onPick: () -> Unit)

    /** Called by a menu as it opens: a finger still down is the long press that opened it. */
    fun armIfHeld() {
        if (fingerDown) armed = true
    }

    fun place(key: Any, bounds: Rect, onPick: () -> Unit) {
        targets.getOrPut(key) { Target(bounds, onPick) }.also {
            it.bounds = bounds
            it.onPick = onPick
        }
    }

    fun remove(key: Any) {
        targets.remove(key)
        if (hovered === key) hovered = null
    }

    internal fun pressed() {
        fingerDown = true
    }

    /** Moves the finger to [screen]; true when it has just come onto another action. */
    internal fun moveTo(screen: Offset): Boolean {
        val under = targets.entries.firstOrNull { it.value.bounds.contains(screen) }?.key
        val entered = under != null && under !== hovered
        hovered = under
        return entered
    }

    /** The finger is up: what it picked, if it was over an action of an armed menu. */
    internal fun lifted(): (() -> Unit)? {
        val pick = hovered?.takeIf { armed }?.let { targets[it]?.onPick }
        fingerDown = false
        armed = false
        hovered = null
        return pick
    }
}

/**
 * Follows every finger on the shell for [MenuDragPick]. Consumes nothing until a menu is armed;
 * from then on it takes the moves, so the list under the menu does not scroll with the slide.
 */
@Composable
internal fun Modifier.followsMenuDrag(): Modifier {
    val haptics = rememberHaptics()
    val root = remember { RootHolder() }
    return onGloballyPositioned { root.coordinates = it }.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            MenuDragPick.pressed()
            var held = true
            while (held) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes
                    .firstOrNull { it.id == down.id } ?: break
                held = change.pressed
                if (MenuDragPick.armed) {
                    val screen = root.coordinates?.takeIf { it.isAttached }?.localToScreen(change.position)
                    if (screen != null && MenuDragPick.moveTo(screen)) haptics.tick()
                    change.consume()
                }
            }
            MenuDragPick.lifted()?.let { pick ->
                haptics.confirmed()
                pick()
            }
        }
    }
}

private class RootHolder {
    var coordinates: LayoutCoordinates? = null
}

/**
 * Makes this menu action one a sliding finger can pick ([MenuDragPick]), inside a menu sheet only.
 * [interactionSource], when the action has one, is pressed while the finger is over it, so it
 * lights up the way a tap would.
 */
@Composable
internal fun Modifier.menuDragTarget(
    onPick: () -> Unit,
    interactionSource: MutableInteractionSource? = null,
    onHover: (Boolean) -> Unit = {}
): Modifier {
    // The same buttons on a page, under the menu's scrim, are not the menu's to pick.
    if (!LocalInMenuSheet.current) return this
    val key = remember { Any() }
    val latest by rememberUpdatedState(onPick)
    DisposableEffect(key) { onDispose { MenuDragPick.remove(key) } }
    val over = MenuDragPick.hovered === key
    LaunchedEffect(over, interactionSource) {
        onHover(over)
        if (!over || interactionSource == null) return@LaunchedEffect
        val press = PressInteraction.Press(Offset.Zero)
        interactionSource.emit(press)
        try {
            awaitCancellation()
        } finally {
            interactionSource.tryEmit(PressInteraction.Release(press))
        }
    }
    return onGloballyPositioned { coordinates ->
        if (!coordinates.isAttached) return@onGloballyPositioned
        val topLeft = coordinates.localToScreen(Offset.Zero)
        MenuDragPick.place(key, Rect(topLeft, coordinates.size.toSize())) { latest() }
    }
}

/** True inside a [WandaSheet], where a sliding finger may pick an action ([menuDragTarget]). */
internal val LocalInMenuSheet = staticCompositionLocalOf { false }
