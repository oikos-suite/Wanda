package com.wander.android.ui.screens.replay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.replay.ReplayArtwork
import com.wander.android.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * The top albums as records in a crate: the covers flick forward one by one, from the last of the
 * five to number one, and the crate's edge below shows them all leaning back.
 */
@Composable
internal fun ReplayCrateCard(card: ReplayCard.AlbumCrate, artwork: ReplayArtwork) {
    val reduced = LocalReducedMotion.current
    var front by remember(card) { mutableIntStateOf(if (reduced) 0 else card.albums.lastIndex) }
    LaunchedEffect(card, reduced) {
        while (front > 0 && !reduced) {
            delay(FLICK_MS)
            front--
        }
    }

    ReplayCardFrame(
        kicker = stringResource(R.string.replay_crate_kicker),
        headline = stringResource(R.string.replay_crate_headline)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CrateGap)
        ) {
            AnimatedContent(
                targetState = front,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith fadeOut()
                },
                label = "replayCrate"
            ) { index -> CrateFront(card, index, artwork) }
            CrateEdge(card, front, artwork)
        }
    }
}

@Composable
private fun CrateFront(card: ReplayCard.AlbumCrate, index: Int, artwork: ReplayArtwork) {
    val entry = card.albums[index]
    val (album, artist) = splitJoinedName(entry.name)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ReplayShapedArt(url = artwork.album(entry.name), name = album, shape = MaterialShapes.Square, size = CoverSize)
        Text(
            text = stringResource(R.string.replay_crate_title, index + 1, album),
            style = MaterialTheme.typography.titleLargeEmphasized,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(
                R.string.replay_story_runner_detail,
                artist,
                pluralStringResource(R.plurals.replay_play_count, entry.value.toInt(), entry.value)
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = replayMuted,
            textAlign = TextAlign.Center
        )
    }
}

/** The crate's edge: every album leaning back, the one in front standing up. */
@Composable
private fun CrateEdge(card: ReplayCard.AlbumCrate, front: Int, artwork: ReplayArtwork) {
    Row(horizontalArrangement = Arrangement.spacedBy(SpineGap)) {
        card.albums.forEachIndexed { index, entry ->
            ReplayShapedArt(
                url = artwork.album(entry.name),
                name = splitJoinedName(entry.name).first,
                shape = MaterialShapes.Square,
                size = SpineSize,
                modifier = Modifier.graphicsLayer {
                    rotationX = if (index == front) 0f else LEAN
                    alpha = if (index == front) 1f else BACK_ALPHA
                }
            )
        }
    }
}

private val CoverSize = 196.dp
private val SpineSize = 44.dp
private val CrateGap = 20.dp
private val SpineGap = 8.dp
private const val FLICK_MS = 1_400L
private const val LEAN = 55f
private const val BACK_ALPHA = 0.6f
