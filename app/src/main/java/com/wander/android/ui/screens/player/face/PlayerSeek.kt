package com.wander.android.ui.screens.player.face

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.progressOf
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.screens.player.PlayerSeekBar
import com.wander.android.ui.screens.player.TrackInset
import com.wander.android.ui.screens.player.lens.LensCalls
import com.wander.android.ui.screens.player.lens.LensSong
import com.wander.android.ui.screens.player.lens.LensedSeekBar
import com.wander.android.ui.screens.player.lens.SeekLens
import com.wander.android.ui.screens.player.lens.TrackPlace
import com.wander.android.ui.screens.player.relief.ReliefPlace
import com.wander.android.ui.screens.player.relief.ReliefSeekBar
import com.wander.android.ui.screens.player.relief.TrackSound

/** What the seek bar shows of the song, and the lens it opens into. */
internal class SeekSong(val lens: SeekLens, val sound: TrackSound, val song: LensSong)

/**
 * The seek bar: the track's own shape when the relief is on and the track is measured, the wave
 * otherwise. Either opens into the lens under a finger.
 */
@Composable
internal fun PlayerSeek(
    playerConnection: PlayerConnection,
    state: PlaybackState,
    track: UnifiedTrack,
    seek: SeekSong,
    modifier: Modifier = Modifier
) {
    val relief = seek.sound.shape?.takeIf { seek.sound.isBarRelief }
    val haptics = rememberHaptics()
    LensedSeekBar(
        lens = seek.lens,
        song = seek.song,
        shape = seek.sound.shape,
        place = if (relief != null) ReliefPlace else WavePlace,
        isSeekable = state.isSeekable && !track.isLive,
        calls = LensCalls(
            playing = { progressOf(playerConnection.currentPositionMs() ?: 0L, state.durationMs) },
            onGrab = seek.sound.onMeasure,
            onSeek = { fraction ->
                haptics.settled()
                playerConnection.seekTo((fraction * state.durationMs).toLong())
            }
        ),
        modifier = if (relief != null) modifier else modifier.outToEdges(TrackInset)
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

/** The slider's track, over the row of times. */
internal val WavePlace = TrackPlace(PaddingValues(bottom = 16.dp), inset = TrackInset)

/** Lets a slider draw its track to both edges of its place, which it keeps [inset] short of for its thumb. */
internal fun Modifier.outToEdges(inset: Dp): Modifier = layout { measurable, constraints ->
    val out = inset.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = out * 2))
    layout(placeable.width - out * 2, placeable.height) { placeable.place(-out, 0) }
}
