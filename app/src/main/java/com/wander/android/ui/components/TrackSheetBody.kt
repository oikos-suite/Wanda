package com.wander.android.ui.components

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack

/**
 * What [TrackActionsSheet] shows once it is up: the track at the top, then a page of its [actions]
 * as buttons and, a swipe away, a page of its details, with dots saying which page is showing.
 */
@Composable
internal fun TrackSheetBody(track: UnifiedTrack, actions: List<MenuAction>) {
    val pagerState = rememberPagerState(pageCount = { MenuSheetPageCount })

    // No overscroll on this outer scroll: it wraps `MenuSheetPager`'s `HorizontalPager`, and
    // the default stretch/glow overscroll effect fires on this vertical scroll's own edge
    // whenever that pager's height animates between pages — a bounce on the *wrong* axis, on
    // an ordinary page swipe rather than a real overscroll. See `LibraryAlbumGrid`'s own
    // `LocalOverscrollFactory` use for the same nested-scroll class of bug.
    CompositionLocalProvider(LocalOverscrollFactory provides null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 32.dp)
        ) {
            TrackSheetHeader(track)

            MenuSheetPager(
                state = pagerState,
                modifier = Modifier.padding(top = 8.dp)
            ) { page ->
                if (page == MenuSheetInfoPageIndex) {
                    TrackInfoPage(track)
                } else {
                    ActionButtonGroup(actions)
                }
            }

            MenuSheetPageIndicator(
                pageCount = MenuSheetPageCount,
                currentPage = pagerState.currentPage,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 4.dp)
            )
        }
    }
}

/** The labels [buildTrackActionsList] needs; [removeLabel] names what removing takes it out of. */
@Composable
internal fun trackActionLabels(removeLabel: String?) = TrackActionLabels(
    like = stringResource(R.string.menu_like),
    removeFromQueue = removeLabel ?: stringResource(R.string.action_remove_from_queue),
    download = stringResource(R.string.track_action_download),
    removeDownload = stringResource(R.string.track_action_remove_download),
    resetProgress = stringResource(R.string.podcasts_reset_progress),
    moveUp = stringResource(R.string.action_move_up),
    moveDown = stringResource(R.string.action_move_down),
    openAlbum = stringResource(R.string.track_action_go_to_album),
    select = stringResource(R.string.selection_select),
    names = trackActionNames()
)
