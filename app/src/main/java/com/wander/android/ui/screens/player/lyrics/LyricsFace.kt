package com.wander.android.ui.screens.player.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.rememberPlaybackPosition
import com.wander.android.data.model.LyricsState
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.KeepScreenOn
import com.wander.android.ui.screens.player.LyricsOffsetViewModel
import com.wander.android.ui.screens.player.face.PlayerFace
import com.wander.android.ui.screens.player.face.PlayerFaces

/** The playing song's lyrics as one of the player's faces, following the player and moving it. */
@Composable
internal fun LyricsFace(
    faces: PlayerFaces,
    playerConnection: PlayerConnection,
    track: UnifiedTrack,
    lyrics: LyricsState,
    reading: LyricsReading,
    wordByWord: Boolean,
    modifier: Modifier = Modifier
) {
    KeepScreenOn(keepAwake = faces.face == PlayerFace.LYRICS)
    val offsetViewModel: LyricsOffsetViewModel = hiltViewModel()
    val offsets by offsetViewModel.offsets.collectAsStateWithLifecycle()
    // 25 Hz is what the light crossing a word needs to look continuous. Lit a line at a time, the
    // playhead only decides which one, and a line lasts seconds.
    val position = rememberPlaybackPosition(playerConnection, intervalMs = if (wordByWord) 40L else 200L)
    LyricsPage(
        faces = faces,
        lyrics = lyrics,
        reading = reading,
        clock = LyricsClock(
            positionMs = { position.value.positionMs },
            offsetMs = offsets[track.id] ?: 0L,
            onSeek = playerConnection::seekTo,
            onAdjustOffset = { offsetViewModel.adjust(track.id, it) }
        ),
        wordByWord = wordByWord,
        modifier = modifier
    )
}
