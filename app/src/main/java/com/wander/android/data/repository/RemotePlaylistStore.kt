package com.wander.android.data.repository

import com.wander.android.core.database.dao.PlaylistEditDao
import com.wander.android.core.database.dao.RemotePlaylistDao
import com.wander.android.core.database.dao.TrackDao
import com.wander.android.core.database.dao.getTracksByIdsChunked
import com.wander.android.core.database.entity.RemotePlaylistEntity
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedPlaylist
import com.wander.android.data.model.UnifiedTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/**
 * Room's copy of each backend's playlists: the listing as last refreshed, and each playlist's
 * tracks as last opened. The library reads the listing from here, so a Navidrome or YouTube Music
 * playlist is still there — and still opens — with the server out of reach.
 */
internal class RemotePlaylistStore(
    private val dao: RemotePlaylistDao,
    private val trackDao: TrackDao,
    private val edits: PlaylistEditDao
) {
    /** Every stored backend playlist, in the order each backend listed them. */
    fun observe(): Flow<List<UnifiedPlaylist>> = dao.observeAll()
        .map { rows -> rows.map(RemotePlaylistEntity::toUnifiedPlaylist) }
        .flowOn(Dispatchers.Default)

    /** [source]'s list as it just answered: what it no longer lists is forgotten. */
    suspend fun replace(source: SourceType, playlists: List<UnifiedPlaylist>) {
        dao.replaceSource(
            source,
            playlists.filter { it.source == source }.distinctBy { it.id }
                .mapIndexed { index, playlist -> RemotePlaylistEntity.from(playlist, index, trackIds = null) }
        )
    }

    /**
     * Stores the tracks [playlistId] was just opened with, which must already be in `tracks`, and
     * answers them with the edits still owed to its backend on top ([PlaylistEditOutbox]): opened
     * online before those were sent, it would otherwise show them undone.
     */
    suspend fun rememberTracks(playlistId: String, tracks: List<UnifiedTrack>): List<UnifiedTrack> {
        val owed = edits.pendingFor(playlistId)
        val edited = if (owed.isEmpty()) tracks else inOrder(PlaylistEditOverlay.applyAll(tracks.map { it.id }, owed))
        dao.setTracks(playlistId, edited.joinToString(",") { it.id }, edited.size)
        return edited
    }

    suspend fun playlist(playlistId: String): UnifiedPlaylist? = dao.getById(playlistId)?.toUnifiedPlaylist()

    /** The tracks [playlistId] last opened with, or null when it never was opened here. */
    suspend fun tracks(playlistId: String): List<UnifiedTrack>? {
        val ids = dao.getById(playlistId)?.storedTrackIds() ?: return null
        return inOrder(ids)
    }

    private suspend fun inOrder(ids: List<String>): List<UnifiedTrack> {
        val byId = trackDao.getTracksByIdsChunked(ids).associateBy { it.id }
        return ids.mapNotNull { byId[it]?.let(TrackEntity::toUnifiedTrack) }
    }

    companion object {
        /** Sources whose playlists live in Room already, in tables of their own. */
        val ROOM_NATIVE = setOf(SourceType.LOCAL, SourceType.AGRO)
    }
}
