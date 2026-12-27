package com.wander.android.data.repository

import android.database.sqlite.SQLiteException
import android.util.Log
import com.wander.android.core.database.WanderDatabase
import com.wander.android.core.database.dao.ArtistSearchRow
import com.wander.android.core.database.dao.getTracksByIdsChunked
import com.wander.android.core.database.entity.AlbumEntity
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.core.search.LibraryMatcher
import com.wander.android.core.search.SearchEntry
import com.wander.android.core.search.SearchField
import com.wander.android.core.search.SearchQuery
import com.wander.android.core.search.SearchText
import com.wander.android.data.model.InstantMatch
import com.wander.android.data.model.SourceType
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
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
 * The index is read when the search screen opens ([warm]), not at launch. After that a search never
 * waits for it to be read again: the tracks table is written all the time (play counts, analysis,
 * every search's own results), so a search that finds it changed answers from the index it has and
 * starts one rebuild behind it, at most every [REBUILD_AFTER_MS]. A rebuild folds only the text it
 * has not folded before. A row added or renamed since the last build is found from the next search
 * on; a row deleted since is simply missing from the answer, which reads the matches back from Room.
 */
@Singleton
class LibrarySearchIndex internal constructor(
    private val db: WanderDatabase,
    private val rebuildAfterMs: Long
) {
    @Inject constructor(db: WanderDatabase) : this(db, REBUILD_AFTER_MS)

    private val dao = db.librarySearchDao()
    private val trackDao = db.trackDao()
    private val lock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private class Built(
        val tracks: List<SearchEntry>,
        val sources: Map<String, SourceType>,
        val albums: List<SearchEntry>,
        val artists: List<SearchEntry>,
        /** Each artist's rows, one a source, by the name in lower case, which is their entry's id. */
        val artistRows: Map<String, List<ArtistSearchRow>>,
        /** Every text of this build, folded: the next build reuses them rather than refolding. */
        val folds: Map<String, String>,
        val at: Long
    )

    @Volatile private var built: Built? = null

    @Volatile private var stale = true
    private var watching = false
    private val rebuilding = AtomicBoolean(false)

    /** Reads the library into the index ahead of a first search, unless it is already there. */
    fun warm() {
        if (built == null) refresh()
    }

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

    /** The library artists matching [query], best first, with the songs they have there from [sources]. */
    internal suspend fun artists(query: String, sources: Set<SourceType>, limit: Int): List<InstantMatch.Artist> {
        val parsed = SearchQuery(query)
        if (parsed.isEmpty) return emptyList()
        val index = current()
        val names = withContext(Dispatchers.Default) { LibraryMatcher.search(index.artists, parsed, limit) }
        return names.mapNotNull { name ->
            val rows = index.artistRows.getValue(name).filter { it.source in sources }
            rows.firstOrNull()?.let { first ->
                InstantMatch.Artist(first.name, rows.firstNotNullOfOrNull { it.artistId }, rows.sumOf { it.trackCount })
            }
        }
    }

    private suspend fun current(): Built {
        built?.let { last ->
            if (stale) refresh()
            return last
        }
        return lock.withLock { built ?: rebuild() }
    }

    /** One rebuild in the background, no sooner than [rebuildAfterMs] after the last. */
    private fun refresh() {
        if (!rebuilding.compareAndSet(false, true)) return
        scope.launch {
            try {
                built?.let { delay(it.at + rebuildAfterMs - System.currentTimeMillis()) }
                lock.withLock { rebuild() }
            } catch (e: SQLiteException) {
                // Searches keep the index they have; the next one that finds it stale tries again.
                Log.w(TAG, "Library search index not rebuilt: ${e.javaClass.simpleName}")
            } finally {
                rebuilding.set(false)
            }
        }
    }

    private suspend fun rebuild(): Built {
        watch()
        // Cleared before reading, so a write landing during the read marks the next search stale.
        stale = false
        return build(built?.folds.orEmpty()).also { built = it }
    }

    private fun watch() {
        if (watching) return
        watching = true
        db.invalidationTracker.createFlow(TRACKS, ALBUMS, emitInitialState = false)
            .onEach { stale = true }
            .launchIn(scope)
    }

    private suspend fun build(previous: Map<String, String>): Built = withContext(Dispatchers.Default) {
        val folds = HashMap<String, String>(previous.size)
        val fold = { text: String -> folds.getOrPut(text) { previous[text] ?: SearchText.fold(text) } }
        val trackRows = dao.trackRows()
        val tracks = trackRows.map { row ->
            SearchEntry(
                id = row.id,
                rank = row.playCount,
                fields = listOf(
                    SearchField(row.title, LibraryMatcher.NAME_WEIGHT, fold),
                    SearchField(row.artist, LibraryMatcher.CREDIT_WEIGHT, fold),
                    SearchField(row.album, LibraryMatcher.RECORD_WEIGHT, fold)
                )
            )
        }
        val albums = dao.albumRows().map { row ->
            SearchEntry(
                id = row.id,
                rank = 0,
                fields = listOf(
                    SearchField(row.title, LibraryMatcher.NAME_WEIGHT, fold),
                    SearchField(row.artist, LibraryMatcher.CREDIT_WEIGHT, fold)
                )
            )
        }
        val artistRows = dao.artistRows(SourceType.entries).groupBy { it.name.lowercase() }
        val artists = artistRows.map { (id, rows) ->
            SearchEntry(
                id = id,
                rank = rows.sumOf { it.plays },
                fields = listOf(SearchField(rows.first().name, LibraryMatcher.NAME_WEIGHT, fold))
            )
        }
        Built(
            tracks, trackRows.associate { it.id to it.source }, albums, artists, artistRows, folds,
            System.currentTimeMillis()
        )
    }

    private fun <T> inOrder(ids: List<String>, rows: List<T>, id: (T) -> String): List<T> {
        val byId = rows.associateBy(id)
        return ids.mapNotNull(byId::get)
    }

    private companion object {
        const val TAG = "LibrarySearchIndex"
        const val TRACKS = "tracks"
        const val ALBUMS = "albums"
        const val REBUILD_AFTER_MS = 10_000L
    }
}
