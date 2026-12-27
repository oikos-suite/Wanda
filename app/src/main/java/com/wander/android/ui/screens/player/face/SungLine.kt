package com.wander.android.ui.screens.player.face

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.rememberPlaybackPosition
import com.wander.android.data.model.LyricsState
import com.wander.android.ui.theme.LocalReducedMotion

/**
 * What the pill under the song's name says: the line being sung, or only that there are lyrics when
 * nothing times them. Null for a song without any.
 */
@Composable
internal fun sungWords(
    lyrics: LyricsState,
    /** The line at a moment of the song; null where the lyrics have no timing. */
    lineAt: ((Long) -> String?)?,
    playerConnection: PlayerConnection
): String? {
    if (lyrics !is LyricsState.Present) return null
    return if (lineAt == null) stringResource(R.string.player_lyrics) else lineBeingSung(lineAt, playerConnection)
}

@Composable
private fun lineBeingSung(lineAt: (Long) -> String?, playerConnection: PlayerConnection): String {
    val position = rememberPlaybackPosition(playerConnection, intervalMs = LINE_SAMPLE_MS)
    val line by remember(position, lineAt) { derivedStateOf { lineAt(position.value.positionMs + VOICE_LEAD_MS) } }
    return line ?: stringResource(R.string.lyrics_rest)
}

/**
 * The words being sung, under the song's name; a tap opens them all. With no [words] its place stays
 * empty, rather than moving the title from one song to the next.
 */
@Composable
internal fun SungLine(words: String?, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    Box(modifier.fillMaxWidth().padding(horizontal = 24.dp).height(LineHeight)) {
        if (words != null) LinePill(words, onOpen)
    }
}

@Composable
private fun LinePill(words: String, onOpen: () -> Unit) {
    val label = stringResource(R.string.player_lyrics)
    Surface(
        onClick = onOpen,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().height(LineHeight).semantics { contentDescription = label }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            // Read out at every line it would only talk over the song; the button says what it opens.
            modifier = Modifier.padding(horizontal = 16.dp).clearAndSetSemantics { }
        ) {
            Icon(
                Icons.Rounded.Lyrics,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            RollingWords(words)
        }
    }
}

/** Each line rolls up into the place of the one before it. */
@Composable
private fun RollingWords(words: String) {
    val comes = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val shows = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val leaves = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val still = LocalReducedMotion.current
    AnimatedContent(
        targetState = words,
        transitionSpec = {
            val change = if (still) {
                fadeIn(shows) togetherWith fadeOut(leaves)
            } else {
                (slideInVertically(comes) { it } + fadeIn(shows)) togetherWith
                    (slideOutVertically(comes) { -it } + fadeOut(leaves))
            }
            change using SizeTransform(clip = false) { _, _ -> snap() }
        },
        contentAlignment = Alignment.CenterStart,
        label = "sungLine",
        modifier = Modifier.fillMaxWidth()
    ) { Words(it) }
}

@Composable
private fun Words(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodyLarge,
    fontWeight = FontWeight.SemiBold,
    color = MaterialTheme.colorScheme.onSurface,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis
)

private val LineHeight = 52.dp

/** Lines last seconds: this is soon enough to change on the word, and cheap to keep up. */
private const val LINE_SAMPLE_MS = 200L

/** A line shows on the singer's attack rather than just after it. */
private const val VOICE_LEAD_MS = 120L
