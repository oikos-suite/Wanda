package com.wander.android.ui.screens.home

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.data.model.ListeningMoment
import com.wander.android.data.model.PastStep
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.ListeningMomentsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Home's pull back in time: the moments each notch reaches, read as soon as a pull starts so the
 * dial can show them under the finger, and the one opened when the pull was let go there.
 */
@HiltViewModel
class TimePullViewModel @Inject constructor(
    private val repository: ListeningMomentsRepository,
    private val playerConnection: PlayerConnection
) : ViewModel() {

    private val _moments = MutableStateFlow<Map<PastStep, ListeningMoment>>(emptyMap())

    /** Every step's moment, as of the last pull. Empty until the first one. */
    val moments: StateFlow<Map<PastStep, ListeningMoment>> = _moments.asStateFlow()

    private val _opened = MutableStateFlow<ListeningMoment?>(null)

    /** The moment Home is showing in place of today, or null for today. */
    val opened: StateFlow<ListeningMoment?> = _opened.asStateFlow()

    private var reading: Job? = null
    private var readAtMs = 0L

    /**
     * Reads every step's moment, at the start of a pull. Skipped when the last read is under a
     * minute old: pulling twice in a row asks the same question twice.
     */
    fun prefetch() {
        val nowMs = SystemClock.elapsedRealtime()
        if (reading?.isActive == true || (readAtMs != 0L && nowMs - readAtMs < FRESH_MS)) return
        readAtMs = nowMs
        reading = viewModelScope.launch {
            val now = ZonedDateTime.now()
            _moments.value = PastStep.entries.associateWith { repository.moment(it, now) }
        }
    }

    /** Shows [step]'s moment, once read: a pull let go before the read finished waits for it. */
    fun open(step: PastStep) {
        viewModelScope.launch {
            reading?.join()
            _opened.value = _moments.value[step] ?: repository.moment(step, ZonedDateTime.now())
        }
    }

    /** Back to today's Home. */
    fun close() {
        _opened.value = null
    }

    fun play(tracks: List<UnifiedTrack>, index: Int) = playerConnection.play(tracks, index)

    private companion object {
        const val FRESH_MS = 60_000L
    }
}
