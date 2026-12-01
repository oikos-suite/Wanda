package com.wander.android.ui.screens.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.network.ConnectivityObserver
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Why only part of the library can play right now. */
internal enum class OfflineReason { OFFLINE_MODE, NO_CONNECTION }

/** What Home says under its greeting while the network is out of reach, and how much still plays. */
@Immutable
internal data class SourceStatus(val reason: OfflineReason, val playable: Int)

/**
 * The line under Home's greeting that says, in words, when the app is cut off and how many songs
 * still play. Rows already dim one by one; this says why, once, where the eye lands first.
 *
 * Nothing is probed: the state comes from the network callback and the offline switch the app
 * already holds. The count is only observed while cut off, so a normal session never re-runs it on
 * every write to the tracks table.
 */
@HiltViewModel
class SourceStatusViewModel @Inject constructor(
    connectivity: ConnectivityObserver,
    secureStorage: SecureStorage,
    private val musicRepository: MusicRepository,
    private val playerConnection: PlayerConnection
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    internal val status: StateFlow<SourceStatus?> =
        combine(connectivity.isOnline, secureStorage.isOfflineMode) { online, offlineMode ->
            when {
                offlineMode -> OfflineReason.OFFLINE_MODE
                !online -> OfflineReason.NO_CONNECTION
                else -> null
            }
        }
            // A lift or a Wi-Fi handover drops the network for a moment; that is not news.
            .debounce(STATUS_SETTLE_MS)
            .distinctUntilChanged()
            .flatMapLatest { reason ->
                if (reason == null) {
                    flowOf(null)
                } else {
                    musicRepository.offlineTrackCount().map { SourceStatus(reason, it) }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** Shuffles what plays without a network into the queue. */
    fun playOffline() {
        viewModelScope.launch {
            val tracks = musicRepository.randomOfflineTracks(OFFLINE_QUEUE_SIZE)
            if (tracks.isNotEmpty()) playerConnection.play(tracks)
        }
    }

    private companion object {
        const val STATUS_SETTLE_MS = 2_000L
        const val STOP_TIMEOUT_MS = 5_000L
        const val OFFLINE_QUEUE_SIZE = 200
    }
}
