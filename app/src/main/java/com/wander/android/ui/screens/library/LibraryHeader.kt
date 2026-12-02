package com.wander.android.ui.screens.library

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.SlidingPillTrack

/** The Library's title, with search and the way into History where Home keeps Settings. */
@Composable
internal fun LibraryTitleRow(onOpenSearch: () -> Unit, onOpenHistory: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 8.dp)
    ) {
        Text(
            text = stringResource(R.string.nav_library),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.weight(1f)
        )
        // The dock's own search, opened over the Library: there is one search, not a second one
        // that only knows this screen.
        IconButton(onClick = onOpenSearch) {
            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.library_open_search))
        }
        // History is a log rather than a collection, so it reads better as one thing you can go
        // and look at than as another tab competing with them.
        IconButton(onClick = onOpenHistory) {
            Icon(Icons.Rounded.History, contentDescription = stringResource(R.string.library_listening_history))
        }
    }
}

/**
 * Every section that is not a shelf, as one sliding-pill track: Tracks, Albums, Artists and the
 * rest. The pill slides and stretches to the new section; while a shelf is open no section is
 * chosen and the pill fades out. Scrollable so each label stays whole however many are shown.
 */
@Composable
internal fun LibrarySectionChips(
    tabs: List<LibraryTab>,
    current: LibraryTab?,
    onSelect: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val sections = tabs.filterNot { it in ShelfTabs }
    if (sections.isEmpty()) return
    Box(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        SlidingPillTrack(
            count = sections.size,
            selected = sections.indexOf(current),
            onSelect = { onSelect(sections[it]) }
        ) { index, _ ->
            Text(
                text = stringResource(sections[index].label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
