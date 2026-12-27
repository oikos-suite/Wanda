package com.wander.android.ui.bar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.glass
import com.wander.android.ui.components.glassEdgeColor
import com.wander.android.ui.components.player.PlayerSheetState
import com.wander.android.ui.navigation.DockRowHeight

/**
 * The glass of the app's two cards: the [dock], and over it the docked player's, whose content is
 * drawn on it by the player's own sheet. The player's card follows a finger pulling it down out of
 * the way, and is gone a third of the way into opening it; the dock sinks out of sight meanwhile.
 *
 * With glass off they are the same shapes, solid, with a shadow.
 */
@Composable
internal fun BoxScope.ShellBar(
    motion: BarMotion,
    sheetState: PlayerSheetState,
    modifier: Modifier = Modifier,
    dock: @Composable () -> Unit
) {
    val isDockThere by remember(motion) { derivedStateOf { motion.dock > 0f && sheetState.progress < 1f } }
    val isStripThere by remember(motion) { derivedStateOf { motion.strip > 0f && sheetState.progress < COVERED } }
    val shapes = remember(motion) { BarShapes(motion) }
    if (isDockThere) {
        ShellCard(
            height = DockRowHeight,
            shape = shapes.dock,
            shown = { motion.dock * (1f - sheetState.progress) },
            modifier = modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = BarSideGap)
                .offset {
                    // The player's own spring, overshoot and all, so that the two move as one.
                    val receded = (DockRowHeight + ClearOfShadow) * sheetState.rawProgress
                    IntOffset(0, (motion.dockSunk - motion.ground + receded).roundToPx())
                },
            content = dock
        )
    }
    if (isStripThere) {
        ShellCard(
            height = BarStripHeight,
            shape = shapes.strip,
            shown = { motion.strip * (1f - sheetState.progress / COVERED) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = BarSideGap)
                .offset {
                    val down = (motion.stripSunk - motion.stripGround).toPx() + sheetState.pulledDown
                    IntOffset(0, down.toInt())
                }
        )
    }
}

@Composable
private fun ShellCard(
    height: Dp,
    shape: Shape,
    shown: () -> Float,
    modifier: Modifier,
    content: @Composable () -> Unit = {}
) {
    val glass = LocalGlass.current
    val scheme = MaterialTheme.colorScheme
    val fill = scheme.surfaceContainerHigh
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                alpha = shown().coerceIn(0f, 1f)
                this.shape = shape
                clip = true
                shadowElevation = if (glass == null) Lift.toPx() else 0f
            }
            .glass(glass, fill) { shown().coerceIn(0f, 1f) }
            .background(if (glass == null) fill else Color.Transparent)
            .then(if (glass == null) Modifier else Modifier.border(1.dp, glassEdgeColor(), shape))
            // What is under the glass hears none of the touches on it.
            .pointerInput(Unit) {}
    ) {
        CompositionLocalProvider(LocalContentColor provides scheme.onSurface, content = content)
    }
}

/** How far open the player is when its own ground has covered the docked card's. */
private const val COVERED = 0.33f

private val Lift = 6.dp

/** What the dock goes down by besides its own height, to take its shadow out of sight as well. */
private val ClearOfShadow = 40.dp
