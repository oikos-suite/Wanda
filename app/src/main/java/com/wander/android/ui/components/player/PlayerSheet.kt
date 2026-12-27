package com.wander.android.ui.components.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.wander.android.ui.bar.BarMotion

/**
 * The player as one continuously draggable surface, from its card at the foot of the app ([BarMotion]) to the
 * whole screen. Docked it has no ground of its own: the card's glass is under it (`ShellBar`).
 *
 * **Nothing here reads `sheetState.progress` or the bar's motion during composition.** They change
 * every frame, and the whole player hangs below. Every use is inside a layout or draw lambda, and
 * the content is handed a `() -> Float` so that it can do the same. The content is measured
 * **once**, at a constant size; only the box around it moves.
 *
 * `progress` is clamped to 0..1 and is what almost everything wants; `rawProgress` keeps the
 * spring's overshoot, for the cover and the ones beside it.
 */
@Composable
internal fun PlayerSheet(
    sheetState: PlayerSheetState,
    bar: BarMotion,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    /** Lets a pull on the resting line put the player away; null leaves it undismissable. */
    dockedDismiss: DockedDismiss? = null,
    content: @Composable (progress: () -> Float, rawProgress: () -> Float, expandedHeight: Dp) -> Unit
) {
    val motion = MaterialTheme.motionScheme
    // It only fades: the card it stands on does the moving, and it goes with it (`stripSunk`).
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(motion.defaultEffectsSpec()),
        exit = fadeOut(motion.fastEffectsSpec()),
        modifier = modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val sheetHeight = maxHeight

            SheetTravelEffect(sheetState, sheetHeight, bar)
            SheetBackHandler(sheetState)

            // An undo that lands while the dismiss exit is still running reverses it in place, so this
            // composition never left and nothing re-measured the travel: bring the line back up here.
            val returnSpec = motion.defaultSpatialSpec<Float>()
            LaunchedEffect(isVisible) {
                if (isVisible) sheetState.returnToDock(returnSpec)
            }

            val ground by animateColorAsState(
                MaterialTheme.colorScheme.background,
                motion.defaultEffectsSpec(),
                label = "playerGround"
            )
            // Outside in: the layer moves, rounds and clips the box; the ground is painted at that
            // same moving box; the layout reports it while measuring the content once.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        translationY = sheetTop(sheetState, sheetHeight, bar) + sheetState.pulledDown +
                            bar.stripSunk.toPx() * (1f - sheetState.progress)
                        applySheetChrome(sheetState, bar)
                    }
                    .drawBehind {
                        val alpha = (sheetState.progress / GROUND_WHOLE).coerceAtMost(1f)
                        if (alpha > 0f) drawRect(ground, alpha = alpha)
                    }
                    .sheetLayout(sheetState, sheetHeight, bar)
                    .sheetDraggable(sheetState, dockedDismiss, sheetHeight)
            ) {
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                    content({ sheetState.progress }, { sheetState.rawProgress }, sheetHeight)
                }
            }
        }
    }
}

/** How far open the player is when its own ground has covered what was under it. */
private const val GROUND_WHOLE = 0.2f
