package com.wander.android.data.repository

import com.wander.android.core.database.dao.PastListeningDao
import com.wander.android.core.database.dao.PastPlay
import com.wander.android.data.model.ListeningMoment
import com.wander.android.data.model.LoopedTrack
import com.wander.android.data.model.PastStep
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The listening history read as moments: what played at about this time of day, one step back.
 * Behind Home's pull-back-in-time gesture.
 */
@Singleton
class ListeningMomentsRepository @Inject constructor(private val dao: PastListeningDao) {

    /** The moment [step] reaches back to from [now]. */
    suspend fun moment(step: PastStep, now: ZonedDateTime): ListeningMoment = withContext(Dispatchers.IO) {
        val at = step.from(now).toInstant().toEpochMilli()
        val plays = dao.playedBetween(at - WINDOW_MS, at + WINDOW_MS, MAX_TRACKS)
        momentOf(step, at, plays)
    }

    private companion object {
        /** "At this time" is the hour and a half either side: an evening, not the exact minute. */
        const val WINDOW_MS = 90 * 60 * 1_000L

        /** More than an evening's worth would be a playlist, not a memory. */
        const val MAX_TRACKS = 30
    }
}

/** [plays] as a moment: the tracks in the order first heard, and the one played most if it repeated. */
internal fun momentOf(step: PastStep, atMs: Long, plays: List<PastPlay>): ListeningMoment {
    val most = plays.maxByOrNull { it.timesPlayed }?.takeIf { it.timesPlayed > 1 }
    return ListeningMoment(
        step = step,
        atMs = atMs,
        tracks = plays.map { it.track.toUnifiedTrack() },
        loop = most?.let { LoopedTrack(it.track.toUnifiedTrack(), it.timesPlayed) }
    )
}
