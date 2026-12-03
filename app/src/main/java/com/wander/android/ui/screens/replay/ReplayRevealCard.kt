package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtwork
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * The number one artist, told the way a reveal is told: first only the line that someone keeps
 * coming back, then their picture fills the screen, settling from slightly too close, and the
 * name lands over it in the biggest type in the story. Without a picture the name stands on the
 * card's own colour. Under reduced motion, and in a shared picture, it is the reveal straight away.
 */
@Composable
internal fun ReplayRevealCard(card: ReplayCard.TopArtistReveal, artwork: ReplayArtwork) {
    val still = LocalReducedMotion.current
    var revealed by remember { mutableStateOf(still) }
    LaunchedEffect(still) {
        if (!still) {
            delay(TEASE_MS)
            revealed = true
        }
    }
    if (revealed || still) Reveal(card, artwork.artist(card.name)) else Tease()
}

@Composable
private fun Tease() {
    Box(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = Gutter),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = stringResource(R.string.replay_reveal_tease),
            style = ReplayHeadline.copy(fontSize = TeaseSize, lineHeight = TeaseLine),
            modifier = Modifier.replayRise(0)
        )
    }
}

@Composable
private fun Reveal(card: ReplayCard.TopArtistReveal, url: String?) {
    val settle = rememberSettle()
    Box(modifier = Modifier.fillMaxSize()) {
        if (url != null) {
            Artwork(
                url = url,
                contentDescription = card.name,
                sizeDp = PhotoRequest,
                shape = RectangleShape,
                crossfade = true,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val zoom = 1f + (1f - settle()) * ZOOM_FROM
                    scaleX = zoom
                    scaleY = zoom
                    alpha = settle()
                }
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(SHADE_FROM to Color.Transparent, 1f to Shade)))
        }
        val ink = if (url != null) Color.White else LocalContentColor.current
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .safeDrawingPadding()
                .padding(start = Gutter, end = Gutter, bottom = FootClearance),
            verticalArrangement = Arrangement.spacedBy(LineGap)
        ) {
            Text(
                text = stringResource(R.string.replay_reveal_kicker).uppercase(),
                style = ReplayKicker,
                color = RevealAccent,
                modifier = Modifier.replayRise(REVEAL_RISE)
            )
            Text(
                text = card.name,
                style = ReplayBigNumber,
                color = ink,
                maxLines = 2,
                autoSize = TextAutoSize.StepBased(minFontSize = NameMin, maxFontSize = NameMax),
                modifier = Modifier.fillMaxWidth().replayRise(REVEAL_RISE + 1)
            )
            Text(
                text = detail(card),
                style = MaterialTheme.typography.titleMedium,
                color = ink,
                modifier = Modifier.replayRise(REVEAL_RISE + 2)
            )
        }
    }
}

@Composable
private fun detail(card: ReplayCard.TopArtistReveal): String {
    val plays = pluralStringResource(R.plurals.replay_reveal_plays, card.plays.toInt(), card.plays)
    val hours = card.minutes?.let { (it / MINUTES_PER_HOUR).toInt() }?.takeIf { it > 0 } ?: return plays
    return plays + " " + pluralStringResource(R.plurals.replay_reveal_hours, hours, hours)
}

/** From slightly too close and invisible to resting, 0 to 1, read while drawing. */
@Composable
private fun rememberSettle(): () -> Float {
    if (LocalReducedMotion.current) return { 1f }
    val settle = remember { Animatable(0f) }
    LaunchedEffect(Unit) { settle.animateTo(1f, tween(SETTLE_MS, easing = EaseOutQuart)) }
    return { settle.value }
}

internal const val REVEAL_CARD_MS = 9_000
private const val TEASE_MS = 2_600L
private const val SETTLE_MS = 1_400
private const val ZOOM_FROM = 0.12f
private const val MINUTES_PER_HOUR = 60

/** Where the dark wash under the name starts, as a share of the height. */
private const val SHADE_FROM = 0.45f

/** After the picture has mostly settled. */
private const val REVEAL_RISE = 4
private val EaseOutQuart = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)
private val Gutter = 24.dp
private val FootClearance = 96.dp
private val LineGap = 6.dp
private val PhotoRequest = 720.dp
private val TeaseSize = 34.sp
private val TeaseLine = 38.sp
private val NameMin = 40.sp
private val NameMax = 88.sp
private val Shade = Color(0xE6000000)
private val RevealAccent = Color(0xFFFFB020)
