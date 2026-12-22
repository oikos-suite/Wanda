package com.wander.android.ui.screens.player.lyrics

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.rememberPagePull

/** The song beside its small cover, and the way back to the player: the button, or a pull down. */
@Composable
internal fun LyricsHeader(song: LyricsSong, opening: LyricsOpening, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .nestedScroll(rememberPagePull(opening))
            // Nothing here scrolls, so all of a drag goes to the pull.
            .scrollable(rememberScrollableState { 0f }, Orientation.Vertical, enabled = opening.isUp)
            .padding(top = HeaderTop, start = ThumbInset + ThumbSize + 16.dp, end = 16.dp)
            .height(ThumbSize)
    ) {
        Column(
            Modifier
                .weight(1f)
                .graphicsLayer {
                    val open = opening.amount.coerceAtMost(1f)
                    alpha = ((open - TEXT_FROM) / (1f - TEXT_FROM)).coerceIn(0f, 1f)
                    translationX = -(1f - open) * TextSlide.toPx()
                }
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        FilledIconButton(
            onClick = { opening.close() },
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = Color.Black.copy(alpha = 0.32f),
                contentColor = Color.White
            ),
            modifier = Modifier
                .padding(start = 12.dp)
                .size(CloseSize)
                .graphicsLayer { alpha = (opening.amount * 2f - 1f).coerceIn(0f, 1f) }
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, stringResource(R.string.player_close_lyrics))
        }
    }
}

internal val HeaderTop = 8.dp
internal val ThumbSize = 56.dp
internal val ThumbInset = 20.dp
private val CloseSize = 48.dp
private val TextSlide = 24.dp

/** The title waits for the cover to be out of its way. */
private const val TEXT_FROM = 0.67f
