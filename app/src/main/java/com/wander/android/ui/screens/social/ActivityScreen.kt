package com.wander.android.ui.screens.social

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.ui.components.LoadErrorState
import com.wander.android.ui.components.listInset
import com.wander.android.ui.screens.library.blend.BlendInvites
import com.wander.android.ui.screens.library.blend.BlendInvitesViewModel

/**
 * Everything that has happened lately, in one place.
 *
 * Songs shared with you, new releases and circle activity, each kind a block of grouped rows.
 */
@Composable
internal fun ActivityScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenThread: (String) -> Unit,
    onOpenCircleRecap: () -> Unit,
    onOpenProfile: (String) -> Unit = {},
    onOpenArtist: (artist: String, artistId: String?) -> Unit = { _, _ -> },
    onOpenPlaylist: (String) -> Unit = {},
    viewModel: ActivityViewModel = hiltViewModel(),
    blendInvites: BlendInvitesViewModel = hiltViewModel(),
    playback: ReleasePlaybackViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val resolving by playback.resolving.collectAsStateWithLifecycle()
    val notFound = stringResource(R.string.activity_release_not_found)
    val invites by blendInvites.invites.collectAsStateWithLifecycle()
    // Being asked into a blend is something shared with you, so it sits with the drops.
    val showInvites = invites.isNotEmpty() &&
        (state.filter == ActivityFilter.ALL || state.filter == ActivityFilter.SHARED)

    LazyColumn(
        contentPadding = contentPadding.listInset(),
        modifier = Modifier.fillMaxSize()
            // The list carries the side insets; the hero inside it must not add them again.
            .consumeWindowInsets(contentPadding.listInset())
    ) {
        item(key = "hero") {
            ActivityHero(
                unread = state.unread,
                onBack = onBack,
                onOpenCircleRecap = onOpenCircleRecap
            )
        }

        item(key = "filters") {
            ConnectedToggleGroup(
                options = ActivityFilter.entries,
                selected = state.filter,
                label = { stringResource(it.label) },
                onSelect = viewModel::setFilter,
                uncheckedContainer = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
            )
        }

        state.error?.let { error ->
            item(key = "error") {
                LoadErrorState(
                    message = error,
                    onRetry = viewModel::refresh,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        val visible = state.visible
        if (visible.isEmpty() && !state.loading && !showInvites && state.error == null) {
            item(key = "empty") {
                ActivityEmptyState(
                    filter = state.filter,
                    releasesUnsupported = state.releasesUnsupported
                )
            }
        }

        activitySections(
            visible = visible,
            showInvites = showInvites,
            resolving = resolving,
            invites = {
                BlendInvites(
                    onJoined = onOpenPlaylist,
                    viewModel = blendInvites,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            },
            onOpenThread = onOpenThread,
            onOpenProfile = onOpenProfile,
            onOpenArtist = onOpenArtist,
            onPlayRelease = { release -> playback.play(release, notFound.format(release.title ?: release.album)) }
        )
    }
}
