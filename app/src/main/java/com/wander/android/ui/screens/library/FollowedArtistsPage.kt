package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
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
import com.wander.android.ui.components.ContentSwap
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.ScrollToTopOnReselect
import com.wander.android.ui.components.arrives
import com.wander.android.ui.components.nestedListInset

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
        val loaded = state as? FollowedArtistsState.Loaded
        header(loaded?.let { followedSummary(it) })
        ContentSwap(state, kind = { it.javaClass }) { shown ->
            FollowedArtists(
                state = shown,
                contentPadding = contentPadding,
                onOpenArtist = { followed ->
                    viewModel.onOpened(followed)
                    onOpenArtist(followed.artist.name, followed.artist.id.ifBlank { null })
                },
                onRetry = viewModel::refresh
            )
        }
    }
}

@Composable
private fun FollowedArtists(
    state: FollowedArtistsState,
    contentPadding: PaddingValues,
    onOpenArtist: (FollowedArtist) -> Unit,
    onRetry: () -> Unit
) {
    when (val current = state) {
        FollowedArtistsState.Loading -> LazyVerticalGrid(
            columns = GridCells.Fixed(GRID_COLUMNS),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = contentPadding.nestedListInset(),
            userScrollEnabled = false,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
        ) { items(LOADING_FACES) { FollowedArtistSkeleton() } }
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
                columns = GridCells.Fixed(GRID_COLUMNS),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = contentPadding.nestedListInset(),
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
            ) {
                itemsIndexed(
                    items = current.artists,
                    key = { _, followed -> "followed-${followed.artist.name}" }
                ) { index, followed ->
                    FollowedArtistCard(
                        followed,
                        onClick = { onOpenArtist(followed) },
                        modifier = Modifier.animateItem().arrives(index)
                    )
                }
            }
        }
    }
}

/** "12 artists followed", with " · 2 recent releases" when any are new. */
@Composable
private fun followedSummary(loaded: FollowedArtistsState.Loaded): String {
    val count = loaded.artists.size
    val followed = pluralStringResource(R.plurals.library_followed_count, count, count)
    if (loaded.fresh == 0) return followed
    return followed + " · " + pluralStringResource(R.plurals.library_followed_fresh, loaded.fresh, loaded.fresh)
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

private const val GRID_COLUMNS = 3

/** Faces drawn while the list loads: enough to fill a phone's screen. */
private const val LOADING_FACES = 12
