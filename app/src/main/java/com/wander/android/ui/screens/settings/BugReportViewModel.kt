package com.wander.android.ui.screens.settings

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.R
import com.wander.android.core.network.fileReason
import com.wander.android.core.text.UiText
import com.wander.android.core.text.uiText
import com.wander.android.data.report.BugReport
import com.wander.android.data.repository.BugReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
internal data class BugReportUiState(
    /** Null until it is built, which is when the page opens and never before. */
    val report: BugReport? = null,
    val failure: UiText? = null
)

@HiltViewModel
internal class BugReportViewModel @Inject constructor(private val reports: BugReportRepository) : ViewModel() {

    private val _state = MutableStateFlow(BugReportUiState())
    val state: StateFlow<BugReportUiState> = _state.asStateFlow()

    private val _shares = Channel<Uri>(Channel.CONFLATED)

    /** A report written out, ready for the share sheet. */
    val shares: Flow<Uri> = _shares.receiveAsFlow()

    init {
        viewModelScope.launch { build() }
    }

    /** Shares the very report on screen, not a newer one nobody has read. */
    fun share() {
        val report = _state.value.report ?: return
        viewModelScope.launch {
            reports.shareableFile(report)
                .onSuccess { _shares.send(it) }
                .onFailure { fail(R.string.bug_report_share_failed, it) }
        }
    }

    fun deleteCrashes() {
        viewModelScope.launch {
            reports.deleteCrashes()
                .onSuccess { build() }
                .onFailure { fail(R.string.bug_report_delete_failed, it) }
        }
    }

    private suspend fun build() {
        reports.build()
            .onSuccess { _state.value = BugReportUiState(it) }
            .onFailure { fail(R.string.bug_report_build_failed, it) }
    }

    private fun fail(what: Int, cause: Throwable) =
        _state.update { it.copy(failure = uiText(what, cause.fileReason())) }
}
