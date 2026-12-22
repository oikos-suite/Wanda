package com.wander.android.ui.screens.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.PillButton
import com.wander.android.ui.components.groupedListItem
import com.wander.android.ui.theme.WandaShapes

/** A song somebody handed you, as a grouped row: its cover, who sent it, and a dot while unread. */
@Composable
internal fun SharedWithMeRow(item: ActivityItem.Shared, index: Int, count: Int, onOpen: () -> Unit) {
    val drop = item.drop
    val unread = drop.readAt == null
    ActivityRow(index, count, onOpen) {
        Artwork(
            url = drop.artworkUrl,
            contentDescription = null,
            sizeDp = CoverSize,
            shape = CoverShape,
            modifier = Modifier.size(CoverSize)
        )
        RowText(
            headline = stringResource(R.string.drop_sent_you_a_song, drop.fromUser),
            supporting = "${drop.trackTitle} · ${drop.artistName}",
            bold = unread
        )
        if (unread) {
            Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        }
    }
}

/**
 * Something a followed artist put out, as a grouped row with Play as a pill at its end. The newest
 * one's pill is primary, the rest tonal, so the eye lands on one.
 */
@Composable
internal fun ReleaseRow(
    item: ActivityItem.Release,
    index: Int,
    count: Int,
    resolving: Boolean,
    onOpen: (() -> Unit)?,
    onPlay: () -> Unit
) {
    val release = item.release
    val name = release.title ?: release.album ?: stringResource(R.string.activity_release_something_new)
    ActivityRow(index, count, onOpen) {
        val artwork = item.artworkUrl
        if (artwork != null) {
            Artwork(
                url = artwork,
                contentDescription = null,
                sizeDp = CoverSize,
                shape = CoverShape,
                crossfade = true,
                modifier = Modifier.size(CoverSize)
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(CoverSize)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CoverShape)
            ) {
                Icon(Icons.Rounded.NewReleases, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        val album = release.album?.takeIf { release.title != null && it != release.title }
        RowText(
            headline = stringResource(R.string.social_new_from, release.artist),
            supporting = if (album != null) "$name · $album" else name,
            bold = false
        )
        if (resolving) {
            LoadingIndicator(modifier = Modifier.size(36.dp))
        } else if (release.title != null || release.album != null) {
            PillButton(
                text = stringResource(R.string.activity_listen),
                onClick = onPlay,
                emphasis = if (index == 0) ActionEmphasis.PRIMARY else ActionEmphasis.TONAL
            )
        }
    }
}

@Composable
private fun ActivityRow(index: Int, count: Int, onClick: (() -> Unit)?, content: @Composable RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .groupedListItem(index, count)
            .clickable(role = Role.Button, enabled = onClick != null) { onClick?.invoke() }
            .heightIn(min = 72.dp)
            .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        content = content
    )
}

@Composable
private fun RowScope.RowText(headline: String, supporting: String, bold: Boolean) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = headline,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = supporting,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val CoverSize = 52.dp
private val CoverShape = WandaShapes.medium
