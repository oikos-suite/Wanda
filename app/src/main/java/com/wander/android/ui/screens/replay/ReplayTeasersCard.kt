package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/** Three counts, landing one after the other: the year's artists, songs and albums. */
@Composable
internal fun ReplayTeasersCard(card: ReplayCard.Teasers) {
    ReplayCardFrame(
        kicker = stringResource(R.string.replay_teasers_kicker),
        headline = stringResource(R.string.replay_teasers_headline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(TeaserGap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Teaser(0, card.artists, pluralStringResource(R.plurals.replay_teasers_artists, card.artists))
            Teaser(1, card.tracks, pluralStringResource(R.plurals.replay_teasers_tracks, card.tracks))
            if (card.albums > 0) {
                Teaser(2, card.albums, pluralStringResource(R.plurals.replay_teasers_albums, card.albums))
            }
        }
    }
}

@Composable
private fun Teaser(index: Int, count: Int, label: String) {
    val beat = rememberBeat(index)
    Column(
        modifier = Modifier.graphicsLayer {
            val shown = beat()
            alpha = shown
            scaleX = BEAT_START_SCALE + (1f - BEAT_START_SCALE) * shown
            scaleY = scaleX
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "%,d".format(count),
            style = MaterialTheme.typography.displayMediumEmphasized.copy(fontWeight = FontWeight.Black),
            color = LocalContentColor.current,
            textAlign = TextAlign.Center
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = replayMuted,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * 0 to 1, starting [BEAT_MS] later for each [index], so each count lands on its own beat the way
 * Wrapped's teasers do. Already 1 under reduced motion.
 */
@Composable
private fun rememberBeat(index: Int): () -> Float {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) return@LaunchedEffect
        delay(index * BEAT_MS)
        progress.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    val still = LocalReplayStill.current
    return { still.or(1f, progress.value) }
}

private val TeaserGap = 24.dp
private const val BEAT_MS = 700L
private const val BEAT_START_SCALE = 0.6f
