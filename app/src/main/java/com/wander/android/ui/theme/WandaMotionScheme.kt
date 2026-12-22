package com.wander.android.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.MotionScheme

/**
 * The one pace the whole app moves at: Material's expressive springs, drawn tighter. The stock ones
 * take close to half a second to come to rest, which reads as waiting on something done a hundred
 * times a day, and the fast one swings a tenth past its target on every press.
 *
 * Every movement takes its spec from here through `MaterialTheme.motionScheme`, Material's own
 * components included, so a change of pace is a change of these numbers and nothing else:
 *
 * - **default** for what arrives: a page, a sheet opening, a row gliding into place.
 * - **fast** for what leaves, and for what answers a finger: every way back, a press, a toggle.
 *   What was asked to go is no longer being looked at.
 * - **slow** for one large thing worth following across the screen.
 *
 * Spatial springs move and size things and may pass their end by a hair. Effects springs fade and
 * tint, and never do.
 */
internal object WandaMotionScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = spring(SPATIAL_DAMPING, stiffness = 650f)
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = spring(SPATIAL_DAMPING, stiffness = 1_300f)
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = spring(SPATIAL_DAMPING, stiffness = 360f)
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = spring(stiffness = 2_200f)
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = spring(stiffness = 3_800f)
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = spring(stiffness = 1_100f)
}

private const val SPATIAL_DAMPING = 0.84f

/**
 * This spring, told that anything within [threshold] of its end is there. Left to itself a spring
 * runs until it is a hundredth of its unit away: for a page sliding by pixels, that is as long again
 * spent redrawing the screen for movement no eye can see, with the page being left still under it.
 */
internal fun <T> FiniteAnimationSpec<T>.within(threshold: T): FiniteAnimationSpec<T> =
    if (this is SpringSpec<T>) spring(dampingRatio, stiffness, threshold) else this
