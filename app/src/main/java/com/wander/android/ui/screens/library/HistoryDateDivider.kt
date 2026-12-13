package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * The date break between one day of plays and the next: the day named in a small tinted pill at
 * the start of its group, the way the menus label a group, rather than a rule across the page.
 */
@Composable
internal fun HistoryDateDivider(dayMillis: Long, zone: ZoneId, modifier: Modifier = Modifier) {
    val today = stringResource(R.string.common_today)
    val yesterday = stringResource(R.string.common_yesterday)
    Box(modifier = modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp)) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Text(
                text = dayLabel(dayMillis, zone, today, yesterday),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

private val TodayZone: (ZoneId) -> LocalDate = { LocalDate.now(it) }
private val FullDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM")
private val FullDateWithYear: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy")

private fun dayLabel(millis: Long, zone: ZoneId, todayLabel: String, yesterdayLabel: String): String {
    val date = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    val today = TodayZone(zone)
    return when {
        date == today -> todayLabel
        date == today.minusDays(1) -> yesterdayLabel
        date.year == today.year -> date.format(FullDate)
        else -> date.format(FullDateWithYear)
    }
}

/** Whether two epoch-millis timestamps fall on the same calendar day in [zone]. */
internal fun sameDay(a: Long, b: Long, zone: ZoneId): Boolean =
    Instant.ofEpochMilli(a).atZone(zone).toLocalDate() == Instant.ofEpochMilli(b).atZone(zone).toLocalDate()
