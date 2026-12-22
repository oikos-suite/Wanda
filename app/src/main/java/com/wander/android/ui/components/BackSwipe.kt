package com.wander.android.ui.components

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.wander.android.ui.theme.LocalReducedMotion
import kotlinx.coroutines.flow.StateFlow

/**
 * The system back swipe over the nav graph, as the page transitions need it: whether a finger is
 * driving one now, and from which side.
 *
 * A back swipe *seeks* the transition: the finger's share of the swipe becomes the share of the
 * transition's whole length that has played. Springs do nearly all their moving in the first tenth
 * of that length and settle for the rest, so a page was gone before the finger had really moved.
 * What a swipe drives therefore runs on [backSwipeSpec] instead, which spends the whole swipe
 * getting there.
 */
@Stable
internal class BackSwipe(private val state: StateFlow<NavigationEventTransitionState>?) {
    /** Whether a finger is on a back swipe. A back key or button never is. */
    val isActive: Boolean get() = state?.value is NavigationEventTransitionState.InProgress

    /** Which way the swipe under way pulls the page; see [backLean]. */
    val lean: Float
        get() = (state?.value as? NavigationEventTransitionState.InProgress)
            ?.let { backLean(it.latestEvent.swipeEdge) } ?: 0f

    /**
     * Whether the coming or going [page] is in the middle of was begun by a back swipe. It stays so
     * once the finger lifts, until the page is at rest or gone.
     */
    @Composable
    fun carries(page: Transition<EnterExitState>): Boolean {
        val began = remember(page.targetState) { isActive }
        val atRest = page.currentState == EnterExitState.Visible && page.targetState == EnterExitState.Visible
        return began && !atRest
    }
}

/**
 * The back swipe of the dispatcher every back in the app goes through. Under reduced motion it is
 * never active, so pages leave as they do for a back press.
 */
@Composable
internal fun rememberBackSwipe(): BackSwipe {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    val reduced = LocalReducedMotion.current
    return remember(dispatcher, reduced) { BackSwipe(dispatcher?.transitionState?.takeUnless { reduced }) }
}

/**
 * How anything a back swipe carries moves: with the finger at first, then resisting it as every
 * other drag in the app does ([backResistance]), arriving as the swipe ends.
 */
internal fun <T> backSwipeSpec(): FiniteAnimationSpec<T> = tween(BACK_SWIPE_MILLIS, easing = BackSwipeEasing)

private val BackSwipeEasing = Easing(::backResistance)

/**
 * The length of a swiped page's way out. The finger covers part of it and what is left plays once
 * it lifts, so this also sets how long a let-go page takes to leave: a quarter of a second after the
 * shortest flick, half that from half way. It follows the finger just as well however short it is.
 */
internal const val BACK_SWIPE_MILLIS = 280
