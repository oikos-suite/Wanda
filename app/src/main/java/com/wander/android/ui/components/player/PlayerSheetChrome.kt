package com.wander.android.ui.components.player

import androidx.activity.BackEventCompat
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import com.wander.android.ui.bar.BarInnerCorner
import com.wander.android.ui.bar.BarMotion
import com.wander.android.ui.bar.BarOuterCorner
import com.wander.android.ui.bar.BarSideGap
import com.wander.android.ui.bar.BarStripHeight
import kotlin.math.roundToInt

/** How much the sheet shrinks at the very end of a predictive-back gesture. */
private const val PREDICTIVE_BACK_MIN_SCALE = 0.9f

/** How far the sheet shifts toward the swipe's opposite edge at the end of the gesture. */
private val PredictiveBackMaxShift: Dp = 8.dp

/** The corner radius the card takes on at the far end of a back swipe. */
private val PredictiveBackCorner: Dp = 28.dp

/**
 * Corners, shadow and predictive-back pose of the player, applied inside the sheet's
 * `graphicsLayer` so every read of [sheetState] stays out of composition.
 *
 * Docked, its card's glass under it has the shape and the shadow (`ShellBar`); these grow in as the sheet leaves it.
 */
internal fun GraphicsLayerScope.applySheetChrome(sheetState: PlayerSheetState, bar: BarMotion) {
    val progress = sheetState.progress
    val backVisual = sheetState.predictiveBackVisual
    val back = PredictiveBackCorner.toPx() * backVisual
    val top = maxOf(BarOuterCorner.toPx() * (1f - progress), back)
    val foot = maxOf(lerp(BarOuterCorner, BarInnerCorner, bar.dock).toPx() * (1f - progress), back)
    shape = RoundedCornerShape(top, top, foot, foot)
    clip = true
    shadowElevation = (8.dp * progress).toPx()

    // A predictive-back swipe shrinks the whole card toward its centre, rounds its
    // corners and nudges it away from the edge being swiped from — the system's
    // own full-screen back pose. Purely visual: `offset`/`progress` above still own
    // the collapse, which starts only once the gesture commits.
    if (backVisual > 0f) {
        val scale = lerp(1f, PREDICTIVE_BACK_MIN_SCALE, backVisual)
        scaleX = scale
        scaleY = scale
        val direction = if (sheetState.predictiveBackSwipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
        translationX += direction * PredictiveBackMaxShift.toPx() * backVisual
    }
}

/** Where the sheet's top edge is, between the top of the window and its line on the [bar], in pixels. */
internal fun Density.sheetTop(sheetState: PlayerSheetState, sheetHeight: Dp, bar: BarMotion): Float =
    (sheetHeight - BarStripHeight - bar.stripGround).toPx() * (1f - sheetState.progress)

/**
 * Reports the animated box upward while measuring the content once, at the whole window's size: the
 * docked line puts the bar's side gaps back as padding of its own. Reporting the box rather than
 * the content is what keeps the docked player from covering what is under its line; its foot is at
 * the window's early on, so that nothing shows under a player on its way up.
 */
internal fun Modifier.sheetLayout(sheetState: PlayerSheetState, sheetHeight: Dp, bar: BarMotion): Modifier =
    layout { measurable, constraints ->
        val fullWidth = constraints.maxWidth
        val fullHeight = sheetHeight.roundToPx()
        val placeable = measurable.measure(Constraints.fixed(fullWidth, fullHeight))
        val progress = sheetState.progress
        val width = lerp(fullWidth - BarSideGap.roundToPx() * 2, fullWidth, progress)
        val under = bar.stripGround.toPx() * (1f - progress / FOOT_DOWN).coerceAtLeast(0f)
        val height = (fullHeight - sheetTop(sheetState, sheetHeight, bar) - under).roundToInt().coerceIn(0, fullHeight)
        layout(width, height) {
            placeable.place(x = (width - fullWidth) / 2, y = 0)
        }
    }

/** How far open the player is when its foot is at the window's. */
private const val FOOT_DOWN = 0.35f
