package com.wander.android.ui.screens.queue

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.player.TurningCookiePlayButton
import com.wander.android.ui.components.scrollingTitle
import com.wander.android.ui.theme.heroOverline

/**
 * The top of the queue drawer: the handle, then what is playing with the same turning play button
 * the player has. The drawer's soft cover glow is drawn behind it by [QueueDrawerBody], the way the
 * menus carry theirs, rather than a strip of the cover itself.
 */
@Composable
internal fun QueueNowPlaying(
    track: UnifiedTrack?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onTogglePlay: () -> Unit,
    onLongPressTrack: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 12.dp)
                .size(width = 32.dp, height = 4.dp)
                .background(MaterialTheme.colorScheme.outline, CircleShape)
        )
        if (track != null) {
            NowPlayingLine(
                track = track,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                onTogglePlay = onTogglePlay,
                onLongPressTrack = onLongPressTrack
            )
        }
    }
}

/** "Now playing", the title and the artist, with play/pause beside them. */
@Composable
private fun NowPlayingLine(
    track: UnifiedTrack,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onTogglePlay: () -> Unit,
    onLongPressTrack: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    // The long press opens the track's actions, as it does on every row below. No press at all
    // when there is no row to act on, rather than a control that does nothing.
    val longPress = onLongPressTrack?.let { open ->
        Modifier.combinedClickable(
            role = Role.Button,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
            onLongClickLabel = stringResource(R.string.common_more_options),
            onLongClick = open
        )
    } ?: Modifier
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 20.dp, top = 24.dp, bottom = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
                .then(longPress)
        ) {
            Text(
                text = stringResource(R.string.queue_now_playing),
                style = MaterialTheme.typography.heroOverline,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.padding(top = 2.dp).scrollingTitle()
            )
            if (track.artist.isNotBlank()) {
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        TurningCookiePlayButton(
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            onToggle = onTogglePlay,
            size = PlayButtonSize,
            iconSize = PlayIconSize,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    }
}

private val PlayButtonSize = 64.dp
private val PlayIconSize = 28.dp
