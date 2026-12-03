package com.wander.android.ui.screens.replay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtwork
import com.wander.android.ui.components.rememberShelfEntranceScale

/** The year's very first play, and the moment it happened. */
@Composable
internal fun ReplayFirstSongCard(card: ReplayCard.FirstSong, artwork: ReplayArtwork) {
    val play = card.play
    ReplayCardFrame(
        kicker = stringResource(R.string.replay_first_song_kicker),
        headline = play.title
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(RowGap)
        ) {
            ReplayShapedArt(
                url = artwork.track(play.title, play.artist),
                name = play.title,
                shape = MaterialShapes.Pentagon,
                size = ReplayHeroArt,
                spinning = true,
                modifier = Modifier.scale(rememberShelfEntranceScale(0))
            )
            Text(
                text = play.artist,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(
                    R.string.replay_first_song_when,
                    formatReplayDay(play.playedAtMillis),
                    formatReplayTime(play.playedAtMillis)
                ),
                style = MaterialTheme.typography.titleMedium,
                color = replayMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
