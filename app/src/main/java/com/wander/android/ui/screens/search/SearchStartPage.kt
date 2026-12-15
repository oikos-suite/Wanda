package com.wander.android.ui.screens.search

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.repository.MoodPreset
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.ConnectedGroup
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.PillButton

/**
 * What Search shows under an empty field: the last few searches as grouped rows, then the mood
 * radios and "Surprise me", the radio with no mood at all, beside the radio of liked songs.
 *
 * Each tile starts a radio drawn from every connected source — see `MoodRadioRepository`. This is
 * the app's one place to start a radio from nothing; Home's radio button used to be the other.
 */
@Composable
internal fun SearchStartPage(
    recentSearches: List<String>,
    moods: List<MoodPreset>,
    playingMoodKey: String?,
    isSurprising: Boolean,
    contentPadding: PaddingValues,
    onSearch: (String) -> Unit,
    onRemoveSearch: (String) -> Unit,
    onClearSearches: () -> Unit,
    onPlayMood: (MoodPreset) -> Unit,
    onSurprise: () -> Unit,
    onLikedRadio: () -> Unit,
    modifier: Modifier = Modifier
) {
    // No page glow: under the kind and source rows the glow's surface rose with the scroll over
    // them, leaving a blank gap at the top, and the mood tiles bring colour enough of their own.
    LazyColumn(
        state = rememberLazyListState(),
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize()
    ) {
        if (recentSearches.isNotEmpty()) {
            recentSearchesSection(recentSearches, onSearch, onRemoveSearch, onClearSearches)
        }

        item(key = "header_moods", contentType = "section_header") {
            Column(
                modifier = Modifier.padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = if (recentSearches.isEmpty()) 4.dp else 28.dp,
                    bottom = 12.dp
                )
            ) {
                SectionTitle(R.string.search_mood_radio_title)
                Text(
                    text = stringResource(R.string.search_mood_radio_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item(key = "mood_grid", contentType = "mood_grid") {
            MoodTileGrid(
                moods = moods,
                playingMoodKey = playingMoodKey,
                onPlayMood = onPlayMood,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        item(key = "surprise", contentType = "surprise") {
            SurpriseGroup(isSurprising, onSurprise, onLikedRadio)
        }
    }
}

/** "Surprise me" with the radio of liked songs beside it, as the album pages' Play + Shuffle group. */
@Composable
private fun SurpriseGroup(isSurprising: Boolean, onSurprise: () -> Unit, onLikedRadio: () -> Unit) {
    val surprise = MenuAction(
        icon = Icons.Rounded.Shuffle,
        label = stringResource(if (isSurprising) R.string.home_radio_starting else R.string.home_radio_surprise_me),
        emphasis = ActionEmphasis.PRIMARY,
        onClick = onSurprise
    )
    val liked = MenuAction(
        icon = Icons.Rounded.Favorite,
        label = stringResource(R.string.search_liked_radio),
        emphasis = ActionEmphasis.SECONDARY,
        onClick = onLikedRadio
    )
    ConnectedGroup(
        actions = listOf(surprise, liked),
        size = ConnectedSize.HERO,
        weights = listOf(SURPRISE_WEIGHT, 1f),
        // The radio of liked songs is the narrow segment: its label is read aloud, not shown.
        text = { if (it === liked) "" else it.label },
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
    )
}

/** The "Recent searches" title with its Clear all pill, then the searches as grouped rows. */
private fun LazyListScope.recentSearchesSection(
    queries: List<String>,
    onSearch: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit
) {
    item(key = "header_recent", contentType = "section_header") {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp)
        ) {
            SectionTitle(R.string.search_recent_title)
            PillButton(
                text = stringResource(R.string.search_recent_clear_all),
                onClick = onClearAll,
                icon = Icons.Rounded.DeleteSweep
            )
        }
    }
    itemsIndexed(queries, key = { _, query -> "recent_$query" }, contentType = { _, _ -> "recent" }) { index, query ->
        RecentSearchRow(
            query = query,
            index = index,
            count = queries.size,
            onSelect = { onSearch(query) },
            onRemove = { onRemove(query) },
            modifier = Modifier.animateItem()
        )
    }
}

@Composable
private fun SectionTitle(
    @StringRes title: Int,
    modifier: Modifier = Modifier
) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier
    )
}

private const val SURPRISE_WEIGHT = 2.6f
