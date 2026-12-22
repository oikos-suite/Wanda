package com.wander.android.ui.screens.player.lens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import com.wander.android.data.model.Refrain

/** What the lens can say of a place in the song. */
internal class LensSong(
    val durationMs: Long,
    val refrains: List<Refrain>,
    /** The line sung at a moment, null between lines; null itself for a song without timed lyrics. */
    val lyricAt: ((Long) -> String?)?
)

/** Where a seek bar's own track is: [around] it within the bar's bounds, and [inset] at each end of it. */
internal class TrackPlace(val around: PaddingValues, val inset: Dp)

/** What a finger on the seek bar asks for; places are 0 to 1 along the track. */
internal class LensCalls(
    /** Where the song is now. */
    val playing: () -> Float,
    val onGrab: () -> Unit,
    val onSeek: (Float) -> Unit
)
