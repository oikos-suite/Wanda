package com.wander.android.ui.screens.library.history

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/** How close History is looked at. */
internal enum class HistoryLevel { YEAR, MONTH, DAY }

/**
 * Where History is: which day, month and year, and how far zoomed in. What moves is read while
 * laying out and drawing only, so zooming recomposes nothing, and nothing runs once it settles.
 */
@Stable
internal class HistoryZoom(level: HistoryLevel, day: LocalDate) {
    /** Where it is, or is on its way to. */
    var level by mutableStateOf(level)

    /** The day last looked at: the one its level goes to. */
    var day by mutableStateOf(day)

    /** 0 the year, 1 a month. */
    val zoom = Animatable(if (level == HistoryLevel.YEAR) 0f else 1f)

    /** How far [day] has grown out of its month. */
    val open = Animatable(if (level == HistoryLevel.DAY) 1f else 0f)

    /** True from the moment a day starts to grow until it is back in its month. */
    var isDayShown by mutableStateOf(level == HistoryLevel.DAY)

    /** The month in view, as [CalendarGeometry] counts them, between two during a swipe. */
    val month = Animatable(CalendarGeometry.index(YearMonth.from(day)).toFloat())
    val year = Animatable(CalendarGeometry.yearIndex(day.year).toFloat())

    val shownMonth: YearMonth by derivedStateOf { CalendarGeometry.month(month.value.roundToInt()) }
    val shownYear: Int by derivedStateOf {
        if (this.level == HistoryLevel.YEAR) CalendarGeometry.yearAt(year.value.roundToInt()) else shownMonth.year
    }

    /** 0 to 2, through the levels: what the switch at the top follows. */
    val depth: Float get() = zoom.value + open.value

    companion object {
        val Saver: Saver<HistoryZoom, Any> = listSaver(
            save = { listOf(it.level.ordinal.toLong(), it.dayToKeep().toEpochDay()) },
            restore = { (level, day) -> HistoryZoom(HistoryLevel.entries[level.toInt()], LocalDate.ofEpochDay(day)) }
        )

        /** The day last looked at, or the month it has moved on to since. */
        private fun HistoryZoom.dayToKeep(): LocalDate = when {
            level == HistoryLevel.YEAR && shownYear != day.year -> LocalDate.of(shownYear, shownMonth.month, 1)
            level == HistoryLevel.MONTH && shownMonth != YearMonth.from(day) -> shownMonth.atDay(1)
            else -> day
        }
    }
}

/** Opens on the year, for [HistoryMover.enter] to zoom in from. */
@Composable
internal fun rememberHistoryZoom(): HistoryZoom =
    rememberSaveable(saver = HistoryZoom.Saver) { HistoryZoom(HistoryLevel.YEAR, LocalDate.now()) }
