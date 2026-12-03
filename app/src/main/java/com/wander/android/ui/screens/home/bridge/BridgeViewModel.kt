package com.wander.android.ui.screens.home.bridge

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.data.model.BridgeRadio
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.BridgeRadioRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The bridge sheet on Home: which two tracks it joins, and the radio once it is built. */
@HiltViewModel
class BridgeViewModel @Inject constructor(
    private val repository: BridgeRadioRepository,
    private val playerConnection: PlayerConnection
) : ViewModel() {

    private val _sheet = MutableStateFlow<BridgeSheetState?>(null)
    val sheet: StateFlow<BridgeSheetState?> = _sheet.asStateFlow()

    private var building: Job? = null

    fun open(from: UnifiedTrack, to: UnifiedTrack) {
        building?.cancel()
        _sheet.value = BridgeSheetState(from, to, radio = null)
        building = viewModelScope.launch {
            val radio = repository.bridge(from, to)
            _sheet.value = BridgeSheetState(from, to, radio)
        }
    }

    fun play() {
        val radio = _sheet.value?.radio as? BridgeRadio.Ready ?: return
        playerConnection.play(radio.tracks)
    }

    fun dismiss() {
        building?.cancel()
        _sheet.value = null
    }
}

/** A bridge from [from] to [to]; [radio] is null while it is being built. */
@Immutable
data class BridgeSheetState(val from: UnifiedTrack, val to: UnifiedTrack, val radio: BridgeRadio?)
