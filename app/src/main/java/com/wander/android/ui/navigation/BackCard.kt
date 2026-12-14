package com.wander.android.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The page a back swipe is taking away, drawn as a card: as it shrinks with the finger its corners
 * round and it lifts off the page beneath on a soft shadow, so what is being dismissed reads as
 * one object being put down rather than a picture scaling away. The cover that opened it flies
 * back to its cell with the same swipe ([com.wander.android.ui.components.sharedArtwork]).
 *
 * Only a swipe makes the card. A back press or a forward navigation leaves the way it always has:
 * the card is decided by whether a back gesture was in progress while this page was leaving.
 */
@Composable
internal fun Modifier.backCard(scope: AnimatedVisibilityScope): Modifier {
    val transition = scope.transition
    val swipe = remember { SwipeMark() }
    val page = MaterialTheme.colorScheme.background
    val gesture = backGesture()
    return graphicsLayer {
        val leaving = transition.targetState == EnterExitState.PostExit
        if (!leaving) {
            swipe.seen = false
        } else if (gesture.value is NavigationEventTransitionState.InProgress) {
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
        val swiped = gesture.value is NavigationEventTransitionState.InProgress || swipe.seen
        if (transition.targetState == EnterExitState.PostExit && swiped) drawRect(page)
    }
}

/** Whether a back gesture is under way, from the dispatcher every back in the app goes through. */
@Composable
private fun backGesture(): State<NavigationEventTransitionState> {
    val flow = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher?.transitionState
    return (flow ?: Idle).collectAsState()
}

private val Idle: StateFlow<NavigationEventTransitionState> = MutableStateFlow(NavigationEventTransitionState.Idle)

/** Whether a finger has been driving this page's way out. Not state: only the layer reads it. */
private class SwipeMark {
    var seen = false
}

private val CardCorner = 34.dp
private val CardElevation = 12.dp

/** How much sooner than the swipe itself the corners finish rounding. */
private const val CARD_ROUNDS_BY = 4f
