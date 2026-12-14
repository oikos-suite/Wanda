package com.wander.android.ui.screens.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.repository.ListeningReport
import com.wander.android.ui.components.GroupedInnerRadius
import com.wander.android.ui.components.GroupedItemGap
import com.wander.android.ui.components.GroupedOuterRadius
import com.wander.android.ui.components.RollingNumber
import com.wander.android.ui.components.RoundBadge
import com.wander.android.ui.theme.displayStatHuge

/**
 * The one figure the window is summed up by, how it moved, and which dates it covers: the top of
 * a group whose rows below ([SummaryFacts]) say which devices and how long. Paging between windows
 * lives in the hero's stepper, beside the period it pages.
 */
@Composable
internal fun SummaryCard(report: ListeningReport, windowLabel: String) {
    Surface(
        shape = RoundedCornerShape(
            topStart = GroupedOuterRadius,
            topEnd = GroupedOuterRadius,
            bottomStart = GroupedInnerRadius,
            bottomEnd = GroupedInnerRadius
        ),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                RollingNumber(
                    text = report.songsPlayed.value.toString(),
                    style = MaterialTheme.typography.displayStatHuge,
                    color = MaterialTheme.colorScheme.primary
                )
                report.songsPlayed.changePercent?.let { ChangePill(it) }
            }
            Text(
                text = stringResource(R.string.stats_songs_played_in, windowLabel),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** The rows under [SummaryCard]: which devices the figures cover, and how long was listened. */
@Composable
internal fun SummaryFacts(report: ListeningReport) {
    val colors = MaterialTheme.colorScheme
    val perDay = report.playsPerDay?.value?.toString() ?: stringResource(R.string.stats_value_unknown)
    val scope = if (report.isFleetWide) R.string.stats_scope_fleet_short else R.string.stats_scope_device_short
    val scopeDetail = if (report.isFleetWide) R.string.stats_scope_fleet_detail else R.string.stats_scope_device_detail
    val listened = formatListeningTime(report.listenedSeconds.value)
    Column(
        verticalArrangement = Arrangement.spacedBy(GroupedItemGap),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = GroupedItemGap)
    ) {
        FactRow(
            icon = Icons.Rounded.Devices,
            badge = colors.surfaceContainerHighest to colors.primary,
            headline = stringResource(scope),
            supporting = stringResource(scopeDetail),
            shape = RoundedCornerShape(GroupedInnerRadius)
        )
        FactRow(
            icon = Icons.Rounded.Schedule,
            badge = colors.primaryContainer to colors.onPrimaryContainer,
            headline = stringResource(R.string.stats_listened_time_value, listened),
            supporting = stringResource(R.string.stats_plays_per_day_value, perDay),
            shape = RoundedCornerShape(
                topStart = GroupedInnerRadius,
                topEnd = GroupedInnerRadius,
                bottomStart = GroupedOuterRadius,
                bottomEnd = GroupedOuterRadius
            ),
            change = report.listenedSeconds.changePercent
        )
    }
}

@Composable
private fun FactRow(
    icon: ImageVector,
    badge: Pair<Color, Color>,
    headline: String,
    supporting: String,
    shape: Shape,
    change: Int? = null
) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 60.dp).padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            RoundBadge(icon = icon, size = 36.dp, container = badge.first, content = badge.second)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            change?.let { ChangeLabel(it, MaterialTheme.typography.labelLarge) }
        }
    }
}

/** The change beside the big figure, as a small tinted pill. Same sign and colour rule as [ChangeLabel]. */
@Composable
private fun ChangePill(changePercent: Int) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when {
        changePercent > 0 -> colors.primaryContainer to colors.onPrimaryContainer
        changePercent < 0 -> colors.errorContainer to colors.onErrorContainer
        else -> colors.surfaceContainerHighest to colors.onSurfaceVariant
    }
    Surface(shape = CircleShape, color = container, contentColor = content) {
        Text(
            text = changeText(changePercent),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * `+15%` or `-8%`.
 *
 * Coloured by direction, and the sign is written out as well — colour alone is not a difference
 * everyone can see, and the sign is what the figure actually means.
 */
@Composable
internal fun ChangeLabel(changePercent: Int, style: TextStyle, modifier: Modifier = Modifier) {
    val color = when {
        changePercent > 0 -> MaterialTheme.colorScheme.primary
        changePercent < 0 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = changeText(changePercent),
        style = style,
        color = color,
        modifier = modifier
    )
}

@Composable
private fun changeText(changePercent: Int): String =
    stringResource(if (changePercent > 0) R.string.stats_change_up else R.string.stats_change_down, changePercent)
