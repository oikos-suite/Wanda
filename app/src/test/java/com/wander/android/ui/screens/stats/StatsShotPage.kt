package com.wander.android.ui.screens.stats

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.data.repository.BusiestDay
import com.wander.android.data.repository.ListeningReport
import com.wander.android.data.repository.StatsWindow
import com.wander.android.data.repository.TopSong
import com.wander.android.data.repository.Trend
import com.wander.android.data.sources.agro.AgroStats
import com.wander.android.data.sources.agro.StatEntry
import com.wander.android.ui.components.shotCover
import com.wander.android.ui.theme.WanderTheme
import java.util.concurrent.TimeUnit

/**
 * The real statistics page ([StatsContent]) for [state], which the film swaps: loading, a week's
 * report, the week before. "Earlier" moves to that week, as the view model would once it has it.
 */
@Composable
internal fun StatsShotPage(state: MutableState<StatsUiState>) {
    WanderTheme(dynamicColor = false, darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            val shown = state.value
            StatsContent(
                state = shown,
                contentPadding = PaddingValues(top = 24.dp),
                onBack = {},
                onRetry = {},
                controls = StatsHeroControls(
                    period = shown.window.period,
                    onPeriod = {},
                    pageable = true,
                    isLatest = shown.window.isLatest,
                    onEarlier = { state.value = weekOf(shown, earlier = true) },
                    onLater = { state.value = weekOf(shown, earlier = false) }
                )
            )
        }
    }
}

private fun weekOf(shown: StatsUiState, earlier: Boolean) = StatsUiState(
    report = shotReport(earlier),
    window = if (earlier) shown.window.earlier() else shown.window.later(),
    isLoading = false
)

/** This week's figures, or the week before's: fewer plays, a quieter evening. */
internal fun shotReport(earlier: Boolean): ListeningReport {
    val window = StatsWindow(offset = if (earlier) 1 else 0)
    val days = if (earlier) EarlierDays else ThisWeekDays
    val hours = Hours.map { if (earlier) it * 3 / 4 else it }
    val seconds = days.takeLast(7).sum()
    return ListeningReport(
        window = window,
        stats = AgroStats(
            secondsToday = days.last(),
            secondsWeek = seconds,
            secondsTotal = seconds * 40,
            playCount = if (earlier) 289 else 342,
            streakDays = 12,
            topArtists = listOf(StatEntry("Kavinsky", 41), StatEntry("M83", 33), StatEntry("Beach House", 28)),
            topAlbums = listOf(StatEntry("OutRun", 30), StatEntry("Bloom", 22)),
            topTracks = listOf(StatEntry("Nightcall", 14), StatEntry("Midnight City", 11)),
            byDay = days,
            byHour = hours,
            byDevice = emptyList()
        ),
        isFleetWide = false,
        topSong = TopSong(null, "Nightcall", "Kavinsky", shotCover("1"), 3_120),
        songsPlayed = if (earlier) Trend(289, -6) else Trend(342, 18),
        listenedSeconds = if (earlier) Trend(seconds, -9) else Trend(seconds, 12),
        playsPerDay = if (earlier) Trend(41, -6) else Trend(49, 18),
        busiestDay = BusiestDay(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(2), Trend(if (earlier) 63 else 81)),
        artists = if (earlier) Trend(49, -4) else Trend(57, 16)
    )
}

private const val MIN = 60L
private val ThisWeekDays = listOf(48, 62, 35, 80, 95, 120, 70, 55, 66, 90, 74, 130, 150, 110).map { it * MIN }
private val EarlierDays = listOf(40, 52, 60, 45, 70, 85, 48, 62, 35, 80, 95, 120, 70, 55).map { it * MIN }
private val Hours = listOf(
    2, 0, 0, 0, 0, 0, 1, 8, 22, 14, 9, 7, 12, 10, 8, 9, 14, 25, 38, 52, 60, 44, 26, 10
).map { it * MIN }
