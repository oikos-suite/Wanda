package com.wander.android.data.history

import androidx.room.withTransaction
import com.wander.android.core.database.WanderDatabase
import com.wander.android.core.database.dao.HistoryImportDao
import com.wander.android.core.database.entity.HistoryEntity
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.sources.scrobble.countedAfterMs
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** What one page added to the history, and what it already had. */
data class ImportedCounts(val added: Int, val alreadyThere: Int)

/**
 * Writes one page of imported listens into the history.
 *
 * A listen becomes an ordinary play — it shows in History, counts in Stats and in Replay — on the
 * library's own copy of the track when there is one, or else on a placeholder that is never
 * playable (`SourceType.UNRESOLVED`). One placeholder per song, named from its normalised title
 * and artist, so a song heard three hundred times is one track with three hundred plays.
 *
 * Every imported play is marked as already sent to Last.fm, ListenBrainz and Navidrome: the
 * service it came from has it, and passing years of listening on to the other one is not what an
 * import is for. It is left pending for Agro, which drops any it already holds by its id.
 */
@Singleton
internal class HistoryImportWriter @Inject constructor(
    private val db: WanderDatabase,
    private val dao: HistoryImportDao
) {

    /**
     * Writes [page]. With [keepOverlap] a listen matching a play already made here is written as
     * well; the same listen imported twice never is, whatever the setting.
     */
    suspend fun write(page: List<ImportedListen>, keepOverlap: Boolean): ImportedCounts {
        if (page.isEmpty()) return ImportedCounts(0, 0)
        val known = dao.knownImportUids(page.map { it.uid }.distinct()).toHashSet()
        // Within a page too: ListenBrainz pages overlap by a second on purpose.
        val unseen = page.filter { known.add(it.uid) }
        val fresh = if (keepOverlap) unseen else overlapRemoved(unseen)

        db.withTransaction {
            val ids = HashMap<String, String>()
            val placeholders = ArrayList<TrackEntity>()
            val plays = fresh.map { listen ->
                val key = HistoryImportDedup.keyOf(listen.artist, listen.title)
                val trackId = ids.getOrPut(key) {
                    dao.playableTrackId(listen.title, listen.artist)
                        ?: placeholderFor(listen, key).also { placeholders += it }.id
                }
                listen.toPlay(trackId)
            }
            dao.insertPlaceholders(placeholders)
            dao.insertPlays(plays)
        }
        return ImportedCounts(added = fresh.size, alreadyThere = page.size - fresh.size)
    }

    private suspend fun overlapRemoved(listens: List<ImportedListen>): List<ImportedListen> {
        val window = HistoryImportDedup.window(listens) ?: return listens
        return HistoryImportDedup.fresh(listens, dao.ownPlaysBetween(window.first, window.last))
    }

    private fun placeholderFor(listen: ImportedListen, key: String): TrackEntity =
        TrackEntity.fromUnifiedTrack(
            UnifiedTrack(
                id = SourceType.UNRESOLVED.idPrefix + PLACEHOLDER_PREFIX + digest(key),
                source = SourceType.UNRESOLVED,
                title = listen.title,
                artist = listen.artist,
                album = listen.album,
                durationMs = listen.durationMs
            )
        )

    private fun ImportedListen.toPlay(trackId: String) = HistoryEntity(
        trackId = trackId,
        playedAt = startedAtSeconds * MS + countedAfterMs(durationMs),
        scrobbled = true,
        agroSynced = false,
        listenBrainzSynced = true,
        lastFmSynced = true,
        importUid = uid
    )

    private fun digest(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .take(DIGEST_BYTES).joinToString("") { "%02x".format(it) }

    private companion object {
        const val PLACEHOLDER_PREFIX = "history:"
        const val MS = 1000L
        const val DIGEST_BYTES = 12
    }
}
