package com.wander.android.ui.screens.player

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.pressShrink
import com.wander.android.ui.components.rememberPressMorph
import com.wander.android.ui.components.trackPress

/**
 * The foot of the player: what plays next, and the way into the queue, as one of the long-press
 * menu's link rows ("Next" over the song).
 *
 * Always drawn, so the panel never changes height between tracks. With nothing queued after this
 * song it says what happens instead — radio keeps going, or the queue simply ends — rather than
 * leaving a hole where the bar was.
 */
@Composable
internal fun UpNextBar(
    next: UnifiedTrack?,
    isRadioMode: Boolean,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = stringResource(R.string.player_next_up_label)
    val detail = when {
        next == null -> stringResource(if (isRadioMode) R.string.player_next_up_radio else R.string.player_next_up_end)
        next.artist.isBlank() -> next.title
        else -> stringResource(R.string.player_next_up_track, next.title, next.artist)
    }
    val description = when {
        next == null -> stringResource(R.string.player_next_up_fallback_description, detail)
        next.artist.isBlank() -> stringResource(R.string.player_next_up_description_title_only, next.title)
        else -> stringResource(R.string.player_next_up_description, next.title, next.artist)
    }
    val morph = rememberPressMorph()

    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight)
            .trackPress(morph)
            .clip(morph.shape(0, 1))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onOpenQueue)
            .pressShrink(morph)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
    ) {
        UpNextThumb(next, isRadioMode)
        Column(modifier = Modifier.weight(1f).clearAndSetSemantics { }) {
            if (next != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyLarge,
                color = if (next != null) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.Rounded.KeyboardArrowUp,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun UpNextThumb(next: UnifiedTrack?, isRadioMode: Boolean) {
    if (next != null) {
        Artwork(
            url = next.artworkUrl,
            contentDescription = null,
            sizeDp = ThumbSize,
            shape = CircleShape,
            modifier = Modifier.size(ThumbSize)
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(ThumbSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Icon(
                imageVector = if (isRadioMode) Icons.Rounded.Radio else Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val RowHeight = 60.dp
private val ThumbSize = 40.dp
