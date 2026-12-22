package com.wander.android.data.repository

import com.wander.android.core.database.dao.DayCover
import com.wander.android.core.database.dao.HistoryCalendarDao
import com.wander.android.data.model.DayLog
import com.wander.android.data.model.HistoryTrack
import com.wander.android.data.model.PlayedTrackCount
import com.wander.android.data.model.YearLog
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** The play log as a calendar, in the phone's own time zone. */
class ListeningCalendarRepository @Inject constructor(private val dao: HistoryCalendarDao) {

    fun year(year: Int): Flow<YearLog> {
        val first = LocalDate.of(year, 1, 1)
        return dao.dayCovers(first.startMillis(), first.plusYears(1).startMillis())
            .distinctUntilChanged()
            .map { yearLogOf(year, it) }
            .flowOn(Dispatchers.Default)
    }

    fun mostPlayed(month: YearMonth, limit: Int): Flow<List<PlayedTrackCount>> =
        dao.mostPlayed(month.atDay(1).startMillis(), month.plusMonths(1).atDay(1).startMillis(), limit)
            .distinctUntilChanged()
            .map { rows -> rows.map { PlayedTrackCount(it.track.toUnifiedTrack(), it.plays) } }

    fun plays(day: LocalDate): Flow<List<HistoryTrack>> =
        dao.playsBetween(day.startMillis(), day.plusDays(1).startMillis())
            .distinctUntilChanged()
            .map { rows -> rows.map { HistoryTrack(it.historyId, it.playedAt, it.track.toUnifiedTrack()) } }

    /** The day of the oldest play still in History, or null with none. */
    fun firstDay(): Flow<LocalDate?> = dao.firstPlayAt().map { it?.toDay() }.distinctUntilChanged()

    /** The last day before [day] with something played. */
    fun dayBefore(day: LocalDate): Flow<LocalDate?> =
        dao.lastPlayBefore(day.startMillis()).map { it?.toDay() }.distinctUntilChanged()

    private fun LocalDate.startMillis() = atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun Long.toDay(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
}

/** Folds each day's covers into the day: all its plays, and the cover with the most of them. */
internal fun yearLogOf(year: Int, covers: List<DayCover>): YearLog = YearLog(
    year = year,
    days = covers.groupBy { it.dayOfYear }.entries.associate { (dayOfYear, played) ->
        LocalDate.ofYearDay(year, dayOfYear) to DayLog(
            plays = played.sumOf { it.plays },
            artworkUrl = played.filter { it.artworkUrl != null }.maxByOrNull { it.plays }?.artworkUrl
        )
    }
)
