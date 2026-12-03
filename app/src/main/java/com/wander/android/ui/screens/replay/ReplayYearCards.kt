package com.wander.android.ui.screens.replay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R

/** The year's relationship status with its artists, stamped like a badge. */
@Composable
internal fun ReplayStatusCard(card: ReplayCard.SoundStatus) {
    ReplayCardFrame(
        kicker = stringResource(R.string.replay_status_kicker),
        headline = stringResource(card.status.title)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(RowGap)
        ) {
            ReplayBadge(text = stringResource(R.string.replay_status_badge), shape = MaterialShapes.Heart)
            Text(
                text = stringResource(card.status.body, card.topArtist),
                style = MaterialTheme.typography.titleMedium,
                color = replayMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** « Ton année »: the year on one poster, made for the share button above it. */
@Composable
internal fun ReplayPosterCard(card: ReplayCard.Poster) {
    ReplayCardFrame(
        kicker = stringResource(R.string.replay_poster_kicker),
        headline = stringResource(R.string.replay_poster_headline, card.year)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(PosterShape)
                .border(PosterBorder, LocalContentColor.current, PosterShape)
                .padding(PosterPadding),
            verticalArrangement = Arrangement.spacedBy(PosterGap)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(PosterGap)) {
                PosterList(stringResource(R.string.replay_poster_artists), card.artists, Modifier.weight(1f))
                PosterList(stringResource(R.string.replay_poster_songs), card.songs, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(PosterGap)) {
                PosterFact(
                    stringResource(R.string.replay_poster_minutes),
                    "%,d".format(card.minutes),
                    Modifier.weight(1f)
                )
                card.genre?.let {
                    PosterFact(stringResource(R.string.replay_poster_genre), it, Modifier.weight(1f))
                }
            }
            PosterFact(stringResource(R.string.replay_poster_status), stringResource(card.status.title), Modifier)
        }
    }
}

@Composable
private fun PosterList(label: String, lines: List<String>, modifier: Modifier) {
    Column(modifier = modifier) {
        PosterLabel(label)
        lines.forEachIndexed { index, line ->
            Text(
                text = stringResource(R.string.replay_poster_line, index + 1, line),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PosterFact(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier) {
        PosterLabel(label)
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmallEmphasized,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PosterLabel(label: String) {
    Text(text = label.uppercase(), style = MaterialTheme.typography.labelSmall, color = replayMuted)
}

/**
 * The time machine: every other year with a recap, to jump straight into. A tap on a year is the
 * card's own and opens that year's story from its first card.
 */
@Composable
internal fun ReplayTimeMachineCard(card: ReplayCard.TimeMachine, onPickYear: (Int) -> Unit) {
    ReplayCardFrame(
        kicker = stringResource(R.string.replay_time_kicker),
        headline = stringResource(R.string.replay_time_headline)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ChipGap, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(ChipGap)
        ) {
            card.years.forEach { year ->
                val current = year == card.current
                Text(
                    text = "$year",
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    fontWeight = FontWeight.Black,
                    color = if (current) LocalReplayContainer.current else LocalContentColor.current,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (current) LocalContentColor.current else LocalReplayContainer.current)
                        .border(ChipBorder, LocalContentColor.current, CircleShape)
                        .clickable(enabled = !current, role = Role.Button) { onPickYear(year) }
                        .padding(horizontal = ChipPaddingH, vertical = ChipPaddingV)
                )
            }
        }
    }
}

private val PosterShape = RoundedCornerShape(24.dp)
private val PosterBorder = 3.dp
private val PosterPadding = 20.dp
private val PosterGap = 16.dp
private val ChipGap = 12.dp
private val ChipBorder = 2.dp
private val ChipPaddingH = 20.dp
private val ChipPaddingV = 10.dp
