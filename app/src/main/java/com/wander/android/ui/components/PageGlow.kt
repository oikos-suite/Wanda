package com.wander.android.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * The menu's subtle top glow behind a whole page, leaving with the list as it scrolls: drawn on
 * the page's outer container, so a fixed header sits on it while the list below carries it away.
 * Pages that scroll a plain column use the [ScrollState] overload; a page whose glow should stay
 * put passes [staticPageGlow].
 */
@Composable
internal fun Modifier.pageGlow(listState: LazyListState, glow: Color = MaterialTheme.colorScheme.primary): Modifier {
    val reach = with(LocalDensity.current) { GlowReach.toPx() }
    return sheetGlow(MaterialTheme.colorScheme.background, glow, RectangleShape) {
        val scrolled = if (listState.firstVisibleItemIndex == 0) {
            listState.firstVisibleItemScrollOffset.toFloat()
        } else {
            reach
        }
        -scrolled.coerceAtMost(reach)
    }
}

/** [pageGlow] for a page that scrolls a plain column. */
@Composable
internal fun Modifier.pageGlow(scroll: ScrollState, glow: Color = MaterialTheme.colorScheme.primary): Modifier {
    val reach = with(LocalDensity.current) { GlowReach.toPx() }
    return sheetGlow(MaterialTheme.colorScheme.background, glow, RectangleShape) {
        -scroll.value.toFloat().coerceAtMost(reach)
    }
}

/** [pageGlow] that stays at the top: for a page that does not scroll, or whose list sits under a fixed header. */
@Composable
internal fun Modifier.staticPageGlow(glow: Color = MaterialTheme.colorScheme.primary): Modifier =
    sheetGlow(MaterialTheme.colorScheme.background, glow, RectangleShape) { 0f }

/** How far the glow reaches down the page: once the list has scrolled this far, it has gone. */
private val GlowReach = 200.dp
