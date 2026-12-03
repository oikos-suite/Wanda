package com.wander.android.ui.screens.queue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.playback.PlaybackCoordinator
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.SleepTimer
import com.wander.android.core.playback.SleepTimerState
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.MusicRepository
import com.wander.android.data.repository.ShareRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class QueueViewModel @Inject constructor(
    private val playerConnection: PlayerConnection,
    private val playbackCoordinator: PlaybackCoordinator,
    private val musicRepository: MusicRepository,
    private val shareRepository: ShareRepository,
    private val sleepTimer: SleepTimer
) : ViewModel() {

    val sleepTimerState = sleepTimer.state

    /**
     * The stop line on the queue's timeline: stop after [track], or, with null, take the line back
     * down to the end of the queue. Taking it down clears only a timer the line set — a countdown
     * started from the player is not a point on the queue, and dragging the line did not touch it.
     */
    fun setStopLine(track: UnifiedTrack?) {
        when {
            track != null -> sleepTimer.stopAfter(track.id, track.title)
            sleepTimer.state.value is SleepTimerState.AfterTrack -> sleepTimer.cancel()
        }
    }

    fun playNext(track: UnifiedTrack) {
        playerConnection.playNext(listOf(track))
    }

    fun addToQueue(track: UnifiedTrack) {
        playerConnection.addToQueue(listOf(track))
    }

    fun startRadio(track: UnifiedTrack) {
        viewModelScope.launch { playbackCoordinator.startRadio(track) }
    }

    fun toggleLike(track: UnifiedTrack) {
        viewModelScope.launch { musicRepository.toggleLike(track) }
    }

    fun canShare(track: UnifiedTrack): Boolean = shareRepository.canShare(track)

    fun share(track: UnifiedTrack) {
        viewModelScope.launch { shareRepository.share(track) }
    }

    fun removeFromQueue(index: Int) {
        playerConnection.removeFromQueue(index)
    }

    fun insertInQueue(index: Int, track: UnifiedTrack) {
        playerConnection.insertInQueue(index, track)
    }

    fun moveInQueue(from: Int, to: Int) {
        playerConnection.moveInQueue(from, to)
    }
}
