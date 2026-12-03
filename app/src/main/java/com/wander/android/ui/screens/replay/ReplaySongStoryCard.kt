package com.wander.android.ui.screens.replay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtwork
import com.wander.android.ui.components.rememberShelfEntranceScale

/**
 * The number one's story: how often, since when, and its longest run of days, then the four songs
 * that came after it.
 */
@Composable
internal fun ReplaySongStoryCard(card: ReplayCard.SongStory, artwork: ReplayArtwork) {
    val story = card.story
    ReplayCardFrame(
        kicker = stringResource(R.string.replay_song_kicker),
        headline = story.title
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(RowGap)
        ) {
            ReplayShapedArt(
                url = artwork.track(story.title, story.artist),
                name = story.title,
                shape = MaterialShapes.Cookie12Sided,
                size = StoryArt,
                spinning = true,
                modifier = Modifier.scale(rememberShelfEntranceScale(0))
            )
            Text(
                text = story.artist,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                textAlign = TextAlign.Center
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ChipGap, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(ChipGap)
            ) {
                Chip(pluralStringResource(R.plurals.replay_song_detail, story.plays.toInt(), story.plays))
                Chip(stringResource(R.string.replay_story_discovered, formatReplayDay(story.discoveredMillis)))
                if (story.longestStreakDays > 1) {
                    Chip(
                        pluralStringResource(
                            R.plurals.replay_story_streak,
                            story.longestStreakDays,
                            story.longestStreakDays
                        )
                    )
                }
            }
            card.runnersUp.forEachIndexed { offset, song ->
                RankedRow(
                    rank = offset + 2,
                    name = song.title,
                    detail = stringResource(
                        R.string.replay_story_runner_detail,
                        song.artist,
                        pluralStringResource(R.plurals.replay_play_count, song.plays.toInt(), song.plays)
                    ),
                    index = offset + 1,
                    emphasised = false
                )
            }
        }
    }
}

@Composable
private fun Chip(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(CircleShape)
            .background(LocalContentColor.current.copy(alpha = CHIP_ALPHA))
            .padding(horizontal = ChipPaddingH, vertical = ChipPaddingV)
    )
}

private val StoryArt = 132.dp
private val ChipGap = 8.dp
private val ChipPaddingH = 12.dp
private val ChipPaddingV = 6.dp
private const val CHIP_ALPHA = 0.14f
