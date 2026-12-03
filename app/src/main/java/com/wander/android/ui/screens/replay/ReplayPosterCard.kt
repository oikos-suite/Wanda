package com.wander.android.ui.screens.replay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtwork
import com.wander.android.ui.components.rememberShelfEntranceScale

/**
 * « Ton année »: the year on one poster, made for the share button above it, laid out like
 * Wrapped's summary card. The top artist's face on top; the top five artists and songs side by
 * side in heavy type, each list headed in small caps; then the minutes as the biggest number on
 * the card, the top genre beside it, and the sound status under a hairline.
 */
@Composable
internal fun ReplayPosterCard(card: ReplayCard.Poster, artwork: ReplayArtwork) {
    ReplayCardFrame(
        kicker = stringResource(R.string.replay_poster_kicker),
        headline = stringResource(R.string.replay_poster_headline, card.year)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PosterGap)
        ) {
            card.artists.firstOrNull()?.let { top ->
                ReplayShapedArt(
                    url = artwork.artist(top),
                    name = top,
                    shape = MaterialShapes.Cookie9Sided,
                    size = PosterArt,
                    modifier = Modifier.scale(rememberShelfEntranceScale(0))
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(PosterGap)) {
                PosterList(stringResource(R.string.replay_poster_artists), card.artists, Modifier.weight(1f))
                PosterList(stringResource(R.string.replay_poster_songs), card.songs, Modifier.weight(1f))
            }
            Hairline()
            Row(horizontalArrangement = Arrangement.spacedBy(PosterGap)) {
                PosterFact(
                    label = stringResource(R.string.replay_poster_minutes),
                    value = "%,d".format(card.minutes),
                    big = true,
                    modifier = Modifier.weight(1f)
                )
                card.genre?.let {
                    PosterFact(stringResource(R.string.replay_poster_genre), it, big = false, Modifier.weight(1f))
                }
            }
            Hairline()
            PosterFact(
                label = stringResource(R.string.replay_poster_status),
                value = stringResource(card.status.title),
                big = false,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PosterList(label: String, lines: List<String>, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LineGap)) {
        PosterLabel(label)
        lines.forEachIndexed { index, line ->
            Row(horizontalArrangement = Arrangement.spacedBy(RankGap), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = replayMuted
                )
                Text(
                    text = line,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PosterFact(label: String, value: String, big: Boolean, modifier: Modifier) {
    Column(modifier = modifier) {
        PosterLabel(label)
        Text(
            text = value,
            style = if (big) {
                MaterialTheme.typography.displaySmallEmphasized
            } else {
                MaterialTheme.typography.headlineSmallEmphasized
            },
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PosterLabel(label: String) {
    Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.labelMediumEmphasized,
        color = replayMuted
    )
}

@Composable
private fun Hairline() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(HairlineHeight)
            .background(LocalContentColor.current.copy(alpha = HAIRLINE_ALPHA))
    )
}

private val PosterArt = 112.dp
private val PosterGap = 14.dp
private val LineGap = 4.dp
private val RankGap = 8.dp
private val HairlineHeight = 1.dp
private const val HAIRLINE_ALPHA = 0.4f
