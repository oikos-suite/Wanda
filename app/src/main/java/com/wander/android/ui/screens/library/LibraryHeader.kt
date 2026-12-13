package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.HeaderActions
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.SlidingPillTrack

/** The Library's title, with search and the way into History where Home keeps Settings. */
@Composable
internal fun LibraryTitleRow(onOpenSearch: () -> Unit, onOpenHistory: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
    ) {
        Text(
            text = stringResource(R.string.nav_library),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.weight(1f)
        )
        // The dock's own search, opened over the Library: there is one search, not a second one
        // that only knows this screen. History is a log rather than a collection, so it reads
        // better as one thing you can go and look at than as another tab competing with them.
        HeaderActions(
            listOf(
                MenuAction(Icons.Rounded.Search, stringResource(R.string.library_open_search), onClick = onOpenSearch),
                MenuAction(
                    Icons.Rounded.History,
                    stringResource(R.string.library_listening_history),
                    onClick = onOpenHistory
                )
            )
        )
    }
}

/**
 * Every section as one sliding-pill track: Tracks, Albums, Artists and the rest. The pill slides
 * and stretches to the new section. Scrollable so each label stays whole however many are shown.
 */
@Composable
internal fun LibrarySectionChips(
    tabs: List<LibraryTab>,
    current: LibraryTab?,
    onSelect: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return
    SlidingPillTrack(
        count = tabs.size,
        selected = tabs.indexOf(current),
        onSelect = { onSelect(tabs[it]) },
        modifier = modifier,
        sideInset = 16.dp
    ) { index, _ ->
        Text(
            text = stringResource(tabs[index].label),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}
