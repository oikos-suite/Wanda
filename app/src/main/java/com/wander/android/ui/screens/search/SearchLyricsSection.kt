package com.wander.android.ui.screens.search

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.LyricMatch
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.LyricMatchRow
import com.wander.android.ui.components.arrives

/** How many lyric matches show before the section is expanded. */
private const val COLLAPSED_LYRICS = 5

/**
 * The "Matched in lyrics" section: the first few matches, and a toggle for the rest when there
 * are more than that.
 */
internal fun LazyListScope.lyricMatchesSection(
    matches: List<LyricMatch>,
    query: String,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onPlay: (LyricMatch) -> Unit,
    onLongPress: (UnifiedTrack) -> Unit
) {
    if (matches.isEmpty()) return
    val collapsible = matches.size > COLLAPSED_LYRICS
    val displayed = if (expanded) matches else matches.take(COLLAPSED_LYRICS)

    item(key = "header_lyrics", contentType = "section_header") {
        SearchHeading(
            title = stringResource(R.string.search_matched_lyrics),
            link = when {
                !collapsible -> null
                expanded -> stringResource(R.string.search_lyrics_show_less)
                else -> pluralStringResource(R.plurals.search_lyrics_see_all, matches.size, matches.size)
            },
            onLink = onToggleExpanded,
            modifier = Modifier.padding(top = 12.dp).animateItem()
        )
    }
    itemsIndexed(
        items = displayed,
        key = { _, match -> "lyric_${match.track.id}" },
        contentType = { _, _ -> "lyric_match" }
    ) { index, match ->
        LyricMatchRow(
            match = match,
            searchQuery = query,
            onPlay = { onPlay(match) },
            onLongPress = { onLongPress(match.track) },
            modifier = Modifier.animateItem().arrives(index)
        )
    }
}
