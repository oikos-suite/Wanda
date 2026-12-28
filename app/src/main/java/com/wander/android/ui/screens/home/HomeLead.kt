package com.wander.android.ui.screens.home

import androidx.compose.runtime.Immutable
import com.wander.android.core.playback.PlaybackCoordinator
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.CatalogRepository
import com.wander.android.data.repository.HomeShelfRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

/** What Home opens on: the song in the player, or with nothing in it the last one that was. */
@Immutable
data class HomeLead(
    val track: UnifiedTrack,
    val isInPlayer: Boolean = false,
    val isPlaying: Boolean = false,
    /** How much of it is left to hear. Null while it plays, when it would be wrong a second later. */
    val leftMs: Long? = null
)

/** Keeps [lead] up to date and carries out its two buttons. */
class HomeLeadSource @Inject constructor(
    private val player: PlayerConnection,
    private val shelves: HomeShelfRepository,
    private val catalog: CatalogRepository,
    private val coordinator: PlaybackCoordinator
) {
    private val lastPlayed = MutableStateFlow<UnifiedTrack?>(null)

    val lead: Flow<HomeLead?> = combine(player.state, lastPlayed) { playback, last ->
        playback.lead() ?: last?.let { HomeLead(it) }
    }.distinctUntilChanged()

    suspend fun refresh() {
        lastPlayed.value = shelves.getRecentlyPlayed(limit = 1).firstOrNull()
    }

    private fun PlaybackState.lead(): HomeLead? {
        val track = shownTrack ?: return null
        val length = durationMs.takeIf { it > 0 } ?: track.durationMs
        val left = length - (player.currentPositionMs() ?: 0L)
        return HomeLead(
            track = track,
            isInPlayer = true,
            isPlaying = isPlaying,
            leftMs = left.takeIf { !isPlaying && !track.isLive && it > 0 }
        )
    }

    /** Goes on with what is in the player, or takes up the last song in its album. */
    suspend fun resume(lead: HomeLead) {
        if (lead.isInPlayer) {
            player.togglePlayPause()
            return
        }
        val album = album(lead.track)
        val at = album.indexOfFirst { it.id == lead.track.id }
        if (at >= 0) player.play(album, at) else coordinator.startRadio(lead.track)
    }

    /** The song's album in a random order; without one, whatever is queued. */
    suspend fun shuffle(lead: HomeLead) {
        val tracks = album(lead.track).ifEmpty { player.state.value.queue }
        if (tracks.isEmpty()) coordinator.startRadio(lead.track) else player.play(tracks.shuffled())
    }

    private suspend fun album(track: UnifiedTrack): List<UnifiedTrack> =
        track.albumId?.let { catalog.albumTracksFlow(it).first() }.orEmpty()
}
