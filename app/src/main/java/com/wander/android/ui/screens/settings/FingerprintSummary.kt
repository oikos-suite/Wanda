package com.wander.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.core.notification.WorkEta
import java.text.NumberFormat

/**
 * How much of the library is recognisable, as one card: the count large beside its total, a wavy
 * bar while a song is being measured, and one line saying what is happening. Pause and the rules of
 * when to measure hang from the card's foot as one connected pair.
 */
@Composable
internal fun FingerprintSummary(
    state: FingerprintsUiState,
    onPausedChange: (Boolean) -> Unit,
    rules: MeasureRules
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer, CardShape)
                .padding(20.dp)
        ) {
            Count(state.embedded, state.total)
            if (state.total > 0) {
                // The wave is the difference between "this is moving" and "this is where it
                // stopped": flat the moment measuring is paused, without waiting for the run to end.
                LinearWavyProgressIndicator(
                    progress = { state.embedded.toFloat() / state.total },
                    amplitude = { if (state.processing != null && !state.isPaused) 1f else 0f },
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
                )
            }
            StatusLine(state)
        }
        MeasureControls(paused = state.isPaused, onPausedChange = onPausedChange, rules = rules)
    }
}

@Composable
private fun Count(embedded: Int, total: Int) {
    val format = NumberFormat.getIntegerInstance()
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = format.format(embedded),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 48.sp, lineHeight = 48.sp),
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.alignByBaseline()
        )
        Text(
            text = stringResource(R.string.fp_of_total, format.format(total)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.alignByBaseline()
        )
    }
    Text(
        text = pluralStringResource(R.plurals.fp_recognisable_songs, embedded),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = 4.dp)
    )
}

/**
 * What is happening now, always: measuring, waiting and on what, or done. A still bar with no
 * word under it was the one state nobody could read, so every state has its sentence.
 */
@Composable
private fun StatusLine(state: FingerprintsUiState) {
    val remaining = state.total - state.embedded - state.failed
    val title = state.processing?.track?.title.orEmpty()
    val text = when (state.activity) {
        FingerprintActivity.PAUSED -> stringResource(R.string.settings_paused_nothing_being_measured_until)
        FingerprintActivity.NO_MODEL -> stringResource(R.string.fp_status_no_model)
        FingerprintActivity.MEASURING -> listOfNotNull(
            state.left?.let { WorkEta.phrase(LocalResources.current, it) },
            if (state.lanes > 1) {
                stringResource(R.string.fp_measuring_parallel, state.lanes, title)
            } else {
                stringResource(R.string.fp_measuring_track, title)
            }
        ).joinToString(" · ")
        FingerprintActivity.WAITING_NETWORK -> stringResource(R.string.fp_status_waiting_network)
        FingerprintActivity.WAITING_BATTERY -> stringResource(R.string.fp_status_waiting_battery)
        FingerprintActivity.STARTING -> pluralStringResource(R.plurals.fp_status_starting, remaining, remaining)
        FingerprintActivity.RETRY_LATER -> stringResource(R.string.fp_status_retry_later)
        FingerprintActivity.DONE -> stringResource(R.string.fp_status_done)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 10.dp)
    )
}

/** Round at the top like a group's first row; the controls under it close the group. */
private val CardShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
