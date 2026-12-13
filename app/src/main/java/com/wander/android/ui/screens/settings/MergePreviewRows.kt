package com.wander.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.model.nameRes
import com.wander.android.data.repository.KeptApartPair
import com.wander.android.data.repository.MergeGroup
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.GroupedItemGap
import com.wander.android.ui.components.PillButton
import com.wander.android.ui.components.groupedItemShape

/**
 * One group the migration would fold together, as a block of rows: a head with the cover, the
 * title and what would happen (or why it is worth a look), then one row per rendition with its
 * source, length and a "Séparer" pill that keeps it apart from the rest.
 */
@Composable
internal fun MergeGroupBlock(group: MergeGroup, onKeepApart: (UnifiedTrack) -> Unit) {
    val count = group.renditions.size + 1
    Column(
        verticalArrangement = Arrangement.spacedBy(GroupedItemGap),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
    ) {
        GroupHead(group, groupedItemShape(0, count))
        group.renditions.forEachIndexed { index, rendition ->
            RenditionRow(rendition, groupedItemShape(index + 1, count), onKeepApart = { onKeepApart(rendition) })
        }
    }
}

@Composable
private fun GroupHead(group: MergeGroup, shape: Shape) {
    BlockRow(shape) {
        Artwork(
            url = group.renditions.first().artworkUrl,
            contentDescription = null,
            sizeDp = CoverSize,
            shape = CoverShape,
            modifier = Modifier.size(CoverSize)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val news = groupNews(group)
            Text(
                text = news?.let { stringResource(R.string.merge_group_line, group.artist, it) } ?: group.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RenditionRow(rendition: UnifiedTrack, shape: Shape, onKeepApart: () -> Unit) {
    BlockRow(shape) {
        Spacer(modifier = Modifier.width(CoverSize))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(rendition.source.nameRes),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = clock(rendition.durationMs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (rendition.isLiked) {
                    Icon(
                        Icons.Rounded.Favorite,
                        contentDescription = stringResource(R.string.track_info_status_liked),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp).size(14.dp)
                    )
                }
            }
        }
        PillButton(
            text = stringResource(R.string.merge_split),
            onClick = onKeepApart,
            icon = Icons.AutoMirrored.Rounded.CallSplit,
            height = 32.dp
        )
    }
}

/** One pinned pair, alone in its own group, and the way back. */
@Composable
internal fun KeptApartRow(pair: KeptApartPair, onRejoin: () -> Unit) {
    BlockRow(
        groupedItemShape(0, 1),
        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = GroupedItemGap),
        minHeight = 64.dp
    ) {
        Artwork(
            url = pair.a.artworkUrl,
            contentDescription = null,
            sizeDp = CoverSize,
            shape = CoverShape,
            modifier = Modifier.size(CoverSize)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = pair.a.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${rendition(pair.a)} · ${rendition(pair.b)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        PillButton(
            text = stringResource(R.string.merge_rejoin),
            onClick = onRejoin,
            icon = Icons.AutoMirrored.Rounded.Undo,
            emphasis = ActionEmphasis.SECONDARY,
            height = 32.dp
        )
    }
}

@Composable
private fun BlockRow(
    shape: Shape,
    modifier: Modifier = Modifier,
    minHeight: Dp = 56.dp,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, shape)
            .heightIn(min = minHeight)
            .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        content = content
    )
}

/**
 * Why the group is worth a look when something disagrees, else the plays it would bring together;
 * null when there is neither.
 */
@Composable
private fun groupNews(group: MergeGroup): String? = when {
    group.albums.size > 1 ->
        stringResource(R.string.merge_review_different_albums, group.albums.joinToString(", "))
    group.needsReview ->
        stringResource(R.string.merge_review_lengths_differ, (group.durationSpreadMs / MS_PER_S).toInt())
    group.combinedPlays > 0 -> stringResource(R.string.settings_plays_would_combine, group.combinedPlays)
    else -> null
}

@Composable
private fun rendition(track: UnifiedTrack): String =
    "${stringResource(track.source.nameRes)} — ${clock(track.durationMs)}"

private fun clock(ms: Long): String = "%d:%02d".format(ms / MS_PER_MIN, (ms % MS_PER_MIN) / MS_PER_S)

private val CoverSize = 48.dp
private val CoverShape = RoundedCornerShape(14.dp)
private const val MS_PER_S = 1000
private const val MS_PER_MIN = 60_000
