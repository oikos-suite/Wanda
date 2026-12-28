package com.wander.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.wander.android.core.playback.PlaybackState

/** The song that is on, for the lists it stands in to mark. */
@Stable
internal class Sounding(private val playback: State<PlaybackState>) {
    fun isOn(trackId: String): Boolean = playback.value.currentTrack?.id == trackId
    val isPlaying: Boolean get() = playback.value.isPlaying
}

/** Null where nothing plays: a preview, or a window of its own. */
internal val LocalSounding = staticCompositionLocalOf<Sounding?> { null }

/** Whether the track [id] is the song that is on. Only the rows it changes for compose again. */
@Composable
internal fun isSounding(id: String): Boolean {
    val sounding = LocalSounding.current ?: return false
    val isOn by remember(sounding, id) { derivedStateOf { sounding.isOn(id) } }
    return isOn
}
