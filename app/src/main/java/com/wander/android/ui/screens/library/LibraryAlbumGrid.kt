package com.wander.android.ui.screens.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.LibrarySort
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.ui.components.EmptyPage
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.FastScroller
import com.wander.android.ui.components.PageInset
import com.wander.android.ui.components.ScrollToTopOnReselect
import com.wander.android.ui.components.SkeletonCard
import com.wander.android.ui.components.albumArtKey
import com.wander.android.ui.components.fastScrollLetter
import com.wander.android.ui.components.nestedListInset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private const val ALBUMS_PAGE_SIZE = 24
private const val PAGE_PREFETCH_DISTANCE = 4
private const val WINDOW_WAIT_MS = 500L

@Composable
internal fun AlbumGrid(
    albums: List<UnifiedAlbum>,
    contentPadding: PaddingValues,
    onOpenAlbum: (String) -> Unit,
    onAlbumLongPress: (UnifiedAlbum) -> Unit = {},
    @StringRes loadError: Int? = null,
    onRetry: () -> Unit = {},
    letterFor: ((UnifiedAlbum) -> String?)? = null,
    /** What [letterFor] was made from, so the rail re-reads the albums when the order changes. */
    order: Any? = null
) {
    if (albums.isEmpty()) {
        EmptyPage(contentPadding.nestedListInset()) {
            EmptyState(
                title = R.string.library_no_albums_yet,
                message = loadError ?: R.string.library_albums_appear_once_connected_source,
                actionLabel = loadError?.let { R.string.error_retry },
                onAction = onRetry.takeIf { loadError != null }
            )
        }
        return
    }

    var albumPageSize by remember(albums) { mutableIntStateOf(ALBUMS_PAGE_SIZE) }
    val visibleAlbums = remember(albums, albumPageSize) { albums.take(albumPageSize) }
    val hasMoreAlbums = visibleAlbums.size < albums.size
    val gridState = rememberLazyGridState()
    ScrollToTopOnReselect(gridState)
    // Paging is driven by where the grid has actually been scrolled to, not by an item composing.
    // Keying an effect inside the item lambda on the page size it mutates chains straight through
    // the whole list on the first frame, which is not pagination at all.
    LaunchedEffect(gridState, albums) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { lastVisible ->
                if (lastVisible >= albumPageSize - PAGE_PREFETCH_DISTANCE) {
                    albumPageSize = (albumPageSize + ALBUMS_PAGE_SIZE).coerceAtMost(albums.size)
                }
            }
    }

    val starts = rememberLetterStarts(albums, order, letterFor)
    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = MinCell),
            contentPadding = contentPadding.nestedListInset(),
            modifier = Modifier
                .fillMaxSize()
                // With each card's own room around it, the covers line up with the page's title.
                .padding(horizontal = PageInset - AlbumCardRoom)
        ) {
            itemsIndexed(visibleAlbums, key = { _, album -> album.id }) { index, album ->
                AlbumCard(
                    album = album,
                    index = index,
                    onClick = { onOpenAlbum(album.id) },
                    onLongClick = { onAlbumLongPress(album) },
                    sharedKey = albumArtKey(album.id),
                    modifier = Modifier.animateItem()
                )
            }
            if (hasMoreAlbums) {
                items(count = 4, key = { "skeleton_album_$it" }) {
                    SkeletonCard()
                }
            }
        }
        val firstAlbum = { gridState.firstVisibleItemIndex }
        val jumpTo: suspend (Int) -> Unit = { index ->
            // The grid only holds the window scrolled through so far; widen it to the target
            // first, and wait for those tiles to be in the grid before jumping to one of them.
            if (index >= albumPageSize) {
                albumPageSize = (index + ALBUMS_PAGE_SIZE).coerceAtMost(albums.size)
                withTimeoutOrNull(WINDOW_WAIT_MS) {
                    snapshotFlow { gridState.layoutInfo.totalItemsCount }.first { it > index }
                }
            }
            gridState.scrollToItem(index)
        }
        val edge = Modifier
            .align(Alignment.TopEnd)
            .padding(contentPadding.nestedListInset())
            .padding(vertical = 8.dp)
        // An alphabetical order gets the A–Z rail; any other has no letters, only the thumb.
        if (starts != null) {
            LetterRail(
                starts = starts,
                letterAt = { albums.getOrNull(firstAlbum())?.let { railLetter(letterFor?.invoke(it)) } },
                onJump = jumpTo,
                isScrollInProgress = { gridState.isScrollInProgress },
                modifier = edge
            )
        } else {
            FastScroller(
                totalItems = albums.size,
                firstVisibleItem = firstAlbum,
                isScrollInProgress = { gridState.isScrollInProgress },
                onJumpTo = jumpTo,
                modifier = edge
            )
        }
    }
}

/** The letter an album is filed under in [sort], or null for an order that is not alphabetical. */
internal fun albumLetter(sort: LibrarySort?): ((UnifiedAlbum) -> String?)? = when (sort) {
    LibrarySort.TITLE -> { album -> fastScrollLetter(album.title) }
    LibrarySort.ARTIST -> { album -> fastScrollLetter(album.artist) }
    else -> null
}

/** Two covers across even on a 320 dp phone. */
private val MinCell = 144.dp
