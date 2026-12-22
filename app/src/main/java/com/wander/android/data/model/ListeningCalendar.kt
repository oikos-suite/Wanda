package com.wander.android.data.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate

/** A year of listening, day by day. A day with nothing played is not in [days]. */
@Immutable
data class YearLog(val year: Int, val days: Map<LocalDate, DayLog>) {
    /** The plays of an ordinary full day this year: what fills a day's square. */
    val fullDay: Int = days.values.map { it.plays }.sorted().let { it.getOrElse(it.size * 3 / 4) { 1 } }

    fun playsIn(month: Int): Int = days.entries.sumOf { (day, log) -> if (day.monthValue == month) log.plays else 0 }
}

/** What one day comes to: how much was played, and the cover it was mostly spent with. */
@Immutable
data class DayLog(val plays: Int, val artworkUrl: String?)

/** A track and how often it was played over some stretch of time. */
@Immutable
data class PlayedTrackCount(val track: UnifiedTrack, val plays: Int)
