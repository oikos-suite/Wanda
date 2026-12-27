package com.wander.android.ui.components.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.wander.android.ui.bar.BarMotion

/**
 * How much of the docked player's line shows. It fades as a finger pulls it down onto the tabs, and
 * comes back once it has risen clear of them.
 */
@Composable
internal fun rememberDockedLook(bar: BarMotion, sheetState: PlayerSheetState): () -> Float {
    val way = with(LocalDensity.current) { PulledAway.toPx() }
    return remember(bar, sheetState, way) {
        {
            val pulled = sheetState.pulledDown / way
            val sunk = (1f - bar.music) * 2f
            (1f - maxOf(pulled, sunk)).coerceIn(0f, 1f)
        }
    }
}

/** About where the line is when letting go of it puts the player away. */
private val PulledAway = 40.dp
