package com.wander.android.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MotionScheme
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import com.wander.android.ui.theme.within

/**
 * Material's shared-axis motion. Without these every destination fell back to NavHost's default
 * fade, which reads as a cut rather than a movement.
 *
 * Tabs move along X because they are peers; detail screens move along Z (a scale-and-fade) because
 * they sit on top of what opened them. Opening one, both screens scale about the spot that was
 * touched ([TouchOrigin]), so the new page unfolds from the row or card that asked for it.
 *
 * What leaves, and all of a way back, moves at the scheme's fast pace: the page underneath was seen a
 * moment ago and only has to be there again.
 *
 * None of this runs under a back swipe: see [PageMotion.isSwipingBack].
 */
private const val Z_SCALE_IN = 0.92f
private const val Z_SCALE_OUT = 1.06f

/** How small a page gets as a back press takes it away. */
private const val Z_SCALE_AWAY = 0.88f

/** Distance a shared-axis-X transition travels, as a fraction of the screen. */
private const val X_TRAVEL = 6

/**
 * Movement is a spring, so destinations arrive with a little overshoot instead of easing flatly
 * into place.
 *
 * Taken from the theme's [MotionScheme] rather than hand-rolled, which is the project's rule and
 * was being broken in the one place it mattered most: these six functions animate *every*
 * navigation in the app, so a spring invented here quietly overrode the expressive scheme
 * everywhere at once.
 *
 * The scheme has to be threaded in as a parameter. These are called from `NavGraphBuilder`
 * transition lambdas, which are not `@Composable` and so cannot read `MaterialTheme` themselves —
 * `WanderApp` reads it once and passes it down.
 */
private fun <T> MotionScheme.spatial(): FiniteAnimationSpec<T> = defaultSpatialSpec()

/**
 * Fades come from the effects track, not the spatial one. An overshooting alpha would have to pass
 * 1 and come back, which reads as a flicker rather than as motion — and the effects specs are the
 * scheme's non-overshooting half, chosen for exactly that.
 */
private fun <T> MotionScheme.effects(): FiniteAnimationSpec<T> = defaultEffectsSpec()

/**
 * A tab arriving, from the side it sits on in the navigation bar: Library → Home comes in from the
 * left, Search → Settings from the right.
 *
 * When the other screen is not a tab there is no left or right to speak of — it is an artist page
 * being dismissed, or the queue closing — so the tab comes back along Z instead, matching the way
 * that screen left.
 */
fun tabEnter(from: String?, to: String?, motion: MotionScheme): EnterTransition {
    val direction = tabDirection(from, to) ?: return detailPopEnter(motion)
    return slideInHorizontally(motion.spatial<IntOffset>().within(IntOffset.VisibilityThreshold)) { width ->
        direction * width / X_TRAVEL
    } + fadeIn(motion.effects())
}

/** The counterpart: the outgoing tab leaves towards the side the incoming one came from. */
fun tabExit(
    from: String?,
    to: String?,
    motion: MotionScheme,
    origin: TransformOrigin = TransformOrigin.Center
): ExitTransition {
    val direction = tabDirection(from, to) ?: return detailExit(motion, origin)
    return slideOutHorizontally(motion.fastSpatialSpec<IntOffset>().within(IntOffset.VisibilityThreshold)) { width ->
        -direction * width / X_TRAVEL
    } + fadeOut(motion.fastEffectsSpec())
}

/** Detail screens grow in from slightly behind the caller, out of [origin]. */
fun detailEnter(motion: MotionScheme, origin: TransformOrigin = TransformOrigin.Center): EnterTransition =
    scaleIn(motion.spatial(), initialScale = Z_SCALE_IN, transformOrigin = origin) + fadeIn(motion.effects())

fun detailExit(motion: MotionScheme, origin: TransformOrigin = TransformOrigin.Center): ExitTransition =
    scaleOut(motion.fastSpatialSpec(), targetScale = Z_SCALE_OUT, transformOrigin = origin) +
        fadeOut(motion.fastEffectsSpec())

fun detailPopEnter(motion: MotionScheme): EnterTransition =
    scaleIn(motion.fastSpatialSpec(), initialScale = Z_SCALE_OUT) + fadeIn(motion.fastEffectsSpec())

fun detailPopExit(motion: MotionScheme): ExitTransition =
    scaleOut(motion.fastSpatialSpec(), targetScale = Z_SCALE_AWAY) + fadeOut(motion.fastEffectsSpec())

/**
 * Which way the bar is being travelled: +1 rightwards, -1 leftwards, 0 for a tab to itself.
 * Null when either end is not a tab, and so has no place in that order.
 */
private fun tabDirection(from: String?, to: String?): Int? {
    val fromIndex = tabIndex(from) ?: return null
    val toIndex = tabIndex(to) ?: return null
    return toIndex.compareTo(fromIndex)
}

/**
 * Position in the bar. Arguments are stripped first: Search is registered as
 * `search?query={query}`, so matching the raw route against the tab's own `search` never hit and
 * every transition involving Search fell back to the same default direction.
 */
private fun tabIndex(route: String?): Int? {
    val base = route?.substringBefore("?") ?: return null
    return TopLevelDestination.entries.indexOfFirst { it.route == base }.takeIf { it >= 0 }
}
