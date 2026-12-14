package com.wander.android.ui.screens.library.soundmap

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.database.dao.TrackDao
import com.wander.android.core.database.dao.TrackFeatureDao
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.AcousticFeatureRepository
import com.wander.android.data.soundmap.SoundMapLayout
import com.wander.android.data.soundmap.SoundMapPoint
import com.wander.android.data.soundmap.SoundMapPreview
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch

/** The library as the map draws it. */
@Immutable
internal data class SoundMapUiState(
    val points: List<SoundMapPoint> = emptyList(),
    /** Library songs not measured yet, so not on the map. */
    val pending: Int = 0,
    val isLoading: Boolean = true
)

/** What the card under the map shows. */
@Immutable
internal data class SoundMapPick(
    val index: Int,
    val track: UnifiedTrack,
    val mode: Mode,
    /** How many other songs came with it, once a radio is started from its corner. */
    val others: Int = 0
) {
    enum class Mode {
        /** Under the finger, not heard yet. */
        CHOSEN,

        /** Under the finger, and playing. */
        PREVIEW,

        /** Let go of: its corner of the map is playing. */
        RADIO
    }
}

/**
 * The sound map: every measured library song placed by tempo and energy, a preview of the one
 * under the finger, and the radio of its corner when the finger lets go.
 */
@HiltViewModel
internal class SoundMapViewModel @Inject constructor(
    featureDao: TrackFeatureDao,
    private val trackDao: TrackDao,
    private val preview: SoundMapPreview
) : ViewModel() {

    val state: StateFlow<SoundMapUiState> = combine(
        featureDao.mapPointsFlow(AcousticFeatureRepository.EXTRACTOR_VERSION)
            // At most one new layout every few seconds: while the library is measured every song
            // done re-lays the whole map, and the finger's index must keep naming the same song.
            .conflate()
            .transform { emit(it); delay(LAYOUT_REFRESH_MS) }
            .map(SoundMapLayout::place),
        featureDao.unmappedCountFlow(AcousticFeatureRepository.EXTRACTOR_VERSION)
    ) { points, pending -> SoundMapUiState(points, pending, isLoading = false) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SoundMapUiState())

    private val _pick = MutableStateFlow<SoundMapPick?>(null)
    val pick: StateFlow<SoundMapPick?> = _pick.asStateFlow()

    private var hovering: Job? = null

    /** The finger is on the [index]th point: show it, and play it once the finger rests there. */
    fun hover(index: Int) {
        if (index == _pick.value?.index && _pick.value?.mode != SoundMapPick.Mode.RADIO) return
        val id = state.value.points.getOrNull(index)?.trackId ?: return
        hovering?.cancel()
        hovering = viewModelScope.launch {
            val track = trackDao.getTrackById(id)?.toUnifiedTrack() ?: return@launch
            val heard = preview.isPreviewing
            _pick.value = SoundMapPick(index, track, if (heard) SoundMapPick.Mode.PREVIEW else SoundMapPick.Mode.CHOSEN)
            // Sliding across the map plays only where the finger stops, not every song it crosses.
            delay(if (heard) SWITCH_DELAY_MS else PREVIEW_DELAY_MS)
            if (!preview.allowed) return@launch
            preview.preview(track)
            _pick.value = _pick.value?.takeIf { it.index == index }?.copy(mode = SoundMapPick.Mode.PREVIEW)
        }
    }

    /** The finger let go: a song that was being heard starts the radio of its corner. */
    fun release() {
        hovering?.cancel()
        if (preview.isPreviewing) radioHere()
    }

    /** The gesture was taken away (the page swiped, the screen left): put the queue back. */
    fun cancel() {
        hovering?.cancel()
        preview.cancel()
        _pick.value = _pick.value?.copy(mode = SoundMapPick.Mode.CHOSEN)
    }

    /** Plays the chosen song alone. */
    fun playChosen() {
        val chosen = _pick.value ?: return
        preview.keep(listOf(chosen.track))
    }

    /** Plays the chosen song, then the songs nearest it on the map. */
    fun radioHere() {
        val chosen = _pick.value ?: return
        val ids = SoundMapLayout.around(state.value.points, chosen.index, RADIO_SIZE)
        viewModelScope.launch {
            val byId = trackDao.getTracksByIds(ids).associateBy { it.id }
            val tracks = ids.mapNotNull { byId[it]?.toUnifiedTrack() }
            preview.keep(tracks)
            _pick.value = chosen.copy(mode = SoundMapPick.Mode.RADIO, others = tracks.size - 1)
        }
    }

    override fun onCleared() {
        preview.cancel()
    }

    private companion object {
        /** How long the finger rests on a song before it is heard. */
        const val PREVIEW_DELAY_MS = 350L

        /** Once one is playing, how long before the next song under the finger takes over. */
        const val SWITCH_DELAY_MS = 250L

        /** The song let go on, and the songs nearest it. */
        const val RADIO_SIZE = 25

        /** The shortest time between two layouts of the map while songs are being measured. */
        const val LAYOUT_REFRESH_MS = 15_000L
    }
}
