package com.wander.android.ui.screens.player.relief

import androidx.lifecycle.ViewModel
import com.wander.android.core.audio.relief.PlayingTrackRelief
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.model.TrackRelief
import com.wander.android.data.repository.TrackReliefRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach

/**
 * The track relief: its switch in Settings, and the playing track's shape for the player's seek
 * bar while it is on. Off, nothing is read and nothing is measured.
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
     * [trackId]'s shape while the relief is on, null while it is off or the track is not measured
     * yet. A track still unmeasured is measured while it plays ([PlayingTrackRelief]), so the shape
     * of the song in your ears does not wait for a night sweep.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun shape(trackId: String): Flow<TrackRelief?> = enabled.flatMapLatest { on ->
        if (on) {
            repository.shape(trackId).onEach { if (it == null) playing.request(trackId) }
        } else {
            flowOf(null)
        }
    }
}
