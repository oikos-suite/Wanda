package com.wander.android.ui.screens.home.deck

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.Haptics
import kotlin.math.roundToInt

/**
 * Turns the stack under a finger moving sideways on its front card, with a tick as each new card
 * takes the front. It sits on the whole page rather than on the cards, whose own ground moves and
 * tilts as they go; a drag that starts anywhere else is left alone.
 */
internal fun Modifier.turnsDeck(
    deck: DeckState,
    mover: DeckMover,
    haptics: Haptics,
    isOnFrontCard: (Offset) -> Boolean
): Modifier = pointerInput(deck, mover, haptics, isOnFrontCard) {
    val travel = TURN_TRAVEL.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (deck.cards.size < 2 || deck.openKey != null || !isOnFrontCard(down.position)) return@awaitEachGesture
        val from = deck.turn.value.roundToInt()
        var turn = deck.turn.value
        val tracker = VelocityTracker()
        fun follow(dx: Float) {
            val before = frontIndex(deck.cards.size, turn)
            turn = (turn - dx / travel).coerceIn(from - 1f, from + 1f)
            if (frontIndex(deck.cards.size, turn) != before) haptics.tick()
            mover.turnTo(turn)
        }
        val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
            change.consume()
            deck.onGrab()
            tracker.addPosition(change.uptimeMillis, change.position)
            follow(over)
        } ?: return@awaitEachGesture
        val lifted = horizontalDrag(start.id) { change ->
            tracker.addPosition(change.uptimeMillis, change.position)
            follow(change.position.x - change.previousPosition.x)
            change.consume()
        }
        val velocity = if (lifted) -tracker.calculateVelocity().x / travel else 0f
        mover.settle(from, turn, velocity)
    }
}
