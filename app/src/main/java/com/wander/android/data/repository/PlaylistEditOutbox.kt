package com.wander.android.data.repository

import android.util.Log
import com.wander.android.R
import com.wander.android.core.database.dao.PlaylistEditDao
import com.wander.android.core.database.dao.RemotePlaylistDao
import com.wander.android.core.database.entity.PendingPlaylistEditEntity
import com.wander.android.core.network.loggableMessage
import com.wander.android.core.work.PlaylistEditScheduler
import com.wander.android.data.model.SourceType
import com.wander.android.data.sources.IMusicSource
import com.wander.android.data.sources.navidrome.SubsonicServerException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Edits to a backend's playlist on their way to it, so editing a Navidrome, YouTube Music or Deezer
 * playlist works offline, and does not wait on the server when online.
 *
 * An edit is applied to Room's copy of the playlist ([RemotePlaylistDao]) the moment it is made,
 * written to `pending_playlist_edits`, and cleared only once the backend has taken it; what is
 * still owed is sent by [PlaylistEditWorker][com.wander.android.core.work.PlaylistEditWorker] when
 * there is a network. Edits go in the order they were made, and a playlist whose edit is waiting
 * holds its later ones back, since each was made on the list the one before it left.
 *
 * A remove or a move is sent to where its entry is on the backend now ([PlaylistEditOverlay.locate]),
 * not blindly to the index it had here; one whose entry is gone is done. An edit that can never be
 * taken (the playlist is gone from the server, or it kept failing) drops that playlist's queue and
 * is said once.
 */
@Singleton
class PlaylistEditOutbox @Inject constructor(
    private val dao: PlaylistEditDao,
    private val copies: RemotePlaylistDao,
    private val sources: Set<@JvmSuppressWildcards IMusicSource>,
    private val scheduler: PlaylistEditScheduler,
    private val outcomes: PlaylistPublicationRepository
) {
    private val sending = Mutex()

    /** How many edits are still owed to any backend. */
    val pendingCount: Flow<Int> = dao.observeCount()

    /**
     * Applies [edit] to Room's copy, queues it, and tries to send it at once. Answers whether it
     * reached the backend now; false means it is saved and will be sent later.
     */
    internal suspend fun submit(edit: PendingPlaylistEditEntity): Boolean {
        applyToCopy(edit)
        val id = dao.queue(edit)
        drain()
        val sent = dao.pendingFor(edit.playlistId).none { it.id == id }
        if (!sent) scheduler.syncSoon()
        return sent
    }

    /** [ids] as the backend answered them, with the edits still owed to [playlistId] on top. */
    internal suspend fun overlay(playlistId: String, ids: List<String>): List<String> =
        PlaylistEditOverlay.applyAll(ids, dao.pendingFor(playlistId))

    /** Sends what is owed, oldest first. Answers whether anything is worth trying again later. */
    internal suspend fun drain(): Boolean = sending.withLock {
        var retry = false
        val held = mutableSetOf<String>()
        for (edit in dao.pending()) {
            if (edit.playlistId in held) continue
            when (send(edit)) {
                Outcome.DONE -> Unit
                Outcome.RETRY -> {
                    retry = true
                    held += edit.playlistId
                }
                Outcome.WAITING, Outcome.DROPPED -> held += edit.playlistId
            }
        }
        retry
    }

    private suspend fun send(edit: PendingPlaylistEditEntity): Outcome {
        val source = sourceOf(edit.playlistId)
        val outcome = when {
            source == null || !source.capabilities.playlistWrite -> drop(edit)
            // Signed out: kept for when it is back, but not worth a retry loop until then.
            !source.isConfigured.value -> Outcome.WAITING
            else -> judge(edit, source, deliver(edit, source))
        }
        if (outcome == Outcome.DONE) dao.settle(edit.id)
        return outcome
    }

    private suspend fun deliver(edit: PendingPlaylistEditEntity, source: IMusicSource): Result<Unit> {
        val playlistId = edit.playlistId
        return when (edit.kind) {
            PendingPlaylistEditEntity.ADD -> source.addToPlaylist(playlistId, edit.ids())
            PendingPlaylistEditEntity.REMOVE -> located(edit, source) { at, _ ->
                source.removeFromPlaylist(playlistId, at)
            }
            PendingPlaylistEditEntity.MOVE -> located(edit, source) { at, size ->
                source.moveInPlaylist(playlistId, at, (edit.toIndex ?: at).coerceIn(0, size - 1))
            }
            PendingPlaylistEditEntity.DETAILS ->
                source.updatePlaylistDetails(playlistId, edit.name.orEmpty(), edit.comment)
            PendingPlaylistEditEntity.DELETE -> source.deletePlaylist(playlistId)
            else -> Result.failure(UnsupportedOperationException("Unknown playlist edit ${edit.kind}"))
        }
    }

    /** Runs [action] on where [edit]'s entry is on the backend now; done already if it is gone. */
    private suspend fun located(
        edit: PendingPlaylistEditEntity,
        source: IMusicSource,
        action: suspend (index: Int, size: Int) -> Result<Unit>
    ): Result<Unit> {
        val ids = source.getPlaylistTracks(edit.playlistId).getOrElse { return Result.failure(it) }.map { it.id }
        return PlaylistEditOverlay.locate(ids, edit)?.let { at -> action(at, ids.size) } ?: Result.success(Unit)
    }

    private suspend fun judge(edit: PendingPlaylistEditEntity, source: IMusicSource, result: Result<Unit>): Outcome {
        val error = result.exceptionOrNull() ?: return Outcome.DONE
        Log.w(TAG, "playlist edit not synced to ${source.displayName}: ${error.loggableMessage()}")
        // Out of reach is not refused: a phone offline for a week keeps its edits. Only the
        // server's own refusals count toward giving up.
        val refused = error !is java.io.IOException || error is SubsonicServerException
        return when {
            isPermanent(error) || (refused && edit.attempts + 1 >= MAX_ATTEMPTS) -> drop(edit)
            else -> {
                if (refused) dao.countAttempt(edit.id)
                Outcome.RETRY
            }
        }
    }

    /** Gives up on [edit]'s playlist: its later edits were made on top of this one. */
    private suspend fun drop(edit: PendingPlaylistEditEntity): Outcome {
        dao.forget(edit.playlistId)
        val name = copies.getById(edit.playlistId)?.name ?: edit.name
        if (name != null) outcomes.report(R.string.playlist_edit_gave_up, name)
        return Outcome.DROPPED
    }

    private suspend fun applyToCopy(edit: PendingPlaylistEditEntity) {
        val copy = copies.getById(edit.playlistId) ?: return
        when (edit.kind) {
            PendingPlaylistEditEntity.DETAILS -> copies.setDetails(copy.id, edit.name.orEmpty(), edit.comment)
            PendingPlaylistEditEntity.DELETE -> copies.delete(copy.id)
            else -> {
                val ids = copy.storedTrackIds()
                if (ids != null) {
                    val edited = PlaylistEditOverlay.apply(ids, edit)
                    copies.setTracks(copy.id, edited.joinToString(","), edited.size)
                } else if (edit.kind == PendingPlaylistEditEntity.ADD) {
                    // Never opened here, so there is no list to edit, only its count.
                    copies.setSongCount(copy.id, copy.songCount + edit.ids().size)
                }
            }
        }
    }

    private fun sourceOf(playlistId: String): IMusicSource? {
        val type = SourceType.entries.firstOrNull { playlistId.startsWith(it.idPrefix) } ?: return null
        return sources.firstOrNull { it.sourceType == type }
    }

    /**
     * Failures no retry can mend: a source that cannot do this at all, or a Subsonic server
     * answering that the playlist does not exist (code 70) — deleted elsewhere since.
     */
    private fun isPermanent(error: Throwable): Boolean =
        error is UnsupportedOperationException ||
            (error is SubsonicServerException && error.code == SUBSONIC_NOT_FOUND)

    private enum class Outcome { DONE, RETRY, WAITING, DROPPED }

    private companion object {
        const val TAG = "PlaylistEditOutbox"
        const val MAX_ATTEMPTS = 8
        const val SUBSONIC_NOT_FOUND = 70
    }
}
