package com.wander.android.ui.screens.home.deck

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Moves the stack: every tap, swipe and pull on it ends in one of these. */
@Stable
internal class DeckMover(
    private val deck: DeckState,
    private val scope: CoroutineScope,
    private val turning: AnimationSpec<Float>,
    private val opening: AnimationSpec<Float>
) {
    fun open(key: String) {
        scope.launch { deck.open(key, opening) }
    }

    fun reopen() {
        scope.launch { deck.reopen(opening) }
    }

    /** [velocity] is in pages a second, below zero for a page on its way down. */
    fun close(velocity: Float = 0f) {
        if (deck.isPageUp) scope.launch { deck.close(opening, velocity) }
    }

    /** Turns the stack by whole cards, from wherever it was already heading. */
    fun turnBy(cards: Int) {
        deck.onGrab()
        scope.launch { deck.turn.animateTo(deck.turn.targetValue.roundToInt() + cards.toFloat(), turning) }
    }

    /** Follows the finger. */
    fun turnTo(turn: Float) {
        scope.launch { deck.turn.snapTo(turn) }
    }

    /** Lets the stack settle on a card, carrying on at the [velocity] of the finger that left it. */
    fun settle(from: Int, turn: Float, velocity: Float) {
        scope.launch { deck.turn.animateTo(settleTurn(from, turn, velocity).toFloat(), turning, velocity) }
    }

    fun pullTo(open: Float) {
        scope.launch { deck.open.snapTo(open) }
    }
}

@Composable
internal fun rememberDeckMover(deck: DeckState): DeckMover {
    val scope = rememberCoroutineScope()
    val turning = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val opening = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    return remember(deck, scope, turning, opening) { DeckMover(deck, scope, turning, opening) }
}

/**
 * Pulling an open page down from its top shrinks it back towards its card under the finger; let go
 * far or fast enough and it goes home. What the page itself doesn't scroll ends here, so a pull
 * never reaches Home's own pull to refresh.
 */
@Stable
private class PagePull(
    private val deck: DeckState,
    private val mover: DeckMover,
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
        if (!deck.isPageUp) return
        pulledTo = (pulledTo - dy / travel).coerceIn(LEAST_OPEN, 1f)
        mover.pullTo(pulledTo)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (pulledTo >= 1f) return Velocity.Zero
        if (pulledTo < CLOSES_UNDER || available.y > flick) {
            mover.close(velocity = -available.y / travel)
        } else {
            mover.reopen()
        }
        pulledTo = 1f
        return available
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

@Composable
internal fun rememberPagePull(deck: DeckState, mover: DeckMover): NestedScrollConnection {
    val density = LocalDensity.current
    return remember(deck, mover, density) {
        with(density) { PagePull(deck, mover, travel = PullTravel.toPx(), flick = PullFlick.toPx()) }
    }
}

/** How far a finger pulls to shrink a whole page into its card. */
private val PullTravel = 460.dp

/** Per second. */
private val PullFlick = 500.dp
private const val LEAST_OPEN = 0.25f
private const val CLOSES_UNDER = 0.8f
