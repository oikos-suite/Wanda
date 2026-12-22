package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.AddToPlaylistController
import com.wander.android.ui.components.EmptyPage
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.nestedListInset
import com.wander.android.ui.components.newplaylist.NewPlaylistSheet
import com.wander.android.ui.components.selection.TrackSelectionState

/** What the long-press callbacks and navigation of every Library page lead to. */
internal class LibraryPageActions(
    val onOpenAlbum: (String) -> Unit,
    val onOpenArtist: (String, String?) -> Unit,
    val onOpenPlaylist: (String) -> Unit,
    val onOpenImport: () -> Unit,
    val onOpenSubscriptions: () -> Unit,
    val onTrackLongPress: (UnifiedTrack) -> Unit,
    val onAlbumLongPress: (UnifiedAlbum) -> Unit,
    /** Shared by the track pages; see [selectsTracks]. */
    val selection: TrackSelectionState
)

/** One page of the Library pager: the content of [tab], through the chips on in it ([filters]). */
@Composable
internal fun LibraryPage(
    tab: LibraryTab,
    filters: Set<LibraryFilter>,
    contentPadding: PaddingValues,
    viewModel: LibraryViewModel,
    browse: LibraryBrowseViewModel,
    addToPlaylist: AddToPlaylistController,
    actions: LibraryPageActions
) {
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    when (tab) {
        LibraryTab.ALBUMS -> AlbumsContent(LibraryFilter.OFFLINE in filters, contentPadding, viewModel, browse, actions)
        LibraryTab.PLAYLISTS ->
            PlaylistsContent(LibraryFilter.SHARED in filters, contentPadding, viewModel, browse, addToPlaylist, actions)
        LibraryTab.PODCASTS ->
            LibraryPodcastsPage(
                contentPadding,
                filters,
                viewModel::toggleLike,
                onLongPress = actions.onTrackLongPress,
                onOpenSubscriptions = actions.onOpenSubscriptions
            )
        LibraryTab.TRACKS ->
            AllTracksPage(
                filters, isSyncing, contentPadding, viewModel, browse, actions.onTrackLongPress, actions.selection
            )
        LibraryTab.ARTISTS -> if (LibraryFilter.FOLLOWED in filters) {
            FollowedArtistsPage(contentPadding, actions.onOpenArtist) { count ->
                LibraryListHeader(tab, count, browse, sortable = false)
            }
        } else {
            LibraryArtistsPage(contentPadding, browse, actions.onOpenArtist)
        }
        LibraryTab.GENRES ->
            LibraryGenresPage(contentPadding, viewModel, browse, isSyncing, actions.onTrackLongPress, actions.selection)
    }
}

/** The Albums section under its count and order, as a list or a grid per its chosen view. */
@Composable
private fun AlbumsContent(
    offline: Boolean,
    contentPadding: PaddingValues,
    viewModel: LibraryViewModel,
    browse: LibraryBrowseViewModel,
    actions: LibraryPageActions
) {
    val albums by browse.albums.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize()) {
        LibraryListHeader(
            tab = LibraryTab.ALBUMS,
            count = pluralStringResource(R.plurals.library_count_albums, albums.size, albums.size),
            browse = browse
        )
        if (offline && albums.isEmpty()) {
            EmptyPage(contentPadding.nestedListInset()) {
                EmptyState(
                    title = R.string.library_albums_offline_empty_title,
                    message = R.string.library_albums_offline_empty_message
                )
            }
        } else {
            Albums(albums, contentPadding, viewModel, browse, actions)
        }
    }
}

@Composable
private fun Albums(
    albums: List<UnifiedAlbum>,
    contentPadding: PaddingValues,
    viewModel: LibraryViewModel,
    browse: LibraryBrowseViewModel,
    actions: LibraryPageActions
) {
    val recentAlbums by browse.recentAlbums.collectAsStateWithLifecycle()
    val albumsError by viewModel.albumsError.collectAsStateWithLifecycle()
    val sorts by browse.sorts.collectAsStateWithLifecycle()
    val views by browse.views.collectAsStateWithLifecycle()
    val tab = LibraryTab.ALBUMS
    val sort = sorts[tab]
    // The grid owns the empty state, list or not: "no albums yet" reads the same either way.
    if (albums.isNotEmpty() && (views[tab] ?: tab.defaultView) == LibraryView.LIST) {
        AlbumList(
            albums = albums,
            contentPadding = contentPadding,
            onOpenAlbum = actions.onOpenAlbum,
            onAlbumLongPress = actions.onAlbumLongPress,
            letterFor = albumLetter(sort),
            order = sort
        )
    } else {
        AlbumGrid(
            albums = albums,
            recentAlbums = recentAlbums,
            contentPadding = contentPadding,
            onOpenAlbum = actions.onOpenAlbum,
            onAlbumLongPress = actions.onAlbumLongPress,
            loadError = albumsError,
            onRetry = viewModel::refresh,
            letterFor = albumLetter(sort),
            order = sort
        )
    }
}

/**
 * The Playlists section: its count and Add button over the playlists from the source picked on
 * the filter row, or the ones friends shared while [shared] is on.
 */
@Composable
private fun PlaylistsContent(
    shared: Boolean,
    contentPadding: PaddingValues,
    viewModel: LibraryViewModel,
    browse: LibraryBrowseViewModel,
    addToPlaylist: AddToPlaylistController,
    actions: LibraryPageActions
) {
    val all by viewModel.playlists.collectAsStateWithLifecycle()
    val chosen by browse.sourceFilter.collectAsStateWithLifecycle()
    val scope = if (shared) PlaylistScope.SHARED else PlaylistScope.YOURS
    val playlists = remember(all, chosen) {
        if (chosen.isEmpty()) all else all.filter { it.source in chosen }
    }
    var naming by remember { mutableStateOf(false) }
    if (naming) {
        NewPlaylistSheet(
            onCreated = { id ->
                viewModel.refreshPlaylists()
                actions.onOpenPlaylist(id)
            },
            onDismiss = { naming = false },
            plainSource = viewModel.newPlaylistSource
        )
    }
    Column(modifier = Modifier.fillMaxSize()) {
        PlaylistToolbar(
            count = pluralStringResource(R.plurals.library_count_playlists, playlists.size, playlists.size)
                .takeIf { !shared && playlists.isNotEmpty() },
            canCreate = viewModel.canCreatePlaylists,
            onNewPlaylist = { naming = true },
            onOpenImport = actions.onOpenImport
        )
        PlaylistList(
            playlists, contentPadding, viewModel, addToPlaylist, actions.onOpenPlaylist, actions.onOpenImport,
            scope = scope,
            onNewPlaylist = { naming = true },
            onShowShared = { browse.toggleFilter(LibraryTab.PLAYLISTS, LibraryFilter.SHARED) }
        )
    }
}

/** The tabs whose rows can be selected; the sheet offers Select only there. */
internal val LibraryTab.selectsTracks: Boolean
    get() = this == LibraryTab.TRACKS || this == LibraryTab.GENRES
