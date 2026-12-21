package com.wander.android.ui.screens.home.deck

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.wander.android.ui.components.PulledPage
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
) : PulledPage {
    override val isUp: Boolean get() = deck.isPageUp

    fun open(key: String) {
        scope.launch { deck.open(key, opening) }
    }

    override fun reopen() {
        scope.launch { deck.reopen(opening) }
    }

    override fun close(velocity: Float) {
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

    override fun pullTo(open: Float) {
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
