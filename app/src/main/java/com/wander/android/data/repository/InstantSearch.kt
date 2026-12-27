package com.wander.android.data.repository

import com.wander.android.core.database.entity.AlbumEntity
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.core.search.SearchText
import com.wander.android.data.model.InstantAnswer
import com.wander.android.data.model.InstantMatch
import com.wander.android.data.model.SourceType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The few best answers your own library has to what is typed so far: the best artist, record or song,
 * then songs, with the records apart.
 *
 * Matched in memory by [LibrarySearchIndex], so it is asked at every letter, ahead of the full
 * search, which waits for a pause in the typing and then for the backends.
 */
@Singleton
class InstantSearch @Inject constructor(private val library: LibrarySearchIndex) {

    suspend fun best(query: String, sources: Set<SourceType>): InstantAnswer {
        val records = library.albums(query, CANDIDATES)
            .map(AlbumEntity::toUnifiedAlbum)
            .filter { it.source in sources }
            .distinctBy { SearchText.fold(it.title) to SearchText.fold(it.artist) }
        val songs = library.tracks(query, CANDIDATES)
            .map(TrackEntity::toUnifiedTrack)
            .filter { it.source in sources }
        return pick(
            query,
            library.artists(query, sources, limit = 1).firstOrNull(),
            records.map(InstantMatch::Record),
            TrackDeduplicator.deduplicate(songs).map(InstantMatch::Song)
        )
    }

    internal companion object {
        /** One shown large and three under it: what stays on screen above the keyboard. */
        const val SHOWN = 4

        private const val CANDIDATES = 12
        private const val ELSEWHERE = 3

        /**
         * The best answer is the one whose name answers the query best; of those that answer it as
         * well, the artist, then the record. Each list comes best first and keeps its order.
         */
        fun pick(
            query: String,
            artist: InstantMatch.Artist?,
            records: List<InstantMatch.Record>,
            songs: List<InstantMatch.Song>
        ): InstantAnswer {
            val folded = SearchText.fold(query)
            val best = (listOfNotNull(artist) + records + songs).minByOrNull { closeness(it.title, folded) }
                ?: return InstantAnswer(query)
            return InstantAnswer(
                query = query,
                matches = listOf(best) + songs.filter { it != best }.take(SHOWN - 1),
                records = records.filter { it != best }.map { it.album }
            )
        }

        /** 0 when [name] is the [query], then starting with it, then a word of it starting with it, then the rest. */
        private fun closeness(name: String, query: String): Int {
            val folded = SearchText.fold(name)
            return when {
                folded == query -> 0
                folded.startsWith(query) -> 1
                " $query" in folded -> 2
                else -> ELSEWHERE
            }
        }
    }
}
