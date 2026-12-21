package com.wander.android.ui.screens.player.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.rememberPlaybackPosition
import com.wander.android.data.model.LyricsState
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.KeepScreenOn
import com.wander.android.ui.screens.player.LyricsOffsetViewModel
import com.wander.android.ui.screens.player.PlayerSeekBar
import com.wander.android.ui.theme.CoverLights

/** The playing song's lyrics, following the player and moving it. */
@Composable
internal fun PlayerLyrics(
    opening: LyricsOpening,
    playerConnection: PlayerConnection,
    state: PlaybackState,
    track: UnifiedTrack,
    lyrics: LyricsState,
    wordByWord: Boolean,
    lights: CoverLights,
    modifier: Modifier = Modifier
) {
    KeepScreenOn(keepAwake = opening.isUp)
    val offsetViewModel: LyricsOffsetViewModel = hiltViewModel()
    val offsets by offsetViewModel.offsets.collectAsStateWithLifecycle()
    // 25 Hz is what the light crossing a word needs to look continuous. Lit a line at a time, the
    // playhead only decides which one, and a line lasts seconds.
    val position = rememberPlaybackPosition(playerConnection, intervalMs = if (wordByWord) 40L else 200L)
    val shown = state.shownTrack ?: track
    LyricsStage(
        opening = opening,
        song = LyricsSong(shown.title, shown.artist, shown.artworkUrl),
        lyrics = lyrics,
        lights = lights,
        clock = LyricsClock(
            positionMs = { position.value.positionMs },
            offsetMs = offsets[track.id] ?: 0L,
            onSeek = playerConnection::seekTo,
            onAdjustOffset = { offsetViewModel.adjust(track.id, it) }
        ),
        transport = LyricsTransport(
            isPlaying = state.isPlaying,
            isBuffering = state.isBuffering,
            onPlayPause = playerConnection::togglePlayPause
        ) {
            PlayerSeekBar(
                playerConnection = playerConnection,
                durationMs = state.durationMs,
                onSeek = playerConnection::seekTo,
                isLive = track.isLive,
                isPlaying = state.isPlaying,
                isSeekable = state.isSeekable,
                // One short row rather than a two-line block: the words keep the room.
                inlineLabels = true,
                showScrubTooltip = false
            )
        },
        wordByWord = wordByWord,
        modifier = modifier
    )
}
