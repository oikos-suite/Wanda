package com.wander.android.ui.screens.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.playback.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The song the appearance preview draws: the one the player shows, or none. */
@Immutable
internal data class PreviewTrack(
    val title: String,
    val artist: String,
    val album: String?,
    val artworkUrl: String?
)

/** Feeds the appearance preview the player's current song, and nothing else of its state. */
@HiltViewModel
class AppearancePreviewViewModel @Inject constructor(playerConnection: PlayerConnection) : ViewModel() {
    internal val track: StateFlow<PreviewTrack?> = playerConnection.state
        .map { state -> state.shownTrack?.let { PreviewTrack(it.title, it.artist, it.album, it.artworkUrl) } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
