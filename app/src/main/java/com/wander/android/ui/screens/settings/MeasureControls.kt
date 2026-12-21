package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ConnectedGap
import com.wander.android.ui.components.ConnectedSegment
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.WandaMenu

/**
 * Pause (or resume) and "when to measure", joined under the summary card: square at the top where
 * they meet it, round at the foot. Pause is the wide one, an action on what is happening now; the
 * battery opens the rules that decide when measuring runs on its own.
 */
@Composable
internal fun MeasureControls(paused: Boolean, onPausedChange: (Boolean) -> Unit, rules: MeasureRules) {
    val scheme = MaterialTheme.colorScheme
    val size = ConnectedSize.ROW
    Row(
        horizontalArrangement = Arrangement.spacedBy(ConnectedGap),
        modifier = Modifier.padding(top = ConnectedGap).height(size.height)
    ) {
        ConnectedSegment(
            onClick = { onPausedChange(!paused) },
            container = scheme.primary,
            content = scheme.onPrimary,
            outerCorner = size.outerCorner,
            first = true,
            last = false,
            baseWeight = PAUSE_WEIGHT,
            joinedTop = true
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Icon(
                    if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(if (paused) R.string.fp_resume_measuring else R.string.fp_pause_measuring),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        RulesSegment(rules)
    }
}

@Composable
private fun RowScope.RulesSegment(rules: MeasureRules) {
    var open by remember { mutableStateOf(false) }
    val size = ConnectedSize.ROW
    ConnectedSegment(
        onClick = { open = true },
        container = MaterialTheme.colorScheme.surfaceContainerHighest,
        content = MaterialTheme.colorScheme.onSurface,
        outerCorner = size.outerCorner,
        first = false,
        last = true,
        joinedTop = true
    ) {
        Icon(
            Icons.Rounded.BatteryChargingFull,
            contentDescription = stringResource(R.string.fp_when_to_measure),
            modifier = Modifier.size(22.dp)
        )
        // Inside the segment, so the menu opens from the battery itself.
        WandaMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.settings_measure_over_mobile_data)) },
                trailingIcon = { Checkbox(checked = rules.onMobileData, onCheckedChange = null) },
                onClick = { rules.onMobileDataChange(!rules.onMobileData) }
            )
            rules.onRecheckModel?.let { recheck ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_re_check_model)) },
                    onClick = {
                        open = false
                        recheck()
                    }
                )
            }
        }
    }
}

private const val PAUSE_WEIGHT = 2.4f
