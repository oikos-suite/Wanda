package com.wander.android.ui.components

import android.os.SystemClock
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource

/**
 * When the destination around it was last scrolled, so [arrives] can tell a row that landed with
 * its page from one a finger is scrolling into view. Every scroll inside a destination, up, down
 * or along a shelf, passes through this connection; the scrolls that do not (a jump by the fast
 * scroller, a tab sending its list back to the top) [note] themselves.
 */
internal class ScrollNote : NestedScrollConnection {
    private var lastAt = Long.MIN_VALUE / 2

    fun note() {
        lastAt = SystemClock.uptimeMillis()
    }

    val isRecent: Boolean get() = SystemClock.uptimeMillis() - lastAt < RECENT_MS

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (consumed != Offset.Zero) note()
        return Offset.Zero
    }
}

/** The destination's own [ScrollNote], provided by every nav destination. Null outside them. */
internal val LocalScrollNote = compositionLocalOf<ScrollNote?> { null }

/** How long after a scroll a row still counts as scrolled in: past a fling's last, slow frames. */
private const val RECENT_MS = 250L
