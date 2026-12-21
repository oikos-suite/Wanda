package com.wander.android.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import com.wander.android.ui.components.BACK_SWIPE_MILLIS
import com.wander.android.ui.components.backMorph
import com.wander.android.ui.components.backResistance
import com.wander.android.ui.components.rememberBackSwipe

/**
 * The page a back swipe is taking away, held as a card: it shrinks, rounds its corners, lifts on a
 * soft shadow and leans off the swiped edge exactly as far as the finger has gone, the same morph
 * as a page opened inside a screen ([backMorph]). It stays opaque in the hand and fades only once
 * let go, over the page beneath. The cover that opened it flies back to its cell with the same
 * swipe ([com.wander.android.ui.components.sharedArtwork]).
 *
 * Only a swipe makes the card. A back press or a forward navigation leaves the way it always has:
 * the card is decided by whether a back swipe was under way when this page began to leave.
 */
@Composable
internal fun Modifier.backCard(scope: AnimatedVisibilityScope): Modifier {
    val transition = scope.transition
    val gesture = rememberBackSwipe()
    val leaving = transition.targetState == EnterExitState.PostExit
    val swiped = remember(leaving) { leaving && gesture.isActive }
    // The swipe itself, 0 to 1: a straight line over the transition a swipe seeks, so its value is
    // the finger's own progress. Let go, it runs on to the end; abandoned, back to the start.
    val swipe = transition.animateFloat(
        transitionSpec = { if (swiped) tween(BACK_SWIPE_MILLIS, easing = LinearEasing) else snap() },
        label = "backCard"
    ) { state -> if (state == EnterExitState.PostExit) 1f else 0f }
    if (!swiped) return this

    val hold = remember { CardHold() }
    val page = MaterialTheme.colorScheme.background
    return graphicsLayer {
        if (gesture.isActive) {
            hold.letGoAt = swipe.value
            hold.lean = gesture.lean
        }
        val left = 1f - hold.letGoAt
        alpha = if (left <= 0f) 1f else 1f - ((swipe.value - hold.letGoAt) / left).coerceIn(0f, 1f)
    }
        .backMorph(morph = { backResistance(swipe.value) }, lean = { hold.lean })
        // A page is see-through over the shell's own background. A card has to be opaque, or the
        // page it uncovers, and its shadow, would show through it.
        .drawBehind { drawRect(page) }
}

/** Where the finger last had the card. Not state: only the card's own layer reads and writes it. */
private class CardHold {
    var letGoAt = 0f
    var lean = 0f
}
