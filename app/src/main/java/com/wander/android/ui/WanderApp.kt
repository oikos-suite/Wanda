package com.wander.android.ui

import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.ui.agro.AgroSessionViewModel
import com.wander.android.ui.bar.BarNeeds
import com.wander.android.ui.bar.rememberBarMotion
import com.wander.android.ui.components.BackdropBlurController
import com.wander.android.ui.components.LocalBackBlurEnabled
import com.wander.android.ui.components.LocalBackdropBlur
import com.wander.android.ui.components.LocalDownloadMarks
import com.wander.android.ui.components.LocalHomeServer
import com.wander.android.ui.components.LocalIsPageCovered
import com.wander.android.ui.components.LocalMenuCoverTint
import com.wander.android.ui.components.LocalOfflinePlayback
import com.wander.android.ui.components.LocalSounding
import com.wander.android.ui.components.SharedArtworkLayout
import com.wander.android.ui.components.Sounding
import com.wander.android.ui.components.TrackDownloadViewModel
import com.wander.android.ui.components.attachedBarOf
import com.wander.android.ui.components.backdropBlur
import com.wander.android.ui.components.easingBackground
import com.wander.android.ui.components.height
import com.wander.android.ui.components.player.PlayerSheet
import com.wander.android.ui.components.player.PlayerSheetContent
import com.wander.android.ui.components.player.rememberPlayerSheetState
import com.wander.android.ui.components.shellGlassSource
import com.wander.android.ui.navigation.LocalTabReselection
import com.wander.android.ui.navigation.Routes
import com.wander.android.ui.navigation.TabReselection
import com.wander.android.ui.navigation.TopLevelDestination
import com.wander.android.ui.navigation.clearsTouchOrigin
import com.wander.android.ui.navigation.rememberPageMotion
import com.wander.android.ui.navigation.wanderNavGraph
import com.wander.android.ui.screens.social.JamViewModel
import com.wander.android.ui.screens.social.ListenersViewModel
import com.wander.android.ui.screens.social.SocialViewModel
import com.wander.android.ui.theme.CoverGroundTheme
import com.wander.android.ui.theme.CoverTintedTheme
import com.wander.android.ui.theme.LocalDarkTheme
import com.wander.android.ui.theme.rememberCoverSeedColor
import com.wander.android.ui.theme.within
import kotlinx.coroutines.launch

/**
 * The app shell: a bottom bar, the nav graph, and a player sheet overlaying both.
 */
@Composable
fun WanderApp(
    playerConnection: PlayerConnection,
    viewModel: WanderAppViewModel = hiltViewModel()
) {
    val setupDone by viewModel.hasCompletedSetup.collectAsStateWithLifecycle()
    WanderAppLaunchGate(viewModel = viewModel, setupDone = setupDone)

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    ShellRouteEffects(navController, viewModel, currentRoute)

    val playbackState = playerConnection.state.collectAsStateWithLifecycle()
    val playback = playbackState.value
    val showChrome = remember(currentRoute) { Routes.showsChrome(currentRoute) }
    val isImmersivePlayer by viewModel.isImmersivePlayer.collectAsStateWithLifecycle()
    val isTyping by viewModel.isSearchFocused.collectAsStateWithLifecycle()
    val hasTrack by remember { derivedStateOf { playbackState.value.currentTrack != null } }
    val sounding = remember(playbackState) { Sounding(playbackState) }
    val isPlayingHere by remember { derivedStateOf { playbackState.value.isPlaying } }

    val scope = rememberCoroutineScope()
    val sheetState = rememberPlayerSheetState()
    val isPageCovered = remember(sheetState) { { sheetState.progress >= HALF_OPEN } }
    val socialViewModel: SocialViewModel = hiltViewModel()
    val listenAlongSession = socialViewModel.state.collectAsStateWithLifecycle().value.session

    val snackbarHostState = remember { SnackbarHostState() }
    val dismissal = rememberMiniPlayerDismissal(playerConnection, playbackState, snackbarHostState)
    val showsMiniPlayer = hasTrack && !dismissal.isDismissed
    val jamViewModel: JamViewModel = hiltViewModel()
    val jamState by jamViewModel.state.collectAsStateWithLifecycle()
    val listenersViewModel: ListenersViewModel = hiltViewModel()
    val listeners by listenersViewModel.listeners.collectAsStateWithLifecycle()
    val attachedBar = attachedBarOf(jamState.jam, listenAlongSession, listeners)
    AppEvents(
        viewModel = viewModel,
        playerConnection = playerConnection,
        snackbarHostState = snackbarHostState
    )

    // Agro live session updates, held only while the app is on screen.
    val agroViewModel: AgroSessionViewModel = hiltViewModel()

    val motionScheme = MaterialTheme.motionScheme
    val pageMotion = rememberPageMotion()
    val dockAway = rememberDockScrollAway(currentRoute, viewModel.isSearchFocused)
    val barNeeds = BarNeeds(
        hasChrome = showChrome,
        hasDock = Routes.showsDock(currentRoute),
        isDockAway = dockAway.hidden,
        hasMusic = showsMiniPlayer,
        isTyping = isTyping
    )
    val bar = rememberBarMotion(barNeeds)
    // On a spring like the bar itself, so that a page's foot does not jump ahead of it.
    val barRoom = animateDpAsState(
        targetValue = barNeeds.covers(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
        animationSpec = motionScheme.defaultSpatialSpec<Dp>().within(Dp.VisibilityThreshold),
        label = "barRoom"
    )
    // What floats over the pages stands on the bar as it is, and follows it over the keyboard.
    val aboveBar = remember(bar) { ShellPadding(PaddingValues(0.dp)) { bar.covered + OverBar } }
    // A wide window trades the dock's buttons for a rail at the start edge; see `rememberUseNavRail`.
    val useRail = rememberUseNavRail() && showChrome
    var railWidth by remember { mutableStateOf(0.dp) }
    val railInset = if (useRail) railWidth else 0.dp

    val offlinePlayback by viewModel.offlinePlayback.collectAsStateWithLifecycle()
    val homeServer by viewModel.homeServer.collectAsStateWithLifecycle()
    val downloadMarks by hiltViewModel<TrackDownloadViewModel>().marks.collectAsStateWithLifecycle()
    val isCoverArtThemeEnabled by viewModel.isCoverArtThemeEnabled.collectAsStateWithLifecycle()
    val isAmoledBlack by viewModel.isAmoledBlack.collectAsStateWithLifecycle()
    val isBackBlurEnabled by viewModel.isBackBlurEnabled.collectAsStateWithLifecycle()
    val backdropBlur = remember { BackdropBlurController() }
    val tabReselection = remember { TabReselection() }
    TrackTabOwner(navController, tabReselection)
    val shellCoverSeed = if (isCoverArtThemeEnabled) rememberCoverSeedColor(playback.shownTrack?.artworkUrl) else null

    CoverTintedTheme(
        seedColor = shellCoverSeed,
        base = MaterialTheme.colorScheme,
        dark = LocalDarkTheme.current,
        amoled = isAmoledBlack,
        followsCovers = isCoverArtThemeEnabled
    ) {
        CompositionLocalProvider(
            LocalOfflinePlayback provides offlinePlayback,
            LocalHomeServer provides homeServer,
            LocalSounding provides sounding,
            LocalIsPageCovered provides isPageCovered,
            LocalDownloadMarks provides downloadMarks,
            LocalBackBlurEnabled provides isBackBlurEnabled,
            LocalBackdropBlur provides backdropBlur,
            LocalTabReselection provides tabReselection,
            LocalMenuCoverTint provides isCoverArtThemeEnabled
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // A touch outside every destination (dock, rail, player) comes from none.
                    .clearsTouchOrigin()
                    .backdropBlur(isBackBlurEnabled) { backdropBlur.amount() }
            ) {
                Scaffold(
                    // Drawn by the modifier instead, which eases it into a new cover's colour.
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    contentWindowInsets = shellContentInsets(),
                    modifier = Modifier.shellGlassSource().backdropBlur(isBackBlurEnabled) {
                        val back = sheetState.predictiveBackProgress
                        val covered = sheetState.progress
                        when {
                            covered >= 1f && back == 0f -> 0f
                            else -> covered * (1f - back)
                        }
                    }.easingBackground(MaterialTheme.colorScheme.background)
                ) { padding ->
                    val barHeight = if (showChrome && attachedBar != null) attachedBar.height else 0.dp
                    val contentPadding = remember(padding, barHeight, railInset, barRoom) {
                        ShellPadding(padding, railInset) { barRoom.value + barHeight + OverBar }
                    }
                    SharedArtworkLayout(Modifier.fillMaxSize().nestedScroll(dockAway.connection)) {
                        NavHost(
                            navController = navController,
                            startDestination = if (setupDone) {
                                TopLevelDestination.HOME.route
                            } else {
                                Routes.WELCOME
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            wanderNavGraph(
                                navController = navController,
                                motion = pageMotion,
                                playerConnection = playerConnection,
                                contentPadding = contentPadding,
                                onCollapsePlayer = { scope.launch { sheetState.collapse() } }
                            )
                        }
                    }
                }

                if (useRail) {
                    ShellNavRail(navController, currentRoute, bottomClearance = aboveBar) { railWidth = it }
                }

                WanderAppBar(navController, viewModel, currentRoute, railInset, bar, sheetState)

                CoverGroundTheme {
                    PlayerSheet(
                        sheetState = sheetState,
                        bar = bar,
                        isVisible = showsMiniPlayer && showChrome,
                        dockedDismiss = dismissal.gesture
                    ) { progress, rawProgress, expandedHeight ->
                        PlayerSheetContent(
                            progress = progress,
                            rawProgress = rawProgress,
                            expandedHeight = expandedHeight,
                            bar = bar,
                            playback = playback,
                            playerConnection = playerConnection,
                            onExpand = { scope.launch { sheetState.expand() } },
                            onMinimize = { scope.launch { sheetState.collapse() } },
                            onOpenQueue = {
                                scope.launch { sheetState.collapse() }
                                navController.navigate(Routes.QUEUE)
                            },
                            onOpenArtist = { artist, artistId ->
                                scope.launch { sheetState.collapse() }
                                navController.navigate(Routes.artist(artist, artistId))
                            },
                            onOpenAlbum = { albumId ->
                                scope.launch { sheetState.collapse() }
                                navController.navigate(Routes.album(albumId))
                            },
                            onOpenJam = {
                                scope.launch { sheetState.collapse() }
                                navController.navigate(Routes.JAM)
                            },
                            immersivePlayer = isImmersivePlayer
                        )
                    }
                }

                WanderAppOverlays(
                    viewModels = ShellViewModels(
                        viewModel,
                        agroViewModel,
                        socialViewModel,
                        jamViewModel,
                        listenersViewModel
                    ),
                    navController = navController,
                    sheetState = sheetState,
                    snackbarHostState = snackbarHostState,
                    shell = ShellOverlayState(
                        showChrome = showChrome,
                        isPlayingHere = isPlayingHere,
                        aboveDock = aboveBar,
                        attachedBar = attachedBar
                    )
                )
            }
        }
    }
}

/** Between the bar and what stands over it, its shadow included. */
private val OverBar = 8.dp

private const val HALF_OPEN = 0.5f
