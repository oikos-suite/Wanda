package com.wander.android.ui.screens.player

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The box the thumb is laid out in.
 *
 * The slot is sized for the *largest* the thumb ever gets, so growing it under a finger does not
 * change the slider's own measurement and shift the track beneath it.
 */
internal val ThumbSlotSize = 24.dp

/** At rest, a bar that marks the place without covering the wave that runs up to it. */
internal val RestingThumbWidth = 4.dp
internal val RestingThumbHeight = 22.dp

/** Half the thumb slot — the padding the slider keeps clear at each end of the track. */
internal val TrackInset = ThumbSlotSize / 2

/** A little more of it while a finger holds it. */
internal val ScrubbingThumbWidth = 6.dp
internal val ScrubbingThumbHeight = 24.dp

/** The empty space between the thumb and each segment of the track. */
private val ThumbGap = 6.dp

/** The unplayed segment's own thickness — the wavy/linear indicator sets the played side's. */
private val UnplayedTrackHeight = 4.dp

/** `Modifier.weight` rejects exactly 0 — the floor keeps a segment from vanishing at either end. */
private const val MinTrackWeight = 0.001f

/**
 * The seek bar's thumb: a short upright bar, whose [width] and [height] the caller animates as a
 * finger takes it.
 */
@Composable
internal fun SeekBarThumb(width: Dp, height: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
    )
}

/**
 * The seek bar's track: a visible break either side of the thumb rather than one continuous bar.
 * The row splits at [fraction] — where the slider centres the thumb — and each segment keeps half
 * of [thumbWidth] plus [ThumbGap] clear of that point, so the gap follows the thumb as it morphs.
 * The wave (the playing state, not decoration) runs only on the played segment, which is fully
 * "there" for the width it's given, so it's drawn at a fixed `progress = 1f`.
 *
 * Nothing in here may fill the available height: the slider measures its track slot with whatever
 * height the parent column has left, and a single `fillMaxHeight` turned the seek bar into the
 * tallest thing on the player, squeezing the cover out of its own area.
 */
@Composable
internal fun SeekBarTrack(
    fraction: Float,
    showWavy: Boolean,
    amplitude: Animatable<Float, *>,
    thumbWidth: Dp
) {
    val clearance = thumbWidth / 2 + ThumbGap
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .weight(fraction.coerceAtLeast(MinTrackWeight))
                .padding(end = clearance)
        ) {
            if (showWavy) {
                LinearWavyProgressIndicator(
                    progress = { 1f },
                    amplitude = { amplitude.value },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LinearProgressIndicator(progress = { 1f }, modifier = Modifier.fillMaxWidth())
            }
        }
        Box(
            modifier = Modifier
                .weight((1f - fraction).coerceAtLeast(MinTrackWeight))
                .padding(start = clearance)
                .height(UnplayedTrackHeight)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50))
        )
    }
}
