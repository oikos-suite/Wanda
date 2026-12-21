package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.DayLog
import com.wander.android.data.model.HistoryTrack
import com.wander.android.data.model.PlayedTrackCount
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.model.YearLog
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.rememberGlass
import com.wander.android.ui.components.selection.RowSwipeActions
import com.wander.android.ui.components.selection.TrackSwipeSteps
import com.wander.android.ui.components.selection.rememberTrackSelectionState
import com.wander.android.ui.components.shotCover
import com.wander.android.ui.theme.WanderTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.random.Random

/** History's own stage on two made-up years of listening, up to the 21st of December 2026. */
@Composable
internal fun HistoryShotPage(dark: Boolean) {
    WanderTheme(dynamicColor = false, darkTheme = dark) {
        CompositionLocalProvider(LocalGlass provides rememberGlass(true)) {
            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                val state = remember { HistoryZoom(HistoryLevel.YEAR, Today) }
                val mover = rememberHistoryMover(state)
                val firstMonth = CalendarGeometry.index(YearMonth.of(2025, 1))
                mover.months = firstMonth..CalendarGeometry.index(YearMonth.from(Today))
                LaunchedEffect(mover) { mover.enter() }
                HistoryStage(
                    state = state,
                    mover = mover,
                    view = HistoryView(
                        years = ShotYears,
                        best = MonthSongs(state.shownMonth, ShotBest),
                        day = DayPlays(state.day, shotPlays(state.day), state.day.minusDays(1))
                    ),
                    contentPadding = PaddingValues(top = 48.dp, bottom = 96.dp),
                    selection = rememberTrackSelectionState(),
                    addToPlaylist = null,
                    selectionActions = emptyList(),
                    actions = historyBarActions(state.level, onSelect = {}, onClear = {}),
                    onBack = {},
                    page = shotDay(mover::showDay),
                    onLongPressSong = {}
                )
            }
        }
    }
}

private fun shotDay(onShowDay: (LocalDate) -> Unit) = DayPageActions(
    onPlay = { _, _ -> },
    onToggleLike = {},
    onLongPress = {},
    onShowDay = onShowDay,
    swipe = { track, enabled, modifier, content ->
        TrackSwipeSteps(
            track = track,
            liked = false,
            enabled = enabled,
            actions = RowSwipeActions(playNext = {}, queue = {}, like = { _, _ -> }, playlist = null),
            modifier = modifier,
            content = content
        )
    }
)

private val Today = LocalDate.of(2026, 12, 21)

private val ShotYears: Map<Int, YearLog> = listOf(2025, 2026).associateWith { year ->
    val random = Random(year)
    val days = generateSequence(LocalDate.of(year, 1, 1)) { it.plusDays(1) }
        .takeWhile { it.year == year && it <= Today }
        .filter { random.nextFloat() > 0.12f || it == Today }
        .associateWith { day ->
            // A month leans on two or three covers, as listening does.
            val cover = if (random.nextFloat() < 0.6f) day.monthValue % 9 + 1 else random.nextInt(9) + 1
            DayLog(plays = random.nextInt(4, 40), artworkUrl = shotCover("$cover"))
        }
    YearLog(year, days)
}

private val ShotSongs = listOf(
    "Ouverture" to "Camille", "Rouge vif" to "Léo", "Marée" to "Manon", "Verdure" to "Yanis",
    "Soleil d’or" to "Camille", "Le départ" to "Inès", "Écho" to "Manon", "Fin d’été" to "Léo", "Coda" to "Inès"
).mapIndexed { i, (title, artist) ->
    UnifiedTrack(
        id = "${i + 1}",
        source = SourceType.NAVIDROME,
        title = title,
        artist = artist,
        durationMs = 214_000L,
        artworkUrl = shotCover("${i + 1}")
    )
}

private val ShotBest = ShotSongs.take(5).mapIndexed { i, track -> PlayedTrackCount(track, 31 - i * 6) }

private fun shotPlays(day: LocalDate): List<HistoryTrack> {
    val evening = day.atTime(23, 12).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    return ShotSongs.mapIndexed { i, track -> HistoryTrack(i.toLong(), evening - i * 11 * 60_000L, track) }
}
