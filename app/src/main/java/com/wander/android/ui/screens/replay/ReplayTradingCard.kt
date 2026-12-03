package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtistCard
import com.wander.android.ui.theme.LocalReducedMotion

/**
 * One artist as a collectible card: the face and rank on the front, the year with them on the
 * back. [turn] is 0 for the front and 180 for the back; the caller animates it.
 *
 * The holographic edge is a sweep of the scheme's three accents turning slowly, so it shimmers in
 * the wallpaper's colours. It stands still under reduced motion.
 */
@Composable
internal fun ReplayTradingCard(
    card: ReplayArtistCard,
    rank: Int,
    artUrl: String?,
    turn: () -> Float,
    modifier: Modifier = Modifier
) {
    val still = LocalReplayStill.current
    HoloCard(
        modifier = modifier.graphicsLayer {
            // Held still for sharing, a card part-way round shows whichever face it was nearer.
            rotationY = turn().let { still.or(if (it > HALF_TURN) FULL_TURN_Y else 0f, it) }
            cameraDistance = CAMERA_DISTANCE * density
        }
    ) {
        val backShowing = turn() > HALF_TURN
        if (backShowing) {
            // Turned back round, so the back reads left to right instead of mirrored.
            Box(Modifier.fillMaxSize().graphicsLayer { rotationY = FULL_TURN_Y }) { CardBack(card) }
        } else {
            CardFront(card, rank, artUrl)
        }
    }
}

/** A card still face down in the pack. */
@Composable
internal fun ReplayCardBackside(modifier: Modifier = Modifier) {
    HoloCard(modifier = modifier) {
        Text(
            modifier = Modifier.align(Alignment.Center),
            text = stringResource(R.string.replay_title),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** The card's body: its size, surface, holographic wash and edge, and inner padding. */
@Composable
private fun HoloCard(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    val holo = listOf(c.primary, c.tertiary, c.secondary, c.inversePrimary, c.primary)
    val shimmer = rememberShimmer()
    Box(
        modifier = modifier
            .size(CardWidth, CardHeight)
            .clip(CardShape)
            .background(c.surfaceContainerHighest)
            .drawWithContent {
                drawContent()
                rotate(shimmer()) {
                    drawCircle(Brush.sweepGradient(holo), radius = size.maxDimension, alpha = HOLO_WASH)
                }
            }
            .border(HoloEdge, Brush.sweepGradient(holo), CardShape)
            .padding(CardPadding),
        content = content
    )
}

@Composable
private fun CardFront(card: ReplayArtistCard, rank: Int, artUrl: String?) {
    val ink = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.replay_pack_rank, rank),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            fontWeight = FontWeight.Black,
            color = ink,
            modifier = Modifier.align(Alignment.Start)
        )
        ReplayShapedArt(url = artUrl, name = card.name, shape = MaterialShapes.Cookie9Sided, size = ArtSize)
        Text(
            text = card.name,
            style = MaterialTheme.typography.titleLargeEmphasized,
            fontWeight = FontWeight.Black,
            color = ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CardBack(card: ReplayArtistCard) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(BackGap, Alignment.CenterVertically)
    ) {
        Text(
            text = card.name,
            style = MaterialTheme.typography.titleMediumEmphasized,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Stat(
            stringResource(R.string.replay_pack_plays),
            pluralStringResource(R.plurals.replay_play_count, card.plays.toInt(), card.plays)
        )
        Stat(
            stringResource(R.string.replay_pack_minutes),
            pluralStringResource(R.plurals.replay_pack_minutes_value, card.minutes.toInt(), card.minutes)
        )
        Stat(stringResource(R.string.replay_pack_top_track), card.topTrack)
        MonthNames.getOrNull(card.peakMonth - 1)?.let { month ->
            Stat(stringResource(R.string.replay_pack_peak_month), stringResource(month))
        }
        Stat(stringResource(R.string.replay_pack_since), formatReplayDay(card.firstPlayMillis))
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** The holographic sweep's angle, read in the draw phase. Still under reduced motion. */
@Composable
private fun rememberShimmer(): () -> Float {
    if (LocalReducedMotion.current) return { 0f }
    val still = LocalReplayStill.current
    val transition = rememberInfiniteTransition(label = "replayHolo")
    val degrees by transition.animateFloat(
        initialValue = 0f,
        targetValue = FULL_CIRCLE,
        animationSpec = infiniteRepeatable(tween(SHIMMER_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "replayHoloDegrees"
    )
    return { still.or(0f, degrees) }
}

private val CardWidth = 232.dp
private val CardHeight = 324.dp
private val CardShape = RoundedCornerShape(20.dp)
private val CardPadding = 16.dp
private val HoloEdge = 4.dp
private val ArtSize = 150.dp
private val BackGap = 8.dp
private const val HALF_TURN = 90f
private const val FULL_TURN_Y = 180f
private const val FULL_CIRCLE = 360f
private const val CAMERA_DISTANCE = 12f
private const val SHIMMER_MS = 6_000
private const val HOLO_WASH = 0.12f
