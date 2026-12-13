package com.wander.android.ui.screens.stats

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.sources.agro.StatsPeriod
import com.wander.android.ui.components.ConnectedGap
import com.wander.android.ui.components.ConnectedSegment

/**
 * The period and the step either side of it as one connected group: ‹ period ▾ ›. The arrows are
 * left out when the source answers for a period rather than a window, so a tap never does nothing.
 */
@Composable
internal fun StatsPeriodStepper(
    period: StatsPeriod,
    onPeriod: (StatsPeriod) -> Unit,
    pageable: Boolean,
    isLatest: Boolean,
    onEarlier: () -> Unit,
    onLater: () -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            horizontalArrangement = Arrangement.spacedBy(ConnectedGap),
            modifier = Modifier.height(StepperHeight).width(if (pageable) PageableWidth else PeriodOnlyWidth)
        ) {
            if (pageable) {
                StepArrow(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    R.string.stats_earlier,
                    first = true,
                    onClick = onEarlier
                )
            }
            PeriodSegment(period, joined = pageable, onClick = { open = true })
            if (pageable) {
                // Present but inert at the newest window, so the group does not reflow on reaching the present.
                StepArrow(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    R.string.stats_later,
                    first = false,
                    enabled = !isLatest,
                    onClick = onLater
                )
            }
        }
        PeriodMenu(
            expanded = open,
            onDismiss = { open = false },
            onPeriod = { entry ->
                open = false
                onPeriod(entry)
            }
        )
    }
}

@Composable
private fun RowScope.StepArrow(
    icon: ImageVector,
    @StringRes label: Int,
    first: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    ConnectedSegment(
        onClick = onClick,
        container = scheme.surfaceContainerHigh,
        content = if (enabled) scheme.onSurface else scheme.outlineVariant,
        outerCorner = StepperHeight / 2,
        first = first,
        last = !first,
        enabled = enabled
    ) { Icon(icon, stringResource(label)) }
}

/** The period's name on screen, from resources rather than the wire enum's English. */
@StringRes
internal fun statsPeriodLabel(period: StatsPeriod): Int = when (period) {
    StatsPeriod.WEEK -> R.string.stats_period_week
    StatsPeriod.MONTH -> R.string.stats_period_month
    StatsPeriod.YEAR -> R.string.stats_period_year
    StatsPeriod.ALL -> R.string.stats_period_all
}

private val StepperHeight = 48.dp
private val PageableWidth = 236.dp
private val PeriodOnlyWidth = 164.dp

private const val PERIOD_WEIGHT = 2.6f

/** The period itself, primary and widest: opens the list of periods. */
@Composable
private fun RowScope.PeriodSegment(period: StatsPeriod, joined: Boolean, onClick: () -> Unit) {
    ConnectedSegment(
        onClick = onClick,
        container = MaterialTheme.colorScheme.primary,
        content = MaterialTheme.colorScheme.onPrimary,
        outerCorner = StepperHeight / 2,
        first = !joined,
        last = !joined,
        baseWeight = PERIOD_WEIGHT
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 6.dp)
        ) {
            Text(
                text = stringResource(statsPeriodLabel(period)),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun PeriodMenu(expanded: Boolean, onDismiss: () -> Unit, onPeriod: (StatsPeriod) -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        StatsPeriod.entries.forEach { entry ->
            DropdownMenuItem(
                text = { Text(stringResource(statsPeriodLabel(entry))) },
                onClick = { onPeriod(entry) }
            )
        }
    }
}
