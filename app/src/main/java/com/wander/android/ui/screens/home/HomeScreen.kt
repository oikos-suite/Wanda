package com.wander.android.ui.screens.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.artistIdFor
import com.wander.android.ui.agro.AgroSessionViewModel
import com.wander.android.ui.components.AddToPlaylistHost
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.LitStatusBar
import com.wander.android.ui.components.LocalIsPageCovered
import com.wander.android.ui.components.PictureShade
import com.wander.android.ui.components.ScrollToTopOnReselect
import com.wander.android.ui.components.SessionSheet
import com.wander.android.ui.components.TrackActionsSheet
import com.wander.android.ui.screens.home.bridge.HomeBridge
import com.wander.android.ui.screens.home.customize.HomeEditorAddSheet
import com.wander.android.ui.screens.home.customize.HomeEditorSettingsSheet
import com.wander.android.ui.screens.home.customize.rememberHomeEditor
import com.wander.android.ui.theme.CoverPageTheme

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    onOpenArtist: (String, String?) -> Unit,
    onOpenAlbum: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val lead by viewModel.lead.collectAsStateWithLifecycle()
    CoverPageTheme(lead?.track?.artworkUrl) {
        HomePage(lead, contentPadding, onOpenSettings, onOpenArtist, onOpenAlbum, viewModel)
    }
}

@Composable
private fun HomePage(
    lead: HomeLead?,
    contentPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    onOpenArtist: (String, String?) -> Unit,
    onOpenAlbum: (String) -> Unit,
    viewModel: HomeViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // The other devices' session, shown at the top of Home the way Spotify keeps "listening on…"
    // in reach. Independent of the one-shot resume card, so it is available whenever you look.
    val agroViewModel: AgroSessionViewModel = hiltViewModel()
    val session by agroViewModel.latestSession.collectAsStateWithLifecycle()
    val agroDevices by agroViewModel.devices.collectAsStateWithLifecycle()
    val sessionArtwork by agroViewModel.sessionArtwork.collectAsStateWithLifecycle()
    val isResuming by agroViewModel.isResuming.collectAsStateWithLifecycle()
    var showSessionSheet by rememberSaveable { mutableStateOf(false) }

    val sessionDevice = remember(session, agroDevices) {
        session?.let { handoff -> agroDevices.firstOrNull { it.deviceId == handoff.deviceId } }
    }
    // The device's own online state decides this, not the session's `isPlaying` flag: that flag is
    // whatever the sender last wrote, so a client that exited mid-track left it saying "playing"
    // forever. `isPlaying` only stands in when the sending device is not in the list at all.
    val sessionIsLive = sessionDevice?.isOnline
        ?: (session?.isPlaying == true)

    // The session can disappear while the sheet is open — it was resumed here, or the other device
    // stopped — and a sheet describing nothing should not stay up.
    if (showSessionSheet && session == null) showSessionSheet = false

    session?.let { handoff ->
        if (showSessionSheet) {
            SessionSheet(
                handoff = handoff,
                deviceName = sessionDevice?.petname ?: stringResource(R.string.handoff_unnamed_device),
                isLive = sessionIsLive,
                isResuming = isResuming,
                artworkUrl = sessionArtwork,
                onResume = {
                    agroViewModel.resume(handoff)
                    showSessionSheet = false
                },
                onDismiss = { showSessionSheet = false }
            )
        }
    }

    val listState = rememberLazyListState()
    ScrollToTopOnReselect(listState)
    val editor = rememberHomeEditor(state, viewModel, listState)
    HomeEditorSettingsSheet(editor, state, viewModel)
    HomeEditorAddSheet(editor, state, viewModel)

    // The same long-press menu Library and Search use, so a track offers the same actions
    // wherever it is shown. Held here rather than per shelf: only one can be open at a time.
    var actionsFor by remember { mutableStateOf<UnifiedTrack?>(null) }

    val addToPlaylist = AddToPlaylistHost()

    actionsFor?.let { track ->
        TrackActionsSheet(
            track = track,
            isLiked = track.isLiked,
            onPlayNext = { viewModel.playNext(track) },
            onAddToQueue = { viewModel.addToQueue(track) },
            onStartRadio = { viewModel.startRadio(track) },
            onToggleLike = { viewModel.toggleLike(track) },
            onRemove = null,
            onOpenArtist = track.artist
                .takeIf { it.isNotBlank() }
                ?.let { { name -> onOpenArtist(name, track.artistIdFor(name)) } },
            onDismiss = { actionsFor = null },
            onShare = if (viewModel.canShare(track)) {
                { viewModel.share(track) }
            } else {
                null
            },
            onAddToPlaylist = if (addToPlaylist.canAdd(track)) {
                { addToPlaylist.open(track) }
            } else {
                null
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            state.isLoading -> LoadingIndicator(modifier = Modifier.align(Alignment.Center))

            // No music anywhere, under any filter — there is nothing for the header or the source
            // chips to do, so the whole screen is the "go connect something" message.
            state.isGloballyEmpty -> EmptyState(
                title = R.string.home_nothing_play_yet,
                message = R.string.home_connect_navidrome_youtube_music_settings,
                actionLabel = R.string.social_open_settings,
                onAction = onOpenSettings,
                modifier = Modifier.align(Alignment.Center)
            )

            // Long-pressing a track opens its menu; carrying it on to another track instead makes
            // a bridge between the two, and the menu gives way to the carried cover.
            else -> HomeBridge(onLift = { actionsFor = null }) {
                HomeFeed(
                    state = state,
                    viewModel = viewModel,
                    editor = editor,
                    listState = listState,
                    contentPadding = contentPadding,
                    lead = lead,
                    hero = HomeHeroActions(
                        onResume = { lead?.let(viewModel::resumeLead) },
                        onShuffle = { lead?.let(viewModel::shuffleLead) },
                        onOpenAlbum = onOpenAlbum
                    ),
                    top = HomeTopActions(
                        sources = state.sources,
                        source = state.selectedSource,
                        onSource = viewModel::selectSource,
                        onCustomize = viewModel.layoutActions::start,
                        onOpenSessions = { showSessionSheet = true }.takeIf { session != null },
                        onOpenSettings = onOpenSettings
                    ),
                    onLongPress = { actionsFor = it }
                )
            }
        }
        HomePictureTop(listState, hasPicture = lead?.track?.artworkUrl != null && !state.editing, contentPadding)
    }
}

/** The shade over the top of the cover and the white icons on it, for as long as the cover is there. */
@Composable
private fun HomePictureTop(listState: LazyListState, hasPicture: Boolean, contentPadding: PaddingValues) {
    val isCovered = LocalIsPageCovered.current
    val reach = with(LocalDensity.current) { PictureReach.roundToPx() }
    val isOverPicture = remember(listState, hasPicture, reach) {
        { hasPicture && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < reach }
    }
    val lit = remember(isOverPicture, isCovered) { { if (isOverPicture() && !isCovered()) 1f else 0f } }
    LitStatusBar(hasPicture, lit)
    if (hasPicture) PictureShade(isOverPicture, contentPadding.calculateTopPadding() + ShadeReach)
}

/** How far Home scrolls before the foot of the cover is what lies under the status bar. */
private val PictureReach = 220.dp

/** How far under the status bar the shade goes: past the buttons. */
private val ShadeReach = 64.dp
