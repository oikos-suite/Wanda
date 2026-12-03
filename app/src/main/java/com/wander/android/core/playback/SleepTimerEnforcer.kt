package com.wander.android.core.playback

import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Carries out [SleepTimer] on the service's player.
 *
 * A countdown fades out over [FADE_MS] before pausing: stopping dead is what wakes someone who
 * had just fallen asleep. "End of item" uses Media3's own `pauseAtEndOfMediaItems`, which stops
 * exactly on the boundary rather than a poll's worth after it. "After a given track" arms the same
 * flag, but only while that track is the one playing, and gives up if the track is no longer ahead —
 * skipped past or taken out of the queue — rather than stopping somewhere it was never asked to.
 *
 * Collected with `collectLatest`, so changing or cancelling the timer abandons a fade in progress —
 * and the `finally` lifts the fade, whichever way it ended. The fade is a factor on [PlayerVolume]
 * rather than a saved-and-restored volume, so a track change mid-fade keeps its own gain.
 */
internal class SleepTimerEnforcer(
    private val player: ExoPlayer,
    private val volume: PlayerVolume,
    private val timer: SleepTimer,
    scope: CoroutineScope
) : Player.Listener {

    init {
        player.addListener(this)
        scope.launch {
            timer.state.collectLatest { state ->
                armPauseAtEnd(state)
                if (state is SleepTimerState.Countdown) countDown(state)
            }
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (reason != Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) return
        when (val state = timer.state.value) {
            SleepTimerState.EndOfItem -> timer.cancel()
            is SleepTimerState.AfterTrack -> if (player.currentMediaItem?.mediaId == state.trackId) timer.cancel()
            else -> Unit
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        armPauseAtEnd(timer.state.value)
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        armPauseAtEnd(timer.state.value)
    }

    /**
     * Whether the player stops at the end of the item now playing. For [SleepTimerState.AfterTrack]
     * that is true only on the named track, and a target that is no longer ahead cancels the timer.
     */
    private fun armPauseAtEnd(state: SleepTimerState) {
        player.pauseAtEndOfMediaItems = when (state) {
            SleepTimerState.EndOfItem -> true
            is SleepTimerState.AfterTrack -> {
                if (!isAhead(state.trackId)) {
                    timer.cancel()
                    false
                } else {
                    player.currentMediaItem?.mediaId == state.trackId
                }
            }
            else -> false
        }
    }

    /** True when [trackId] is the item playing or one still to come, in play order. */
    private fun isAhead(trackId: String): Boolean {
        val timeline = player.currentTimeline
        val first = player.currentMediaItemIndex.takeUnless { timeline.isEmpty || it == C.INDEX_UNSET }
        val playOrder = generateSequence(first) { index ->
            timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled)
                .takeUnless { it == C.INDEX_UNSET }
        }
        return playOrder.any { player.getMediaItemAt(it).mediaId == trackId }
    }

    private suspend fun countDown(state: SleepTimerState.Countdown) {
        delay((state.endsAtElapsedMs - SystemClock.elapsedRealtime() - FADE_MS).coerceAtLeast(0L))
        try {
            repeat(FADE_STEPS) { step ->
                volume.setFade(1f - (step + 1f) / FADE_STEPS)
                delay(FADE_MS / FADE_STEPS)
            }
            player.pause()
            timer.cancel()
        } finally {
            volume.setFade(1f)
        }
    }

    private companion object {
        const val FADE_MS = 3_000L
        const val FADE_STEPS = 30
    }
}
