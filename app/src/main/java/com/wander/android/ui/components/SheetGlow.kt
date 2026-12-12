package com.wander.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate

/**
 * A sheet's own surface with a glow of [glow] at its top, under the drag handle and everything
 * else on it, the way a page with a cover glows at its top ([topWash]). The sheet draws no surface
 * of its own when this is on it: [container] fills its [shape] here instead, since a glow drawn by
 * the sheet's content would start under the handle with a hard edge.
 *
 * The sheet lays its body out [top] pixels down from where this modifier sits, so the surface is
 * drawn there, read at draw time so a drag only redraws it. It carries on below the sheet's foot: a
 * sheet that overshoots as it opens stretches past its bottom edge, and that stretch must not show
 * the screen behind it.
 */
@Composable
internal fun Modifier.sheetGlow(container: Color, glow: Color, shape: Shape, top: () -> Float): Modifier {
    val wash by animatedWash(glow)
    return drawBehind {
        val extended = Size(size.width, size.height * 2)
        val surface = Path().apply { addOutline(shape.createOutline(extended, layoutDirection, this@drawBehind)) }
        translate(top = top()) {
            clipPath(surface) {
                drawRect(container, size = extended)
                drawTopWash(wash, shift = 0f)
            }
        }
    }
}
