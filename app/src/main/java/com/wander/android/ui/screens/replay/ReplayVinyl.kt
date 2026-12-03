package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.replay.ReplayEntry
import com.wander.android.ui.theme.LocalReducedMotion

/**
 * The year's genres pressed into a record: each genre a coloured groove whose length is its share
 * of the plays, drawn out from nothing as the record turns. A legend of coloured dots names them,
 * and every one of them, like the button above, plays a library song of that genre when tapped:
 * the card's own taps, not the story's.
 */
@Composable
internal fun ReplayGenresCard(card: ReplayCard.Genres, onPlay: (String) -> Unit) {
    val top = card.genres.first().name
    val total = card.genres.sumOf { it.value }.coerceAtLeast(1L)

    ReplayCardFrame(
        kicker = stringResource(R.string.replay_genres_kicker),
        headline = top
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(VinylGap)
        ) {
            Record(card.genres, total)
            Text(
                text = stringResource(R.string.replay_genres_play, top),
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(LocalContentColor.current.copy(alpha = CHIP_ALPHA))
                    .clickable(role = Role.Button) { onPlay(top) }
                    .padding(horizontal = ChipPaddingH, vertical = ChipPaddingV)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LegendGap),
                verticalArrangement = Arrangement.spacedBy(LegendGap)
            ) {
                card.genres.forEachIndexed { index, genre -> LegendItem(index, genre, total, onPlay) }
            }
        }
    }
}

@Composable
private fun Record(genres: List<ReplayEntry>, total: Long) {
    val spin = rememberSpin(RECORD_TURN_MS)
    val drawn = rememberDrawn()
    val label = LocalContentColor.current
    Canvas(modifier = Modifier.size(RecordSize)) {
        val radius = size.minDimension / 2
        drawCircle(Vinyl, radius)
        // Fine grooves across the whole face.
        for (groove in 1..GROOVES) {
            val at = LABEL_FRACTION + (1 - LABEL_FRACTION) * groove / (GROOVES + 1)
            drawCircle(Groove, radius * at, style = Stroke(1f))
        }
        val band = radius * (1 - LABEL_FRACTION) / (genres.size + 1)
        rotate(spin()) {
            genres.forEachIndexed { index, genre ->
                val ring = radius - band * (index + 1)
                drawArc(
                    color = genreColour(index),
                    startAngle = START_ANGLE,
                    sweepAngle = FULL_TURN * genre.value / total * drawn(),
                    useCenter = false,
                    topLeft = Offset(center.x - ring, center.y - ring),
                    size = Size(ring * 2, ring * 2),
                    style = Stroke(width = band * ARC_FRACTION, cap = StrokeCap.Round)
                )
            }
        }
        drawCircle(label, radius * LABEL_FRACTION)
        drawCircle(Vinyl, radius * HOLE_FRACTION)
    }
}

@Composable
private fun LegendItem(index: Int, genre: ReplayEntry, total: Long, onPlay: (String) -> Unit) {
    Row(
        modifier = Modifier.clip(CircleShape).clickable(role = Role.Button) { onPlay(genre.name) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(DotSize).clip(CircleShape).background(genreColour(index)))
        Text(
            text = stringResource(R.string.replay_genre_share, genre.name, genre.value * PERCENT / total),
            style = ReplayKicker,
            modifier = Modifier.padding(start = DotGap)
        )
    }
}

/** How far the grooves have been drawn, 0 to 1, read while drawing. */
@Composable
private fun rememberDrawn(): () -> Float {
    if (LocalReducedMotion.current) return { 1f }
    val drawn = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drawn.animateTo(1f, tween(DRAW_MS, delayMillis = DRAW_DELAY_MS)) }
    return { drawn.value }
}

/** Bright inks that read on the black record whatever the card's own colours are. */
private fun genreColour(index: Int): Color = GenreInks[index % GenreInks.size]

private val GenreInks = listOf(
    Color(0xFFC6F24E), Color(0xFFFF6FB5), Color(0xFF4EA8FF), Color(0xFFFFA62B), Color(0xFFB18CFF)
)
private val Vinyl = Color(0xFF141414)
private val Groove = Color(0x1FFFFFFF)
private val RecordSize = 240.dp
private val VinylGap = 16.dp
private val LegendGap = 10.dp
private val DotSize = 10.dp
private val DotGap = 6.dp
private val ChipPaddingH = 16.dp
private val ChipPaddingV = 8.dp
private const val CHIP_ALPHA = 0.16f
private const val GROOVES = 18
private const val LABEL_FRACTION = 0.3f
private const val HOLE_FRACTION = 0.04f
private const val ARC_FRACTION = 0.7f
private const val START_ANGLE = -90f
private const val FULL_TURN = 360f
private const val PERCENT = 100L
private const val RECORD_TURN_MS = 9_000
private const val DRAW_MS = 1_400
private const val DRAW_DELAY_MS = 400
