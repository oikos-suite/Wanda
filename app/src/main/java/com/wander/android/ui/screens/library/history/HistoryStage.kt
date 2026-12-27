package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.model.YearLog
import com.wander.android.ui.components.AddToPlaylistController
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.PulledPageBack
import com.wander.android.ui.components.glass
import com.wander.android.ui.components.glassSource
import com.wander.android.ui.components.pageGlow
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.components.rememberPageGlass
import com.wander.android.ui.components.rememberPagePull
import com.wander.android.ui.components.selection.SelectionAction
import com.wander.android.ui.components.selection.TrackSelectionBar
import com.wander.android.ui.components.selection.TrackSelectionState
import dev.chrisbanes.haze.HazeState
import java.time.LocalDate
import java.time.temporal.WeekFields

/** What is known of the parts of History in view; each stays null or absent until it has been read. */
@Immutable
internal class HistoryView(val years: Map<Int, YearLog>, val best: MonthSongs?, val day: DayPlays?)

/** The calendar with a day growing out of it, under one bar: History's levels as one picture. */
@Composable
internal fun HistoryStage(
    state: HistoryZoom,
    mover: HistoryMover,
    view: HistoryView,
    contentPadding: PaddingValues,
    selection: TrackSelectionState,
    addToPlaylist: AddToPlaylistController?,
    selectionActions: List<SelectionAction>,
    actions: List<MenuAction>,
    onBack: () -> Unit,
    page: DayPageActions,
    onLongPressSong: (UnifiedTrack) -> Unit
) {
    val start = contentPadding.calculateStartPadding(LocalLayoutDirection.current)
    val inset = contentPadding.calculateTopPadding()
    val bottom = contentPadding.calculateBottomPadding()
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val glass = rememberPageGlass()
    val haptics = rememberHaptics()
    val density = LocalDensity.current
    val log = view.years[state.shownYear]
    val tiles = rememberCoverTiles(log, state.shownMonth)
    PulledPageBack(mover)

    BoxWithConstraints(Modifier.fillMaxSize().pageGlow(rememberLazyListState()).padding(start = start)) {
        val geometry = remember(maxWidth, maxHeight, inset, bottom, firstDay) {
            CalendarGeometry(maxWidth.value, maxHeight.value, (inset + BarHeight + 8.dp).value, bottom.value, firstDay)
        }
        val aim = remember(geometry, view.years, density) {
            { level: HistoryLevel, at: Offset ->
                val x = with(density) { at.x.toDp().value }
                val y = with(density) { at.y.toDp().value }
                val year = view.years[state.shownYear]
                when (level) {
                    HistoryLevel.YEAR -> geometry.monthAt(x, y)?.let {
                        mover.aimAt(CalendarGeometry.yearIndex(state.shownYear) * CalendarGeometry.MONTHS + it)
                    }
                    HistoryLevel.MONTH ->
                        (year?.dayAt(state.shownMonth, geometry, x, y) ?: year?.dayToOpen(state))?.let(mover::pick)
                    HistoryLevel.DAY -> Unit
                }
                Unit
            }
        }
        val list = key(state.day) { rememberLazyListState() }
        val barFoot = inset + BarHeight

        Box(Modifier.fillMaxSize().zoomsHistory(state, mover, haptics, aim).turnsHistory(state, mover, haptics)) {
            Box(Modifier.fillMaxSize().glassSource(glass)) {
                CalendarCanvas(state, geometry, view.years, tiles)
                HistoryTitles(state, mover, geometry, firstDay)
                MonthBest(
                    state = state,
                    geometry = geometry,
                    best = view.best?.takeIf { it.month == state.shownMonth }?.songs,
                    room = geometry.foot,
                    onPlay = page.onPlay,
                    onLongPress = onLongPressSong
                )
                CalendarTouch(state, mover, geometry, view.years)
                if (state.isDayShown) {
                    DayCard(state, geometry, view.years[state.day.year], { list.scrolled(density.density) }) {
                        DayPage(
                            day = state.day,
                            content = view.day?.takeIf { it.day == state.day },
                            listState = list,
                            pull = rememberPagePull(mover),
                            contentPadding = contentPadding,
                            selection = selection,
                            opening = { state.open.value },
                            actions = page
                        )
                    }
                }
            }
            if (state.isDayShown) BarGround(state, list, barFoot, glass)
            if (!selection.isActive) {
                HistoryBar(
                    depth = remember(state) { { state.depth.coerceIn(0f, 2f) } },
                    onLevel = { level ->
                        val day = if (level == HistoryLevel.DAY) log?.dayToOpen(state) else null
                        if (day != null) {
                            mover.showDay(day)
                        } else if (level != HistoryLevel.DAY) {
                            mover.goTo(level)
                        }
                    },
                    onBack = onBack,
                    actions = actions,
                    glass = glass,
                    modifier = Modifier.padding(top = inset)
                )
            }
            TrackSelectionBar(selection, addToPlaylist, topInset = inset, extraActions = selectionActions)
        }
    }
}

/** The day the "Day" button goes to: the last one looked at if it is in view, else the latest that has plays. */
private fun YearLog.dayToOpen(state: HistoryZoom): LocalDate? {
    val inMonth = days.keys.filter { it.month == state.shownMonth.month }
    return state.day.takeIf { it in inMonth } ?: inMonth.maxOrNull() ?: days.keys.maxOrNull()
}

/** Glass under the bar once a day's rows run beneath it. */
@Composable
private fun BoxScope.BarGround(state: HistoryZoom, list: LazyListState, height: Dp, glass: HazeState?) {
    val density = LocalDensity.current
    val lift = remember(state, list, height, density) {
        {
            val past = list.scrolled(density.density) / density.density - (HeroHeight - height - LiftOver).value
            (past / LiftOver.value).coerceIn(0f, 1f) * state.open.value.coerceIn(0f, 1f)
        }
    }
    val isUp by remember(lift) { derivedStateOf { lift() > 0f } }
    if (!isUp) return
    val colour = MaterialTheme.colorScheme.surfaceContainer
    Box(
        Modifier.align(Alignment.TopStart).fillMaxWidth().height(height + 4.dp).then(
            if (glass == null) {
                Modifier.graphicsLayer { alpha = lift() }.background(colour)
            } else {
                Modifier.glass(glass, colour, alpha = lift)
            }
        )
    )
}

/** How far a day's page has scrolled, in pixels, for as long as its head is in view. */
private fun LazyListState.scrolled(density: Float): Float =
    if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat() else HeroHeight.value * density

private val LiftOver = 40.dp
