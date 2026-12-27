package com.wander.android.ui.components.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * The one cover's way between its three places: the docked strip, the top of the player, and the
 * corner it stands in while the queue or the lyrics are out. [progress] is how far open the player
 * is, [raw] the same with its spring's overshoot, [cornered] how far the cover has gone to the
 * corner, [folded] how far the bar under the strip has folded. All four change every frame of a
 * movement: read what is worked out from them only while laying out and drawing.
 */
@Stable
internal class CoverTravel(
    val progress: () -> Float,
    val raw: () -> Float,
    private val cornered: () -> Float,
    private val folded: () -> Float
) {
    /** How much of the cover's foot melts away: only in its place at the top of the player. */
    val melt: Float get() = smoothStep(progress(), 0.35f, 1f) * (1f - cornered()).coerceIn(0f, 1f)

    /** The way to the corner, 0 to 1. */
    val away: Float get() = cornered().coerceIn(0f, 1f)

    /**
     * Where the cover is now. Until the full player has been measured there is nowhere to travel to,
     * so it stays on [mini].
     */
    fun rect(mini: Rect, full: Rect?, corner: Rect): Rect {
        if (full == null) return mini
        val p = raw()
        // Past 1 the cover overshoots its resting frame, and the easing curve cannot help: a bezier
        // throws outside 0..1. A straight line meets it at 1, so the two join without a step.
        val t = if (p > 1f) p else FastOutSlowInEasing.transform(p.coerceIn(0f, 1f))
        return lerp(mini, lerp(full, corner, cornered()), t)
    }

    /**
     * The cover's corners on the way: soft in the strip, a circle once the bar is folded, square at
     * the top of the player and soft again in the corner. A share of the cover's width, so they grow
     * and shrink with it.
     */
    val shape: Shape = object : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
            val open = progress()
            val docked = lerpFloat(STRIP_CORNER, CIRCLE, folded().coerceIn(0f, 1f))
            val share = lerpFloat(docked, CORNERED_CORNER * away, open)
            return RoundedCornerShape(size.width * share).createOutline(size, layoutDirection, density)
        }
    }
}

/** The strip's cover, 14 dp of 44, and the one in the player's corner, 18 of 64. */
internal const val STRIP_CORNER = 0.32f
internal const val CIRCLE = 0.5f
private const val CORNERED_CORNER = 0.28f
