package com.wander.android.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.KineticEqualizer
import com.wander.android.ui.components.LocalSounding
import com.wander.android.ui.components.PageInset
import com.wander.android.ui.components.isSounding
import com.wander.android.ui.components.rememberPressScale
import com.wander.android.ui.screens.home.bridge.bridgeEnd

/** How many songs one page of a [HomeSectionStyle.TRACK_PAGER] shelf holds: three rows of two. */
internal const val PICKS_PER_PAGE = 6

/**
 * The lead shelf: songs in two columns of small cards, each a cover beside its name, dealt into
 * pages you swipe sideways through. Six at a time are few enough to read and all within the thumb's
 * reach.
 */
@Composable
internal fun TrackPagerShelf(
    tracks: List<UnifiedTrack>,
    pagerState: PagerState,
    onPlay: (Int) -> Unit,
    onLongPress: (UnifiedTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    HorizontalPager(
        state = pagerState,
        contentPadding = PaddingValues(horizontal = PageInset),
        pageSpacing = PickGap,
        modifier = modifier.fillMaxWidth()
    ) { page ->
        val first = page * PICKS_PER_PAGE
        Column(verticalArrangement = Arrangement.spacedBy(PickGap)) {
            // Every page is as tall as a full one, or reaching a short last page would drag the
            // rest of Home up under the thumb.
            for (row in 0 until PICKS_PER_PAGE / PICKS_PER_ROW) {
                Row(horizontalArrangement = Arrangement.spacedBy(PickGap)) {
                    for (column in 0 until PICKS_PER_ROW) {
                        val index = first + row * PICKS_PER_ROW + column
                        val track = tracks.getOrNull(index)
                        if (track == null) {
                            Spacer(Modifier.weight(1f).height(PickHeight))
                        } else {
                            QuickPickCard(track, { onPlay(index) }, { onLongPress(track) }, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPickCard(track: UnifiedTrack, onPlay: () -> Unit, onLongPress: () -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val press = rememberPressScale(interaction, label = "quickPickPress")
    val isOn = isSounding(track.id)
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .bridgeEnd(track, PickShape)
            .graphicsLayer {
                scaleX = press.value
                scaleY = press.value
            }
            .height(PickHeight)
            .clip(PickShape)
            .background(scheme.surfaceContainerHigh)
            .combinedClickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onPlay,
                onLongClickLabel = stringResource(R.string.common_more_options),
                onLongClick = onLongPress
            )
    ) {
        Artwork(
            url = track.artworkUrl,
            contentDescription = null,
            sizeDp = PickHeight,
            shape = RectangleShape,
            modifier = Modifier.size(PickHeight)
        )
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isOn) scheme.primary else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isOn) {
            KineticEqualizer(LocalSounding.current?.isPlaying == true, Modifier.padding(end = 12.dp))
        }
    }
}

/** Number of pages [trackCount] songs fill, at [PICKS_PER_PAGE] each. */
internal fun pageCountFor(trackCount: Int): Int = (trackCount + PICKS_PER_PAGE - 1) / PICKS_PER_PAGE

private const val PICKS_PER_ROW = 2
private val PickGap = 8.dp
private val PickHeight = 60.dp
private val PickShape = RoundedCornerShape(18.dp)
