package com.wander.android.ui.screens.library.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.model.HistoryTrack
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The part of a day most of its listening fell in. */
internal enum class DayPart(val mostly: Int, val replay: Int) {
    MORNING(R.string.history_mostly_morning, R.string.history_replay_morning),
    AFTERNOON(R.string.history_mostly_afternoon, R.string.history_replay_afternoon),
    EVENING(R.string.history_mostly_evening, R.string.history_replay_evening),
    NIGHT(R.string.history_mostly_night, R.string.history_replay_night)
}

/** The part of the day at least [MOSTLY] of [plays] fell in, or null when it was spread out. */
internal fun mainPart(plays: List<HistoryTrack>, zone: ZoneId): DayPart? {
    val (part, count) = plays
        .groupingBy { partOf(Instant.ofEpochMilli(it.playedAt).atZone(zone).hour) }
        .eachCount()
        .maxByOrNull { it.value } ?: return null
    return part.takeIf { count >= plays.size * MOSTLY }
}

private fun partOf(hour: Int): DayPart = when (hour) {
    in 5..11 -> DayPart.MORNING
    in 12..17 -> DayPart.AFTERNOON
    in 18..23 -> DayPart.EVENING
    else -> DayPart.NIGHT
}

/** "18 plays, 1 h 12, mostly in the evening". */
@Composable
internal fun daySummary(plays: List<HistoryTrack>, zone: ZoneId): String {
    val count = pluralStringResource(R.plurals.history_plays, plays.size, plays.size)
    val minutes = (plays.sumOf { it.track.durationMs } / MINUTE_MS).toInt()
    val length = if (minutes < HOUR) {
        stringResource(R.string.history_minutes, minutes)
    } else {
        stringResource(R.string.history_hours, minutes / HOUR, minutes % HOUR)
    }
    val part = mainPart(plays, zone) ?: return stringResource(R.string.history_day_summary, count, length)
    return stringResource(R.string.history_day_summary_when, count, length, stringResource(part.mostly))
}

/** "Today", "Yesterday", or the day in full, with its year when it isn't this one. */
@Composable
internal fun dayTitle(day: LocalDate): String {
    val today = LocalDate.now()
    val locale = LocalConfiguration.current.locales[0]
    return when {
        day == today -> stringResource(R.string.common_today)
        day == today.minusDays(1) -> stringResource(R.string.common_yesterday)
        day.year == today.year -> day.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale))
        else -> day.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale))
    }.replaceFirstChar { it.titlecase(locale) }
}

private const val MOSTLY = 0.6f
private const val MINUTE_MS = 60_000L
private const val HOUR = 60
