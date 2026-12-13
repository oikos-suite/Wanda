package com.wander.android.ui.screens.importer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.importer.ImportProgress
import com.wander.android.ui.components.backMorph
import com.wander.android.ui.components.rememberLastLive
import com.wander.android.ui.components.rememberPredictiveBack
import com.wander.android.ui.components.staticPageGlow

/**
 * Step 1 picks a platform, step 2 gets a playlist (a share link for every platform; YouTube alone
 * also offers browsing the account this app already has), step 3 picks tracks, step 4 imports.
 *
 * Spotify, Deezer and Apple Music have no sign-in here: step 2 explains how to make a playlist
 * public and takes its link. The link is all that is needed.
 */
private enum class ImporterStage(val step: Int, val labelRes: Int) {
    PLATFORM(1, R.string.importer_step_platform_label),
    ACCESS(2, R.string.importer_step_connect_label),
    CHECKLIST(3, R.string.importer_step_tracks_label),
    PROGRESS(4, R.string.importer_step_import_label)
}

@Composable
fun PlaylistImportScreen(
    onBack: () -> Unit,
    onOpenPlaylist: (String) -> Unit = {},
    onOpenYouTubeLogin: () -> Unit = {},
    viewModel: PlaylistImportViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val isYouTubeLoggedIn by viewModel.isYouTubeLoggedIn.collectAsStateWithLifecycle()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.recheckSessions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val currentStage = when {
        progress !is ImportProgress.Idle -> ImporterStage.PROGRESS
        state.loadedPlaylist != null -> ImporterStage.CHECKLIST
        state.platform == null -> ImporterStage.PLATFORM
        else -> ImporterStage.ACCESS
    }

    val handleBack: () -> Unit = {
        when {
            progress is ImportProgress.Success || progress is ImportProgress.Failed -> viewModel.reset()
            state.loadedPlaylist != null -> viewModel.clearLoadedPlaylist()
            state.platform != null -> viewModel.backToPlatformPicker()
            else -> onBack()
        }
    }

    // Predictive: the step shrinks into a card under the finger and, once committed, slides out
    // from that card. The first step has no handler, so the screen's own back takes over there.
    // [swipedFrom] marks the step a swipe took away, so only that one leaves as a card; a step
    // left by the toolbar's arrow leaves on the plain slide.
    var swipedFrom by remember { mutableStateOf<ImporterStage?>(null) }
    val back = rememberPredictiveBack(enabled = currentStage != ImporterStage.PLATFORM) {
        swipedFrom = currentStage
        handleBack()
    }
    LaunchedEffect(currentStage) {
        val from = swipedFrom
        if (from != null && currentStage.step >= from.step) swipedFrom = null
    }

    // A step on its way out keeps what it showed, rather than going blank as the state clears.
    val shownPlaylist = rememberLastLive(state.loadedPlaylist, live = state.loadedPlaylist != null)
    val shownPlatform = rememberLastLive(state.platform, live = state.platform != null)

    Scaffold(
        topBar = {
            ImportStepHeader(
                step = currentStage.step,
                stepCount = ImporterStage.entries.size,
                label = currentStage.labelRes,
                onBack = handleBack
            )
        },
        containerColor = Color.Transparent,
        // The insets go on the whole screen, header included, since the header no longer pads for them.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.staticPageGlow().safeDrawingPadding()
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                targetState = currentStage,
                transitionSpec = {
                    if (targetState.step >= initialState.step) {
                        (slideInHorizontally(spatial) { it / 3 } + fadeIn(effects)) togetherWith
                            (slideOutHorizontally(spatial) { -it / 3 } + fadeOut(effects))
                    } else {
                        (slideInHorizontally(spatial) { -it / 3 } + fadeIn(effects)) togetherWith
                            (slideOutHorizontally(spatial) { it / 3 } + fadeOut(effects))
                    }
                },
                label = "importerStage"
            ) { stage ->
                val morphed = stage == swipedFrom || (stage == currentStage && back.swiping)
                Box(
                    if (morphed) {
                        Modifier.fillMaxSize().backMorph(back).background(MaterialTheme.colorScheme.background)
                    } else {
                        Modifier.fillMaxSize()
                    }
                ) {
                    when (stage) {
                        ImporterStage.PROGRESS -> ImportProgressStage(
                            progress = progress,
                            onOpenPlaylist = onOpenPlaylist,
                            onReset = viewModel::reset
                        )

                        ImporterStage.CHECKLIST -> shownPlaylist?.let { playlist ->
                            ImportTrackSelector(
                                playlist = playlist,
                                selectedIndices = state.selectedIndices,
                                onToggleTrack = viewModel::toggleTrack,
                                onSelectAll = viewModel::selectAll,
                                onDeselectAll = viewModel::deselectAll,
                                onConfirmImport = { customTitle -> viewModel.startImport(customTitle) },
                                onCancel = viewModel::clearLoadedPlaylist,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        ImporterStage.PLATFORM -> PlatformPickerStep(
                            onSelect = viewModel::selectPlatform,
                            modifier = Modifier.fillMaxSize()
                        )

                        ImporterStage.ACCESS -> shownPlatform?.let { platform ->
                            AccessStep(
                                platform = platform,
                                state = state,
                                isYouTubeLoggedIn = isYouTubeLoggedIn,
                                actions = AccessStepActions(
                                    onSelectPlaylist = { viewModel.loadPlaylist(it.url, it.name, it.coverUrl) },
                                    onRefreshYouTube = viewModel::checkYouTubePlaylists,
                                    onSwitchToDirectLink = viewModel::switchToDirectLink,
                                    onOpenYouTubeLogin = onOpenYouTubeLogin,
                                    onInputChange = viewModel::setManualInput,
                                    onLoadPlaylist = { viewModel.loadPlaylist(state.manualInput) }
                                ),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            if (state.isLoadingPlaylist && state.loadedPlaylist == null && progress is ImportProgress.Idle) {
                ImportLoadingOverlay()
            }
        }
    }
}
