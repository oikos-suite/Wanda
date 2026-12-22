package com.wander.android.ui.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.coroutines.cancellation.CancellationException

/**
 * A page that grew out of something smaller on the same screen, a card or a day, and goes back into
 * it: pulled down from its top ([rememberPagePull]) or sent back ([PulledPageBack]).
 */
internal interface PulledPage {
    val isUp: Boolean

    /** Follows the finger: 1 is the whole page. */
    fun pullTo(open: Float)
    fun reopen()

    /** [velocity] is in pages a second, below zero for a page on its way down. */
    fun close(velocity: Float = 0f)
}

/** The back swipe draws the page in a little under the finger before it goes. */
@Composable
internal fun PulledPageBack(page: PulledPage) {
    PredictiveBackHandler(enabled = page.isUp) { events ->
        try {
            events.collect { page.pullTo(1f - backResistance(it.progress) * BACK_SHRINK) }
            page.close()
        } catch (cancelled: CancellationException) {
            page.reopen()
            throw cancelled
        }
    }
}

/**
 * Pulling an open page down from its top shrinks it back towards where it came from, under the
 * finger; let go far or fast enough and it goes home. What the page itself doesn't scroll ends
 * here, so a pull never reaches a pull to refresh around it.
 */
@Stable
private class PagePull(
    private val page: PulledPage,
    private val travel: Float,
    private val flick: Float
) : NestedScrollConnection {
    private var pulledTo = 1f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (pulledTo >= 1f || available.y >= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
        pull(available.y)
        return available
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (available.y > 0f && source == NestedScrollSource.UserInput) pull(available.y)
        return available
    }

    private fun pull(dy: Float) {
        if (!page.isUp) return
        pulledTo = (pulledTo - dy / travel).coerceIn(LEAST_OPEN, 1f)
        page.pullTo(pulledTo)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (pulledTo >= 1f) return Velocity.Zero
        if (pulledTo < CLOSES_UNDER || available.y > flick) {
            page.close(velocity = -available.y / travel)
        } else {
            page.reopen()
        }
        pulledTo = 1f
        return available
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

@Composable
internal fun rememberPagePull(page: PulledPage): NestedScrollConnection {
    val density = LocalDensity.current
    return remember(page, density) {
        with(density) { PagePull(page, travel = PullTravel.toPx(), flick = PullFlick.toPx()) }
    }
}

/** How far a finger pulls to shrink a whole page away. */
private val PullTravel = 460.dp

/** Per second. */
private val PullFlick = 500.dp
private const val LEAST_OPEN = 0.25f
private const val CLOSES_UNDER = 0.8f
private const val BACK_SHRINK = 0.14f
