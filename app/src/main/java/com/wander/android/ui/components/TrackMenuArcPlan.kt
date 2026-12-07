package com.wander.android.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.cos
import kotlin.math.sin

/**
 * Where the arc's shapes sit: their centres, where the name of the one under the finger goes, and
 * whether the arc opened under the row rather than over it. All in the menu window's pixels.
 */
@Immutable
internal class ArcPlan(val centers: List<Offset>, val label: Offset, val below: Boolean)

/** The measures an arc is laid out with, in pixels. */
@Immutable
internal class ArcMeasures(
    val radius: Float,
    val button: Float,
    val gap: Float,
    val margin: Float,
    val labelRoom: Float
)

/**
 * Lays [count] shapes on an arc over [row], centred under the thumb at [touchX] but kept inside
 * the [width] — or under the row when there is not room over it below [ceiling]. The shapes are
 * [ARC_STEP_DEGREES] apart, around straight up (or straight down), so the thumb reaches each one
 * by pivoting rather than by stretching.
 */
internal fun planArc(count: Int, row: Rect, touchX: Float, width: Float, ceiling: Float, m: ArcMeasures): ArcPlan {
    val spread = ARC_STEP_DEGREES * (count - 1).coerceAtLeast(0)
    val halfSpan = m.radius * sin(Math.toRadians(spread / 2.0)).toFloat() + m.button / 2
    val cx = touchX.coerceIn(halfSpan + m.margin, (width - halfSpan - m.margin).coerceAtLeast(halfSpan + m.margin))
    val below = row.top - m.gap - m.radius - m.button / 2 - m.labelRoom < ceiling
    val cy = if (below) row.bottom + m.gap else row.top - m.gap
    val centers = List(count) { i ->
        val degrees = (if (below) 90.0 else -90.0) - spread / 2.0 + ARC_STEP_DEGREES * i
        val angle = Math.toRadians(if (below) 180.0 - degrees else degrees)
        Offset(cx + m.radius * cos(angle).toFloat(), cy + m.radius * sin(angle).toFloat())
    }
    val edge = m.radius + m.button / 2 + m.gap
    return ArcPlan(centers, Offset(cx, if (below) cy + edge else cy - edge), below)
}

/** The shape at [at], or nearer to it than [reach]; null over none. */
internal fun ArcPlan.shapeAt(at: Offset, reach: Float): Int? {
    val nearest = centers.indices.minByOrNull { (centers[it] - at).getDistance() } ?: return null
    return nearest.takeIf { (centers[nearest] - at).getDistance() <= reach }
}

/**
 * How far from [touch] the finger has left this arc behind: past its farthest shape, or [away] to
 * the side it did not open on.
 */
internal fun ArcPlan.reach(touch: Offset, button: Float, away: Float): ArcReach =
    ArcReach(below = below, outer = (centers.maxOfOrNull { (it - touch).getDistance() } ?: 0f) + button, away = away)

/** The angle between two neighbouring shapes. */
internal const val ARC_STEP_DEGREES = 36.0
