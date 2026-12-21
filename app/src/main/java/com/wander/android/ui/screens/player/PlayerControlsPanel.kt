package com.wander.android.ui.screens.player

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.indexInPlayOrder
import com.wander.android.core.playback.orderedIndices
import com.wander.android.core.playback.playPosition
import com.wander.android.core.playback.progressOf
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.components.sheetGlow
import com.wander.android.ui.screens.player.lens.LensCalls
import com.wander.android.ui.screens.player.lens.LensSong
import com.wander.android.ui.screens.player.lens.LensedSeekBar
import com.wander.android.ui.screens.player.lens.SeekLens
import com.wander.android.ui.screens.player.lens.TrackPlace
import com.wander.android.ui.screens.player.lens.clearsFor
import com.wander.android.ui.screens.player.relief.ReliefPlace
import com.wander.android.ui.screens.player.relief.ReliefSeekBar
import com.wander.android.ui.screens.player.relief.TrackSound

/**
 * The panel that holds everything you touch, overlapping the foot of the cover on its large rounded
 * top corners: title and like, the wavy seek bar, the transport group, and the next-up row, with
 * the cover's colour glowing softly at its top edge.
 *
 * [translucent] is the immersive layout's version, where the cover runs on behind the panel and
 * shows through it; otherwise the panel is the solid surface the cover ends on.
 */
@Composable
internal fun PlayerControlsPanel(
    translucent: Boolean,
    playerConnection: PlayerConnection,
    viewModel: NowPlayingViewModel,
    state: PlaybackState,
    track: UnifiedTrack,
    previewIndex: Int?,
    isLiked: Boolean,
    lens: SeekLens,
    sound: TrackSound,
    song: LensSong,
    onOpenArtist: ((String, String?) -> Unit)?,
    onOpenAlbum: ((String) -> Unit)?,
    onOpenQueue: () -> Unit,
    contentAlpha: () -> Float,
    modifier: Modifier = Modifier
) {
    val surface = MaterialTheme.colorScheme.surfaceContainer
    var panelHeight by remember { mutableIntStateOf(0) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { panelHeight = it.height }
            .keepTouchesOffCover()
            // Before the background, so the panel's surface fades in with its contents while the
            // sheet opens rather than standing solid over the cover that is still travelling.
            .graphicsLayer { alpha = contentAlpha() }
            // The long-press menu's glow: the cover's colour, soft at the panel's top edge.
            .sheetGlow(
                container = if (translucent) surface.copy(alpha = TRANSLUCENT_ALPHA) else surface,
                glow = MaterialTheme.colorScheme.primary,
                shape = PanelShape,
                // Drops away under the lens, which stays where the bar was.
                top = { lens.open * panelHeight }
            )
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 16.dp)
    ) {
        val previewTrack = previewIndex?.let { state.queue.getOrNull(it) }
        PlayerTitleBlock(
            // The heart below still acts on [track]: shownTrack is a radio's song, for display only.
            shown = previewTrack ?: state.shownTrack ?: track,
            // Where it sits in play order, not its queue index: the covers are laid out in play
            // order, and under shuffle the two disagree, so the text slid in from the wrong side.
            shownPosition = if (previewTrack != null) {
                state.orderedIndices.indexOf(previewIndex)
            } else {
                state.playPosition
            },
            current = track,
            // A station's own name in the artist line is not an artist; an announced song's is.
            artistLinked = previewTrack?.let { !it.isLive } ?: (!track.isLive || state.liveNowPlaying?.artist != null),
            isLiked = isLiked,
            onToggleLike = viewModel::toggleLike,
            onOpenArtist = onOpenArtist,
            onOpenAlbum = onOpenAlbum,
            modifier = Modifier.clearsFor(lens, TitleDrop)
        )

        PanelSeekBar(playerConnection, state, track, lens, sound, song, Modifier.padding(top = 18.dp))

        PlayerControls(
            state = state,
            connection = playerConnection,
            modifier = Modifier.padding(top = 16.dp).clearsFor(lens, ControlsDrop)
        )

        UpNextBar(
            // Play order, not index order: under shuffle this has to be the track a skip lands on.
            next = state.indexInPlayOrder(1)?.let(state.queue::getOrNull),
            isRadioMode = state.isRadioMode,
            onOpenQueue = onOpenQueue,
            modifier = Modifier.padding(top = 20.dp).clearsFor(lens, NextDrop)
        )
    }
}

/**
 * The seek bar: the track's own shape when the relief is on and the track is measured, the wave
 * otherwise. Either opens into the lens under a finger.
 */
@Composable
private fun PanelSeekBar(
    playerConnection: PlayerConnection,
    state: PlaybackState,
    track: UnifiedTrack,
    lens: SeekLens,
    sound: TrackSound,
    song: LensSong,
    modifier: Modifier
) {
    val relief = sound.shape?.takeIf { sound.isBarRelief }
    val haptics = rememberHaptics()
    LensedSeekBar(
        lens = lens,
        song = song,
        shape = sound.shape,
        place = if (relief != null) ReliefPlace else WavePlace,
        isSeekable = state.isSeekable && !track.isLive,
        calls = LensCalls(
            playing = { progressOf(playerConnection.currentPositionMs() ?: 0L, state.durationMs) },
            onGrab = sound.onMeasure,
            onSeek = { fraction ->
                haptics.settled()
                playerConnection.seekTo((fraction * state.durationMs).toLong())
            }
        ),
        modifier = modifier
    ) {
        if (relief != null) {
            ReliefSeekBar(
                relief = relief,
                playerConnection = playerConnection,
                durationMs = state.durationMs,
                onSeek = playerConnection::seekTo,
                isSeekable = state.isSeekable
            )
        } else {
            PlayerSeekBar(
                playerConnection = playerConnection,
                durationMs = state.durationMs,
                onSeek = playerConnection::seekTo,
                isLive = track.isLive,
                isPlaying = state.isPlaying,
                isSeekable = state.isSeekable
            )
        }
    }
}

/**
 * Makes the panel the thing a touch on it lands on, without consuming anything.
 *
 * The cover is a sibling *under* the panel — it runs on behind it by [PanelOverlap], and all the
 * way down in the immersive layout — and Compose hands a touch to the topmost sibling that has
 * pointer input. Without one here, a tap on the panel's blank space fell through to the cover and
 * toggled the lyrics. Nothing is consumed, so the sheet's own drags above this still see it all.
 */
private fun Modifier.keepTouchesOffCover(): Modifier = pointerInput(Unit) {
    awaitEachGesture { awaitFirstDown(requireUnconsumed = false) }
}

/** How far the panel rides up over the foot of the cover — its own top corner radius. */
internal val PanelOverlap = 36.dp

internal val PanelShape = RoundedCornerShape(topStart = PanelOverlap, topEnd = PanelOverlap)

/** Enough of the cover through it to read as the same screen, not so much the title gets lost. */
private const val TRANSLUCENT_ALPHA = 0.82f

/** How far each part of the panel goes as it clears out of the lens's way. */
internal val TitleDrop = 40.dp
internal val ControlsDrop = 170.dp
internal val NextDrop = 120.dp

/** The slider's track, over the row of times. */
internal val WavePlace = TrackPlace(PaddingValues(bottom = 16.dp), inset = TrackInset)
