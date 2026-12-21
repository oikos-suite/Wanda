package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.ui.theme.heroTitle
import java.time.DayOfWeek
import java.time.format.TextStyle
import kotlin.math.abs
import kotlin.math.roundToInt

/** The calendar's title: the year's, giving way to the month's as it comes near. */
@Composable
internal fun HistoryTitles(
    state: HistoryZoom,
    mover: HistoryMover,
    geometry: CalendarGeometry,
    firstDay: DayOfWeek,
    modifier: Modifier = Modifier
) {
    // Each only while it can be seen, so the one that has gone can't be tapped or read out.
    val showsYear by remember(state) { derivedStateOf { state.zoom.value < GONE } }
    val showsMonth by remember(state) { derivedStateOf { state.zoom.value > 1f - GONE } }
    Box(modifier.offset(y = geometry.top.dp)) {
        if (showsYear) YearTitle(state, mover)
        if (showsMonth) MonthTitle(state, geometry, firstDay)
    }
}

/** The year, and beside it the ones to either side that there is anything in. */
@Composable
private fun YearTitle(state: HistoryZoom, mover: HistoryMover) {
    val years = mover.years
    val shown = CalendarGeometry.yearIndex(state.shownYear)
    val type = MaterialTheme.typography.heroTitle
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(start = 24.dp).graphicsLayer {
            val left = 1f - (state.zoom.value * 2.5f).coerceIn(0f, 1f)
            alpha = left * pageFade(state.year.value)
            translationY = -(1f - left) * TitleTravel.toPx()
        }
    ) {
        Text(state.shownYear.toString(), style = type.copy(fontSize = 44.sp), modifier = Modifier.alignByBaseline())
        listOf(shown - 1, shown + 1).filter { it in years }.forEach { other ->
            Text(
                text = CalendarGeometry.yearAt(other).toString(),
                style = type.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .alignByBaseline()
                    .clickable(remember { MutableInteractionSource() }, indication = null) { mover.step(other - shown) }
            )
        }
    }
}

@Composable
private fun MonthTitle(state: HistoryZoom, geometry: CalendarGeometry, firstDay: DayOfWeek) {
    val month = state.shownMonth
    val locale = LocalConfiguration.current.locales[0]
    val arriving: GraphicsLayerScope.() -> Unit = {
        val here = (state.zoom.value * 2f - 1f).coerceIn(0f, 1f)
        alpha = here
        translationY = (1f - here) * TitleTravel.toPx()
    }
    Box(Modifier.graphicsLayer(arriving)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(start = 20.dp).graphicsLayer { alpha = pageFade(state.month.value) }
        ) {
            Text(
                text = monthName(month.month, locale),
                style = MaterialTheme.typography.heroTitle,
                modifier = Modifier.alignByBaseline()
            )
            Text(
                text = month.year.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline()
            )
        }
        Row(Modifier.offset(x = geometry.weekdaysLeft.dp, y = WeekdaysTop)) {
            for (day in 0 until CalendarGeometry.WEEK) {
                Text(
                    text = firstDay.plus(day.toLong()).getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .width(geometry.monthPitchWidth.dp)
                        .padding(end = (geometry.monthPitchWidth - geometry.monthCell).dp)
                )
            }
        }
    }
}

/** What is written about a page fades out and back in half way to the next one, as its words change. */
internal fun pageFade(at: Float): Float = 1f - (abs(at - at.roundToInt()) * 1.8f).coerceIn(0f, 1f)

private val TitleTravel = 28.dp
private val WeekdaysTop = 64.dp
private const val GONE = 0.55f
