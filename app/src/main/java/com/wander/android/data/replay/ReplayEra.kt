package com.wander.android.data.replay

import com.wander.android.core.database.dao.ReplayHistoryDao
import javax.inject.Inject

/**
 * « Ton époque »: when the year's top songs came out, from the release years the library holds.
 *
 * Only the top songs, which carry most of the year's plays and come with names the library can be
 * asked about; a lifetime of plays would be one lookup per song ever heard. Weighted by plays, so
 * the song played eighty times counts eighty times.
 */
internal class ReplayEra @Inject constructor(private val dao: ReplayHistoryDao) {

    suspend fun withEra(report: ReplayReport): ReplayReport {
        val dated = report.topTracks.mapNotNull { entry ->
            val split = entry.name.lastIndexOf(ReplayComputer.NAME_SEPARATOR)
            if (split <= 0) return@mapNotNull null
            val year = dao.releaseYear(
                entry.name.take(split),
                entry.name.substring(split + ReplayComputer.NAME_SEPARATOR.length)
            ) ?: return@mapNotNull null
            year to entry.value
        }
        return report.copy(
            decades = decadesOf(dated),
            medianReleaseYear = medianOf(dated)
        )
    }

    companion object {
        /** Fewer dated songs than this says more about the library's tags than about the year. */
        private const val MIN_DATED = 5
        private const val DECADE = 10

        /** Pure, for `ReplayEraTest`: (release year, plays) to plays per decade, oldest first. */
        fun decadesOf(dated: List<Pair<Int, Long>>): List<ReplayEntry> {
            if (dated.size < MIN_DATED) return emptyList()
            return dated.groupBy { (year, _) -> year / DECADE * DECADE }
                .toSortedMap()
                .map { (decade, songs) -> ReplayEntry("$decade", songs.sumOf { it.second }) }
        }

        fun medianOf(dated: List<Pair<Int, Long>>): Int? {
            if (dated.size < MIN_DATED) return null
            val sorted = dated.sortedBy { it.first }
            val half = sorted.sumOf { it.second } / 2
            var seen = 0L
            return sorted.first { (_, plays) ->
                seen += plays
                seen > half
            }.first
        }
    }
}
