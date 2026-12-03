package com.wander.android.ui.screens.replay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtwork

/**
 * The top artists pinned to a wall: number one as a big polaroid, the next four as smaller ones in
 * two rows, each a little crooked under a strip of tape, rising into place one after another.
 */
@Composable
internal fun ReplayTopArtistsCard(card: ReplayCard.TopArtists, artwork: ReplayArtwork) {
    val top = card.artists.first()
    val rest = card.artists.drop(1)

    ReplayCardFrame(
        kicker = stringResource(R.string.replay_artists_kicker),
        headline = stringResource(R.string.replay_artists_headline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(WallGap)
        ) {
            Polaroid(1, top.name, artwork.artist(top.name), BigArt, TILTS[0], Modifier.replayRise(RISE_FROM))
            rest.chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(WallGap)) {
                    pair.forEachIndexed { column, entry ->
                        val rank = row * 2 + column + 2
                        Polaroid(
                            rank = rank,
                            name = entry.name,
                            url = artwork.artist(entry.name),
                            art = SmallArt,
                            tilt = TILTS[(rank - 1) % TILTS.size],
                            modifier = Modifier.replayRise(RISE_FROM + rank - 1)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Polaroid(rank: Int, name: String, url: String?, art: Dp, tilt: Float, modifier: Modifier) {
    Box(modifier = modifier.rotate(tilt), contentAlignment = Alignment.TopCenter) {
        CompositionLocalProvider(LocalContentColor provides PolaroidInk) {
            Column(
                modifier = Modifier
                    .padding(top = TapeOverlap)
                    .shadow(PolaroidLift, PolaroidShape)
                    .background(PolaroidPaper, PolaroidShape)
                    .padding(start = Frame, end = Frame, top = Frame, bottom = Frame / 2)
                    .width(art),
                verticalArrangement = Arrangement.spacedBy(CaptionGap)
            ) {
                ReplayShapedArt(url = url, name = name, shape = MaterialShapes.Square, size = art)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$rank",
                        style = ReplayHeadline.copy(fontSize = RankSize, lineHeight = RankSize),
                        color = RankAccent
                    )
                    Text(
                        text = name,
                        style = ReplayHeadline.copy(fontSize = NameSize, lineHeight = NameSize),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = CaptionGap)
                    )
                }
            }
        }
        // The tape, across the top edge.
        Box(
            modifier = Modifier
                .rotate(-tilt * 2)
                .width(art / 2)
                .height(TapeHeight)
                .background(Tape)
        )
    }
}

private val TILTS = listOf(-2f, 3f, -3f, 2f, -1.5f)
private const val RISE_FROM = 0
private val BigArt = 148.dp
private val SmallArt = 104.dp
private val WallGap = 18.dp
private val Frame = 8.dp
private val CaptionGap = 6.dp
private val TapeOverlap = 10.dp
private val TapeHeight = 20.dp
private val PolaroidLift = 6.dp
private val PolaroidShape = RoundedCornerShape(2.dp)
private val RankSize = 20.sp
private val NameSize = 15.sp
private val PolaroidPaper = Color(0xFFF7F3EA)
private val PolaroidInk = Color(0xFF1C1B1F)
private val RankAccent = Color(0xFFE5532D)
private val Tape = Color(0xB3E9DFC4)
