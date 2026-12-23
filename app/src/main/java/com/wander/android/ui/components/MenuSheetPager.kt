package com.wander.android.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.flow.first

/**
 * A [HorizontalPager] as tall as whichever page is showing, easing from one height to the next,
 * rather than sized for the tallest page (wasted space on the shorter one) or for the shortest
 * (content cut off on the taller one) — see `TrackInfoPage` and the buttons page it shares a pager
 * with in `TrackActionsSheet` / `NowPlayingMenuDrawer`.
 *
 * The pages are laid out as tall as they like and note their height as they are, and the pager then
 * takes the current one's in the same pass. Each page is built once: they used to be built a second
 * time only to be measured, all of them in the frame the menu opened in, which it froze on.
 *
 * For the same reason the pages beside the current one wait for the sheet to be up
 * ([LocalSheetAtRest]). From then on they stay, so that a swipe finds the next one ready.
 */
@Composable
internal fun MenuSheetPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    page: @Composable (page: Int) -> Unit
) {
    val heights = remember { mutableStateMapOf<Int, Int>() }
    val atRest by rememberUpdatedState(LocalSheetAtRest.current)
    var opened by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        snapshotFlow { atRest() }.first { it }
        opened = true
    }

    HorizontalPager(
        state = state,
        beyondViewportPageCount = if (opened) 1 else 0,
        verticalAlignment = Alignment.Top,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
            .layout { measurable, constraints ->
                val pager = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                layout(pager.width, heights[state.currentPage] ?: pager.height) { pager.place(0, 0) }
            }
    ) { index ->
        Box(
            Modifier.layout { measurable, constraints ->
                val content = measurable.measure(constraints)
                heights[index] = content.height
                layout(content.width, content.height) { content.place(0, 0) }
            }
        ) { page(index) }
    }
}
