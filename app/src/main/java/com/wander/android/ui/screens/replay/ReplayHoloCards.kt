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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtwork
import com.wander.android.data.replay.ReplayEntry
import com.wander.android.ui.theme.LocalReducedMotion

/**
 * « Ton top artistes »: the five as holographic collectable cards, two above and three below,
 * then their names in a ranked list, like Wrapped's top artists. A slow sheen crosses the cards;
 * under reduced motion they are simply printed.
 */
@Composable
internal fun ReplayTopArtistsCard(card: ReplayCard.TopArtists, artwork: ReplayArtwork) {
    val sheen = rememberSheen()
    ReplayCardFrame(headline = stringResource(R.string.replay_top_artists_headline)) {
        // Room above the first row for the corners the tilt lifts: the content rises in on a layer
        // that, while it fades, is cut to its own bounds.
        Column(modifier = Modifier.padding(top = TiltRoom), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                card.artists.take(TOP_ROW).forEachIndexed { index, entry ->
                    HoloCard(index + 1, entry, artwork.artist(entry.name), BigCard, Tilts[index], sheen)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(CardGap),
                modifier = Modifier.padding(top = RowGap)
            ) {
                card.artists.drop(TOP_ROW).forEachIndexed { offset, entry ->
                    val rank = TOP_ROW + offset + 1
                    HoloCard(rank, entry, artwork.artist(entry.name), SmallCard, Tilts[rank - 1], sheen)
                }
            }
            Column(
                modifier = Modifier.padding(top = ListTop),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                card.artists.forEachIndexed { index, entry ->
                    Row(
                        modifier = Modifier.replayRise(index + 2),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "${index + 1}", style = ReplayBody, color = replayMuted)
                        Text(
                            text = entry.name,
                            style = ListName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = RankGap)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HoloCard(rank: Int, entry: ReplayEntry, url: String?, width: Dp, tilt: Float, sheen: () -> Float) {
    val shape = RoundedCornerShape(CardCorner)
    Box(
        modifier = Modifier
            .rotate(tilt)
            .width(width)
            .height(width * CARD_RATIO)
            .clip(shape)
            .background(Brush.linearGradient(Foil))
            .padding(FoilEdge)
            .clip(RoundedCornerShape(CardCorner - FoilEdge))
            .background(Brush.verticalGradient(listOf(FaceTop, FaceBottom)))
            .drawWithContent {
                drawContent()
                val x = sheen() * size.width * SHEEN_TRAVEL - size.width
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, SheenLight, Color.Transparent),
                        start = Offset(x, 0f),
                        end = Offset(x + size.width * SHEEN_WIDTH, size.height)
                    )
                )
            }
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Column(modifier = Modifier.fillMaxSize().padding(width * PAD_SHARE)) {
                ReplayShapedArt(
                    url = url,
                    name = entry.name,
                    shape = MaterialShapes.Circle,
                    size = width * PHOTO_SHARE,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .border(FoilEdge, Brush.linearGradient(Foil), CircleShape)
                )
                Text(
                    text = entry.name,
                    style = ReplayHeadline.copy(
                        fontSize = (width.value * NAME_SHARE).sp,
                        lineHeight = (width.value * NAME_SHARE * LINE_RATIO).sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Start
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = width * PAD_SHARE).weight(1f)
                )
                Box(Modifier.fillMaxWidth().height(HairlineHeight).background(Color.White.copy(alpha = HAIRLINE_ALPHA)))
                Stats(rank, entry.value)
            }
        }
    }
}

/** The foot of a card: its plays and its rank. */
@Composable
private fun Stats(rank: Int, plays: Long) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = StatGap),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Text(stringResource(R.string.replay_card_plays).uppercase(), style = StatLabelStyle)
            Text("%,d".format(plays), style = StatValueStyle)
        }
        Text("#$rank", style = StatValueStyle)
    }
}

/** 0 to 1 and round again, the sheen's place across the cards. Parked off the card when still. */
@Composable
private fun rememberSheen(): () -> Float {
    if (LocalReducedMotion.current) return { 0f }
    val transition = rememberInfiniteTransition(label = "replaySheen")
    val at by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SHEEN_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "replaySheenAt"
    )
    return { at }
}

/** The holographic foil round the edge: gold, lilac, violet and ice. */
private val Foil = listOf(Color(0xFFF6D77A), Color(0xFFC3B6FF), Color(0xFF7B5CF0), Color(0xFF9FE6F2))
private val FaceTop = Color(0xFF9D8CF8)
private val FaceBottom = Color(0xFF4B39B0)
private val SheenLight = Color(0x40FFFFFF)

/** The first two lean apart, the last three fan out. */
private val Tilts = listOf(-4f, 3f, -5f, 1f, 5f)
private val BigCard = 140.dp
private val SmallCard = 108.dp
private val CardGap = 8.dp
private val TiltRoom = 12.dp
private val RowGap = 8.dp
private val ListTop = 20.dp
private val RankGap = 12.dp
private val CardCorner = 12.dp
private val FoilEdge = 3.dp
private val HairlineHeight = 1.dp
private val StatGap = 4.dp
private const val TOP_ROW = 2
private const val CARD_RATIO = 1.38f
private const val PAD_SHARE = 0.07f
private const val PHOTO_SHARE = 0.5f
private const val NAME_SHARE = 0.11f
private const val LINE_RATIO = 1.1f
private const val HAIRLINE_ALPHA = 0.4f
private const val SHEEN_TRAVEL = 3f
private const val SHEEN_WIDTH = 0.6f
private const val SHEEN_MS = 4_200
private val ListName = ReplayHeadline.copy(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Black)
private val StatLabelStyle = ReplayKicker.copy(fontSize = 6.sp)
private val StatValueStyle = ReplayLabel.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp)
