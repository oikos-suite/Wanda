package com.wander.android.ui.screens.social

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.core.permissions.rememberNearbyGate
import com.wander.android.ui.components.SectionOverline
import com.wander.android.ui.components.SubPageHeader
import com.wander.android.ui.components.SubPageLayout
import com.wander.android.ui.components.nestedListInset
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.components.staticPageGlow

/**
 * Handing music to the phone next to you, with no network of any kind.
 *
 * BLE says who is here and Wi-Fi Direct carries the audio once somebody has been chosen.
 */
@Composable
internal fun OffGridScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit = {},
    viewModel: OffGridViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val withNearby = rememberNearbyGate() // NOSONAR: used inside the start-sharing lambda below
    val haptics = rememberHaptics()

    DisposableEffect(Unit) { onDispose { viewModel.onScreenLeft() } }

    val listState = rememberLazyListState()
    SubPageLayout(
        insets = contentPadding,
        modifier = Modifier.fillMaxSize().staticPageGlow(),
        header = {
            SubPageHeader(
                title = stringResource(R.string.common_off_grid),
                onBack = onBack,
                lifted = listState.canScrollBackward
            )
        }
    ) { top ->
        if (!state.isSupported) {
            Box(Modifier.padding(top = top)) { UnsupportedNotice() }
            return@SubPageLayout
        }

        LazyColumn(
            state = listState,
            contentPadding = contentPadding.nestedListInset(top),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "explainer") { OffGridExplainer() }

            state.error?.let { message ->
                item(key = "error") {
                    Text(
                        text = stringResource(message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)
                    )
                }
            }

            item(key = "toggle") {
                OffGridSharingToggle(
                    isAdvertising = state.isAdvertising,
                    onStart = {
                        haptics.confirmed()
                        withNearby { viewModel.startSharing() }
                    },
                    onStop = viewModel::stop
                )
            }

            if (state.links.isNotEmpty()) {
                item(key = "links_header") { SectionOverline(stringResource(R.string.common_connected)) }
                itemsIndexed(state.links, key = { _, link -> "link-${link.deviceId}" }) { index, link ->
                    ConnectedRow(
                        link = link,
                        index = index,
                        count = state.links.size,
                        // Listening along follows whatever the linked phones play, so it rides on one row.
                        listenAlong = if (index == 0) {
                            OffGridListenAlong(
                                isFollowing = state.isFollowing,
                                nowPlaying = state.followingNowPlaying,
                                unresolvable = state.followingUnresolvable,
                                onStart = viewModel::listenAlongOffGrid,
                                onStop = viewModel::stopListenAlong
                            )
                        } else {
                            null
                        },
                        onDisconnect = viewModel::disconnect
                    )
                }
            }

            if (state.isAdvertising) {
                item(key = "peers_header") { SectionOverline(stringResource(R.string.offgrid_section_room)) }
                if (state.isSearching) {
                    item(key = "searching") { SearchingRow() }
                }
                itemsIndexed(state.peers, key = { _, peer -> peer.beacon.deviceId }) { index, peer ->
                    Box(Modifier.animateItem()) {
                        PeerRow(
                            peer = peer,
                            index = index,
                            count = state.peers.size,
                            isLinked = state.isLinkedTo(peer.beacon.deviceId),
                            isBusy = state.isConnecting,
                            onClick = { viewModel.connect(peer) }
                        )
                    }
                }
            }
        }
    }
}
