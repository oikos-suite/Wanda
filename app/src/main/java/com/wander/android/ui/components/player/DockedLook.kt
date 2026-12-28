package com.wander.android.ui.components.player

import com.wander.android.ui.bar.BarMotion
import com.wander.android.ui.components.MiniLook

/**
 * How the docked player shows as the player opens [progress] of the way over it. It comes and goes
 * with its card on the [bar]. Its cover holds on until the travelling one is whole over it: the two
 * are one picture in one place, so the cover's fade seems to fill in.
 */
internal fun dockedLook(bar: BarMotion, progress: () -> Float, swipe: () -> Float) = MiniLook(
    content = { bar.strip * (1f - smoothStep(progress(), 0f, STRIP_GONE)) },
    cover = { bar.strip * (1f - smoothStep(progress(), COVER_TAKEN_OVER, COVER_GONE)) },
    swipe = swipe
)

/** How much of the travelling cover shows: none at rest, where the strip draws its own. */
internal fun travellingCoverAlpha(progress: Float): Float = smoothStep(progress, 0f, COVER_TAKEN_OVER)

private const val COVER_TAKEN_OVER = 0.08f
private const val COVER_GONE = 0.25f
private const val STRIP_GONE = 0.30f
