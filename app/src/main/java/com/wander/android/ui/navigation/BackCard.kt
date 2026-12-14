package com.wander.android.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * The page a back swipe is taking away, drawn as a card: as it shrinks with the finger its corners
 * round and it lifts off the page beneath on a soft shadow, so what is being dismissed reads as
 * one object being put down rather than a picture scaling away. The cover that opened it flies
 * back to its cell with the same swipe ([com.wander.android.ui.components.sharedArtwork]).
 *
 * Only a swipe makes the card. A back press or a forward navigation leaves the way it always has:
 * the card is decided by whether the leaving transition was ever seeked by a finger.
 */
@Composable
internal fun Modifier.backCard(scope: AnimatedVisibilityScope): Modifier {
    val transition = scope.transition
    val swipe = remember { SwipeMark() }
    val page = MaterialTheme.colorScheme.background
    return graphicsLayer {
        val leaving = transition.targetState == EnterExitState.PostExit
        if (!leaving) {
            swipe.seen = false
        } else if (transition.isSeeking) {
            swipe.seen = true
        }
        val total = transition.totalDurationNanos
        val played = if (swipe.seen && total > 0) (transition.playTimeNanos.toFloat() / total).coerceIn(0f, 1f) else 0f
        // The corners arrive in the first part of the swipe, so even a short one shows a card.
        val card = (played * CARD_ROUNDS_BY).coerceAtMost(1f)
        if (card > 0f) {
            shape = RoundedCornerShape(CardCorner.toPx() * card)
            clip = true
            shadowElevation = CardElevation.toPx() * card
        }
    }.drawBehind {
        // A page is see-through over the shell's own background. A card has to be opaque, or the
        // page it uncovers, and its shadow, would show through it.
        val swiped = transition.isSeeking || swipe.seen
        if (transition.targetState == EnterExitState.PostExit && swiped) drawRect(page)
    }
}

/** Whether a finger has been driving this page's way out. Not state: only the layer reads it. */
private class SwipeMark {
    var seen = false
}

private val CardCorner = 34.dp
private val CardElevation = 12.dp

/** How much sooner than the swipe itself the corners finish rounding. */
private const val CARD_ROUNDS_BY = 4f
