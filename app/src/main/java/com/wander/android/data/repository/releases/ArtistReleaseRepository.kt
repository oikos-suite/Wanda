package com.wander.android.data.repository.releases

import android.util.Log
import com.wander.android.core.database.dao.ArtistReleaseDao
import com.wander.android.core.database.dao.FollowedRelease
import com.wander.android.core.database.entity.ArtistReleaseEntity
import com.wander.android.core.database.entity.FollowedArtistEntity
import com.wander.android.data.model.ArtistRelease
import com.wander.android.data.model.ReleaseKind
import com.wander.android.data.repository.ArtistSubscriptionRepository
import com.wander.android.data.sources.deezer.DeezerRecord
import com.wander.android.data.sources.deezer.DeezerReleasesApi
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * What the artists followed have put out, by the day it came out.
 *
 * Agro says who is followed and Deezer's public catalogue says what they released. This used to be
 * read off Agro's own catalogue, where a row appears when somebody's phone first analyses a song: an
 * album from 2004 arrived as news the day it was fingerprinted.
 *
 * Room is what everything reads: the notification, the Activity list and the "New" badge all see
 * the same releases, so they cannot disagree about what is new.
 */
@Singleton
internal class ArtistReleaseRepository @Inject constructor(
    private val subscriptions: ArtistSubscriptionRepository,
    private val finder: DeezerArtistFinder,
    private val deezer: DeezerReleasesApi,
    private val dao: ArtistReleaseDao,
    private val clock: Clock
) {
    /** New music out on [since] or later, newest first. */
    fun observeSince(since: LocalDate): Flow<List<ArtistRelease>> =
        dao.observeNew(since.toEpochDay()).map { rows -> rows.map(FollowedRelease::toModel) }

    /** New music nobody has been told about yet, still recent enough to be news. */
    suspend fun unannounced(): List<ArtistRelease> =
        dao.unannounced(LocalDate.now(clock).minusDays(NEWS_DAYS).toEpochDay()).map(FollowedRelease::toModel)

    suspend fun markAnnounced(releases: List<ArtistRelease>) =
        dao.markAnnounced(releases.map { it.id }, clock.millis())

    /**
     * Reads the discography of every followed artist that is due.
     *
     * With the Agro server out of reach, the follows it last listed are checked. One artist failing
     * does not stop the rest, but several in a row mean the network is gone and the run ends.
     */
    suspend fun check(): Result<Unit> {
        val today = LocalDate.now(clock)
        val listed = subscriptions.subscribed().onSuccess { follows ->
            dao.replaceFollows(
                follows.filter { it.artistId.isNotBlank() }.map {
                    FollowedArtistEntity(it.artistId, it.displayName, it.externalId, followedOn = today.toEpochDay())
                }
            )
        }
        val followed = dao.followed()
        if (followed.isEmpty()) return listed.map { }

        dao.prune(today.minusDays(KEPT_DAYS).toEpochDay())
        var failure: Throwable? = null
        var inARow = 0
        for (artist in followed.filter { isDue(it, today) }) {
            val error = checkArtist(artist, today).exceptionOrNull()
            inARow = if (error == null) 0 else inARow + 1
            if (error != null) {
                Log.i(TAG, "a release check failed: ${error.javaClass.simpleName}")
                failure = error
            }
            if (inARow >= GIVE_UP_AFTER) break
        }
        return failure?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    /** On sign-out: another account's follows are not this one's. */
    suspend fun clear() = dao.clear()

    private suspend fun checkArtist(artist: FollowedArtistEntity, today: LocalDate): Result<Unit> {
        val deezerId = artist.deezerId
            ?: finder.find(artist.name).getOrElse { return Result.failure(it) }
        if (deezerId == null) {
            dao.markChecked(artist.artistId, deezerId = null, at = clock.millis())
            return Result.success(Unit)
        }
        delay(PAUSE_MS)
        val discography = deezer.discography(deezerId).getOrElse { return Result.failure(it) }
        val found = ReleaseRules.candidates(
            discography = discography,
            since = today.minusDays(KEPT_DAYS),
            today = today,
            known = dao.releasesOf(artist.artistId).mapTo(HashSet()) {
                ReleaseRules.RecordKey(ReleaseKind.valueOf(it.kind), ReleaseRules.titleKey(it.title))
            }
        ).map { record -> judged(record, artist) }
        // One record that cannot be read does not hold back the others; it is asked about again next time.
        dao.insertReleases(found.mapNotNull { it.getOrNull() })
        found.firstNotNullOfOrNull { it.exceptionOrNull() }?.let { return Result.failure(it) }
        // An id that lists nothing at all is one Deezer has merged away: found again next time.
        dao.markChecked(artist.artistId, deezerId.takeIf { discography.isNotEmpty() }, clock.millis())
        return Result.success(Unit)
    }

    private suspend fun judged(record: DeezerRecord, artist: FollowedArtistEntity): Result<ArtistReleaseEntity> {
        delay(PAUSE_MS)
        return deezer.recordingCodes(record.id).map { codes ->
            ArtistReleaseEntity(
                id = "deezer:${record.id}",
                artistId = artist.artistId,
                title = record.title,
                kind = checkNotNull(ReleaseRules.kindOf(record)).name,
                releasedOn = record.releasedOn.toEpochDay(),
                artworkUrl = record.coverUrl,
                isNew = ReleaseRules.hasNewRecordings(codes, record.releasedOn)
            )
        }
    }

    /** Once a day at least, so a record out at midnight is found by the first run after it. */
    private fun isDue(artist: FollowedArtistEntity, today: LocalDate): Boolean {
        val last = artist.checkedAt?.let(Instant::ofEpochMilli) ?: return true
        return last.atZone(clock.zone).toLocalDate() != today || Duration.between(last, clock.instant()) >= RECHECK
    }

    private companion object {
        const val TAG = "ArtistReleases"

        /** How long a release is worth a notification. A phone off for a week still hears about it. */
        const val NEWS_DAYS = 14L

        /** How long a release stays in the Activity list, and in Room. */
        const val KEPT_DAYS = 30L

        const val GIVE_UP_AFTER = 3

        val RECHECK: Duration = Duration.ofHours(10)

        /** Deezer allows 50 calls in five seconds; this stays well under. */
        const val PAUSE_MS = 150L
    }
}

private fun FollowedRelease.toModel() = ArtistRelease(
    id = release.id,
    artistId = release.artistId,
    artist = artistName,
    artistSourceId = artistExternalId,
    title = release.title,
    kind = ReleaseKind.valueOf(release.kind),
    releasedOn = LocalDate.ofEpochDay(release.releasedOn),
    artworkUrl = release.artworkUrl
)
