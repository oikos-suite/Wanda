package com.wander.android.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.audio.fingerprint.AnalysisFailure
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.PillButton
import java.text.NumberFormat

/**
 * The songs that could not be measured, by reason, each with what it means, and one button that
 * tries them all again now. Shown only while there are any.
 */
@Composable
internal fun FingerprintFailures(failures: Map<AnalysisFailure, Int>, onRetry: () -> Unit) {
    val total = failures.values.sum()
    val format = NumberFormat.getIntegerInstance()
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(26.dp))
            .padding(20.dp)
    ) {
        Text(
            text = pluralStringResource(R.plurals.fp_failures_title, total, total),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error
        )
        failures.forEach { (reason, count) ->
            Row(modifier = Modifier.padding(top = 12.dp), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(reason.label), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = stringResource(reason.explanation),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = format.format(count),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
        Text(
            text = stringResource(R.string.fp_failures_retry_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 14.dp)
        )
        PillButton(
            text = stringResource(R.string.fp_retry_now),
            onClick = onRetry,
            icon = Icons.Rounded.Refresh,
            emphasis = ActionEmphasis.TONAL,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

/** A failure's name, as the screen says it. */
@get:StringRes
internal val AnalysisFailure.label: Int
    get() = when (this) {
        AnalysisFailure.UNREACHABLE -> R.string.fp_failure_unreachable
        AnalysisFailure.UNREADABLE -> R.string.fp_failure_unreadable
        AnalysisFailure.INCOMPLETE -> R.string.fp_failure_incomplete
        AnalysisFailure.ERROR -> R.string.fp_failure_error
    }

/** What the failure means, and what usually causes it. */
@get:StringRes
private val AnalysisFailure.explanation: Int
    get() = when (this) {
        AnalysisFailure.UNREACHABLE -> R.string.fp_failure_unreachable_sub
        AnalysisFailure.UNREADABLE -> R.string.fp_failure_unreadable_sub
        AnalysisFailure.INCOMPLETE -> R.string.fp_failure_incomplete_sub
        AnalysisFailure.ERROR -> R.string.fp_failure_error_sub
    }
