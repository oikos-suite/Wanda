package com.wander.android.ui.screens.replay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.replay.ReplaySong

/** The sound button's state and what it does, handed down to the story's controls. */
@Immutable
internal data class ReplaySoundControl(val isMuted: Boolean = false, val onToggleMute: () -> Unit = {})

/** What the cards can ask of the screen. */
@Immutable
internal data class ReplayCardActions(
    val onSave: () -> Unit,
    val onSaveAndPurge: () -> Unit,
    val onDone: () -> Unit,
    val onPlayGenre: (String) -> Unit,
    val onPickYear: (Int) -> Unit
)

/**
 * "♪ Title · Artist" for the song under the card. Not a control: the sound button sits with the
 * story's other controls, so this never covers a card's own buttons with something to press.
 */
@Composable
internal fun ReplayNowPlayingPill(song: ReplaySong?, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = song != null, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        val shown = song ?: return@AnimatedVisibility
        Text(
            text = stringResource(R.string.replay_now_playing, shown.title, shown.artist),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .widthIn(max = PillMaxWidth)
                .clip(CircleShape)
                .background(LocalContentColor.current.copy(alpha = PILL_ALPHA))
                .padding(horizontal = PillPaddingH, vertical = PillPaddingV)
        )
    }
}

private val PillMaxWidth = 320.dp
private val PillPaddingH = 14.dp
private val PillPaddingV = 6.dp
private const val PILL_ALPHA = 0.16f
