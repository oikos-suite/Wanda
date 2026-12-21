package com.wander.android.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.wander.android.R
import com.wander.android.core.permissions.rememberLocalNetworkGate
import com.wander.android.ui.agro.AgroSessionViewModel
import com.wander.android.ui.components.AttachedBar
import com.wander.android.ui.components.JamBar
import com.wander.android.ui.components.ListenAlongBar
import com.wander.android.ui.components.ListenersBar
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.PlayerAttachedBarSlot
import com.wander.android.ui.components.QueueFlight
import com.wander.android.ui.components.SyncOfferSheet
import com.wander.android.ui.components.WandaNoticeHost
import com.wander.android.ui.components.player.PlayerSheetState
import com.wander.android.ui.components.player.PlayerSheetValue
import com.wander.android.ui.navigation.Routes
import com.wander.android.ui.navigation.navigateSettled
import com.wander.android.ui.screens.settings.SettingsCategory
import com.wander.android.ui.screens.social.IncognitoOutcome
import com.wander.android.ui.screens.social.JamViewModel
import com.wander.android.ui.screens.social.ListenersViewModel
import com.wander.android.ui.screens.social.SocialViewModel
import kotlinx.coroutines.launch

/** The view models the shell overlays read from. */
internal class ShellViewModels(
    val app: WanderAppViewModel,
    val agro: AgroSessionViewModel,
    val social: SocialViewModel,
    val jam: JamViewModel,
    val listeners: ListenersViewModel
)

/** What the shell knows about the current screen and session that decides which overlays show. */
internal class ShellOverlayState(
    val showChrome: Boolean,
    val isPlayingHere: Boolean,
    val dockBottom: Dp,
    /** The card riding on top of the mini-player, if any — see [attachedBarOf]. */
    val attachedBar: AttachedBar?
)

/**
 * Overlays and floating controls anchored to the app shell: the radio/mood FAB, bottom offers,
 * sync sheets, the bar attached to the mini-player, and snackbar host.
 */
@Composable
internal fun BoxScope.WanderAppOverlays(
    viewModels: ShellViewModels,
    navController: NavHostController,
    sheetState: PlayerSheetState,
    snackbarHostState: SnackbarHostState,
    shell: ShellOverlayState
) {
    val viewModel = viewModels.app
    val agroViewModel = viewModels.agro
    val socialViewModel = viewModels.social
    val jamViewModel = viewModels.jam
    val showChrome = shell.showChrome
    val isPlayingHere = shell.isPlayingHere
    val dockBottom = shell.dockBottom
    val listenersViewModel = viewModels.listeners
    // Both bottom-anchored cards belong to the browsing surface, not to the player: floating
    // them over a full-screen Now Playing reads as a stray dialog.
    val sheetCollapsed = sheetState.targetValue == PlayerSheetValue.COLLAPSED
    // The shell's glass blurs the screens, so over an open player a notice would show the page
    // hidden behind it: it stays solid until the player is fully docked again.
    val overScreens by remember(sheetState) { derivedStateOf { sheetState.progress == 0f } }

    val syncOffer by viewModel.syncOffer.collectAsStateWithLifecycle()
    val syncCovers by viewModel.syncCovers.collectAsStateWithLifecycle()
    val acceptSyncWithLocalNetwork = rememberLocalNetworkGate(viewModel::acceptSyncOffer)
    val syncDetailsOpen by viewModel.syncDetailsOpen.collectAsStateWithLifecycle()
    val fetchProgress by viewModel.fetchProgress.collectAsStateWithLifecycle()
    val offerRoute by viewModel.offerRoute.collectAsStateWithLifecycle()
    val isFetchingSync by viewModel.isFetchingSync.collectAsStateWithLifecycle()

    val replayOffer by viewModel.replayOffer.collectAsStateWithLifecycle()
    val incomingHandoff by agroViewModel.incomingHandoff.collectAsStateWithLifecycle()
    val isResuming by agroViewModel.isResuming.collectAsStateWithLifecycle()
    val agroDevices by agroViewModel.devices.collectAsStateWithLifecycle()
    val sessionArtwork by agroViewModel.sessionArtwork.collectAsStateWithLifecycle()
    val agroError by agroViewModel.error.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    androidx.lifecycle.compose.LifecycleStartEffect(agroViewModel) {
        if (!isPlayingHere) agroViewModel.allowReoffer()
        viewModel.refreshSyncOffer()
        viewModel.refreshShareSettings()
        val job = scope.launch {
            agroViewModel.observeLiveUpdates(onLibraryChanged = viewModel::refreshSyncOffer)
        }
        onStopOrDispose { job.cancel() }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(agroError) {
        val message = agroError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message.resolve(context), withDismissAction = true)
        agroViewModel.clearError()
    }

    BottomOffers(
        syncOffer = if (showChrome && sheetCollapsed) syncOffer else emptyList(),
        isFetchingSync = isFetchingSync,
        onAcceptSync = acceptSyncWithLocalNetwork,
        onOpenSyncDetails = viewModel::openSyncDetails,
        syncCovers = syncCovers,
        fetchProgress = fetchProgress,
        offerRoute = offerRoute,
        onDismissSync = viewModel::dismissSyncOffer,
        handoff = incomingHandoff?.takeIf { !isPlayingHere && showChrome && sheetCollapsed },
        replayYear = replayOffer.takeIf { showChrome && sheetCollapsed },
        onOpenReplay = { year ->
            viewModel.retireReplayOffer()
            navController.navigateSettled(Routes.replay(year))
        },
        onDismissReplay = viewModel::dismissReplayOffer,
        onNeverShowReplay = viewModel::retireReplayOffer,
        agroDevices = agroDevices,
        isResuming = isResuming,
        sessionArtwork = sessionArtwork,
        onResume = agroViewModel::resume,
        onDismissHandoff = agroViewModel::dismiss,
        dockBottom = dockBottom
    )

    if (syncDetailsOpen) {
        SyncOfferSheet(
            tracks = syncOffer,
            isFetching = isFetchingSync,
            progress = fetchProgress,
            route = fetchProgress.route ?: offerRoute,
            onAccept = acceptSyncWithLocalNetwork,
            onDismiss = viewModel::closeSyncDetails
        )
    }

    val incognitoDone = androidx.compose.ui.res.stringResource(R.string.together_went_incognito)
    androidx.compose.runtime.LaunchedEffect(listenersViewModel, context) {
        listenersViewModel.outcomes.collect { outcome ->
            val message = when (outcome) {
                IncognitoOutcome.Done -> incognitoDone
                is IncognitoOutcome.Failed -> outcome.reason.resolve(context)
            }
            snackbarHostState.showSnackbar(message, withDismissAction = true)
        }
    }

    androidx.compose.runtime.LaunchedEffect(viewModel, context) {
        viewModel.launchMessages.collect { message ->
            snackbarHostState.showSnackbar(context.getString(message), withDismissAction = true)
        }
    }

    PlayerAttachedBarSlot(
        bar = shell.attachedBar,
        showChrome = showChrome,
        sheetState = sheetState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = dockBottom)
    ) { bar ->
        when (bar) {
            is AttachedBar.InJam -> JamBar(
                jam = bar.jam,
                onOpenJam = { navController.navigate(Routes.JAM) },
                onLeave = jamViewModel::leave
            )
            is AttachedBar.Following -> ListenAlongBar(
                session = bar.session,
                onLeave = socialViewModel::stopListenAlong
            )
            is AttachedBar.Followed -> ListenersBar(
                listeners = bar.listeners,
                onGoIncognito = listenersViewModel::goIncognito,
                onOpenPrivacy = {
                    navController.navigateSettled(Routes.settingsCategory(SettingsCategory.PRIVACY.name))
                }
            )
        }
    }

    // A track a menu just queued: its cover drops into the mini player.
    QueueFlight()

    WandaNoticeHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding(),
        glass = LocalGlass.current.takeIf { overScreens }
    )
}
