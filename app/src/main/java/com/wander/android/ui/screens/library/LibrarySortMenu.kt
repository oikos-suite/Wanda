package com.wander.android.ui.screens.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.LibrarySort

private val TrackSorts = listOf(
    LibrarySort.TITLE,
    LibrarySort.ARTIST,
    LibrarySort.ALBUM,
    LibrarySort.DATE_ADDED,
    LibrarySort.MOST_PLAYED,
    LibrarySort.RECENTLY_PLAYED
)

private val AlbumSorts = listOf(
    LibrarySort.TITLE,
    LibrarySort.ARTIST,
    LibrarySort.YEAR,
    LibrarySort.DATE_ADDED,
    LibrarySort.MOST_PLAYED,
    LibrarySort.RECENTLY_PLAYED
)

/** Artists by name, or by how much they are played. */
private val ArtistSorts = listOf(LibrarySort.TITLE, LibrarySort.MOST_PLAYED)

/** The orders [this] tab's list offers; empty for a section that is not a sortable list. */
internal val LibraryTab.sortOptions: List<LibrarySort>
    get() = when (this) {
        LibraryTab.TRACKS -> TrackSorts
        LibraryTab.ALBUMS -> AlbumSorts
        LibraryTab.ARTISTS -> ArtistSorts
        else -> emptyList()
    }

/** Where a list starts before anyone picks an order: alphabetically. */
internal val LibraryTab.defaultSort: LibrarySort
    get() = LibrarySort.TITLE

/** What [sort] is called on [tab]'s sort button: an artist has a name, not a title. */
@StringRes
internal fun LibraryTab.sortLabel(sort: LibrarySort): Int =
    if (this == LibraryTab.ARTISTS && sort == LibrarySort.TITLE) R.string.library_sort_name else sort.label

@get:StringRes
private val LibrarySort.label: Int
    get() = when (this) {
        LibrarySort.TITLE -> R.string.library_sort_title
        LibrarySort.ARTIST -> R.string.library_sort_artist
        LibrarySort.ALBUM -> R.string.library_sort_album
        LibrarySort.DATE_ADDED -> R.string.library_sort_date_added
        LibrarySort.YEAR -> R.string.library_sort_year
        LibrarySort.MOST_PLAYED -> R.string.library_sort_most_played
        LibrarySort.RECENTLY_PLAYED -> R.string.library_sort_recently_played
    }

/**
 * A sort button naming the current order, opening the orders [tab] offers with the current one
 * checked. An order chip that is on is the current order, so the button names it.
 *
 * A menu rather than a button that cycles: the lists offer six orders, and stepping through all of
 * them to reach the last is slower than picking it. No direction arrow either — every order runs
 * one way, fixed in the browse queries, and an arrow that could not be turned would be a lie.
 */
@Composable
internal fun LibrarySortMenu(
    tab: LibraryTab,
    selected: LibrarySort,
    onSelect: (LibrarySort) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        val label = stringResource(tab.sortLabel(selected))
        val description = stringResource(R.string.library_sort_by, label)
        TextButton(
            onClick = { expanded = true },
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            contentPadding = PaddingValues(start = 12.dp, end = 6.dp),
            modifier = Modifier.semantics { contentDescription = description }
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            tab.sortOptions.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(tab.sortLabel(option))) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                    trailingIcon = if (option == selected) {
                        { Icon(Icons.Rounded.Check, contentDescription = null) }
                    } else {
                        null
                    }
                )
            }
        }
    }
}
