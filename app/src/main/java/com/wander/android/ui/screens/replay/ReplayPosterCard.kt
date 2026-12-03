package com.wander.android.ui.screens.replay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtwork

/**
 * « Ton année »: the year on one poster, made for the share button above it, laid out like
 * Wrapped's summary: the top artist's picture, the year big in white, the top five artists and
 * songs side by side, then the minutes and the top genre in the accent.
 */
@Composable
internal fun ReplayPosterCard(card: ReplayCard.Poster, artwork: ReplayArtwork) {
    ReplayCardFrame(headline = null, centred = true) {
        card.artists.firstOrNull()?.let { top ->
            ReplaySquareArt(url = artwork.artist(top), name = top, size = PosterArt)
        }
        Text(
            text = card.year.toString(),
            style = ReplayBigNumber.copy(fontSize = YearSize, lineHeight = YearSize),
            color = ReplayPaper,
            modifier = Modifier.padding(vertical = YearGap).replayRise(RISE_YEAR)
        )
        Row(
            modifier = Modifier.fillMaxWidth().replayRise(RISE_LISTS),
            horizontalArrangement = Arrangement.spacedBy(ColumnGap)
        ) {
            PosterList(stringResource(R.string.replay_poster_artists), card.artists, Modifier.weight(1f))
            PosterList(stringResource(R.string.replay_poster_songs), card.songs, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = FactsTop).replayRise(RISE_FACTS),
            horizontalArrangement = Arrangement.spacedBy(ColumnGap)
        ) {
            PosterFact(stringResource(R.string.replay_poster_minutes), "%,d".format(card.minutes), Modifier.weight(1f))
            card.genre?.let { PosterFact(stringResource(R.string.replay_poster_genre), it, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun PosterList(label: String, lines: List<String>, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LineGap)) {
        PosterLabel(label)
        lines.forEachIndexed { index, line ->
            Text(
                text = "${index + 1}  $line",
                style = Start.copy(fontWeight = FontWeight.Bold, fontSize = LineSize),
                color = ReplayPaper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PosterFact(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LineGap)) {
        PosterLabel(label)
        Text(
            text = value,
            style = FactStyle,
            color = LocalContentColor.current,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PosterLabel(label: String) {
    Text(text = label, style = Start.copy(fontSize = LabelSize), color = replayMuted)
}

private val Start = ReplayBody.copy(textAlign = TextAlign.Start)
private val PosterArt = 216.dp
private val YearSize = 64.sp
private val YearGap = 8.dp
private val ColumnGap = 16.dp
private val FactsTop = 20.dp
private val LineGap = 4.dp
private val LineSize = 17.sp
private val LabelSize = 14.sp
private val FactStyle = ReplayHeadline.copy(
    fontSize = 22.sp,
    lineHeight = 28.sp,
    fontWeight = FontWeight.Black,
    textAlign = TextAlign.Start
)
private const val RISE_YEAR = 2
private const val RISE_LISTS = 3
private const val RISE_FACTS = 4
