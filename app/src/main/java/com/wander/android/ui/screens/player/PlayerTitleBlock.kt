package com.wander.android.ui.screens.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
    val onOpenArtist: (() -> Unit)?,
    /** Opens the album named beside the artist, where it leads somewhere. */
    val onOpenAlbum: (() -> Unit)?
)

/**
 * At the foot of the cover, where it fades into the page: the title, large, under it the artist and the
 * album as the ways to their pages, and the [heart], which always belongs to the playing track, whatever name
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
                    style = MaterialTheme.typography.headlineLargeEmphasized.copy(fontSize = 38.sp, lineHeight = 46.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.scrollingTitle()
                )
                ArtistLine(track, song)
            }
        }
        Box(Modifier.padding(start = 12.dp)) { heart() }
    }
}

/** The artist takes the room they need, and the album what is left of it. */
@Composable
private fun ArtistLine(track: UnifiedTrack, song: TitledSong) = Row(verticalAlignment = Alignment.CenterVertically) {
    val scheme = MaterialTheme.colorScheme
    if (track.artist.isNotBlank()) NamedPlace(track.artist, scheme.primary, FontWeight.SemiBold, song.onOpenArtist)
    // A single is its own album: its name is right above.
    val album = track.album?.takeUnless { it.isBlank() || it.equals(track.title, ignoreCase = true) }
    if (album != null) {
        Spacer(Modifier.width(10.dp))
        NamedPlace(album, scheme.onSurfaceVariant, FontWeight.Medium, song.onOpenAlbum)
    }
}

@Composable
private fun NamedPlace(name: String, color: Color, weight: FontWeight, onOpen: (() -> Unit)?) = Text(
    text = name,
    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
    fontWeight = weight,
    color = color,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier
        .clip(MaterialTheme.shapes.extraSmall)
        .clickable(role = Role.Button, enabled = onOpen != null) { onOpen?.invoke() }
        .padding(vertical = 6.dp)
)
