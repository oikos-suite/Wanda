package com.wander.android.data.repository

import androidx.annotation.StringRes
import com.wander.android.R
import com.wander.android.core.database.dao.RemotePlaylistDao
import com.wander.android.core.database.entity.PendingPlaylistEditEntity
import com.wander.android.data.model.UnifiedPlaylist
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The edits a backend's playlist (Navidrome, YouTube Music, Deezer) takes, each handed to
 * [PlaylistEditOutbox]: applied in Room at once, sent now or once the backend is back.
 *
 * Each answers whether the backend took it now. When it did not, the user is told the change is
 * saved and will follow, rather than that it failed: it has not, it is only waiting.
 */
@Singleton
class ServerPlaylistEdits @Inject constructor(
    private val outbox: PlaylistEditOutbox,
    private val copies: RemotePlaylistDao,
    private val outcomes: PlaylistPublicationRepository
) {
    suspend fun add(playlist: UnifiedPlaylist, trackIds: List<String>): Boolean = submit(
        playlist,
        edit(playlist, PendingPlaylistEditEntity.ADD).copy(trackIds = trackIds.joinToString(",")),
        sent = R.string.playlist_added_to
    )

    suspend fun remove(playlist: UnifiedPlaylist, index: Int): Boolean = submit(
        playlist,
        edit(playlist, PendingPlaylistEditEntity.REMOVE).copy(trackIds = entryAt(playlist, index), fromIndex = index)
    )

    suspend fun move(playlist: UnifiedPlaylist, from: Int, to: Int): Boolean = submit(
        playlist,
        edit(playlist, PendingPlaylistEditEntity.MOVE)
            .copy(trackIds = entryAt(playlist, from), fromIndex = from, toIndex = to)
    )

    suspend fun details(playlist: UnifiedPlaylist, name: String, comment: String?): Boolean = submit(
        playlist.copy(name = name),
        edit(playlist, PendingPlaylistEditEntity.DETAILS).copy(name = name, comment = comment)
    )

    /** Said by the caller either way: the playlist is gone from the library now. */
    suspend fun delete(playlist: UnifiedPlaylist): Boolean =
        outbox.submit(edit(playlist, PendingPlaylistEditEntity.DELETE))

    private suspend fun submit(
        playlist: UnifiedPlaylist,
        edit: PendingPlaylistEditEntity,
        @StringRes sent: Int? = null
    ): Boolean {
        val now = outbox.submit(edit)
        when {
            !now -> outcomes.report(R.string.playlist_edit_queued, playlist.name)
            sent != null -> outcomes.report(sent, playlist.name)
        }
        return now
    }

    private fun edit(playlist: UnifiedPlaylist, kind: String) =
        PendingPlaylistEditEntity(playlistId = playlist.id, kind = kind, queuedAt = System.currentTimeMillis())

    /** The id of the entry at [index], as Room holds the playlist, which is the list the screen shows. */
    private suspend fun entryAt(playlist: UnifiedPlaylist, index: Int): String? =
        copies.getById(playlist.id)?.storedTrackIds()?.getOrNull(index)
}
