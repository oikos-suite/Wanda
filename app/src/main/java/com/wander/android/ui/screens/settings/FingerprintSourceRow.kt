package com.wander.android.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.ui.components.RoundBadge
import com.wander.android.ui.components.groupedListItem

/**
 * One source in the "Par source" group: a round badge, its name with "measured / all" at the end,
 * a short line on what it is, and a thin bar of how far measuring has got. Opened, it takes a
 * brighter surface while its songs are listed under the group.
 */
@Composable
internal fun FingerprintSourceRow(
    section: FingerprintSection,
    index: Int,
    count: Int,
    opened: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val surface by animateColorAsState(
        if (opened) scheme.surfaceContainerHigh else scheme.surfaceContainer,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sourceSurface"
    )
    val total = section.rows.size
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .groupedListItem(index, count)
            .background(surface)
            .semantics { selected = opened }
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 80.dp)
            .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            RoundBadge(sourceIcon(section.source), size = 36.dp)
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(section.title),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.fp_source_count, section.indexed, total),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(section.subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                )
                LinearProgressIndicator(
                    progress = { if (total == 0) 0f else section.indexed.toFloat() / total },
                    color = scheme.primary,
                    trackColor = scheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth().height(4.dp)
                )
            }
        }
    }
}

private fun sourceIcon(source: SourceType): ImageVector = when (source) {
    SourceType.NAVIDROME -> Icons.Rounded.Dns
    SourceType.LOCAL -> Icons.Rounded.Smartphone
    else -> Icons.Rounded.Cloud
}
