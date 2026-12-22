package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.YearLog
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * What the calendar's drawing can be touched by, and read aloud from: the twelve months with the
 * year in view, the days with something played with a month in view.
 */
@Composable
internal fun CalendarTouch(
    state: HistoryZoom,
    mover: HistoryMover,
    geometry: CalendarGeometry,
    years: Map<Int, YearLog>,
    modifier: Modifier = Modifier
) {
    val log = years[state.shownYear] ?: return
    val turning = listOf(
        CustomAccessibilityAction(stringResource(R.string.history_next)) { mover.step(1).let { true } },
        CustomAccessibilityAction(stringResource(R.string.history_previous)) { mover.step(-1).let { true } }
    )
    val locale = LocalConfiguration.current.locales[0]
    val spots = remember(state.level, state.shownMonth, log, geometry, locale) {
        when (state.level) {
            HistoryLevel.YEAR -> log.monthSpots(geometry, mover, locale)
            HistoryLevel.MONTH -> log.daySpots(state.shownMonth, geometry, mover, locale)
            HistoryLevel.DAY -> emptyList()
        }
    }
    Layout(
        content = {
            spots.forEach { spot ->
                key(spot.name) {
                    val name = stringResource(
                        R.string.history_place_plays,
                        spot.name,
                        pluralStringResource(R.plurals.history_plays, spot.plays, spot.plays)
                    )
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(SpotCorner))
                            .clickable(onClick = spot.onClick)
                            .semantics {
                                contentDescription = name
                                customActions = turning
                            }
                    )
                }
            }
        },
        // What is pressed doesn't slide along with a page being swiped, so it fades as the page leaves.
        modifier = modifier.fillMaxSize().graphicsLayer {
            val page = mover.page().value
            alpha = (1f - abs(page - page.roundToInt()) * PRESS_FADE).coerceAtLeast(0f)
        }
    ) { measurables, constraints ->
        val placeables = measurables.mapIndexed { index, measurable ->
            val place = spots[index].place
            measurable.measure(Constraints.fixed(place.width.dp.roundToPx(), place.height.dp.roundToPx()))
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEachIndexed { index, placeable ->
                placeable.place(spots[index].place.left.dp.roundToPx(), spots[index].place.top.dp.roundToPx())
            }
        }
    }
}

/** Somewhere on the calendar that can be opened. */
private class Spot(val name: String, val plays: Int, val place: Rect, val onClick: () -> Unit)

private fun YearLog.monthSpots(geometry: CalendarGeometry, mover: HistoryMover, locale: Locale): List<Spot> =
    (1..CalendarGeometry.MONTHS).map { YearMonth.of(year, it) }.map { month ->
        val index = CalendarGeometry.index(month)
        val left = geometry.blockX(index)
        val top = geometry.blockY(index)
        Spot(
            name = "${monthName(month.month, locale)} $year",
            plays = playsIn(month.monthValue),
            place = Rect(left, top, left + geometry.blockWidth, top + geometry.blockHeight).inflate(SPOT_MARGIN)
        ) { mover.showMonth(index) }
    }

private fun YearLog.daySpots(
    month: YearMonth,
    geometry: CalendarGeometry,
    mover: HistoryMover,
    locale: Locale
): List<Spot> {
    val name = DateTimeFormatter.ofPattern("d MMMM", locale)
    return days.entries.filter { (day, _) -> YearMonth.from(day) == month }.sortedBy { it.key }.map { (day, log) ->
        Spot(day.format(name), log.plays, geometry.dayRect(day)) { mover.showDay(day) }
    }
}

/** The day of [month] whose square is at ([x], [y]) with the month in view, if anything was played on it. */
internal fun YearLog.dayAt(month: YearMonth, geometry: CalendarGeometry, x: Float, y: Float): LocalDate? =
    days.keys.firstOrNull {
        YearMonth.from(it) == month && geometry.dayRect(it).inflate(SPOT_MARGIN).contains(
            Offset(x, y)
        )
    }

private val SpotCorner = 14.dp
private const val SPOT_MARGIN = 4f

/** A press is gone by the time a swipe has turned one part in this many of a page. */
private const val PRESS_FADE = 12f
