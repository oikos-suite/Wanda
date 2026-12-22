package com.wander.android.ui.screens.home.deck

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.CuteAvatar
import com.wander.android.ui.components.GroupedItemGap
import com.wander.android.ui.components.SkeletonRow
import com.wander.android.ui.components.groupedItemShape
import com.wander.android.ui.theme.listSupporting
import com.wander.android.ui.theme.listTitle

/** What a card's page lists: its songs, who is in the jam, the year's best. */
@Composable
internal fun DeckRows(card: HomeCard, opening: () -> Float, actions: DeckActions) {
    when (card) {
        is HomeCard.Resume -> {
            val rows = card.upNext()
            RowGroup(rows, opening) { (title, artist, url) -> TrackLine(title, artist, url) }
        }
        is HomeCard.Picks -> SongRows(card, card.tracks, opening, actions)
        is HomeCard.NewAlbum -> SongRows(card, card.album.tracks, opening, actions)
        is HomeCard.LiveJam -> RowGroup(card.jam.members, opening) { name ->
            CuteAvatar(seed = name, size = 44.dp)
            RowWords(name, if (name == card.jam.host) stringResource(R.string.home_deck_jam_host) else null)
        }
        is HomeCard.Replay -> ReplayRows(opening)
    }
}

@Composable
private fun SongRows(card: HomeCard, tracks: List<UnifiedTrack>, opening: () -> Float, actions: DeckActions) {
    RowGroup(
        rows = tracks,
        opening = opening,
        onClick = { index -> actions.play(card, tracks, index) },
        onLongClick = { index -> actions.showMenu(tracks[index]) }
    ) { TrackLine(it.title, it.artist, it.artworkUrl) }
}

@Composable
private fun ReplayRows(opening: () -> Float) {
    when (val summary = LocalReplaySummary.current) {
        ReplaySummary.Loading -> Column {
            repeat(REPLAY_ROWS) { SkeletonRow(leadingSize = 44.dp, leadingShape = CoverShape) }
        }
        ReplaySummary.Failed -> Text(
            text = stringResource(R.string.replay_error_load),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        is ReplaySummary.Ready -> RowGroup(
            rows = listOfNotNull(
                summary.album?.let { it to R.string.home_deck_replay_album },
                summary.artist?.let { it to R.string.home_deck_replay_artist },
                summary.track?.let { it to R.string.home_deck_replay_track }
            ),
            opening = opening
        ) { (top, label) -> TrackLine(top.name, stringResource(label), top.artworkUrl) }
    }
}

@Composable
private fun <T> RowGroup(
    rows: List<T>,
    opening: () -> Float,
    onClick: ((Int) -> Unit)? = null,
    onLongClick: ((Int) -> Unit)? = null,
    content: @Composable (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(GroupedItemGap)) {
        rows.forEachIndexed { index, row ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .risesWith(opening, index + 1)
                    .clip(groupedItemShape(index, rows.size))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .then(
                        if (onClick == null) {
                            Modifier
                        } else {
                            Modifier.combinedClickable(
                                onLongClickLabel = stringResource(R.string.common_more_options),
                                onLongClick = onLongClick?.let { { it(index) } },
                                onClick = { onClick(index) }
                            )
                        }
                    )
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 12.dp)
            ) { content(row) }
        }
    }
}

@Composable
private fun TrackLine(title: String, detail: String, artworkUrl: String?) {
    Artwork(
        url = artworkUrl,
        contentDescription = null,
        sizeDp = 44.dp,
        shape = CoverShape,
        modifier = Modifier.size(44.dp)
    )
    RowWords(title, detail)
}

@Composable
private fun RowWords(title: String, detail: String?) {
    Column {
        Text(title, style = MaterialTheme.typography.listTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.listSupporting,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Comes up into place as the card opens, the [order]th item a little after the one before it. Tied
 * to the opening itself rather than to a clock: dragging the page down takes the rows back with it.
 */
internal fun Modifier.risesWith(opening: () -> Float, order: Int): Modifier = graphicsLayer {
    val start = RISE_FROM + order.coerceAtMost(LAST_STAGGERED) * RISE_STEP
    val risen = ((opening() - start) / RISE_SPAN).coerceIn(0f, 1f)
    alpha = risen
    translationY = (1f - risen) * 26.dp.toPx()
}

/** The track a session is on, then what it had queued after it. */
private fun HomeCard.Resume.upNext(): List<Triple<String, String, String?>> =
    listOf(Triple(session.trackTitle, session.artistName, artworkUrl)) +
        session.queue.drop(session.queueIndex + 1).take(QUEUE_SHOWN).map {
            Triple(it.trackTitle, it.artistName, it.artworkUrl)
        }

/** The Replay card's page content, read only once that page is opened. */
internal val LocalReplaySummary = compositionLocalOf<ReplaySummary> { ReplaySummary.Loading }

private val CoverShape = RoundedCornerShape(12.dp)
private const val REPLAY_ROWS = 3
private const val QUEUE_SHOWN = 19
private const val RISE_FROM = 0.3f
private const val RISE_STEP = 0.05f
private const val RISE_SPAN = 0.42f
private const val LAST_STAGGERED = 5
