package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One page of buttons, one page of [TrackInfoPage] — swipe right from the buttons to reach it.
 * Shared between [TrackActionsSheet] and `NowPlayingMenuDrawer`.
 */
internal const val MenuSheetPageCount = 2
internal const val MenuSheetInfoPageIndex = 1

/**
 * Which page of a track sheet is showing: the current one a stretched pill in the primary colour,
 * the other a dot, the pill sliding across on a spring as the page turns. Setup's steps use it too,
 * with a longer pill.
 */
@Composable
internal fun MenuSheetPageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
    pillWidth: Dp = PillWidth
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        repeat(pageCount) { index ->
            val current = index == currentPage
            val width by animateDpAsState(
                targetValue = if (current) pillWidth else DotSize,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "menuSheetPagePill"
            )
            val color by animateColorAsState(
                targetValue = if (current) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                },
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "menuSheetPageDot"
            )
            Box(
                modifier = Modifier
                    .size(width = width, height = DotSize)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

private val DotSize = 8.dp
private val PillWidth = 22.dp
