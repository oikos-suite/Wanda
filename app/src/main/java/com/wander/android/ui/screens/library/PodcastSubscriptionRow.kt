package com.wander.android.ui.screens.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.database.entity.PodcastEntity
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.groupedListItem

/**
 * One followed feed as a grouped row: its cover, title and author, and auto-download as a round
 * tonal toggle. Press and hold to unsubscribe (also a custom accessibility action), which still
 * asks first.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PodcastSubscriptionRow(
    podcast: PodcastEntity,
    index: Int,
    count: Int,
    onRemove: () -> Unit,
    onAutoDownloadChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val unsubscribe = stringResource(R.string.podcasts_unsubscribe)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .groupedListItem(index, count)
            .combinedClickable(
                role = Role.Button,
                onClick = { onAutoDownloadChange(!podcast.autoDownload) },
                onLongClickLabel = unsubscribe,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRemove()
                }
            )
            .semantics { customActions = listOf(CustomAccessibilityAction(unsubscribe) { onRemove(); true }) }
            .heightIn(min = 76.dp)
            .padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Artwork(
            url = podcast.artworkUrl,
            contentDescription = null,
            sizeDp = ArtworkSize,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.size(ArtworkSize)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = podcast.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            podcast.author?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        AutoDownloadToggle(podcast.autoDownload, onAutoDownloadChange)
    }
}

@Composable
private fun AutoDownloadToggle(on: Boolean, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        checked = on,
        onCheckedChange = onChange,
        shape = CircleShape,
        color = if (on) scheme.primaryContainer else scheme.surfaceContainerHigh,
        contentColor = if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        modifier = Modifier.size(40.dp)
    ) {
        Icon(
            imageVector = if (on) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
            contentDescription = stringResource(
                if (on) R.string.podcasts_auto_download_on else R.string.podcasts_auto_download_off
            ),
            modifier = Modifier.padding(10.dp)
        )
    }
}

private val ArtworkSize = 56.dp
