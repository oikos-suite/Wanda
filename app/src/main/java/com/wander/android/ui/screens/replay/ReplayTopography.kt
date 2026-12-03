package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.wander.android.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.sin

/**
 * The story's background: contour lines, like a topographic map, drawn from the card's own
 * Material shape. Rings of the shape nested around a point near the bottom corner, each a little
 * turned from the last, breathing slowly in and out of step so the map seems to shift.
 *
 * Bold, soft-edged bands in the card's content colour, thickening as they spread out like the
 * aura behind Wrapped's cards, and breathing visibly. Not blurred: a full-screen blur redrawn
 * every frame costs more battery than the softness is worth. Still under reduced motion: the map
 * stays, the breathing and turning do not.
 *
 * Clipped to its own page, for the reason the old tumbling shape was: unclipped, the rings that
 * overhang the edge rode along onto the next card as it slid in.
 */
@Composable
internal fun ReplayTopography(shape: RoundedPolygon, modifier: Modifier = Modifier) {
    val ink = LocalContentColor.current
    val outlineShape = shape.toShape()
    val phase = rememberPhase()

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        val centre = Offset(size.width * CENTRE_X, size.height * CENTRE_Y)
        val t = phase()
        for (ring in 0 until RINGS) {
            val stroke = Stroke(width = (FirstBand + BandStep * ring).toPx())
            val breath = 1f + BREATH * sin(t + ring * RING_PHASE).toFloat()
            val edge = size.minDimension * (FIRST_RING + ring * RING_STEP) * breath
            val outline = outlineShape.createOutline(Size(edge, edge), layoutDirection, this)
            translate(centre.x - edge / 2, centre.y - edge / 2) {
                rotate(degrees = ring * RING_TURN + t * TURN_PER_RADIAN, pivot = Offset(edge / 2, edge / 2)) {
                    drawOutline(
                        outline = outline,
                        color = ink,
                        alpha = (FIRST_ALPHA - ring * ALPHA_STEP).coerceAtLeast(LAST_ALPHA),
                        style = stroke
                    )
                }
            }
        }
    }
}

/** A slow endless phase in radians, read in the draw phase. Zero under reduced motion. */
@Composable
private fun rememberPhase(): () -> Float {
    if (LocalReducedMotion.current) return { 0f }
    val transition = rememberInfiniteTransition(label = "replayTopography")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = FULL_CIRCLE,
        animationSpec = infiniteRepeatable(tween(CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "replayTopographyPhase"
    )
    return { phase }
}

private val FirstBand = 4.dp
private val BandStep = 2.dp
private const val RINGS = 10
private const val CENTRE_X = 0.82f
private const val CENTRE_Y = 0.86f
private const val FIRST_RING = 0.18f
private const val RING_STEP = 0.2f
private const val RING_TURN = 6f
private const val RING_PHASE = 0.6f
private const val BREATH = 0.07f
private const val TURN_PER_RADIAN = 4f
private const val FIRST_ALPHA = 0.3f
private const val ALPHA_STEP = 0.018f
private const val LAST_ALPHA = 0.12f
private const val FULL_CIRCLE = (2 * PI).toFloat()
private const val CYCLE_MS = 12_000
