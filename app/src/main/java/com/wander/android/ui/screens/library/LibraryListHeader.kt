package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The line over a Library list: how many it holds, then its order and the layout switch for a
 * section that has them. The filters live on the row above, so this line only says what the list
 * is now — the order button names an order chip that is on.
 */
@Composable
internal fun LibraryListHeader(
    tab: LibraryTab,
    count: String?,
    browse: LibraryBrowseViewModel,
    /** False where the list shown has no order to choose, such as the artists followed. */
    sortable: Boolean = true
) {
    val sorts by browse.sorts.collectAsStateWithLifecycle()
    val views by browse.views.collectAsStateWithLifecycle()
    val sort = sorts[tab]?.takeIf { sortable }
    val view = views[tab]
    if (count == null && sort == null && view == null) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .padding(start = 20.dp, end = 16.dp)
    ) {
        Text(
            text = count.orEmpty(),
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR_FIGURES),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (sort != null) {
            LibrarySortMenu(tab = tab, selected = sort, onSelect = { browse.setSort(tab, it) })
        }
        if (view != null) {
            LibraryViewToggle(
                options = tab.views,
                selected = view,
                onSelect = { browse.setView(tab, it) },
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

/** Figures of one width, so the count does not jiggle the line as it changes. */
private const val TABULAR_FIGURES = "tnum"
