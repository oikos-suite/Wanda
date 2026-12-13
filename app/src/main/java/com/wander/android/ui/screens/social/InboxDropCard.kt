package com.wander.android.ui.screens.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.sources.agro.AgroDrop
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.ConnectedGroup
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.MenuAction
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle

/**
 * The track a drop carries, in the menus' language: cover, title and artist, then one connected row
 * — Play, labelled and widest, then add to queue and the drop's other actions as icon segments.
 * While the track is being found, a loading indicator sits where the eye already is.
 */
@Composable
internal fun DropTrackCard(
    drop: AgroDrop,
    isResolving: Boolean,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onMore: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Artwork(
                url = drop.artworkUrl,
                contentDescription = drop.trackTitle,
                sizeDp = 52.dp,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(52.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = drop.trackTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = drop.artistName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isResolving) LoadingIndicator(modifier = Modifier.size(32.dp))
        }
        val play = stringResource(R.string.inbox_drop_play)
        val queue = stringResource(R.string.common_add_queue)
        val more = stringResource(R.string.common_more_options)
        val actions = listOf(
            MenuAction(Icons.Rounded.PlayArrow, play, ActionEmphasis.PRIMARY, onClick = onPlay),
            MenuAction(Icons.AutoMirrored.Rounded.QueueMusic, queue, ActionEmphasis.SECONDARY, onClick = onQueue),
            MenuAction(Icons.Rounded.MoreHoriz, more, ActionEmphasis.SECONDARY, onClick = onMore)
        )
        ConnectedGroup(
            actions = actions,
            size = ConnectedSize.COMPACT,
            weights = listOf(2f, 1f, 1f),
            text = { if (it.emphasis == ActionEmphasis.PRIMARY) it.label else "" },
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        )
    }
}

/**
 * When a drop was sent, as the bubble's foot shows it: the time alone today, the date with it
 * before. Null for a stamp the server wrote in a form this cannot read, so nothing is shown.
 */
internal fun dropTime(createdAt: String): String? {
    val at = try {
        OffsetDateTime.parse(createdAt).atZoneSameInstant(ZoneId.systemDefault())
    } catch (_: DateTimeParseException) {
        return null
    }
    val style = if (at.toLocalDate() == LocalDate.now()) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    } else {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
    }
    return at.format(style)
}
