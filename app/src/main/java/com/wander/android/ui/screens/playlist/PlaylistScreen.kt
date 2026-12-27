package com.wander.android.ui.screens.playlist

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedPlaylist
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.sharedplaylist.SharedSyncState
import com.wander.android.ui.components.AddToPlaylistHost
import com.wander.android.ui.components.CompactHeroTopBar
import com.wander.android.ui.components.ContentSwap
import com.wander.android.ui.components.EmptyPage
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.PagePhase
import com.wander.android.ui.components.TrackDetailsHost
import com.wander.android.ui.components.glassSource
import com.wander.android.ui.components.listInset
import com.wander.android.ui.components.playlistArtKey
import com.wander.android.ui.components.rememberCollapsingTitleState
import com.wander.android.ui.components.selection.TrackSelectionBar
import com.wander.android.ui.components.selection.rememberTrackSelectionState
import com.wander.android.ui.screens.album.AlbumSkeleton
import com.wander.android.ui.screens.album.DetailRefreshBox
import com.wander.android.ui.screens.album.HERO_TITLE_MAX_LINES
import com.wander.android.ui.screens.playlist.blend.BlendBanner
import com.wander.android.ui.theme.CoverPageTheme
import com.wander.android.ui.theme.pageTitle

@Composable
fun PlaylistScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenArtist: (String, String?) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    viewModel: PlaylistViewModel = hiltViewModel()
) {
    val playlist by viewModel.playlist.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val artwork = playlist?.coverArtUrl ?: tracks.firstNotNullOfOrNull { it.artworkUrl }
    CoverPageTheme(artwork) {
        PlaylistPage(
            playlist, tracks, artwork, contentPadding,
            PlaylistRoutes(onBack, onOpenArtist, onOpenAlbum, onOpenPlaylist), viewModel
        )
    }
}

/** Where the playlist's page leads. */
private class PlaylistRoutes(
    val onBack: () -> Unit,
    val onOpenArtist: (String, String?) -> Unit,
    val onOpenAlbum: (String) -> Unit,
    val onOpenPlaylist: (String) -> Unit
)

@Composable
private fun PlaylistPage(
    playlist: UnifiedPlaylist?,
    tracks: List<UnifiedTrack>,
    artwork: String?,
    contentPadding: PaddingValues,
    routes: PlaylistRoutes,
    viewModel: PlaylistViewModel
) {
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val loadError by viewModel.loadError.collectAsStateWithLifecycle()
    val importWork by viewModel.importWork.collectAsStateWithLifecycle()
    val sharedViewModel: SharedPlaylistViewModel = hiltViewModel()
    val shared by sharedViewModel.state.collectAsStateWithLifecycle()
    var actionsFor by remember { mutableStateOf<IndexedValue<UnifiedTrack>?>(null) }
    var showsMore by remember { mutableStateOf(false) }
    var isReordering by rememberSaveable { mutableStateOf(false) }
    var editingDetails by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(sharedViewModel) { sharedViewModel.left.collect { routes.onBack() } }

    val listState = rememberLazyListState()
    val titleState = rememberCollapsingTitleState(listState)

    val addToPlaylist = AddToPlaylistHost()
    val selection = rememberTrackSelectionState()

    val shareActions = PlaylistShareHost(playlist, tracks, routes.onOpenPlaylist)

    val reorder = rememberPlaylistReorder(listState, tracks) { from, to ->
        val current = playlist ?: return@rememberPlaylistReorder false
        viewModel.showMove(from, to).also { shown ->
            if (shown) sharedViewModel.move(current, from, to, viewModel::refresh)
        }
    }
    val canMove = playlist?.let(sharedViewModel::canMove) == true && filter.isBlank()

    val title = playlist?.name ?: stringResource(R.string.playlist_fallback_title)

    if (showsMore) {
        PlaylistMoreSheet(
            title = title,
            subtitle = playlistFacts(playlist, tracks),
            artworkUrl = artwork,
            actions = PlaylistMoreActions(
                onPlayNext = viewModel::playAllNext,
                onQueue = viewModel::queueAll,
                share = shareActions,
                onEditDetails = { editingDetails = true }.takeIf { viewModel.canEditDetails() },
                onReorder = { isReordering = true }.takeIf { canMove && !isReordering && tracks.size > 1 }
            ),
            onDismiss = { showsMore = false }
        )
    }

    playlist?.takeIf { editingDetails }?.let { current ->
        PlaylistDetailsDialog(
            name = current.name,
            description = current.comment,
            isShared = shareActions.sharedWith != null,
            onSave = viewModel::editDetails,
            onDismiss = { editingDetails = false }
        )
    }

    actionsFor?.let { (index, track) ->
        PlaylistTrackActions(
            index = index,
            track = track,
            playlist = playlist,
            lastIndex = tracks.lastIndex,
            viewModel = viewModel,
            sharedViewModel = sharedViewModel,
            addToPlaylist = addToPlaylist,
            onOpenArtist = routes.onOpenArtist,
            onDismiss = { actionsFor = null },
            onOpenAlbum = routes.onOpenAlbum,
            onSelect = { playlistEntries(tracks).getOrNull(index)?.let { selection.toggle(it.selectionItem()) } }
        )
    }

    DetailRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = viewModel::pullToRefresh,
        topInset = contentPadding.calculateTopPadding()
    ) {
        val phase = when {
            playlist != null || tracks.isNotEmpty() -> PagePhase.PAGE
            isLoading -> PagePhase.LOADING
            else -> PagePhase.EMPTY
        }
        ContentSwap(phase, kind = { it }) { shown ->
            when (shown) {
                PagePhase.LOADING -> {
                    AlbumSkeleton(contentPadding.listInset())
                }

                PagePhase.EMPTY -> {
                    EmptyPage(contentPadding) {
                        EmptyState(
                            title = stringResource(R.string.playlist_playlist_unavailable),
                            message = stringResource(loadError ?: R.string.playlist_playlist_couldn_t_loaded_from),
                            actionLabel = stringResource(R.string.common_try_again),
                            onAction = viewModel::refresh
                        )
                    }
                }

                PagePhase.PAGE -> {
                    TrackDetailsHost {
                        LazyColumn(
                            state = listState,
                            contentPadding = contentPadding.listInset(),
                            modifier = Modifier.fillMaxSize().glassSource(titleState.glass)
                                // The list carries the side insets; the hero inside it must not add them again.
                                .consumeWindowInsets(contentPadding.listInset())
                        ) {
                            item(key = "header", contentType = "header") {
                                PlaylistHeader(
                                    playlist = playlist,
                                    tracks = tracks,
                                    shareActions = shareActions,
                                    artworkUrl = artwork,
                                    titleState = titleState,
                                    onPlay = viewModel::playAll,
                                    onShuffle = viewModel::shuffle,
                                    onMore = { showsMore = true },
                                    sharedKey = playlistArtKey(viewModel.playlistId)
                                )
                            }

                            loadError?.let { error ->
                                item(key = "load-error", contentType = "load-error") {
                                    EmptyState(
                                        title = stringResource(R.string.collection_tracks_load_failed),
                                        message = stringResource(error),
                                        actionLabel = stringResource(R.string.error_retry),
                                        onAction = viewModel::refresh,
                                        modifier = Modifier.padding(vertical = 24.dp)
                                    )
                                }
                            }

                            shared?.takeIf { it.isBlend }?.let { state ->
                                item(key = "blend", contentType = "blend") {
                                    BlendBanner(agroId = state.agroId, onLeft = routes.onBack)
                                }
                            }

                            // A blend's own banner says who is in it; this one is still needed when its copy
                            // is behind, so an old version is never mistaken for the current one.
                            shared?.takeIf { !it.isBlend || it.syncState != SharedSyncState.SYNCED }?.let { state ->
                                item(key = "shared-status", contentType = "shared-status") {
                                    SharedPlaylistBanner(
                                        state = state,
                                        onRetry = sharedViewModel::retry,
                                        onUnfollow = sharedViewModel::unfollow.takeIf {
                                            state.localPlaylistId == null && !state.isBlend
                                        }
                                    )
                                }
                            }

                            item(key = "import-status", contentType = "import-status") {
                                PlaylistImportBanner(
                                    work = importWork,
                                    notFoundCount = tracks.count { it.source == SourceType.UNRESOLVED },
                                    onRetry = viewModel::retryImport
                                )
                            }

                            val rows = reorder.shown.filteredBy(filter)
                            if (tracks.size >= PlaylistFilterMinTracks || filter.isNotEmpty()) {
                                item(key = "filter", contentType = "filter") {
                                    PlaylistFilterField(
                                        query = filter,
                                        onQueryChange = { filter = it },
                                        noMatches = rows.isEmpty() && filter.isNotBlank()
                                    )
                                }
                            }

                            if (isReordering) {
                                item(key = "reorder", contentType = "reorder") {
                                    PlaylistReorderBar(onDone = { isReordering = false }, Modifier.animateItem())
                                }
                            }

                            playlistTrackRows(
                                rows, playlist, reorder, canMove && isReordering, importWork.isRunning,
                                viewModel, sharedViewModel, selection
                            ) { actionsFor = it }
                        }
                    }
                }
            }
        }

        CompactHeroTopBar(
            titleState = titleState,
            onBack = routes.onBack,
            title = title,
            hasPicture = artwork != null,
            onPlay = viewModel::playAll,
            heroTitleStyle = MaterialTheme.typography.pageTitle(title),
            heroTitleMaxLines = HERO_TITLE_MAX_LINES,
            topInset = contentPadding.calculateTopPadding(),
            modifier = Modifier.align(Alignment.TopStart)
        )
        TrackSelectionBar(
            selection = selection,
            addToPlaylist = addToPlaylist,
            topInset = contentPadding.calculateTopPadding(),
            modifier = Modifier.align(Alignment.TopStart),
            extraActions = playlistSelectionActions(playlist, selection, viewModel, sharedViewModel)
        )
    }
}
