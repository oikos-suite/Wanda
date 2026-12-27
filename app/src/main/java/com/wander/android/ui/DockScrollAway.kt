package com.wander.android.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.StateFlow

/**
 * Lets the bar's tabs step aside while a page is read downwards and come back as soon as it is
 * scrolled up, the way a browser's address bar does: the reading gets the room, and the way out is
 * one small flick away. The mini player drops into the row's place on the spring it already uses
 * for its resting inset, so the two read as one motion.
 *
 * Scrolling is measured as a run in one direction, so a jittery drag that wavers around a point
 * does not make the dock flicker. The content keeps its bottom padding: the row comes back over
 * the same place, and the page under it never shifts.
 */
@Stable
internal class DockScrollAway(private val runToToggle: Float) {
    var hidden by mutableStateOf(false)
        private set

    private var run = 0f

    /** While the search field in the dock is in use, the dock stays: it is where the typing goes. */
    var held = false
        set(value) {
            field = value
            if (value) show()
        }

    val connection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            // What was not consumed counts too: pulling down at the top of a page asks for the dock.
            follow(consumed.y + available.y)
            return Offset.Zero
        }
    }

    private fun follow(dy: Float) {
        if (held || dy == 0f) return
        val sameWay = run == 0f || (dy < 0f) == (run < 0f)
        run = if (sameWay) run + dy else dy
        if (run <= -runToToggle) hidden = true
        if (run >= runToToggle) hidden = false
    }

    fun show() {
        hidden = false
        run = 0f
    }
}

/** A [DockScrollAway] that brings the dock back on every new page and whenever search has focus. */
@Composable
internal fun rememberDockScrollAway(route: String?, searchFocused: StateFlow<Boolean>): DockScrollAway {
    val runToToggle = with(LocalDensity.current) { RunToToggle.toPx() }
    val away = remember(runToToggle) { DockScrollAway(runToToggle) }
    LaunchedEffect(away, route) { away.show() }
    LaunchedEffect(away, searchFocused) { searchFocused.collect { away.held = it } }
    return away
}

/** How far a page scrolls one way before the dock follows: past a nudge, well short of a flick. */
private val RunToToggle = 24.dp
