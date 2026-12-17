package com.wander.android.data.repository

import com.wander.android.core.database.WanderDatabase
import com.wander.android.core.database.dao.getTracksByIdsChunked
import com.wander.android.core.database.entity.AlbumEntity
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.core.search.LibraryMatcher
import com.wander.android.core.search.SearchEntry
import com.wander.android.core.search.SearchField
import com.wander.android.core.search.SearchQuery
import com.wander.android.data.model.SourceType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Library search: the tracks and albums in Room that answer a query, best match first.
 *
 * Matched in memory ([LibraryMatcher]) over every row's title, artist and album, folded once into
 * this index, rather than with SQL `LIKE`, which found "Beyoncé" only when typed with its accent,
 * never matched words spread over title and artist ("daft one more"), and forgave no typo.
 *
 * The index is built on the first search, not at launch, and rebuilt when Room says the tables
 * changed, at most every [REBUILD_AFTER_MS]: the tracks table is written all the time (play counts,
 * analysis attempts), and refolding the library for each of those would cost more than it gives.
 * A row renamed since the last build is found by its old name for those few seconds; a row deleted
 * since is simply missing from the answer, which reads the matches back from Room.
 */
@Singleton
class LibrarySearchIndex @Inject constructor(private val db: WanderDatabase) {

    private val dao = db.librarySearchDao()
    private val trackDao = db.trackDao()
    private val lock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private class Built(
        val tracks: List<SearchEntry>,
        val sources: Map<String, SourceType>,
        val albums: List<SearchEntry>,
        val at: Long
    )

    @Volatile private var built: Built? = null

    @Volatile private var stale = true
    private var watching = false

    /** The library tracks matching [query], best first, from [source] only when one is given. */
    internal suspend fun tracks(query: String, limit: Int, source: SourceType? = null): List<TrackEntity> {
        val parsed = SearchQuery(query)
        if (parsed.isEmpty) return emptyList()
        val index = current()
        val entries = if (source == null) index.tracks else index.tracks.filter { index.sources[it.id] == source }
        val ids = withContext(Dispatchers.Default) { LibraryMatcher.search(entries, parsed, limit) }
        return inOrder(ids, trackDao.getTracksByIdsChunked(ids), TrackEntity::id)
    }

    /** The library albums matching [query], best first. */
    internal suspend fun albums(query: String, limit: Int): List<AlbumEntity> {
        val parsed = SearchQuery(query)
        if (parsed.isEmpty) return emptyList()
        val ids = withContext(Dispatchers.Default) { LibraryMatcher.search(current().albums, parsed, limit) }
        return inOrder(ids, dao.albumsByIds(ids), AlbumEntity::id)
    }

    private suspend fun current(): Built = lock.withLock {
        watch()
        val last = built
        if (last != null && (!stale || System.currentTimeMillis() - last.at < REBUILD_AFTER_MS)) return last
        // Cleared before reading, so a write landing during the read marks the next search stale.
        stale = false
        build().also { built = it }
    }

    private fun watch() {
        if (watching) return
        watching = true
        db.invalidationTracker.createFlow(TRACKS, ALBUMS, emitInitialState = false)
            .onEach { stale = true }
            .launchIn(scope)
    }

    private suspend fun build(): Built = withContext(Dispatchers.Default) {
        val trackRows = dao.trackRows()
        val tracks = trackRows.map { row ->
            SearchEntry(
                id = row.id,
                rank = row.playCount,
                fields = listOf(
                    SearchField(row.title, LibraryMatcher.NAME_WEIGHT),
                    SearchField(row.artist, LibraryMatcher.CREDIT_WEIGHT),
                    SearchField(row.album, LibraryMatcher.RECORD_WEIGHT)
                )
            )
        }
        val albums = dao.albumRows().map { row ->
            SearchEntry(
                id = row.id,
                rank = 0,
                fields = listOf(
                    SearchField(row.title, LibraryMatcher.NAME_WEIGHT),
                    SearchField(row.artist, LibraryMatcher.CREDIT_WEIGHT)
                )
            )
        }
        Built(tracks, trackRows.associate { it.id to it.source }, albums, System.currentTimeMillis())
    }

    private fun <T> inOrder(ids: List<String>, rows: List<T>, id: (T) -> String): List<T> {
        val byId = rows.associateBy(id)
        return ids.mapNotNull(byId::get)
    }

    private companion object {
        const val TRACKS = "tracks"
        const val ALBUMS = "albums"
        const val REBUILD_AFTER_MS = 10_000L
    }
}
