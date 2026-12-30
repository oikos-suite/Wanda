package com.wander.android.ui.screens.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.network.ConnectivityObserver
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.model.SourceType
import com.wander.android.data.repository.MusicRepository
import com.wander.android.data.repository.SourceReachability
import com.wander.android.data.sources.navidrome.home.HomeAddressChooser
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
import kotlinx.coroutines.flow.withIndex
import kotlinx.coroutines.launch

/** How the app is cut off from part of the library: down to the home server, or to this phone. */
internal enum class Reach { LOCAL_SERVER, NO_CONNECTION, OFFLINE_MODE }

/** What Home says under its greeting while cut off, and how many songs play without the internet. */
@Immutable
internal data class SourceStatus(val reach: Reach, val playable: Int)

/**
 * The line under Home's greeting that says, in words, what the app cannot reach right now and how
 * many songs still play. Rows already dim one by one; this says why, once, where the eye lands
 * first. While everything can be reached there is nothing to say, and [status] is null.
 *
 * Nothing is probed: the state comes from the network callback, the offline switch and the same
 * reachability rule playback and search use. The count is only observed while cut off, so a
 * normal session never re-runs it on every write to the tracks table.
 */
@HiltViewModel
class SourceStatusViewModel @Inject constructor(
    connectivity: ConnectivityObserver,
    secureStorage: SecureStorage,
    homeAddress: HomeAddressChooser,
    private val musicRepository: MusicRepository,
    private val playerConnection: PlayerConnection
) : ViewModel() {

    private val reachability = SourceReachability(connectivity, secureStorage, homeAddress)

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    internal val status: StateFlow<SourceStatus?> =
        combine(connectivity.isOnline, secureStorage.isOfflineMode, homeAddress.state) { online, offlineMode, _ ->
            when {
                offlineMode -> Reach.OFFLINE_MODE
                online -> null
                reachability.isReachable(SourceType.NAVIDROME) -> Reach.LOCAL_SERVER
                else -> Reach.NO_CONNECTION
            }
        }
            .distinctUntilChanged()
            // A lift or a Wi-Fi handover drops the network for a moment; that is not news. The
            // first state is shown at once, since there is nothing on screen yet to keep.
            .withIndex()
            .debounce { if (it.index == 0) 0L else STATUS_SETTLE_MS }
            .map { it.value }
            .flatMapLatest { reach ->
                if (reach == null) {
                    flowOf(null)
                } else {
                    musicRepository.offlineTrackCount().map { SourceStatus(reach, it) }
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
