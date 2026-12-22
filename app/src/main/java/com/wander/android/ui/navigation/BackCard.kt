package com.wander.android.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import com.wander.android.ui.components.BACK_SWIPE_MILLIS
import com.wander.android.ui.components.backMorph
import com.wander.android.ui.components.backResistance
import com.wander.android.ui.components.rememberBackSwipe

/**
 * The page a back swipe is taking away, held as a card: it shrinks, rounds its corners, lifts on a
 * soft shadow and leans off the swiped edge exactly as far as the finger has gone, the same morph
 * as a page opened inside a screen ([backMorph]). In the hand it stays opaque and whole, its cover
 * on it. Let go, it folds into [opener], the spot that was touched to open it, and fades there over
 * the row or cell it came from.
 *
 * Only a swipe makes the card. A back press or a forward navigation leaves the way it always has:
 * the card is decided by whether a back swipe was under way when this page began to leave.
 */
@Composable
internal fun Modifier.backCard(scope: AnimatedVisibilityScope, opener: TransformOrigin): Modifier {
    val transition = scope.transition
    val gesture = rememberBackSwipe()
    val swiped = gesture.carries(transition) && transition.targetState == EnterExitState.PostExit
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
        // Off at once, slowing as it closes on the spot: one that gathered speed first felt stuck.
        val folded = LinearOutSlowInEasing.transform(hold.sinceLetGo(swipe.value))
        val scale = lerp(1f, FOLDED_SCALE, folded)
        scaleX = scale
        scaleY = scale
        // Its middle travels to the spot, so it closes on it rather than merely toward it.
        translationX = (opener.pivotFractionX - MIDDLE) * size.width * folded
        translationY = (opener.pivotFractionY - MIDDLE) * size.height * folded
        alpha = 1f - folded
    }
        .backMorph(morph = { backResistance(minOf(swipe.value, hold.letGoAt)) }, lean = { hold.lean })
        // A page is see-through over the shell's own background. A card has to be opaque, or the
        // page it uncovers, and its shadow, would show through it.
        .drawBehind { drawRect(page) }
}

/** Where the finger last had the card. Not state: only the card's own layer reads and writes it. */
private class CardHold {
    var letGoAt = 0f
    var lean = 0f

    /** How far the way out has played since the finger let go at [letGoAt], 0 to 1. */
    fun sinceLetGo(swipe: Float): Float {
        val left = 1f - letGoAt
        return if (left <= 0f) 0f else ((swipe - letGoAt) / left).coerceIn(0f, 1f)
    }
}

/** How small a let-go card is as the last of it fades: about a grid cell's width. */
private const val FOLDED_SCALE = 0.45f
private const val MIDDLE = 0.5f
