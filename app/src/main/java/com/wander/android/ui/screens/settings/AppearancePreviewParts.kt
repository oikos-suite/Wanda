package com.wander.android.ui.screens.settings

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.Artwork

/** The song's cover, title and artist, as the player's header draws them. */
@Composable
internal fun PreviewHeader(track: PreviewTrack?, ink: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Artwork(
            url = track?.artworkUrl,
            contentDescription = null,
            sizeDp = ARTWORK_SIZE.dp,
            shape = RoundedCornerShape(ARTWORK_RADIUS.dp),
            crossfade = true,
            modifier = Modifier.size(ARTWORK_SIZE.dp)
        )
        Column(modifier = Modifier.padding(start = 14.dp).weight(1f)) {
            Text(
                text = track?.title ?: stringResource(R.string.settings_appearance_preview_idle),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            track?.let {
                Text(
                    text = listOfNotNull(it.artist, it.album?.takeIf(String::isNotBlank)).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ink.copy(alpha = SOFT_ALPHA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** The player's three main buttons, as the player draws them: two soft squares and the cookie. */
@Composable
internal fun PreviewControls(accent: Color, ink: Color, onAccent: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        SoftButton(Icons.Rounded.SkipPrevious, ink)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(PLAY_SIZE.dp)
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(accent)
        ) {
            Icon(Icons.Rounded.Pause, contentDescription = null, tint = onAccent, modifier = Modifier.size(30.dp))
        }
        SoftButton(Icons.Rounded.SkipNext, ink)
    }
}

@Composable
private fun SoftButton(icon: ImageVector, ink: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(SOFT_SIZE.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ink.copy(alpha = SOFT_FILL))
    ) {
        Icon(icon, contentDescription = null, tint = ink)
    }
}

/**
 * A line of lyrics as the player shows the one being sung, with the next words dimmed after it.
 *
 * With [sweep] on, the sung line fills in from the left over and over, the way letter-by-letter
 * lyrics fill in on the player; off, it is lit all at once.
 */
@Composable
internal fun PreviewLyric(ink: Color, sweep: Boolean) {
    val sung = stringResource(R.string.settings_appearance_preview_lyric_sung)
    val next = stringResource(R.string.settings_appearance_preview_lyric_next)
    val lit = if (sweep) {
        val transition = rememberInfiniteTransition(label = "previewSweep")
        val reach by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SWEEP_MS, easing = LinearEasing), RepeatMode.Restart),
            label = "previewSweepReach"
        )
        val edge = reach * (1f + FEATHER)
        Brush.horizontalGradient(
            0f to ink,
            (edge - FEATHER).coerceIn(0f, 1f) to ink,
            edge.coerceIn(0f, 1f) to ink.copy(alpha = DIM_ALPHA),
            1f to ink.copy(alpha = DIM_ALPHA)
        )
    } else {
        Brush.horizontalGradient(listOf(ink, ink))
    }
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(brush = lit, fontWeight = FontWeight.ExtraBold)) { append(sung) }
            append(' ')
            withStyle(SpanStyle(color = ink.copy(alpha = DIM_ALPHA), fontWeight = FontWeight.Medium)) { append(next) }
        },
        style = MaterialTheme.typography.titleMedium
    )
}

private const val ARTWORK_SIZE = 68
private const val ARTWORK_RADIUS = 18
private const val SOFT_ALPHA = 0.7f
private const val PLAY_SIZE = 62
private const val SOFT_SIZE = 44
private const val SOFT_FILL = 0.16f
private const val DIM_ALPHA = 0.4f
private const val FEATHER = 0.12f
private const val SWEEP_MS = 2_400
