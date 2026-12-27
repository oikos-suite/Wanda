package com.wander.android.ui.components.player

import androidx.compose.ui.unit.dp

/** Eased 0→1 ramp between [from] and [to], flat outside them. */
internal fun smoothStep(value: Float, from: Float, to: Float): Float {
    val t = ((value - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * How far open the player must be before an upward drag means "queue" rather than "open me".
 */
internal const val QueueGestureArmed = 0.98f

/** Where the full player's carousel starts fading in over the travelling cover, and where it owns the cover. */
internal const val CarouselHandoffStart = 0.9f
internal const val CarouselHandoffEnd = 0.999f

/** How far up a drag has to go to open a jam's queue screen. */
internal val JamQueueOpenDistance = 56.dp

/** How far a finger pulls up to bring the whole queue over the cover. */
internal val QueuePullDistance = 320.dp
