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
import androidx.compose.ui.unit.lerp

/**
 * The one cover's way between its three places: the docked strip, the top of the player, and the
 * corner it stands in while the queue or the lyrics are out. [progress] is how far open the player
 * is, [raw] the same with its spring's overshoot, [cornered] how far the cover has gone to the
 * corner. All three change every frame of a movement: read what is worked out from them only while
 * laying out and drawing.
 */
@Stable
internal class CoverTravel(
    val progress: () -> Float,
    val raw: () -> Float,
    private val cornered: () -> Float
) {
    /** How much of the cover's foot fades away: only in its place at the top of the player. */
    val fade: Float get() = smoothStep(progress(), 0.35f, 1f) * (1f - cornered()).coerceIn(0f, 1f)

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
     * The cover's corners: square on its way up from the strip, whose card rounds it, and at the top
     * of the player, soft in the corner. A share of the cover's width, so they grow and shrink with it.
     */
    val shape: Shape = object : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
            val share = CORNERED_CORNER * away * progress()
            return RoundedCornerShape(size.width * share).createOutline(size, layoutDirection, density)
        }
    }
}

/** The cover in the player's corner: 18 dp of 64. */
private const val CORNERED_CORNER = 0.28f
