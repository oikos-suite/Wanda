package com.wander.android.ui.screens.replay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtwork

// The circle's card: the anthem a group of friends shared, and who found what first.
//
// Every picture is optional. [ReplayArtwork] only knows what this device has seen, and a name it
// cannot picture is drawn as its initial on a shape rather than a stock placeholder.

/**
 * The circle's year: its anthem, whoever found it first, and the friend whose taste lines up best.
 *
 * Every line is optional because every part of it is: a circle with no shared anthem is a real
 * circle, and the card shows what it has rather than placeholders for what it does not.
 */
@Composable
internal fun ReplayCircleCard(card: ReplayCard.Circle, artwork: ReplayArtwork) {
    val circle = card.circle

    ReplayCardFrame(
        centred = true,
        headline = pluralStringResource(
            R.plurals.replay_circle_headline,
            circle.members.size,
            circle.members.size
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(RowGap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (circle.anthemTitle != null && circle.anthemArtist != null) {
                ReplayShapedArt(
                    url = artwork.track(circle.anthemTitle, circle.anthemArtist),
                    name = circle.anthemTitle,
                    shape = MaterialShapes.Circle,
                    size = AnthemArt,
                    spinning = true
                )
                CircleLine(
                    label = stringResource(R.string.replay_circle_anthem),
                    value = stringResource(
                        R.string.replay_circle_anthem_value,
                        circle.anthemTitle,
                        circle.anthemArtist
                    )
                )
            }
            circle.trendsetter?.let { who ->
                CircleLine(
                    label = stringResource(R.string.replay_circle_trendsetter),
                    value = pluralStringResource(
                        R.plurals.replay_circle_trendsetter_value,
                        circle.trendsetterFirsts.toInt(),
                        who,
                        circle.trendsetterFirsts
                    )
                )
            }
            circle.closestFriend?.let { who ->
                CircleLine(
                    label = stringResource(R.string.replay_circle_closest),
                    value = stringResource(
                        R.string.replay_circle_closest_value,
                        who,
                        circle.closestScore
                    )
                )
            }
        }
    }
}

/** One fact about the circle: a small label over its value. */
@Composable
private fun CircleLine(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = ReplayLabel, color = replayMuted)
        Text(text = value, style = ReplayBody.copy(fontWeight = FontWeight.Bold), color = LocalContentColor.current)
    }
}

private val AnthemArt = 160.dp
private val RowGap = 18.dp
