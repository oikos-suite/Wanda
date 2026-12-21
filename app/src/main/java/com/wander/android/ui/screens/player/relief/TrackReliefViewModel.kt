package com.wander.android.ui.screens.player.relief

import androidx.lifecycle.ViewModel
import com.wander.android.core.audio.relief.PlayingTrackRelief
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.model.TrackRelief
import com.wander.android.data.repository.TrackReliefRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

/**
 * The track relief: its switch in Settings, and the playing track's shape, for the player's seek bar
 * while it is on and for the lens the bar opens into either way.
 */
@HiltViewModel
internal class TrackReliefViewModel @Inject constructor(
    secureStorage: SecureStorage,
    private val repository: TrackReliefRepository,
    private val playing: PlayingTrackRelief
) : ViewModel() {

    private val prefs = secureStorage.displayPrefs

    val enabled: StateFlow<Boolean> = prefs.isTrackReliefEnabled

    fun setEnabled(on: Boolean) = prefs.setTrackReliefEnabled(on)

    /**
     * [trackId]'s shape, null until it is measured. With the relief on, a track still unmeasured is
     * measured while it plays ([PlayingTrackRelief]), so the shape of the song in your ears does not
     * wait for a night sweep. Off, only what [measure] asks for is.
     */
    fun shape(trackId: String): Flow<TrackRelief?> = combine(enabled, repository.shape(trackId)) { on, shape ->
        if (on && shape == null) measure(trackId)
        shape
    }

    /** Asks for the shape of [trackId], the track now playing. */
    fun measure(trackId: String) = playing.request(trackId)
}
