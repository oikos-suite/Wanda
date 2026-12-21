package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.core.work.HistoryImportState
import com.wander.android.data.history.HistoryImportSource
import com.wander.android.ui.components.GroupedCard
import com.wander.android.ui.components.WandaSwitch
import com.wander.android.ui.components.identifierKeyboard
import java.text.NumberFormat

/**
 * One row under the scrobbling services, and the sheet it opens: bring a Last.fm or ListenBrainz
 * history into Wanda. What the row says follows the last import, so a finished one is reported
 * where it was started.
 */
@Composable
internal fun HistoryImportSection(viewModel: HistoryImportViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }

    if (open) HistoryImportSheet(viewModel, state, onDismiss = { open = false })

    GroupedCard(
        items = listOf<@Composable () -> Unit>({
            SettingsRow(
                title = stringResource(R.string.history_import_title),
                subtitle = rowSubtitle(state),
                onClick = { open = true },
                icon = Icons.Rounded.History
            )
        })
    )
}

@Composable
private fun rowSubtitle(state: HistoryImportState): String = when (state.phase) {
    HistoryImportState.Phase.IDLE -> stringResource(R.string.history_import_subtitle)
    HistoryImportState.Phase.RUNNING -> stringResource(R.string.history_import_running, count(state.read))
    HistoryImportState.Phase.DONE -> stringResource(R.string.history_import_done_row, count(state.added))
    HistoryImportState.Phase.FAILED -> stringResource(R.string.history_import_failed_row)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryImportSheet(viewModel: HistoryImportViewModel, state: HistoryImportState, onDismiss: () -> Unit) {
    var source by rememberSaveable { mutableStateOf(viewModel.preferredSource()) }
    var user by rememberSaveable(source) { mutableStateOf(viewModel.connectedUser(source)) }
    var keepOverlap by rememberSaveable { mutableStateOf(false) }
    val running = state.phase == HistoryImportState.Phase.RUNNING

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = Gutter, end = Gutter, bottom = Gutter),
            verticalArrangement = Arrangement.spacedBy(Gap)
        ) {
            Text(
                text = stringResource(
                    if (state.phase == HistoryImportState.Phase.DONE) {
                        R.string.history_import_finished
                    } else {
                        R.string.history_import_title
                    }
                ),
                style = MaterialTheme.typography.headlineSmallEmphasized
            )
            SourcePicker(source, enabled = !running, onPick = { source = it })
            OutlinedTextField(
                value = user,
                onValueChange = { user = it },
                enabled = !running,
                singleLine = true,
                keyboardOptions = identifierKeyboard(),
                label = { Text(stringResource(R.string.history_import_account)) },
                modifier = Modifier.fillMaxWidth()
            )
            KeepOverlapRow(keepOverlap, enabled = !running, onChange = { keepOverlap = it })
            if (state.phase == HistoryImportState.Phase.IDLE) {
                ImportButton(user, onClick = { viewModel.start(source, user, keepOverlap) })
            } else {
                Progress(state)
                if (!running) ImportButton(user, onClick = { viewModel.start(source, user, keepOverlap) })
            }
        }
    }
}

@Composable
private fun SourcePicker(source: HistoryImportSource, enabled: Boolean, onPick: (HistoryImportSource) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        HistoryImportSource.entries.forEachIndexed { index, option ->
            SegmentedButton(
                selected = source == option,
                onClick = { onPick(option) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index, HistoryImportSource.entries.size),
                label = { Text(stringResource(option.label)) }
            )
        }
    }
}

@Composable
private fun ImportButton(user: String, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = user.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.history_import_start))
    }
}

/** The counts, under a bar while it runs, and the reason when it stopped short. */
@Composable
private fun Progress(state: HistoryImportState) {
    if (state.phase == HistoryImportState.Phase.RUNNING) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    Row(modifier = Modifier.fillMaxWidth()) {
        Count(state.read, R.string.history_import_read, Modifier.weight(1f))
        Count(state.added, R.string.history_import_added, Modifier.weight(1f))
        Count(state.alreadyThere, R.string.history_import_already, Modifier.weight(1f))
    }
    if (state.phase == HistoryImportState.Phase.FAILED) {
        Text(
            text = stringResource(
                R.string.history_import_failed,
                state.error ?: stringResource(R.string.history_import_stopped)
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun Count(value: Int, label: Int, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(count(value), style = MaterialTheme.typography.titleLarge)
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun count(value: Int): String = NumberFormat.getIntegerInstance().format(value)

private val HistoryImportSource.label: Int
    get() = when (this) {
        HistoryImportSource.LASTFM -> R.string.scrobbling_lastfm
        HistoryImportSource.LISTENBRAINZ -> R.string.scrobbling_listenbrainz
    }

private val Gutter = 24.dp
private val Gap = 16.dp

/** Whether plays already in the history are counted again. */
@Composable
private fun KeepOverlapRow(keep: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.toggleable(
            value = keep,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onChange
        )
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.history_import_keep), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.history_import_keep_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        WandaSwitch(checked = keep, enabled = enabled)
    }
}
