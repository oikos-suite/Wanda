package com.wander.android.ui.screens.library.soundmap

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.Artwork

/**
 * The song under the finger: its cover, a word on what is happening (chosen, playing, or the radio
 * it started), its title and artist, and a moving wave while it plays. Before any song is touched,
 * one line on how the map is played.
 */
@Composable
internal fun SoundMapCard(pick: SoundMapPick?, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(CardHeight)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(24.dp))
            .padding(start = 12.dp, end = 16.dp)
    ) {
        if (pick == null) {
            Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = stringResource(R.string.soundmap_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Picked(pick)
        }
    }
}

@Composable
private fun RowScope.Picked(pick: SoundMapPick) {
    Artwork(
        url = pick.track.artworkUrl,
        contentDescription = null,
        sizeDp = CoverSize,
        shape = RoundedCornerShape(14.dp),
        // Artwork fills what it is given: without a size, the cover took the whole card.
        modifier = Modifier.size(CoverSize)
    )
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = kicker(pick),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = pick.track.title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = artistLine(pick),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    if (pick.mode != SoundMapPick.Mode.CHOSEN) Wave(MaterialTheme.colorScheme.primary)
}

@Composable
private fun kicker(pick: SoundMapPick): String = stringResource(
    when (pick.mode) {
        SoundMapPick.Mode.CHOSEN -> R.string.soundmap_kicker_chosen
        SoundMapPick.Mode.PREVIEW -> R.string.soundmap_kicker_preview
        SoundMapPick.Mode.RADIO -> R.string.soundmap_kicker_radio
    }
)

@Composable
private fun artistLine(pick: SoundMapPick): String =
    if (pick.mode == SoundMapPick.Mode.RADIO && pick.others > 0) {
        pluralStringResource(R.plurals.soundmap_radio_others, pick.others, pick.track.artist, pick.others)
    } else {
        pick.track.artist
    }

/** A short wave running left, the card's sign that the song is heard. */
@Composable
private fun Wave(color: Color) {
    val shift by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(WAVE_PERIOD_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "waveShift"
    )
    Canvas(modifier = Modifier.size(width = 48.dp, height = 12.dp).clipToBounds()) {
        val wavelength = 16.dp.toPx()
        val amplitude = size.height / 2 - 2.dp.toPx()
        val path = Path()
        var x = -wavelength * shift
        path.moveTo(x, size.height / 2)
        while (x < size.width) {
            val quarter = wavelength / QUARTERS
            path.quadraticTo(x + quarter, size.height / 2 - amplitude, x + 2 * quarter, size.height / 2)
            path.quadraticTo(wavelength - quarter + x, size.height / 2 + amplitude, x + wavelength, size.height / 2)
            x += wavelength
        }
        drawPath(path, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    }
}

private val CardHeight = 76.dp
private val CoverSize = 52.dp
private const val WAVE_PERIOD_MS = 900
private const val QUARTERS = 4
