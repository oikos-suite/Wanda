package com.wander.android.data.repository.releases

import com.wander.android.core.database.dao.TrackDao
import com.wander.android.data.model.SourceType
import com.wander.android.data.repository.TrackNormalizer
import com.wander.android.data.sources.deezer.DeezerArtistMatch
import com.wander.android.data.sources.deezer.DeezerReleasesApi
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Finds a followed artist on Deezer from the one thing a follow always has, a name.
 *
 * The name has to be the same, not merely close: a search for "Somi" answers Dominic Fike first.
 * Where several artists share it, the songs already on this device decide, since they are by the
 * artist who was followed. Only when they say nothing is the best known one taken.
 */
@Singleton
internal class DeezerArtistFinder @Inject constructor(
    private val api: DeezerReleasesApi,
    private val trackDao: TrackDao
) {
    /** The artist's Deezer id, or null when nobody there has that name. */
    suspend fun find(name: String): Result<String?> {
        val owned = trackDao.getTracksByArtistOnce(name)
            .filter { TrackNormalizer.fold(it.artist) == TrackNormalizer.fold(name) }
        owned.firstNotNullOfOrNull { it.artistId?.takeIf { id -> id.startsWith(DEEZER) } }
            ?.let { return Result.success(it.removePrefix(DEEZER)) }

        val namesakes = api.artistsNamed(name)
            .getOrElse { return Result.failure(it) }
            .let { namesakes(it, name) }
        if (namesakes.size <= 1) return Result.success(namesakes.firstOrNull()?.id)

        val titles = owned.flatMapTo(HashSet()) { listOfNotNull(it.title, it.album).map(ReleaseRules::titleKey) }
        if (titles.isEmpty()) return Result.success(namesakes.first().id)
        val shared = namesakes.take(MAX_COMPARED).map { artist ->
            val records = api.discography(artist.id).getOrElse { return Result.failure(it) }
            artist to records.count { ReleaseRules.titleKey(it.title) in titles }
        }
        // `maxBy` keeps the first of equals, and they come best known first.
        return Result.success(shared.maxBy { (_, count) -> count }.first.id)
    }

    internal companion object {
        private val DEEZER = SourceType.DEEZER.idPrefix

        /** Discographies read to settle a shared name. Past the best known few it is never the one meant. */
        private const val MAX_COMPARED = 4

        /** Those of [found] called exactly [name], accents and case aside, best known first. */
        fun namesakes(found: List<DeezerArtistMatch>, name: String): List<DeezerArtistMatch> {
            val wanted = TrackNormalizer.fold(name)
            return found.filter { TrackNormalizer.fold(it.name) == wanted }.sortedByDescending { it.fans }
        }
    }
}
