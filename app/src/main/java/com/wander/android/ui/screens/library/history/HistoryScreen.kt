package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.ui.components.AddToPlaylistHost
import com.wander.android.ui.components.EmptyPage
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.SubPageHeader
import com.wander.android.ui.components.SubPageLayout
import com.wander.android.ui.components.nestedListInset
import com.wander.android.ui.components.pageGlow
import com.wander.android.ui.components.selection.TrackSwipeBox
import com.wander.android.ui.components.selection.rememberTrackSelectionState
import java.time.YearMonth

/**
 * Everything you have played, as a calendar to zoom into: the year as twelve small months of
 * coloured days, a month of covers with its most played songs, a day with every play in it.
 *
 * Its own screen rather than a tab of the Library: History is a log, not a collection.
 */
@Composable
internal fun HistoryScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenArtist: (String, String?) -> Unit,
    onOpenAlbum: (String) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val reach by viewModel.reach.collectAsStateWithLifecycle()
    val years by viewModel.years.collectAsStateWithLifecycle()
    val best by viewModel.best.collectAsStateWithLifecycle()
    val plays by viewModel.plays.collectAsStateWithLifecycle()
    val state = rememberHistoryZoom()
    val mover = rememberHistoryMover(state)
    val selection = rememberTrackSelectionState()
    val addToPlaylist = AddToPlaylistHost()
    var pressed by remember { mutableStateOf<HistoryPress?>(null) }

    val shownYear = state.shownYear
    val shownMonth = state.shownMonth
    LaunchedEffect(shownYear, shownMonth, state.day) { viewModel.show(shownYear, shownMonth, state.day) }
    // A selection is of one day's plays: it doesn't outlive the day being left.
    LaunchedEffect(state.level, state.day) { selection.clear() }

    pressed?.let { press ->
        HistoryTrackActions(
            press, viewModel, addToPlaylist, onOpenArtist, onOpenAlbum,
            onSelect = { selection.toggle(it.selectionItem()) }
        ) { pressed = null }
    }

    val firstDay = reach?.firstDay
    if (reach != null && firstDay == null) {
        EmptyHistory(contentPadding, onBack)
        return
    }
    val firstMonth = CalendarGeometry.index(YearMonth.from(firstDay ?: state.day))
    mover.months = firstMonth..CalendarGeometry.index(YearMonth.now())
    var hasEntered by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(years.isNotEmpty()) {
        if (years.isEmpty() || hasEntered) return@LaunchedEffect
        hasEntered = true
        mover.enter()
    }

    HistoryStage(
        state = state,
        mover = mover,
        view = HistoryView(years, best, plays),
        contentPadding = contentPadding,
        selection = selection,
        addToPlaylist = addToPlaylist,
        selectionActions = historySelectionActions(viewModel),
        actions = historyBarActions(
            level = state.level,
            onSelect = plays?.takeIf { it.day == state.day }?.plays?.firstOrNull()?.let { newest ->
                { selection.toggle(newest.selectionItem()) }
            },
            onClear = viewModel::clearAll
        ),
        onBack = onBack,
        page = DayPageActions(
            onPlay = viewModel::play,
            onToggleLike = viewModel::toggleLike,
            onLongPress = { pressed = HistoryPress(it.track, it) },
            onShowDay = mover::showDay,
            swipe = { track, enabled, modifier, content -> TrackSwipeBox(track, enabled, modifier, content) }
        ),
        onLongPressSong = { pressed = HistoryPress(it) }
    )
}

@Composable
private fun EmptyHistory(contentPadding: PaddingValues, onBack: () -> Unit) {
    val listState = rememberLazyListState()
    SubPageLayout(
        insets = contentPadding,
        modifier = Modifier.fillMaxSize().pageGlow(listState),
        header = { SubPageHeader(stringResource(R.string.library_history), onBack) }
    ) { top ->
        EmptyPage(contentPadding.nestedListInset(top)) {
            EmptyState(R.string.library_nothing_played_yet, R.string.library_everything_play_turns_up_here)
        }
    }
}
