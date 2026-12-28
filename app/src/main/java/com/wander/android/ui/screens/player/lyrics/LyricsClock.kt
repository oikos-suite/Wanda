package com.wander.android.ui.screens.player.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.rememberPlaybackPosition
import com.wander.android.ui.screens.player.LyricsOffsetViewModel

/** Where the lyrics stand against the song, and how to move the song by them. */
internal class LyricsClock(
    val positionMs: () -> Long,
    val offsetMs: Long,
    val onSeek: (songMs: Long) -> Unit,
    val onAdjustOffset: (deltaMs: Long) -> Unit
) {
    /** The moment the voice is at, in the lyrics' own time. */
    fun lyricTimeMs(): Long = positionMs() - offsetMs + VOICE_LEAD_MS

    private companion object {
        /** A line lights on the singer's attack rather than just after it. */
        const val VOICE_LEAD_MS = 120L
    }
}

/** The playing song's clock for its lyrics, fine enough to light them [wordByWord] or only by the line. */
@Composable
internal fun rememberLyricsClock(
    playerConnection: PlayerConnection,
    trackId: String,
    wordByWord: Boolean
): LyricsClock {
    val offsetViewModel: LyricsOffsetViewModel = hiltViewModel()
    val offsets by offsetViewModel.offsets.collectAsStateWithLifecycle()
    // 25 Hz is what the light crossing a word needs to look continuous. Lit a line at a time, the
    // playhead only decides which one, and a line lasts seconds.
    val position = rememberPlaybackPosition(playerConnection, intervalMs = if (wordByWord) 40L else 200L)
    return LyricsClock(
        positionMs = { position.value.positionMs },
        offsetMs = offsets[trackId] ?: 0L,
        onSeek = playerConnection::seekTo,
        onAdjustOffset = { offsetViewModel.adjust(trackId, it) }
    )
}
