package com.wander.android.data.replay

import android.os.SystemClock
import androidx.compose.runtime.Immutable
import com.wander.android.core.database.dao.ReplayHistoryDao
import com.wander.android.core.database.dao.TrackDao
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.data.model.UnifiedTrack
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The song under the current card, for the "now playing" pill. */
@Immutable
data class ReplaySong(val title: String, val artist: String)

/**
 * Music under the story, played through the app's own player.
 *
 * The listener's queue is set aside when the story starts and put back, at the same song and
 * position, when it ends; if nothing was playing before, nothing plays after. Only songs the
 * library can play are heard: a song Agro knows from another device and this phone cannot find
 * leaves the card silent rather than playing something else in its place.
 *
 * Nothing plays while a jam is on, where the queue is not this phone's to replace.
 */
internal class ReplaySoundtrack @Inject constructor(
    private val player: PlayerConnection,
    private val replayDao: ReplayHistoryDao,
    private val trackDao: TrackDao
) {
    private val _playing = MutableStateFlow<ReplaySong?>(null)

    /** What is playing for the story now; null when the card is silent or the sound is off. */
    val playing: StateFlow<ReplaySong?> = _playing.asStateFlow()

    private val _muted = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = _muted.asStateFlow()

    private var setAside: PlayerConnection.QueueSnapshot? = null
    private var wasPlaying = false
    private var started = false
    private var cued: ReplaySong? = null
    private var startedAt = 0L

    private val allowed: Boolean get() = !player.isInJam && !player.isFollowing

    /**
     * Plays [song] from its middle, or falls silent when it is null or cannot be found.
     *
     * A card lasts a few seconds, and a new song on every one was a string of eight-second clips
     * nobody could listen to. So a song keeps playing under the next cards until it has had
     * [MIN_LISTEN_MS], unless the new card is about a song of its own ([featured]): that one is
     * worth cutting in for.
     */
    suspend fun cue(song: ReplaySong?, featured: Boolean = false) {
        if (song != null && song == cued) return
        if (song != null && !featured && stillListening()) return
        val track = song?.takeIf { !_muted.value && allowed }?.let { find(it.title, it.artist) }
        if (track == null) silence() else play(track, cue = song)
    }

    /** Plays a library track of [genre]; for the genres card, where a tap asks for it. */
    suspend fun cueGenre(genre: String) {
        val id = if (allowed) replayDao.trackOfGenre(genre) else null
        val track = id?.let { trackDao.getTrackById(it) }?.toUnifiedTrack() ?: return
        _muted.value = false
        play(track, cue = null)
    }

    fun toggleMute() {
        _muted.value = !_muted.value
        if (_muted.value) silence()
    }

    /** Puts the listener's queue back as it was. Safe to call twice. */
    fun end() {
        if (!started) return
        started = false
        _playing.value = null
        cued = null
        val queue = setAside
        if (queue == null) {
            player.clearQueue()
        } else {
            player.restoreQueue(queue)
            if (!wasPlaying) player.pause()
        }
        setAside = null
    }

    private suspend fun find(title: String, artist: String): UnifiedTrack? =
        replayDao.playableTrack(title, artist)?.let { trackDao.getTrackById(it) }?.toUnifiedTrack()

    /** [cue] is the song as the card named it, so the next card naming it does not restart it. */
    private fun play(track: UnifiedTrack, cue: ReplaySong?) {
        start()
        cued = cue
        player.play(listOf(track), startPositionMs = track.durationMs * SNIPPET_START_PERCENT / PERCENT)
        startedAt = SystemClock.elapsedRealtime()
        _playing.value = ReplaySong(track.title, track.artist)
    }

    /** A song is playing and has not had its time yet. */
    private fun stillListening(): Boolean =
        _playing.value != null && SystemClock.elapsedRealtime() - startedAt < MIN_LISTEN_MS

    private fun start() {
        if (started) return
        started = true
        setAside = player.snapshotQueue()
        wasPlaying = player.isPlayingNow()
    }

    private fun silence() {
        if (_playing.value != null) player.pause()
        _playing.value = null
        cued = null
    }

    private companion object {
        /** Snippets start a third of the way in, past most intros. */
        const val SNIPPET_START_PERCENT = 33L
        const val PERCENT = 100L

        /** How long a song plays before a card that is not about a song may replace it. */
        const val MIN_LISTEN_MS = 30_000L
    }
}
