package com.wander.android.ui.screens.player.lyrics

import androidx.compose.runtime.Composable
import com.wander.android.data.model.LyricsSyncType

/** What the lyrics say of the song they belong to. */
internal data class LyricsSong(val title: String, val artist: String, val artworkUrl: String?)

/** Where the lyrics stand against the song, and how to move the song by them. */
internal class LyricsClock(
    val positionMs: () -> Long,
    val offsetMs: Long,
    val onSeek: (songMs: Long) -> Unit,
    val onAdjustOffset: (deltaMs: Long) -> Unit
)

/** What the bar plays and pauses, and how it shows where the song is. */
internal class LyricsTransport(
    val isPlaying: Boolean,
    val isBuffering: Boolean,
    val onPlayPause: () -> Unit,
    val seekBar: @Composable () -> Unit
)

/** How the lyrics are read: following the song, and how closely. Null where there is no timing. */
internal class LyricsTiming(
    val isStatic: Boolean,
    val syncType: LyricsSyncType,
    val offsetMs: Long,
    val onStatic: (Boolean) -> Unit,
    val onAdjust: (deltaMs: Long) -> Unit
)
