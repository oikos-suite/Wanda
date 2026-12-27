package com.wander.android.ui.bar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.glass
import com.wander.android.ui.components.glassEdgeColor
import com.wander.android.ui.components.player.PlayerSheetState

/**
 * The one piece of glass under both the [tabs] and the docked player, which is drawn over it by the
 * player's own sheet. It folds with [motion], follows the player as a finger pulls it down out of
 * the way, and is gone a third of the way into opening it.
 *
 * With glass off it is the same shape, solid, with a shadow.
 */
@Composable
internal fun BoxScope.ShellBar(motion: BarMotion, sheetState: PlayerSheetState, tabs: @Composable () -> Unit) {
    val isThere by remember(motion) { derivedStateOf { motion.present > 0f } }
    if (!isThere) return
    val glass = LocalGlass.current
    val scheme = MaterialTheme.colorScheme
    val fill = scheme.surfaceContainerHigh
    val edge = glassEdgeColor()
    val isCovered by remember(sheetState) { derivedStateOf { sheetState.progress * GONE_WHEN_OPEN >= 1f } }
    val shown = { (1f - sheetState.progress * GONE_WHEN_OPEN).coerceIn(0f, 1f) }
    Layout(
        content = {
            CompositionLocalProvider(LocalContentColor provides scheme.onSurface, content = tabs)
        },
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = BarSideGap)
            .offset { IntOffset(0, (motion.sunk - motion.ground).roundToPx() + fallen(motion, sheetState)) }
            .graphicsLayer {
                alpha = shown() * motion.present.coerceIn(0f, 1f)
                shape = RoundedCornerShape(motion.corner)
                clip = true
                shadowElevation = if (glass == null) Lift.toPx() else 0f
            }
            // Nothing is blurred once there is nothing to see.
            .glass(glass, fill) { if (isCovered) 0f else 1f }
            .background(if (glass == null) fill else Color.Transparent)
            .drawWithContent {
                drawContent()
                if (glass != null) {
                    // Twice as wide as it shows: the clip takes its outer half.
                    drawRoundRect(edge, cornerRadius = CornerRadius(motion.corner.toPx()), style = Stroke(2.dp.toPx()))
                }
            }
            // What is under the glass hears none of the touches on it.
            .pointerInput(Unit) {}
    ) { measurables, constraints ->
        val row = BarTabsHeight.roundToPx()
        val height = barHeight(motion, sheetState)
        val placeables = measurables.map { it.measure(Constraints.fixed(constraints.maxWidth, row)) }
        layout(constraints.maxWidth, height) {
            // Out of reach as soon as they can't be seen, for a finger and a screen reader alike.
            if (!isCovered && motion.fold < TABS_GONE) {
                placeables.forEach { tab ->
                    tab.placeWithLayer(0, height - row) { alpha = (1f - motion.fold / TABS_GONE).coerceIn(0f, 1f) }
                }
            }
        }
    }
}

/** With the tabs out, the bar's top comes down with the player pulled off it, as far as the tabs. */
private fun Density.barHeight(motion: BarMotion, sheetState: PlayerSheetState): Int {
    val whole = motion.height.toPx()
    val left = whole - sheetState.pulledDown * (1f - motion.fold)
    return left.coerceAtLeast(minOf(whole, BarTabsHeight.toPx())).toInt()
}

/** Folded, the whole bar goes down with the player pulled off it. */
private fun Density.fallen(motion: BarMotion, sheetState: PlayerSheetState): Int =
    (minOf(sheetState.pulledDown, OutOfSight.toPx()) * motion.fold).toInt()

/** The way into opening the player by which the bar is gone is one over this. */
private const val GONE_WHEN_OPEN = 3f

/** How far folded the bar is when its tabs have gone. */
private const val TABS_GONE = 0.55f

private val Lift = 6.dp
private val OutOfSight = 160.dp
