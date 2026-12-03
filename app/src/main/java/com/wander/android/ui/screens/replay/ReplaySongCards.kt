package com.wander.android.ui.screens.replay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtwork

// The song cards: the top five as a stair of covers, then the number one on its own.

/**
 * « Ton top titres »: five covers stacked edge to edge, each a step smaller than the one above,
 * with the rank to the left and the title and artist to the right, like Wrapped's top songs.
 */
@Composable
internal fun ReplayTopSongsCard(card: ReplayCard.TopSongs, artwork: ReplayArtwork) {
    ReplayCardFrame(headline = stringResource(R.string.replay_top_songs_headline)) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = StairTop)) {
            card.songs.forEachIndexed { index, entry ->
                val (title, artist) = splitJoinedName(entry.name)
                Row(
                    modifier = Modifier.fillMaxWidth().replayRise(index + 1),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${index + 1}",
                        style = ReplayBody.copy(fontSize = RankSize),
                        color = LocalContentColor.current,
                        modifier = Modifier.width(RankWidth)
                    )
                    ReplaySquareArt(
                        url = artwork.track(title, artist),
                        name = title,
                        size = StairSizes[index.coerceAtMost(StairSizes.lastIndex)]
                    )
                    Column(modifier = Modifier.padding(start = TextGap)) {
                        Text(
                            text = title,
                            style = StairTitle,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (artist.isNotEmpty()) {
                            Text(
                                text = artist,
                                style = ReplayBody.copy(textAlign = TextAlign.Start),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/** « Ton titre n°1 »: the cover big, then the title, the artist and the plays. */
@Composable
internal fun ReplayTopSongCard(card: ReplayCard.TopSong, artwork: ReplayArtwork) {
    ReplayCardFrame(headline = null, centred = true) {
        ReplaySquareArt(url = artwork.track(card.title, card.artist), name = card.title, size = CoverSize)
        Spacer(Modifier.height(CoverGap))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LineGap)
        ) {
            Text(text = stringResource(R.string.replay_song_kicker), style = ReplayHeadline.copy(fontSize = LeadSize))
            Text(
                text = card.title,
                style = ReplayTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.replayRise(RISE_TITLE)
            )
            if (card.artist.isNotEmpty()) {
                Text(text = card.artist, style = ReplayBody.copy(fontWeight = FontWeight.Bold))
            }
            Spacer(Modifier.height(CoverGap))
            Text(text = stringResource(R.string.replay_song_plays_label), style = ReplayLabel, color = replayMuted)
            Text(
                text = "%,d".format(card.plays),
                style = PlaysStyle.replayGlow(LocalContentColor.current),
                modifier = Modifier.replayRise(RISE_PLAYS)
            )
        }
    }
}

/** Largest first, each about a tenth smaller, like steps. */
private val StairSizes = listOf(112.dp, 100.dp, 90.dp, 80.dp, 72.dp)
private val StairTop = 16.dp
private val RankWidth = 32.dp
private val TextGap = 16.dp
private val RankSize = 24.sp
private val CoverSize = 240.dp
private val CoverGap = 12.dp
private val LineGap = 6.dp
private val LeadSize = 22.sp
private val StairTitle = ReplayHeadline.copy(
    fontSize = 18.sp,
    lineHeight = 22.sp,
    fontWeight = FontWeight.Black,
    textAlign = TextAlign.Start
)
private val PlaysStyle = ReplayTitle.copy(fontSize = 44.sp, lineHeight = 44.sp)
private const val RISE_TITLE = 2
private const val RISE_PLAYS = 3
