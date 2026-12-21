package com.wander.android.ui.screens.library.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.playback.PlaybackCoordinator
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.data.model.HistoryTrack
import com.wander.android.data.model.PlayedTrackCount
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.model.YearLog
import com.wander.android.data.repository.ListeningCalendarRepository
import com.wander.android.data.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Reads the parts of History being looked at: a year and its neighbours, a month, a day. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class HistoryViewModel @Inject constructor(
    private val calendar: ListeningCalendarRepository,
    private val musicRepository: MusicRepository,
    private val playerConnection: PlayerConnection,
    private val playbackCoordinator: PlaybackCoordinator
) : ViewModel() {
    private val year = MutableStateFlow<Int?>(null)
    private val month = MutableStateFlow<YearMonth?>(null)
    private val day = MutableStateFlow<LocalDate?>(null)

    /** How far back History goes; null until it is known. */
    val reach: StateFlow<HistoryReach?> = calendar.firstDay().map(::HistoryReach).whileShown(null)

    /** The year in view and the ones a swipe away. The last ones read stay while the next are. */
    val years: StateFlow<Map<Int, YearLog>> = year.filterNotNull().flatMapLatest { shown ->
        combine((shown - 1..shown + 1).map(calendar::year)) { logs -> logs.associateBy { it.year } }
    }.whileShown(emptyMap())

    val best: StateFlow<MonthSongs?> = month.filterNotNull().flatMapLatest { shown ->
        calendar.mostPlayed(shown, BEST_SHOWN).map { MonthSongs(shown, it) }
    }.whileShown(null)

    val plays: StateFlow<DayPlays?> = day.filterNotNull().flatMapLatest { shown ->
        combine(calendar.plays(shown), calendar.dayBefore(shown)) { plays, before -> DayPlays(shown, plays, before) }
    }.whileShown(null)

    fun show(year: Int, month: YearMonth, day: LocalDate) {
        this.year.value = year
        this.month.value = month
        this.day.value = day
    }

    /** Plays [index] from [tracks], the rest following. */
    fun play(tracks: List<UnifiedTrack>, index: Int) = playerConnection.play(tracks, index)

    fun playNext(track: UnifiedTrack) = playerConnection.playNext(listOf(track))

    fun addToQueue(track: UnifiedTrack) = playerConnection.addToQueue(listOf(track))

    fun startRadio(track: UnifiedTrack) {
        viewModelScope.launch { playbackCoordinator.startRadio(track) }
    }

    /** Takes one play out of the log; it still scrobbles if it has not yet. */
    fun removeEntry(entry: HistoryTrack) {
        viewModelScope.launch { musicRepository.removeFromHistory(entry.historyId) }
    }

    /** Several plays at once, from a selection: each one listen, as [removeEntry] removes one. */
    fun removeEntries(historyIds: List<Long>) {
        viewModelScope.launch { historyIds.distinct().forEach { musicRepository.removeFromHistory(it) } }
    }

    /** Empties the log; plays still waiting to scrobble are still sent. */
    fun clearAll() {
        viewModelScope.launch { musicRepository.clearHistory() }
    }

    fun toggleLike(track: UnifiedTrack) {
        viewModelScope.launch { musicRepository.toggleLike(track) }
    }

    private fun <T> Flow<T>.whileShown(first: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), first)

    private companion object {
        const val BEST_SHOWN = 5
        const val STOP_AFTER_MS = 5_000L
    }
}

/** The first day with anything in History; null inside when there is nothing at all. */
internal data class HistoryReach(val firstDay: LocalDate?)

internal data class MonthSongs(val month: YearMonth, val songs: List<PlayedTrackCount>)

/** A day's plays, newest first, and the last day before it that has any. */
internal data class DayPlays(val day: LocalDate, val plays: List<HistoryTrack>, val dayBefore: LocalDate?)
