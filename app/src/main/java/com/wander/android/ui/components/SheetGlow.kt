package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * A sheet's own surface with a soft glow of [glow] at its top, under the drag handle and everything
 * else on it: an ellipse a little wider than the sheet, brightest just under the handle and gone
 * before the first buttons. The sheet draws no surface of its own when this is on it: [container]
 * fills its [shape] here instead, since a glow drawn by the sheet's content would start under the
 * handle with a hard edge.
 *
 * The sheet lays its body out [top] pixels down from where this modifier sits, so the surface is
 * drawn there, read at draw time so a drag only redraws it. It carries on below the sheet's foot: a
 * sheet that overshoots as it opens stretches past its bottom edge, and that stretch must not show
 * the screen behind it.
 */
@Composable
internal fun Modifier.sheetGlow(container: Color, glow: Color, shape: Shape, top: () -> Float): Modifier {
    val strength = if (container.luminance() < HALF) DARK_GLOW else LIGHT_GLOW
    val color by animateColorAsState(
        targetValue = glow.copy(alpha = glow.alpha * strength),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sheetGlow"
    )
    val ground by animateColorAsState(
        targetValue = container,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sheetGround"
    )
    // The outline is built once per size, not every frame of a drag or a scroll; a plain rectangle
    // (every page's glow) needs no path at all.
    return drawWithCache {
        val extended = Size(size.width, size.height * 2)
        val surface = if (shape == RectangleShape) {
            null
        } else {
            Path().apply { addOutline(shape.createOutline(extended, layoutDirection, this@drawWithCache)) }
        }
        onDrawBehind {
            translate(top = top()) {
                if (surface == null) {
                    clipRect(right = extended.width, bottom = extended.height) {
                        drawRect(ground, size = extended)
                        drawTopGlow(color)
                    }
                } else {
                    clipPath(surface) {
                        drawRect(ground, size = extended)
                        drawTopGlow(color)
                    }
                }
            }
        }
    }
}

/** The ellipse: [GlowOverhang] past each side, [GlowHeight] tall, centred [GlowCentre] down. */
private fun DrawScope.drawTopGlow(color: Color) {
    val radiusY = GlowHeight.toPx() / 2
    val radiusX = size.width / 2 + GlowOverhang.toPx()
    val centre = Offset(size.width / 2, GlowCentre.toPx())
    scale(scaleX = radiusX / radiusY, scaleY = 1f, pivot = centre) {
        drawCircle(
            brush = Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), centre, radiusY),
            radius = radiusY,
            center = centre
        )
    }
}

private val GlowHeight = 300.dp
private val GlowOverhang = 40.dp
private val GlowCentre = 30.dp

private const val HALF = 0.5f

/** The glow's opacity at its brightest, over a dark sheet and over a light one. */
private const val DARK_GLOW = 0.30f
private const val LIGHT_GLOW = 0.22f
