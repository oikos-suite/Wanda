package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.AddToPlaylistHost
import com.wander.android.ui.components.ExpressiveRefreshIndicator
import com.wander.android.ui.components.headerInset
import com.wander.android.ui.components.newplaylist.NewPlaylistSheet
import com.wander.android.ui.components.selection.SelectedTrack
import com.wander.android.ui.components.selection.TrackSelectionBar
import com.wander.android.ui.components.selection.rememberTrackSelectionState
import com.wander.android.ui.navigation.InterceptReselect

@Composable
fun LibraryScreen(
    contentPadding: PaddingValues,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String, String?) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPlaylist: (String) -> Unit = {},
    onOpenImport: () -> Unit = {},
    onOpenSubscriptions: () -> Unit = {},
    viewModel: LibraryViewModel = hiltViewModel(),
    browse: LibraryBrowseViewModel = hiltViewModel()
) {
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    // The same instance the Podcasts page resolves: both sit under this destination.
    val podcastsViewModel: PodcastsViewModel = hiltViewModel()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    var actionsFor by remember { mutableStateOf<UnifiedTrack?>(null) }
    var albumActionsFor by remember { mutableStateOf<UnifiedAlbum?>(null) }

    val addToPlaylist = AddToPlaylistHost()
    // One selection for every track page; a different tab is a different list, so it starts over.
    val selection = rememberTrackSelectionState()
    LaunchedEffect(tab) { selection.clear() }

    albumActionsFor?.let { album ->
        LibraryAlbumActions(album, viewModel, addToPlaylist, onOpenArtist) { albumActionsFor = null }
    }
    actionsFor?.let { track ->
        LibraryTrackActions(
            track, tab, viewModel, podcastsViewModel, addToPlaylist, onOpenArtist, onOpenAlbum,
            onSelect = { selection.toggle(SelectedTrack(track.id, track)) }.takeIf { tab.selectsTracks }
        ) {
            actionsFor = null
        }
    }
    var isNaming by remember { mutableStateOf(false) }
    if (isNaming) {
        NewPlaylistSheet(
            onCreated = { id ->
                viewModel.refreshPlaylists()
                onOpenPlaylist(id)
            },
            onDismiss = { isNaming = false },
            plainSource = viewModel.newPlaylistSource
        )
    }
    val pageActions =
        remember(onOpenAlbum, onOpenArtist, onOpenPlaylist, onOpenImport, onOpenSubscriptions, selection) {
            LibraryPageActions(
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onOpenPlaylist = onOpenPlaylist,
                onOpenImport = onOpenImport,
                onNewPlaylist = { isNaming = true },
                onOpenSubscriptions = onOpenSubscriptions,
                onTrackLongPress = { actionsFor = it },
                onAlbumLongPress = { albumActionsFor = it },
                selection = selection
            )
        }
    val filters by browse.filters.collectAsStateWithLifecycle()
    val source by browse.selectedSource.collectAsStateWithLifecycle()
    val sorts by browse.sorts.collectAsStateWithLifecycle()
    val views by browse.views.collectAsStateWithLifecycle()
    val sharedPlaylists: SharedWithMeViewModel = hiltViewModel()
    val followed: FollowedArtistsViewModel = hiltViewModel()
    // A chip that needs a server nobody paired is neither offered nor applied, even if left on.
    val offered = { shown: LibraryTab -> shown.offeredFilters(sharedPlaylists.isAvailable, followed.isAvailable) }
    val filtersIn = { shown: LibraryTab ->
        filters[shown].orEmpty().let { on -> offered(shown).filterTo(mutableSetOf()) { it in on } }
    }

    val pagerState = rememberPagerState(
        initialPage = tabs.indexOf(tab).coerceAtLeast(0),
        pageCount = { tabs.size }
    )

    // The pager is the source of truth while a swipe is in flight; the ViewModel catches up once
    // it settles. Driving it the other way during a drag would fight the user's finger.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            tabs.getOrNull(page)?.let(viewModel::selectTab)
        }
    }
    // A long press on the dock's Library button lands here on the section, and chip, it chose.
    val jump by viewModel.jump.collectAsStateWithLifecycle()
    LaunchedEffect(jump) {
        jump?.let { landing ->
            landing.filter?.let { browse.setFilters(landing.tab, setOf(it)) }
            viewModel.landOn(landing)
        }
    }
    LaunchedEffect(tab, tabs) {
        // A section that was hidden has no page; the pager keeps whatever page it is on.
        val target = tabs.indexOf(tab)
        if (target >= 0 && target != pagerState.currentPage) pagerState.animateScrollToPage(target)
    }

    // Read through derivedStateOf: pagerState.currentPage changes on every frame of a swipe, and
    // reading it directly recomposed the title, tab row and chip row for each of those frames.
    val selectedPage by remember { derivedStateOf { pagerState.currentPage } }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Top inset here rather than on the lists, so the title and tabs clear the status bar.
                .padding(contentPadding.headerInset())
        ) {
            val shownTab = tabs.getOrNull(selectedPage)
            LibraryTitleRow(onOpenHistory = onOpenHistory) {
                shownTab?.let { LibraryMenu(it, viewModel, browse, onOpenImport) }
            }
            LibrarySectionChips(tabs, shownTab, viewModel::selectTab)
            LibraryFilterRow(
                state = shownTab?.let { shown ->
                    val on = filtersIn(shown)
                    LibraryFilterRowState(
                        shown, offered(shown), on, browse.availableSources, source,
                        sort = sorts[shown].takeUnless {
                            LibraryFilter.FOLLOWED in on || views[shown] == LibraryView.MAP
                        }
                    )
                },
                actions = LibraryChipActions(
                    onToggle = browse::toggleFilter,
                    onSource = browse::selectSource,
                    onSort = browse::setSort,
                    onNewPlaylist = { isNaming = true }.takeIf { viewModel.canCreatePlaylists }
                )
            )

            HorizontalPager(
                state = pagerState,
                key = { tabs[it] },
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp)
            ) { page ->
                // `refresh()` and `isRefreshing` already existed on the ViewModel with nothing
                // driving them — the library could only be refreshed by leaving and coming back.
                val refreshState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = viewModel::refresh,
                    state = refreshState,
                    indicator = {
                        ExpressiveRefreshIndicator(
                            isRefreshing = isRefreshing,
                            state = refreshState,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Every page the pager keeps composed hears the tap; only the one on screen
                    // passes it on, so a reselect scrolls the list you are looking at.
                    InterceptReselect(consume = { pagerState.currentPage != page }) {
                        val shown = tabs[page]
                        LibraryPage(
                            shown, filtersIn(shown), contentPadding, viewModel, browse, addToPlaylist, pageActions
                        )
                    }
                }
            }
        }

        // Outside the Column, inside the Box: the pill floats over the list rather than taking a
        // row at the bottom of it, which is the reason the Box was wrapped around this at all.
        val currentTab = tabs.getOrElse(selectedPage) { tabs.first() }
        TracksPlayPill(
            visible = currentTab == LibraryTab.TRACKS,
            filters = filtersIn(LibraryTab.TRACKS),
            viewModel = viewModel,
            browse = browse,
            inset = contentPadding
        )

        // Over the title and tabs: while selecting, those are not what the screen is about.
        TrackSelectionBar(
            selection = selection,
            addToPlaylist = addToPlaylist,
            topInset = contentPadding.calculateTopPadding(),
            modifier = Modifier.align(Alignment.TopStart)
        )
    }
}

/**
 * Play and Shuffle over Tracks, playing what the list shows: the liked or offline slice with those
 * chips on, in its order, else the whole library — which is paged and may be far larger than
 * memory should hold, so it plays from the database; see `LibraryPlaybackCoordinator`.
 */
@Composable
private fun TracksPlayPill(
    visible: Boolean,
    filters: Set<LibraryFilter>,
    viewModel: LibraryViewModel,
    browse: LibraryBrowseViewModel,
    inset: PaddingValues
) {
    val filtered by browse.filteredTracks.collectAsStateWithLifecycle()
    val count by browse.trackCount.collectAsStateWithLifecycle()
    val views by browse.views.collectAsStateWithLifecycle()
    val whole = LibraryFilter.LIKED !in filters && LibraryFilter.OFFLINE !in filters
    // Not over the map: its card has its own Play and Radio, right where the pill would sit.
    val onMap = views[LibraryTab.TRACKS] == LibraryView.MAP
    LibraryPlayShufflePill(
        visible = visible && !onMap && (if (whole) count > 0 else filtered.isNotEmpty()),
        onPlayAll = { if (whole) browse.playAllTracks() else viewModel.play(filtered, 0) },
        onShuffle = { if (whole) browse.shuffleAllTracks() else viewModel.play(filtered.shuffled(), 0) },
        inset = inset
    )
}
