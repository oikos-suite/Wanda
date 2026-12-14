package com.wander.android.ui.screens.stats

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.repository.ListeningReport
import com.wander.android.ui.components.ArrivalState
import com.wander.android.ui.components.arrivalRise
import com.wander.android.ui.components.listInset
import com.wander.android.ui.components.rememberArrivalState
import com.wander.android.ui.theme.sectionTitle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/**
 * What you have been listening to.
 *
 * With an Agro server paired the figures cover every device on the account; without one they cover
 * this handset. The difference is stated on screen rather than left to be inferred — the same
 * number means two quite different things in the two cases — and it also decides what the screen
 * can offer: only the local history can be paged window by window or compared against the window
 * before it, so those controls appear only when they would work. See [ListeningReport].
 */
@Composable
fun StatsScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StatsContent(
        state = state,
        contentPadding = contentPadding,
        onBack = onBack,
        onRetry = viewModel::retry,
        controls = StatsHeroControls(
            period = state.window.period,
            onPeriod = viewModel::setPeriod,
            pageable = state.report?.isPageable == true,
            isLatest = state.window.isLatest,
            onEarlier = viewModel::showEarlier,
            onLater = viewModel::showLater
        )
    )
}

/** The page for [state], as [StatsScreen] shows it; held apart from the view model to be filmed. */
@Composable
internal fun StatsContent(
    state: StatsUiState,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    controls: StatsHeroControls
) {
    val zone = remember { ZoneId.systemDefault() }
    val now = remember(state.window) { System.currentTimeMillis() }
    val allTime = stringResource(R.string.stats_period_all)
    val arrival = rememberArrivalState(arrived = state.report != null)

    LazyColumn(
        contentPadding = contentPadding.listInset(),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "hero") {
            StatsHero(
                topSong = state.report?.topSong,
                controls = controls,
                onBack = onBack,
                topInset = PaddingValues(top = contentPadding.calculateTopPadding())
            )
        }

        state.error?.let { message ->
            item(key = "error") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = stringResource(message), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = onRetry, shapes = ButtonDefaults.shapes()) {
                            Text(stringResource(R.string.common_try_again))
                        }
                    }
                }
            }
        }

        if (state.report == null && state.isLoading) {
            item(key = "loading") { StatsSkeleton(modifier = Modifier.animateItem()) }
        }

        state.report?.let { report ->
            reportBody(
                report = report,
                arrival = arrival,
                windowLabel = report.window.label(now, zone) ?: allTime,
                dayLabel = { millis -> formatDay(millis, zone) },
                // The window's bound is exclusive, and for the open-ended "all" window it is simply now.
                lastDayMillis = if (report.window.isLatest) now else report.window.bounds(now, zone).last - DAY_MS
            )
        }
    }
}

private fun LazyListScope.reportBody(
    report: ListeningReport,
    arrival: ArrivalState,
    windowLabel: String,
    dayLabel: (Long) -> String,
    lastDayMillis: Long
) {
    arriving(key = "summary", arrival, order = 0) { SummaryCard(report, windowLabel) }
    arriving(key = "facts", arrival, order = 1) { SummaryFacts(report) }
    if (report.busiestDay != null || report.artists != null) {
        arriving(key = "more_facts", arrival, order = 2) { MoreFacts(report, dayLabel) }
    }

    val stats = report.stats
    arriving(key = "by_day", arrival, order = 3) {
        val count = stats.byDay.size
        ChartCard(title = stringResource(R.string.stats_last_14_days)) {
            DayBars(
                values = stats.byDay,
                firstLabel = dayLabel(lastDayMillis - (count - 1).coerceAtLeast(0) * DAY_MS),
                lastLabel = if (report.window.isLatest) stringResource(R.string.stats_today) else dayLabel(lastDayMillis),
                lastIsToday = report.window.isLatest
            )
        }
    }
    arriving(key = "by_hour", arrival, order = 4) {
        ChartCard(title = stringResource(R.string.stats_hour), subtitle = stringResource(R.string.stats_your_own_clock)) {
            HourBars(stats.byHour)
        }
    }

    if (stats.byDevice.isNotEmpty()) {
        item(key = "devices_header") { StatsSectionTitle(stringResource(R.string.stats_by_device)) }
        item(key = "devices") { DeviceList(stats.byDevice) }
    }

    item(key = "top_lists") { TopLists(stats) }
}

/**
 * One block of the report, fading in with the list's own item animation and, on the report's
 * arrival, rising into place [order] steps after the first.
 */
private fun LazyListScope.arriving(
    key: String,
    arrival: ArrivalState,
    order: Int,
    content: @Composable () -> Unit
) = item(key = key) {
    Box(modifier = Modifier.animateItem().arrivalRise(arrival, order)) { content() }
}

@Composable
private fun StatsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.sectionTitle,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 12.dp)
    )
}

private val DayMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")

private fun formatDay(millis: Long, zone: ZoneId): String =
    Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().format(DayMonth)

private val DAY_MS = TimeUnit.DAYS.toMillis(1)
