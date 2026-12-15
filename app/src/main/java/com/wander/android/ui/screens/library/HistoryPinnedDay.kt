package com.wander.android.ui.screens.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import com.wander.android.data.model.HistoryTrack
import com.wander.android.ui.components.rememberLastLive
import java.time.LocalDate
import java.time.ZoneId

/**
 * The day being read, pinned over the top of the log once its own pill has scrolled away, so a
 * long evening never leaves the reader wondering which day these plays were. When the next day's
 * pill arrives in the list, the pinned one gives way to it: the label rolls up to the new day
 * rather than snapping, and it leaves entirely while a day's own pill is in view at the top.
 * [top] is the header the log scrolls under, if any (see `SubPageLayout`): the pill pins below it.
 */
@Composable
internal fun BoxScope.HistoryPinnedDay(
    plays: LazyPagingItems<HistoryTrack>,
    listState: LazyListState,
    zone: ZoneId,
    top: Dp
) {
    // How far the first row of a day may scroll before its own pill, at the head of that row, has gone.
    val pillReach = with(LocalDensity.current) { PillReach.roundToPx() }
    val day by remember(plays, listState, zone, pillReach) {
        derivedStateOf { pinnedDay(plays, listState, zone, pillReach) }
    }
    val shown = rememberLastLive(day, live = day != null)
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = day != null,
        enter = fadeIn(motion.fastEffectsSpec()) + slideInVertically(motion.fastSpatialSpec()) { -it / 2 },
        exit = fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { -it / 2 },
        modifier = Modifier.align(Alignment.TopStart).padding(start = 20.dp, top = top + 8.dp)
    ) {
        AnimatedContent(
            targetState = shown,
            transitionSpec = {
                val later = (targetState ?: LocalDate.MIN) > (initialState ?: LocalDate.MIN)
                // Scrolling down the log goes back in time: the older day comes up from below.
                val from = if (later) -1 else 1
                val enter = slideInVertically(motion.fastSpatialSpec()) { from * it } +
                    fadeIn(motion.fastEffectsSpec())
                val exit = slideOutVertically(motion.fastSpatialSpec()) { -from * it } +
                    fadeOut(motion.fastEffectsSpec())
                enter togetherWith exit
            },
            label = "historyPinnedDay"
        ) { pinned ->
            if (pinned != null) {
                HistoryDayPill(
                    day = pinned,
                    zone = zone,
                    modifier = Modifier.shadow(PillElevation, CircleShape)
                )
            }
        }
    }
}

/** The day of the first visible play, or null while that day's own pill is still on screen. */
private fun pinnedDay(
    plays: LazyPagingItems<HistoryTrack>,
    listState: LazyListState,
    zone: ZoneId,
    pillReach: Int
): LocalDate? {
    val index = listState.firstVisibleItemIndex
    val entry = plays.takeIf { index < it.itemCount }?.peek(index) ?: return null
    val previous = if (index > 0) plays.peek(index - 1) else null
    val opensDay = previous == null || !sameDay(previous.playedAt, entry.playedAt, zone)
    val ownPillShowing = opensDay && listState.firstVisibleItemScrollOffset < pillReach
    return if (ownPillShowing) null else localDayOf(entry.playedAt, zone)
}

private val PillReach = 48.dp
private val PillElevation = 3.dp
