package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.PageInset
import com.wander.android.ui.components.SlidingPillTrack
import com.wander.android.ui.theme.pageTitle

/** The Library's title, with the way into History and [menu], what is rarer, beside it. */
@Composable
internal fun LibraryTitleRow(onOpenHistory: () -> Unit, menu: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = PageInset, end = 8.dp, top = 12.dp, bottom = 4.dp)
    ) {
        Text(
            text = stringResource(R.string.nav_library),
            style = MaterialTheme.typography.pageTitle(),
            modifier = Modifier.weight(1f)
        )
        // History is a log rather than a collection, so it reads better as one thing you can go and
        // look at than as another tab competing with them.
        IconButton(onClick = onOpenHistory) {
            Icon(Icons.Rounded.History, contentDescription = stringResource(R.string.library_listening_history))
        }
        menu()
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
        // The pill's own ends reach past the text, so that the first name lines up with the title.
        sideInset = 4.dp,
        tray = Color.Transparent
    ) { index, _ ->
        Text(
            text = stringResource(tabs[index].label),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}
