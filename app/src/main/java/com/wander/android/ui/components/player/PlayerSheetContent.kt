package com.wander.android.ui.components.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.orderedIndices
import com.wander.android.core.playback.playPosition
import com.wander.android.ui.components.MiniLook
import com.wander.android.ui.components.PulledPageBack
import com.wander.android.ui.screens.player.CoverPlace
import com.wander.android.ui.screens.player.NowPlayingScreen
import com.wander.android.ui.screens.player.PlayerWays
import com.wander.android.ui.screens.player.face.PlayerFace
import com.wander.android.ui.screens.player.face.rememberPlayerFaces
import com.wander.android.ui.screens.player.lyrics.CoverLight
import com.wander.android.ui.theme.rememberCoverSeedColor

/**
 * Grows the docked strip into the full player as the sheet is dragged, and carries the one cover
 * between the strip, the top of the player and the corner it takes under the queue and the lyrics.
 */
@Composable
internal fun PlayerSheetContent(
    progress: () -> Float,
    rawProgress: () -> Float,
    expandedHeight: Dp,
    look: DockedLook,
    playback: PlaybackState,
    playerConnection: PlayerConnection,
    onExpand: () -> Unit,
    onMinimize: () -> Unit,
    onSearch: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenArtist: (String, String?) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenJam: () -> Unit,
    immersivePlayer: Boolean
) {
    val anchors = remember { PlayerArtworkAnchors() }
    val clipViewModel: VideoClipViewModel = hiltViewModel()
    val clipTrack by clipViewModel.clipTrack.collectAsStateWithLifecycle()
    // In the standard layout the full player's cover is a carousel that scrolls itself; the
    // immersive layout keeps the drag-to-skip filmstrip, and so does a playing video, which only
    // the travelling cover draws.
    val playerCarousel = !immersivePlayer && clipTrack == null

    val faces = rememberPlayerFaces()
    PulledPageBack(faces)
    val fullPlayerPresent by remember { derivedStateOf { progress() > 0f } }
    val docked by remember { derivedStateOf { progress() == 0f } }
    val playerFullyOpen by remember { derivedStateOf { progress() >= QueueGestureArmed } }
    // Keyed on the flag: it flips with Video mode, and a stale `true` hid the travelling cover —
    // and the clip on it — once open, with no carousel drawn in its place.
    val carouselTookOver by remember(playerCarousel) {
        derivedStateOf { playerCarousel && progress() >= CarouselHandoffEnd && !faces.isOut }
    }
    LaunchedEffect(docked) { if (docked) faces.reset() }

    val swipe = rememberTrackSwipeState()
    // The cover the carousel is showing while it is ahead of the player; see PlayerCoverCarousel.
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    val swipes = rememberPlayerSwipes(
        swipe,
        playback,
        playerConnection,
        isCarousel = playerCarousel,
        waitInSight = !playerCarousel
    )
    val currentArtwork = playback.shownTrack?.artworkUrl
    rememberCoverSeedColor(currentArtwork)
    swipe.rememberTrackArrival(
        trackId = playback.currentTrack?.id,
        // Play order, like the filmstrip: a queue index step says nothing about direction under shuffle.
        index = playback.playPosition,
        enabled = !docked && !carouselTookOver && !faces.isOut,
        spec = MaterialTheme.motionScheme.defaultSpatialSpec()
    )
    LaunchedEffect(playback.currentTrack?.id) { swipe.clearPending() }

    // A jam's order is voted on rather than dragged: its queue is a screen of its own.
    var lockedPull by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val lockedPullPx = with(density) { JamQueueOpenDistance.toPx() }
    val queuePullPx = with(density) { QueuePullDistance.toPx() }
    val shown = { smoothStep(progress(), PLAYER_COMING, PLAYER_THERE) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(expandedHeight)
            .onGloballyPositioned(anchors::onRootPositioned)
            .swipeUpToOpenQueue(
                enabled = playerFullyOpen,
                canStart = { !faces.isUp },
                onDrag = { dy ->
                    if (playback.orderLocked) {
                        val before = lockedPull
                        lockedPull += dy
                        if (before > -lockedPullPx && lockedPull <= -lockedPullPx) onOpenQueue()
                    } else {
                        faces.pullQueue(-dy / queuePullPx)
                    }
                },
                onRelease = { velocity ->
                    lockedPull = 0f
                    if (!playback.orderLocked) faces.releaseQueue(-velocity / queuePullPx)
                }
            )
    ) {
        PlayerSheetDockedSection(
            playback = playback,
            playerConnection = playerConnection,
            look = remember(progress, look, swipe) {
                MiniLook(
                    fold = look.fold,
                    content = { look.shown() * (1f - smoothStep(progress(), 0f, STRIP_GONE)) },
                    // The travelling cover is the same picture in the same place: it takes over at once.
                    cover = { if (progress() > 0f) 0f else look.shown() },
                    swipe = { swipe.offsetX.value }
                )
            },
            docked = docked,
            swipe = swipes.mini,
            anchors = anchors,
            onExpand = onExpand,
            onSearch = onSearch
        )

        val lights = if (fullPlayerPresent) rememberPlayerLights(currentArtwork) else null
        if (lights != null && faces.isLyricsShown) {
            val lit = Modifier.fillMaxSize().graphicsLayer { alpha = shown() * faces.lyrics.coerceIn(0f, 1f) }
            CoverLight(lights, faces, lit)
        }

        MorphingArtwork(
            url = currentArtwork,
            contentDescription = playback.shownTrack?.title,
            anchors = anchors,
            travel = remember(faces, look) { CoverTravel(progress, rawProgress, { faces.open }, look.fold) },
            swipe = swipe,
            neighbours = swipes.neighbours,
            // Stays opaque under the carousel while it fades in, then leaves in one step, so the
            // two never cross-fade into a dip. Docked, the line draws the cover itself.
            alpha = { if (carouselTookOver || progress() == 0f) 0f else 1f },
            fill = immersivePlayer,
            isPlaying = playback.isPlaying,
            // Out of composition once docked, so the clip stops there and plays while it shrinks.
            overlay = {
                VideoClipOverlay(clipTrack, fill = immersivePlayer, active = fullPlayerPresent && !faces.isUp)
            }
        )

        if (lights != null) {
            NowPlayingScreen(
                playerConnection = playerConnection,
                faces = faces,
                ground = lights.ground,
                shown = shown,
                ways = PlayerWays(
                    onOpenQueue = { if (playback.orderLocked) onOpenQueue() else faces.toggle(PlayerFace.QUEUE) },
                    onMinimize = onMinimize,
                    onOpenArtist = onOpenArtist,
                    onOpenAlbum = onOpenAlbum,
                    onOpenJam = onOpenJam
                ),
                cover = CoverPlace(
                    skipSwipe = swipes.full,
                    fillsScreen = immersivePlayer,
                    previewIndex = previewIndex,
                    slot = {
                        Box(Modifier.fillMaxSize().onGloballyPositioned(anchors::onFullPositioned)) {
                            if (playerCarousel) {
                                // Laid out in play order, so a swipe lands where a skip would.
                                val order = playback.orderedIndices
                                PlayerCoverCarousel(
                                    queue = remember(playback.queue, order) { order.map(playback.queue::get) },
                                    currentIndex = playback.playPosition,
                                    onSeekToIndex = { order.getOrNull(it)?.let(playerConnection::seekToIndex) },
                                    onPreviewIndex = { previewIndex = it?.let(order::getOrNull) },
                                    isPlaying = playback.isPlaying,
                                    isStill = faces.isOut,
                                    // Kept under the other faces, unseen, so it is there again the
                                    // moment the travelling cover is back over it.
                                    alpha = {
                                        if (faces.isOut) 0f else smoothStep(progress(), CarouselHandoffStart, 1f)
                                    }
                                )
                            }
                        }
                    }
                )
            )
        }
    }
}

/** How far open the player is when the docked strip has gone, and when its own controls start and finish arriving. */
private const val STRIP_GONE = 0.30f
private const val PLAYER_COMING = 0.20f
private const val PLAYER_THERE = 0.55f
