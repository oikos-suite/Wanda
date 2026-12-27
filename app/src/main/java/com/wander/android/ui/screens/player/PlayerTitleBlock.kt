package com.wander.android.ui.screens.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.scrollingTitle

/** The song whose name the player shows, and where the name leads. */
internal class TitledSong(
    /** Runs ahead of the playing track while the cover carousel is mid-swipe, so the text follows it. */
    val shown: UnifiedTrack,
    /**
     * Its place in play order, not its queue index: the covers are laid out in play order, and under
     * shuffle the two disagree, so the text slid in from the wrong side.
     */
    val position: Int,
    /**
     * Opens the artist by name (no id), the page that gathers them from every source. Null when the
     * line names no artist at all: a radio station that announced no song shows its own name there.
     */
    val onOpenArtist: (() -> Unit)?
)

/**
 * At the foot of the cover, where it melts into the page: the title, large, the artist under it as
 * the way to their page, and the [heart], which always belongs to the playing track, whatever name
 * is up.
 */
@Composable
internal fun PlayerTitleBlock(song: TitledSong, modifier: Modifier = Modifier, heart: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(start = 24.dp, end = 16.dp)
    ) {
        TrackTextTransition(song.shown, song.position, Modifier.weight(1f)) { track ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineLargeEmphasized.copy(fontSize = 34.sp, lineHeight = 42.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.scrollingTitle()
                )
                ArtistLine(track, song.onOpenArtist)
            }
        }
        Box(Modifier.padding(start = 12.dp)) { heart() }
    }
}

@Composable
private fun ArtistLine(track: UnifiedTrack, onOpenArtist: (() -> Unit)?) {
    val leads = onOpenArtist != null && track.artist.isNotBlank()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(role = Role.Button, enabled = leads) { onOpenArtist?.invoke() }
    ) {
        Text(
            text = track.artist,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (leads) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
