package com.wander.android.ui.components.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.ui.components.GLASS_FILL_ALPHA
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.glass
import com.wander.android.ui.components.glassEdgeColor
import com.wander.android.ui.components.glassLeft

/**
 * The docked strip as frosted glass, like the dock row under it (see `LocalGlass`): what
 * scrolls beneath shows through, blurred. The glass belongs to the strip only: it is gone within the
 * first moments of opening ([glassLeft]), and the full player is as opaque as it always was.
 *
 * The strip keeps its own cover-tinted colour, painted at [sheetFillAlpha] by the sheet's
 * background, so no tint is added here. The hairline is drawn twice as wide as it shows, since the
 * card's clip takes its outer half.
 */
@Composable
internal fun Modifier.sheetGlass(sheetState: PlayerSheetState, pairedness: () -> Float): Modifier {
    val shellGlass = LocalGlass.current ?: return this
    val edge = glassEdgeColor()
    return glass(shellGlass, fill = null, alpha = { glassLeft(sheetState.progress) })
        .drawWithContent {
            drawContent()
            val docked = glassLeft(sheetState.progress)
            if (docked > 0f) {
                val outline = sheetShape(sheetState, pairedness()).createOutline(size, layoutDirection, this)
                drawOutline(outline, edge, alpha = docked, style = Stroke(width = 2.dp.toPx()))
            }
        }
}

/** How opaque the sheet's own colour is: [GLASS_FILL_ALPHA] while docked on glass, whole once the glass has gone. */
internal fun sheetFillAlpha(glass: Boolean, progress: Float): Float =
    if (glass) lerp(1f, GLASS_FILL_ALPHA, glassLeft(progress)) else 1f
