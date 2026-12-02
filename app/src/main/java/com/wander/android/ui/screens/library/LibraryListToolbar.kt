package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R

/**
 * The row above a Library list with the list's own controls: its order, the Downloaded filter for
 * a track list, and the list/grid switch for a tab that has both. Where the list comes from is
 * chosen once for every section, on the [LibraryFilterTrack] above the pages.
 */
@Composable
internal fun LibraryListToolbar(tab: LibraryTab, browse: LibraryBrowseViewModel) {
    val sorts by browse.sorts.collectAsStateWithLifecycle()
    val views by browse.views.collectAsStateWithLifecycle()
    val downloadedOnly by browse.downloadedOnly.collectAsStateWithLifecycle()
    val sort = sorts[tab]
    val view = views[tab]
    if (sort == null && view == null && !tab.offersDownloadedFilter) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(start = 8.dp, end = 12.dp)
    ) {
        if (sort != null) {
            LibrarySortMenu(
                options = tab.sortOptions,
                selected = sort,
                onSelect = { browse.setSort(tab, it) }
            )
        }
        Spacer(Modifier.weight(1f))
        if (tab.offersDownloadedFilter) {
            DownloadedFilterChip(downloadedOnly, browse::setDownloadedOnly)
        }
        if (view != null) {
            LibraryViewToggle(
                selected = view,
                onSelect = { browse.setView(tab, it) },
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

/** Narrows a track list to the tracks on this device; outlined until it is on. */
@Composable
private fun DownloadedFilterChip(selected: Boolean, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = { onChange(!selected) },
        label = { Text(stringResource(R.string.library_filter_downloaded), maxLines = 1) },
        leadingIcon = {
            Icon(Icons.Rounded.DownloadDone, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize))
        },
        shape = RoundedCornerShape(8.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = scheme.tertiaryContainer,
            selectedLabelColor = scheme.onTertiaryContainer,
            selectedLeadingIconColor = scheme.onTertiaryContainer
        )
    )
}
