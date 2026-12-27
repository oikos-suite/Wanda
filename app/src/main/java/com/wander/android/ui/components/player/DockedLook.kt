package com.wander.android.ui.components.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.wander.android.ui.bar.BarMotion

/** How the docked player stands on the bar: how far it is folded, and how much the line shows. */
@Stable
internal class DockedLook(val fold: () -> Float, val shown: () -> Float)

/**
 * Over the tabs the line fades as a finger pulls it down onto them, and comes back once it has risen
 * clear of them; folded, the whole bar goes with it.
 */
@Composable
internal fun rememberDockedLook(bar: BarMotion, sheetState: PlayerSheetState): DockedLook {
    val way = with(LocalDensity.current) { PulledAway.toPx() }
    return remember(bar, sheetState, way) {
        DockedLook(
            fold = { bar.fold },
            shown = {
                val overTabs = 1f - bar.fold
                val pulled = sheetState.pulledDown / way
                val sunk = (1f - bar.music) * 2f
                (1f - maxOf(pulled, sunk) * overTabs).coerceIn(0f, 1f)
            }
        )
    }
}

/** About where the line is when letting go of it puts the player away. */
private val PulledAway = 40.dp
