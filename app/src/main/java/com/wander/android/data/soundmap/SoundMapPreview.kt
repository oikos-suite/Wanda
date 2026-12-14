package com.wander.android.data.soundmap

import com.wander.android.core.playback.PlayerConnection
import com.wander.android.data.model.UnifiedTrack
import javax.inject.Inject

/**
 * The sound under the finger on the sound map, played through the app's own player.
 *
 * The listener's queue is set aside at the first preview. Letting go hands it one of two endings:
 * [keep], which plays a corner of the map from where the preview is, or [cancel], which puts the
 * queue back at the same song and position (and leaves it paused if it was). Nothing plays while a
 * jam is on or this phone follows someone, where the queue is not this phone's to replace.
 */
internal class SoundMapPreview @Inject constructor(
    private val player: PlayerConnection
) {
    private var setAside: PlayerConnection.QueueSnapshot? = null
    private var wasPlaying = false
    private var previewing: String? = null

    /** Whether the map may make a sound at all. */
    val allowed: Boolean get() = !player.isInJam && !player.isFollowing

    /** Whether a preview is playing over a queue that is set aside. */
    val isPreviewing: Boolean get() = previewing != null

    /** Plays [track] from a third in, past most intros. Sets the queue aside the first time. */
    fun preview(track: UnifiedTrack) {
        if (!allowed || previewing == track.id) return
        if (previewing == null) {
            setAside = player.snapshotQueue()
            wasPlaying = player.isPlayingNow()
        }
        previewing = track.id
        player.play(listOf(track), startPositionMs = track.durationMs * SNIPPET_START_PERCENT / PERCENT)
    }

    /**
     * Plays [tracks] and keeps them as the queue. The first carries on from where its preview is,
     * when it is the one being previewed, so letting go does not restart the song.
     */
    fun keep(tracks: List<UnifiedTrack>) {
        if (!allowed || tracks.isEmpty()) return
        val position = if (previewing == tracks.first().id) player.currentPositionMs() ?: 0L else 0L
        previewing = null
        setAside = null
        player.play(tracks, startPositionMs = position)
    }

    /** Puts the listener's queue back as it was. Safe to call when nothing was previewed. */
    fun cancel() {
        if (previewing == null) return
        previewing = null
        val queue = setAside
        setAside = null
        if (queue == null) {
            player.clearQueue()
        } else {
            player.restoreQueue(queue)
            if (!wasPlaying) player.pause()
        }
    }

    private companion object {
        const val SNIPPET_START_PERCENT = 33L
        const val PERCENT = 100L
    }
}
