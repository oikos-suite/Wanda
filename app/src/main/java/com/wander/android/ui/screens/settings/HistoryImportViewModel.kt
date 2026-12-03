package com.wander.android.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.security.SecureStorage
import com.wander.android.core.work.HistoryImportScheduler
import com.wander.android.core.work.HistoryImportState
import com.wander.android.data.history.HistoryImportSource
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Importing listening history from Last.fm or ListenBrainz, from Settings › External. */
@HiltViewModel
internal class HistoryImportViewModel @Inject constructor(
    private val scheduler: HistoryImportScheduler,
    private val secureStorage: SecureStorage
) : ViewModel() {

    val state: StateFlow<HistoryImportState> = scheduler.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HistoryImportState())

    /** The account name already connected for [source], to fill the field in with. */
    fun connectedUser(source: HistoryImportSource): String = when (source) {
        HistoryImportSource.LASTFM -> secureStorage.scrobbling.lastFm.value.username
        HistoryImportSource.LISTENBRAINZ -> secureStorage.scrobbling.listenBrainz.value.username
    }.orEmpty()

    /** The service to offer first: the one connected, ListenBrainz when both or neither are. */
    fun preferredSource(): HistoryImportSource {
        val scrobbling = secureStorage.scrobbling
        val onlyLastFm = scrobbling.lastFm.value.isConnected && !scrobbling.listenBrainz.value.isConnected
        return if (onlyLastFm) HistoryImportSource.LASTFM else HistoryImportSource.LISTENBRAINZ
    }

    fun start(source: HistoryImportSource, user: String, keepOverlap: Boolean) =
        scheduler.start(source, user.trim(), keepOverlap)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
