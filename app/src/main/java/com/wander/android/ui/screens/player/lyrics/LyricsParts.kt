package com.wander.android.ui.screens.player.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wander.android.data.model.LyricsState

/** Where the lyrics stand against the song, and how to move the song by them. */
internal class LyricsClock(
    val positionMs: () -> Long,
    val offsetMs: Long,
    val onSeek: (songMs: Long) -> Unit,
    val onAdjustOffset: (deltaMs: Long) -> Unit
)

/** How the reader wants this song's words. */
@Stable
internal class LyricsReading {
    /** As a sheet to read at one's own pace, though they could follow the song. */
    var isStatic by mutableStateOf(false)

    /** The controls for that and for the timing are out. */
    var isTuning by mutableStateOf(false)
}

@Composable
internal fun rememberLyricsReading(lyrics: LyricsState): LyricsReading = remember(lyrics) { LyricsReading() }
