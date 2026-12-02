package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.ScrollToTopOnReselect
import com.wander.android.ui.components.nestedListInset
import com.wander.android.ui.screens.artist.RelatedArtistCard

/**
 * Artists with Followed on: every artist this account follows, as round portraits, under the
 * [header] the other lists have, handed how many there are once they are known.
 */
@Composable
internal fun FollowedArtistsPage(
    contentPadding: PaddingValues,
    onOpenArtist: (String, String?) -> Unit,
    viewModel: FollowedArtistsViewModel = hiltViewModel(),
    header: @Composable (count: String?) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Each time the page is composed: coming back from an artist page after a follow lands here.
    LaunchedEffect(Unit) { viewModel.refresh() }

    Column(modifier = Modifier.fillMaxSize()) {
        val loaded = (state as? FollowedArtistsState.Loaded)?.artists
        header(loaded?.let { pluralStringResource(R.plurals.library_count_artists, it.size, it.size) })
        FollowedArtists(state, contentPadding, onOpenArtist, viewModel::refresh)
    }
}

@Composable
private fun FollowedArtists(
    state: FollowedArtistsState,
    contentPadding: PaddingValues,
    onOpenArtist: (String, String?) -> Unit,
    onRetry: () -> Unit
) {
    when (val current = state) {
        FollowedArtistsState.Loading -> Centered { LoadingIndicator() }
        FollowedArtistsState.NotPaired -> Centered {
            EmptyState(
                title = R.string.library_followed_not_paired_title,
                message = R.string.library_followed_not_paired_message,
                icon = Icons.Rounded.Person
            )
        }
        FollowedArtistsState.Failed -> Centered {
            EmptyState(
                title = R.string.library_followed_failed_title,
                message = R.string.library_followed_failed_message,
                icon = Icons.Rounded.Person,
                actionLabel = R.string.common_try_again,
                onAction = onRetry
            )
        }
        is FollowedArtistsState.Loaded -> if (current.artists.isEmpty()) {
            Centered {
                EmptyState(
                    title = R.string.library_followed_empty_title,
                    message = R.string.library_followed_empty_message,
                    icon = Icons.Rounded.Person
                )
            }
        } else {
            val gridState = rememberLazyGridState()
            ScrollToTopOnReselect(gridState)
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = contentPadding.nestedListInset(),
                modifier = Modifier.fillMaxSize()
            ) {
                items(current.artists, key = { "followed-${it.name}" }) { artist ->
                    Box(contentAlignment = Alignment.Center) {
                        RelatedArtistCard(
                            artist = artist,
                            onClick = { onOpenArtist(artist.name, artist.id.ifBlank { null }) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}
