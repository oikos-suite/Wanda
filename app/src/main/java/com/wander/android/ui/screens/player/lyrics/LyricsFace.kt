package com.wander.android.ui.screens.player.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.data.model.LyricsState
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.KeepScreenOn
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
    LyricsPage(
        faces = faces,
        lyrics = lyrics,
        reading = reading,
        clock = rememberLyricsClock(playerConnection, track.id, wordByWord),
        wordByWord = wordByWord,
        modifier = modifier
    )
}
