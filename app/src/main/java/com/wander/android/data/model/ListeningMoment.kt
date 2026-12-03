package com.wander.android.data.model

import androidx.compose.runtime.Immutable
import java.time.ZonedDateTime

/**
 * How far back pulling Home down reaches, one notch at a time: the same hour yesterday, a week, a
 * month and a year ago. Calendar steps rather than fixed lengths, so "a month ago" from 3 March is
 * 3 February and "a year ago" lands on the same date across a leap day.
 */
enum class PastStep {
    YESTERDAY,
    WEEK,
    MONTH,
    YEAR;

    fun from(now: ZonedDateTime): ZonedDateTime = when (this) {
        YESTERDAY -> now.minusDays(1)
        WEEK -> now.minusWeeks(1)
        MONTH -> now.minusMonths(1)
        YEAR -> now.minusYears(1)
    }
}

/**
 * What was playing around [atMs] — the moment [step] reaches back to — in the order it was first
 * heard. [loop] is the track that played most in that window, when one played more than once:
 * the song of that evening. An empty [tracks] means nothing was played then, not that it is unknown.
 */
@Immutable
data class ListeningMoment(
    val step: PastStep,
    val atMs: Long,
    val tracks: List<UnifiedTrack>,
    val loop: LoopedTrack?
)

/** The track a past moment kept coming back to, and how many times it played. */
@Immutable
data class LoopedTrack(val track: UnifiedTrack, val times: Int)
